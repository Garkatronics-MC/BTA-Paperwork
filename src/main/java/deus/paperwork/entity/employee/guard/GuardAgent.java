package deus.paperwork.entity.employee.guard;

import deus.brainless.agent.Agent;
import deus.brainless.agent.Goal;
import deus.brainless.drive.Drive;
import deus.brainless.goap.GoapState;
import deus.brainless.limbic.Temperament;
import deus.paperwork.core.ai.PaperworkDrives;
import deus.paperwork.entity.employee.EmployeeBrain;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.entity.employee.model.EmployeeTraits;

import java.util.Optional;

/// El cerebro del guardia: el cerebro del empleado extendido con dos drives
/// de pelea — {@code guard_melee} y {@code guard_ranged} — que se seleccionan
/// según la distancia al objetivo, el tipo de mob (creeper = distancia) y el
/// arma equipada (arco o espada).
///
/// Las acciones de pelea se reusan del empleado ({@code approach}, {@code
/// strike}) pero con reach distinto según el modo, por medio de
/// {@link GuardApproach} y {@link GuardAttack}.
public final class GuardAgent {

	/// Inputs que el job escribe en el agente cada tick.
	static final String GUARD_MODE_INPUT       = "guard_mode";        // 0 = melee, 1 = ranged
	static final String GUARD_DIST_INPUT       = "guard_dist";        // distancia preferida al objetivo
	static final String GUARD_HAS_TARGET_INPUT = "guard_has_target";  // 1 = hay hostil, 0 = no hay

	private GuardAgent() {}

	/// Construye el cerebro del guardia. Los rasgos y las estadísticas se
	/// escriben una vez; el modo y la distancia se re-sensan cada tick desde
	/// el job.
	public static Agent build(MobEmployee mob, EmployeeTraits traits, EmployeeStats stats, EmployeeStations stations) {
		return EmployeeBrain.compose(mob, traits, stats, stations, extension(mob));
	}

	/// Lo que el guardia añade al cerebro base: sus drives de pelea, sus metas
	/// y las tareas de {@code approach}/{@code strike} con el reach del arma.
	/// El resto (comer, descansar, vagar) lo resuelve el empleado base.
	private static EmployeeBrain.Extension extension(MobEmployee mob) {
		return EmployeeBrain.Extension.builder()
			.temperament(GuardAgent::extendGuardTemperament)
			.goals(GuardAgent::guardGoal)
			.task("approach", action -> new GuardApproach(mob))
			.task("strike", action -> new GuardAttack(mob))
			.build();
	}

	/// Metas de las dos drives de guardia. Solo se consultan cuando el cerebro
	/// base no conoce la drive (el builder ya prueba primero las del empleado).
	private static Optional<Goal> guardGoal(Drive drive, GoapState world) {
		if (drive == PaperworkDrives.GUARD_MELEE || drive == PaperworkDrives.GUARD_RANGED) {
			return Optional.of(Goal.of(s -> s.get("attacked") >= 1f, world));
		}
		return Optional.empty();
	}

	/// Builds the guard temperament. Package-private so the drive selection can
	/// be tested without a World (see GuardDriveTest).
	static Temperament buildTemperament() {
		return EmployeeBrain.temperament(GuardAgent::extendGuardTemperament);
	}

	/// Layers the guard drives on a fresh copy of the base employee temperament.
	private static void extendGuardTemperament(Temperament t) {
		t.inputs(in -> {
			in.declare(GUARD_MODE_INPUT, 0.0);        // 0 = melee, 1 = ranged
			in.declare(GUARD_DIST_INPUT, 3.0);        // distancia preferida al objetivo
			in.declare(GUARD_HAS_TARGET_INPUT, 0.0);  // no hostil por defecto
		});

		// Drive de pelea cuerpo a cuerpo: se activa con objetivo y modo melee.
		// `add` resta el modo (1 - mode); `mul` lo apaga por completo cuando
		// no hay objetivo, para que el fallback WANDER pueda mover al guardia.
		t.layer("guard_melee", layer -> {
			layer.mix("guard_melee")
				.bias(1.0)
				.add(GUARD_MODE_INPUT, -1.0)      // 1 - mode (melee cuando mode=0)
				.mul(GUARD_HAS_TARGET_INPUT, 1.0) // sin objetivo -> 0, deja vagar
				.sigmoid(6)
				.onHigh(PaperworkDrives.GUARD_MELEE);
		});

		// Drive de pelea a distancia: se activa con objetivo y modo ranged
		// (arco con flechas, o creeper).
		t.layer("guard_ranged", layer -> {
			layer.mix("guard_ranged")
				.bias(0.0)
				.add(GUARD_MODE_INPUT, 1.0)       // mode (ranged cuando mode=1)
				.mul(GUARD_HAS_TARGET_INPUT, 1.0) // sin objetivo -> 0, deja vagar
				.sigmoid(6)
				.onHigh(PaperworkDrives.GUARD_RANGED);
		});

		// How much a wounded guard can still afford to ignore hunger in combat:
		// a healthy guard keeps fighting, a badly hurt one lets hunger take over.
		// It lives in a first layer so desire_eat (in the base "drives" layer)
		// reads the value of THIS tick, not the previous one.
		t.layerFirst("guard_survival", layer -> {
			layer.mix("guard_combat_focus")
				.add(GUARD_HAS_TARGET_INPUT, 1.0)
				.mul("health", 1.0);
		});

		// While there is a hostile nearby, combat outranks eating... while the
		// guard is healthy. The suppression is proportional to health: as the
		// guard gets hurt it weakens, so the base low_health urgency can make
		// hunger win. A badly hurt guard goes to eat like any other employee
		// instead of fighting to death (and, with it, never eating again).
		t.edit("desire_eat").sub("guard_combat_focus", 0.5);

		// Resting is still fully suppressed while there is a target.
		t.edit("desire_rest").sub(GUARD_HAS_TARGET_INPUT, 3.0);
	}
}

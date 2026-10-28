package deus.paperwork.entity.employee.chef;

import deus.brainless.agent.Agent;
import deus.brainless.agent.Goal;
import deus.brainless.drive.Drives;
import deus.brainless.goap.GoapAction;
import deus.brainless.limbic.Temperament;
import deus.paperwork.Paperwork;
import deus.paperwork.core.ai.PaperworkDrives;
import deus.paperwork.core.ai.tasks.Goto;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.EmployeeBrain;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.entity.employee.model.EmployeeTraits;

import java.util.Optional;

/// The chef brain: the employee brain extended with a work drive that cooks,
/// walking to the kitchen and cooking from a stocked chest.
///
/// The chef's own temperament layer and cooking actions are unchanged: this
/// migration only changes where they are declared, not what they do. The chef
/// owns only the {@link EmployeeBrain.Extension} it layers on top of the shared
/// employee brain.
public final class ChefAgent {

	private ChefAgent() {}

	/// Builds the chef brain wired to {@code mob}. Same contract as
	/// {@link EmployeeBrain#compose}: constants written once, stats re-sensed
	/// every tick by the owner.
	public static Agent build(MobEmployee mob, EmployeeTraits traits, EmployeeStats stats, EmployeeStations stations) {
		// Diagnóstico: si el chef no tiene área de trabajo asignada, nunca
		// podrá cocinar. Loguearlo una vez para ayudar a depurar.
		Optional<? extends PoscArea> workPlaceOpt = stations.workPlace().get();
		if (workPlaceOpt.isEmpty()) {
			Paperwork.LOGGER.warn("[ChefAgent] mob @{} has no workArea assigned — it will not cook until an area is set with the WorkAreaStick", System.identityHashCode(mob));
		}

		return EmployeeBrain.compose(mob, traits, stats, stations, extension(mob, stations));
	}

	/// The chef layer on the employee brain: its cooking actions, its work goal
	/// and the task mapping for the kitchen.
	private static EmployeeBrain.Extension extension(MobEmployee mob, EmployeeStations stations) {
		return EmployeeBrain.Extension.builder()
			.temperament(ChefAgent::extendChefTemperament)
			// cook: walk to the kitchen, then cook from the stocked chests there
			// (the CookTask re-checks the real world itself and succeeds once the
			// cooked food has been deposited).
			.action(new GoapAction("goto_kitchen",
				s -> s.get("cooked") < 1f && s.get("atKitchen") < 1f,
				s -> s.set("atKitchen", 1f),
				s -> 1.0))
			.action(new GoapAction("kitchen",
				s -> s.get("atKitchen") >= 1f && s.get("cooked") < 1f,
				s -> s.set("cooked", 1f),
				s -> 2.0))
			// The base goals win when they know the drive; the chef only binds
			// the work drive the employee brain has no goal for.
			.goals((drive, world) -> drive == PaperworkDrives.WORK
				? Optional.of(Goal.of(s -> s.get("cooked") >= 1f, world))
				: Optional.empty())
			.task("goto_kitchen", action -> Goto.fromArea(mob, stations.workPlace(), "kitchen", 2.5, 0))
			.task("kitchen", action -> new CookTask(mob))
			.build();
	}

	/// The chef prioritises cooking over eating: when its work stat is low (it
	/// needs to work to recharge it), the desire to eat is reduced so the work
	/// drive can run first. If there is no food in the food area, the chef does
	/// not get stuck trying to eat; it goes cooking instead.
	private static void extendChefTemperament(Temperament t) {
		t.layer("chef_work_priority", layer -> {
			layer.mix("chef_eat_mod")
				.sub("work", 0.9)
				.sigmoid(7)
				.onHigh(Drives.HUNGER);

			layer.mix("chef_work_mod")
				.add("work", 1.2)
				.mul("work_available", 1.0)
				.sigmoid(5)
				.onHigh(PaperworkDrives.WORK);
		});
	}
}

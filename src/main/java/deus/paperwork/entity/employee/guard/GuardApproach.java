package deus.paperwork.entity.employee.guard;

import deus.brainless.Brainless;
import deus.brainless.agent.AgentMob;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.brainless.utils.Timer;
import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.entity.Entity;

/**
 * Camina hacia el objetivo actual. El alcance de llegada depende del modo de
 * combate del guardia: con arco se detiene más lejos, con espada o sin arma se
 * acerca hasta el alcance de golpe.
 */
public class GuardApproach implements Task {

	private static final long TIMEOUT_TICKS = 160;

	/// Cuánto se ignora un objetivo que no se pudo alcanzar (10 s). Pasado
	/// ese tiempo se vuelve a intentar por si el mob se movió o la ruta se
	/// despejó.
	private static final int IGNORE_TICKS = 200;

	private final AgentMob mob;
	private final Timer timeout = Timer.fromTicks(TIMEOUT_TICKS);

	public GuardApproach(AgentMob mob) {
		this.mob = mob;
	}

	@Override
	public void start() {
		timeout.reset();
		Entity target = mob.getTarget();
		if (target == null || !target.isAlive()) {
			mob.stopMoving();
			return;
		}
		mob.navigateTo(target.x, target.y, target.z);
	}

	@Override
	public TaskStatus tick() {
		timeout.tick();

		Entity target = mob.getTarget();
		if (target == null || !target.isAlive()) {
			mob.stopMoving();
			return TaskStatus.SUCCESS;
		}

		// Re-apunta cada tick mientras el objetivo se mueve.
		mob.navigateTo(target.x, target.y, target.z);

		double distance = mob.distanceTo(target);
		if (distance <= reach()) {
			mob.stopMoving();
			Brainless.LOGGER.debug("[guard] approach reached target at {}", distance);
			return TaskStatus.SUCCESS;
		}

		if (timeout.hasElapsed()) {
			mob.stopMoving();
			// No se pudo llegar: soltar el objetivo y no volver a elegirlo por
			// un rato. Si no, el guardia reintenta el mismo mob inalcanzable
			// para siempre y no atiende a otros hostiles ni come.
			if (mob instanceof MobEmployee employee) {
				if (employee.jobState() instanceof GuardJobState state) {
					state.ignoreTarget(target, IGNORE_TICKS);
				}
				employee.setTarget(null);
			}
			Brainless.LOGGER.debug("[guard] approach gave up after {}, target ignored", timeout);
			return TaskStatus.FAILURE;
		}
		return TaskStatus.RUNNING;
	}

	@Override
	public void stop(StopReason reason) {
		mob.stopMoving();
	}

	/// Alcance al que el guardia considera "llegado" al objetivo.
	///
	/// Es un poco menor que el alcance real del ataque: en cuanto el
	/// acercamiento termina, {@link GuardAttack} puede golpear. Si ambos usaran
	/// distancias distintas, el guardia se plantaría justo en la franja muerta
	/// entre las dos y no volvería a moverse ni a atacar.
	private double reach() {
		if (mob instanceof MobEmployee employee) {
			double stop = GuardTargeting.approachStopDistance(employee);
			// stop == 0 solo ocurre con un objetivo que no se puede atacar
			// (un creeper sin arco): quedarse a distancia segura, nunca encima.
			return stop > 0.0 ? stop : GuardTargeting.CREEPER_KEEP_DISTANCE;
		}
		return GuardTargeting.NORMAL_KEEP_DISTANCE;
	}
}

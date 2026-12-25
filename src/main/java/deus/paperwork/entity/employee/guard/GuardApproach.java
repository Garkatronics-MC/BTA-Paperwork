package deus.paperwork.entity.employee.guard;

import deus.brainless.Brainless;
import deus.brainless.agent.AgentMob;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.paperwork.core.ai.pathfinding.Reach;
import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

/**
 * Camina hacia el objetivo actual. El alcance de llegada depende del modo de
 * combate del guardia: con arco se detiene más lejos, con espada o sin arma se
 * acerca hasta el alcance de golpe.
 */
public class GuardApproach implements Task {

	private static final int TIMEOUT_TICKS = 160;

	/// Cuánto se ignora un objetivo que no se pudo alcanzar (10 s). Pasado
	/// ese tiempo se vuelve a intentar por si el mob se movió o la ruta se
	/// despejó.
	private static final int IGNORE_TICKS = 200;

	private final AgentMob mob;
	private final Reach<Entity> reach;

	public GuardApproach(AgentMob mob) {
		this.mob = mob;
		// The target is a mob that moves: the walk re-aims every tick.
		this.reach = Reach.of(new Reach.Walker<>() {
			@Override
			public TilePosc approachTile(Entity target) {
				return new TilePos(
					(int) Math.floor(target.x),
					(int) Math.floor(target.y),
					(int) Math.floor(target.z)
				);
			}

			@Override
			public void navigateTo(TilePosc spot) {
				mob.navigateTo(spot.x(), spot.y(), spot.z());
			}

			@Override
			public boolean isNear(Entity target) {
				return mob.distanceTo(target) <= reachDistance();
			}

			@Override
			public boolean canUse(Entity target) {
				return true;
			}

			@Override
			public boolean targetMoves() {
				return true;
			}
		}, TIMEOUT_TICKS);
	}

	@Override
	public void start() {
		reach.reset();
		Entity target = mob.getTarget();
		if (target == null || !target.isAlive()) {
			mob.stopMoving();
			return;
		}
		reach.stepTo(target);
	}

	@Override
	public TaskStatus tick() {
		Entity target = mob.getTarget();
		if (target == null || !target.isAlive()) {
			mob.stopMoving();
			return TaskStatus.SUCCESS;
		}

		Reach.Outcome outcome = reach.stepTo(target);
		if (outcome == Reach.Outcome.ARRIVED) {
			mob.stopMoving();
			reach.reset();
			Brainless.LOGGER.debug("[guard] approach reached target at {}", mob.distanceTo(target));
			return TaskStatus.SUCCESS;
		}
		if (outcome == Reach.Outcome.UNREACHABLE) {
			mob.stopMoving();
			reach.reset();
			// No se pudo llegar: soltar el objetivo y no volver a elegirlo por
			// un rato. Si no, el guardia reintenta el mismo mob inalcanzable
			// para siempre y no atiende a otros hostiles ni come.
			if (mob instanceof MobEmployee employee) {
				if (employee.jobState() instanceof GuardJobState state) {
					state.ignoreTarget(target, IGNORE_TICKS);
				}
				employee.setTarget(null);
			}
			Brainless.LOGGER.debug("[guard] approach gave up after {} ticks, target ignored", TIMEOUT_TICKS);
			return TaskStatus.FAILURE;
		}
		return TaskStatus.RUNNING;
	}

	@Override
	public void stop(StopReason reason) {
		reach.reset();
		mob.stopMoving();
	}

	/// Alcance al que el guardia considera "llegado" al objetivo.
	///
	/// Es un poco menor que el alcance real del ataque: en cuanto el
	/// acercamiento termina, {@link GuardAttack} puede golpear. Si ambos usaran
	/// distancias distintas, el guardia se plantaría justo en la franja muerta
	/// entre las dos y no volvería a moverse ni a atacar.
	private double reachDistance() {
		if (mob instanceof MobEmployee employee) {
			double stop = GuardTargeting.approachStopDistance(employee);
			// stop == 0 solo ocurre con un objetivo que no se puede atacar
			// (un creeper sin arco): quedarse a distancia segura, nunca encima.
			return stop > 0.0 ? stop : GuardTargeting.CREEPER_KEEP_DISTANCE;
		}
		return GuardTargeting.NORMAL_KEEP_DISTANCE;
	}
}

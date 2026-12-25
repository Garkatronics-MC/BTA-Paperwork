package deus.paperwork.core.ai.tasks;

import deus.brainless.agent.AgentMob;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.paperwork.Paperwork;
import deus.paperwork.core.ai.pathfinding.EmployeeWalkValidator;
import net.minecraft.core.world.pos.TilePosc;

import java.util.Optional;
import java.util.function.Supplier;

/// Consume items (food): makes sure the employee stands at a stocked
/// chest — see {@link Food}, the seam that supplies chest lookup and the
/// actual bite — then eats from it. Succeeds once fed; fails when there is
/// no food source or no chest worth walking to.
public class Consume implements Task {

	private static final double EAT_REACH = 2.5;

	private final AgentMob mob;
	private final Supplier<Optional<Food>> source;

	private boolean ate = false;

	public Consume(AgentMob mob, Supplier<Optional<Food>> source) {
		this.mob = mob;
		this.source = source;
	}

	@Override
	public void start() {
		ate = false;
	}

	@Override
	public TaskStatus tick() {
		if (ate) return TaskStatus.SUCCESS;

		return source.get().map(food -> {
			Optional<TilePosc> chest = food.nearestChest(mob.x, mob.z);
			if (chest.isEmpty()) {
				Paperwork.LOGGER.info("[Consume] No chest worth walking to");
				return TaskStatus.FAILURE;
			}
			TilePosc spot = chest.get();

			if (!near(spot) || !EmployeeWalkValidator.canUse(mob.world, mob.x, mob.y, mob.z, spot)) {
				Optional<TilePosc> approach = food.approachTo(spot);
				if (approach.isEmpty()) {
					Paperwork.LOGGER.info("[Consume] no walkable side next to the chest at {}", spot);
					return TaskStatus.FAILURE;
				}
				Paperwork.LOGGER.info("[Consume] Moving to chest at {}", spot);
				mob.navigateTo(approach.get().x(), approach.get().y(), approach.get().z());
				return TaskStatus.RUNNING;
			}

			boolean success = food.eatFrom(spot);
			Paperwork.LOGGER.info("[Consume] Eat attempt at {} -> {}", spot, success ? "OK" : "No food found");
			if (success) {
				mob.stopMoving();
				ate = true;
				return TaskStatus.SUCCESS;
			}
			return TaskStatus.FAILURE;

		}).orElseGet(() -> {
			Paperwork.LOGGER.info("[Consume] no Food source supplied");
			return TaskStatus.FAILURE;
		});
	}

	@Override
	public boolean interruptible() {
		// Interruption mid-meal would leave the mob shifting restlessly
		return !ate;
	}

	@Override
	public void stop(StopReason reason) {
		Paperwork.LOGGER.info("[Consume] stop ({}) — resetting", reason);
		ate = false;
		mob.stopMoving();
	}

	/// 2D distance to the chest, plus a vertical tolerance: a chest four
	/// blocks below the employee (a balcony over the food room) is not within
	/// reach even if it is horizontally close.
	private boolean near(TilePosc spot) {
		return withinEatReach(mob.x, mob.y, mob.z, spot);
	}

	static boolean withinEatReach(double mobX, double mobY, double mobZ, TilePosc spot) {
		double dx = spot.x() + 0.5 - mobX;
		double dz = spot.z() + 0.5 - mobZ;
		double dy = spot.y() + 0.5 - (mobY + 1.0);
		return dx * dx + dz * dz <= EAT_REACH * EAT_REACH
			&& Math.abs(dy) <= EAT_REACH;
	}
}

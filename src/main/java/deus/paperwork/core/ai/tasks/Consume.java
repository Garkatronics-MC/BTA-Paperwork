package deus.paperwork.core.ai.tasks;

import deus.brainless.agent.AgentMob;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.paperwork.Paperwork;
import deus.paperwork.core.ai.pathfinding.EmployeeWalkValidator;
import deus.paperwork.core.ai.pathfinding.Reach;
import net.minecraft.core.world.pos.TilePosc;

import java.util.Optional;
import java.util.function.Supplier;

/// Consume items (food): makes sure the employee stands at a stocked
/// chest — see {@link Food}, the seam that supplies chest lookup and the
/// actual bite — then eats from it. Succeeds once fed; fails when there is
/// no food source or no chest worth walking to.
public class Consume implements Task {

	private static final double EAT_REACH = 2.5;

	/// How long the walk to the chest may take before giving up.
	private static final int WALK_TIMEOUT_TICKS = 200;

	private final AgentMob mob;
	private final Supplier<Optional<Food>> source;

	private boolean ate = false;
	private Food food = null;
	private Reach<TilePosc> reach = null;

	public Consume(AgentMob mob, Supplier<Optional<Food>> source) {
		this.mob = mob;
		this.source = source;
	}

	@Override
	public void start() {
		ate = false;
		food = null;
		reach = null;
	}

	@Override
	public TaskStatus tick() {
		if (ate) return TaskStatus.SUCCESS;

		Optional<Food> maybeFood = source.get();
		if (maybeFood.isEmpty()) {
			Paperwork.LOGGER.info("[Consume] no Food source supplied");
			return TaskStatus.FAILURE;
		}
		food = maybeFood.get();
		if (reach == null) {
			// One Reach for the whole task: the food source may hand out a fresh
			// Food object every tick, and the walk timeout must survive that.
			reach = new Reach<>(walkerFor(), WALK_TIMEOUT_TICKS);
		}

		Optional<TilePosc> chest = food.nearestChest(mob.x, mob.z);
		if (chest.isEmpty()) {
			Paperwork.LOGGER.info("[Consume] No chest worth walking to");
			return TaskStatus.FAILURE;
		}
		TilePosc spot = chest.get();

		Reach.Outcome outcome = reach.stepTo(spot);
		if (outcome == Reach.Outcome.UNREACHABLE) {
			Paperwork.LOGGER.info("[Consume] cannot reach the chest at {}", spot);
			return TaskStatus.FAILURE;
		}
		if (outcome == Reach.Outcome.MOVING) {
			Paperwork.LOGGER.info("[Consume] Moving to chest at {}", spot);
			return TaskStatus.RUNNING;
		}

		boolean success = this.food.eatFrom(spot);
		Paperwork.LOGGER.info("[Consume] Eat attempt at {} -> {}", spot, success ? "OK" : "No food found");
		if (success) {
			mob.stopMoving();
			reach.reset();
			ate = true;
			return TaskStatus.SUCCESS;
		}
		return TaskStatus.FAILURE;
	}

	/// The walk to the food chest: the food seam supplies the approach tile,
	/// the employee supplies the navigation and the eating reach.
	private Reach.Walker<TilePosc> walkerFor() {
		return new Reach.Walker<>() {
			@Override
			public TilePosc approachTile(TilePosc target) {
				return food.approachTo(target).orElse(null);
			}

			@Override
			public void navigateTo(TilePosc spot) {
				mob.navigateTo(spot.x(), spot.y(), spot.z());
			}

			@Override
			public boolean isNear(TilePosc target) {
				return withinEatReach(mob.x, mob.y, mob.z, target);
			}

			@Override
			public boolean canUse(TilePosc target) {
				return EmployeeWalkValidator.canUse(mob.world, mob.x, mob.y, mob.z, target);
			}
		};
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
		food = null;
		reach = null;
		mob.stopMoving();
	}

	/// 2D distance to the chest, plus a vertical tolerance: a chest four
	/// blocks below the employee (a balcony over the food room) is not within
	/// reach even if it is horizontally close.
	static boolean withinEatReach(double mobX, double mobY, double mobZ, TilePosc spot) {
		double dx = spot.x() + 0.5 - mobX;
		double dz = spot.z() + 0.5 - mobZ;
		double dy = spot.y() + 0.5 - (mobY + 1.0);
		return dx * dx + dz * dz <= EAT_REACH * EAT_REACH
			&& Math.abs(dy) <= EAT_REACH;
	}
}

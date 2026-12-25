package deus.paperwork.core.ai.tasks;

import deus.brainless.agent.AgentMob;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.brainless.utils.Timer;
import deus.paperwork.Paperwork;
import deus.paperwork.core.ai.pathfinding.EmployeeWalkValidator;
import deus.paperwork.core.util.PoscArea;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Walks to a fixed tile target — a station, not a living entity (for those,
 * Brainless's own {@code Approach} exists). Behaves exactly like Approach
 * except the destination:
 * <ul>
 *   <li>Re-aims every tick. Cheap: the navigator ignores a destination that
 *       barely drifted, so this does not throw the path away every tick.</li>
 *   <li>Fails on timeout so the agent re-plans.</li>
 * </ul>
 */
public class Goto implements Task {

	private static final long TIMEOUT_TICKS = 160;

	private final AgentMob mob;
	private final String name;
	private final Supplier<Optional<TilePosc>> targetSupplier;
	private final double interactionRadius;
	private final Timer timeout = Timer.fromTicks(TIMEOUT_TICKS);

	private boolean arrived = false;

	public Goto(AgentMob mob, Supplier<Optional<TilePosc>> targetSupplier, String name, double interactionRadius) {
		this.mob = mob;
		this.targetSupplier = targetSupplier;
		this.name = name + "_goto";
		this.interactionRadius = interactionRadius;
	}

	/// Walks to the nearest stocked chest of the food source.
	///
	/// The food place is a 2D zone and its center keeps the y of the corner the
	/// player marked, which is often the top of the chest block. Pathfinding to
	/// that y fails (it is not a walkable floor), so the target is a walkable
	/// tile next to the chest (see {@link Food#approachTo}).
	public static Goto toFood(
		AgentMob mob, Supplier<Optional<Food>> source, String name, double radius) {
		return new Goto(
			mob,
			() -> {
				Optional<Food> food = source.get();
				if (food == null) return Optional.empty();
				return food.flatMap(f -> f.nearestChest(mob.x, mob.z)
					.flatMap(f::approachTo));
			},
			name, radius
		);
	}

	public static Goto fromArea(
		AgentMob mob, Supplier<Optional<? extends PoscArea>> areaSupplier, String name, double radius, int py) {
		return new Goto(
			mob,
			new Supplier<>() {
				private PoscArea cachedArea;
				private TilePosc cachedTarget;

				@Override
				public Optional<TilePosc> get() {
					Optional<? extends PoscArea> opt = areaSupplier.get();
					if (opt == null || opt.isEmpty()) return Optional.empty();
					PoscArea area = opt.get();
					if (cachedTarget == null || !area.equals(cachedArea)) {
						cachedArea = area;
						cachedTarget = workTarget(mob.world, area, py);
					}
					return Optional.of(cachedTarget);
				}
			},
			name, radius
		);
	}

	/// The tile a workplace goto walks to: the centre of the area at the
	/// area's level (plus {@code py}), or, when that tile is not walkable, the
	/// closest walkable tile inside the area (at the same level first, then
	/// one level above: a farm marked on the farmland block is walked on the
	/// crop level above it).
	static TilePosc workTarget(net.minecraft.core.world.World world, PoscArea area, int py) {
		TilePosc center = new TilePos(area.center().x(), area.center().y() + py, area.center().z());
		if (world == null || EmployeeWalkValidator.isWalkable(world, center)) {
			return center;
		}

		int minX, maxX, minZ, maxZ, minY, maxY;
		if (area instanceof PoscArea.Area2D a2d) {
			minX = Math.min(a2d.a().x(), a2d.b().x());
			maxX = Math.max(a2d.a().x(), a2d.b().x());
			minZ = Math.min(a2d.a().z(), a2d.b().z());
			maxZ = Math.max(a2d.a().z(), a2d.b().z());
			minY = Math.min(a2d.a().y(), a2d.b().y());
			maxY = Math.max(a2d.a().y(), a2d.b().y()) + 1;
		} else if (area instanceof PoscArea.Area3D a3d) {
			minX = Math.min(a3d.a().x(), a3d.b().x());
			maxX = Math.max(a3d.a().x(), a3d.b().x());
			minZ = Math.min(a3d.a().z(), a3d.b().z());
			maxZ = Math.max(a3d.a().z(), a3d.b().z());
			minY = Math.min(a3d.a().y(), a3d.b().y());
			maxY = Math.max(a3d.a().y(), a3d.b().y());
		} else {
			return center;
		}

		TilePosc best = null;
		double bestScore = Double.MAX_VALUE;
		for (int y = minY; y <= maxY; y++) {
			for (int x = minX; x <= maxX; x++) {
				for (int z = minZ; z <= maxZ; z++) {
					TilePosc tile = new TilePos(x, y, z);
					if (!EmployeeWalkValidator.isWalkable(world, tile)) continue;
					double dx = x - center.x();
					double dz = z - center.z();
					double score = Math.abs(y - center.y()) * 10000.0 + dx * dx + dz * dz;
					if (score < bestScore) {
						bestScore = score;
						best = tile;
					}
				}
			}
		}
		return best != null ? best : center;
	}

	@Override
	public void start() {
		arrived = false;
		timeout.reset();
	}

	@Override
	public TaskStatus tick() {
		if (arrived) return TaskStatus.SUCCESS;
		timeout.tick();

		Optional<TilePosc> targetOpt = targetSupplier.get();
		if (targetOpt.isEmpty()) {
			mob.stopMoving();
			Paperwork.LOGGER.info("[{}] target empty, failing", name);
			return TaskStatus.FAILURE;
		}
		TilePosc target = targetOpt.get();

		if (near(target)) {
			Paperwork.LOGGER.info("[{}] arrived at {}", name, target);
			mob.stopMoving();
			arrived = true;
			return TaskStatus.SUCCESS;
		}

		// Re-aim as the destination drifts or the path fails. Cheap: the
		// navigator ignores a destination that barely changed, so re-issuing
		// it every tick doesn't discard the path they were already taking.
		mob.navigateTo(target.x(), target.y(), target.z());

		if (timeout.hasElapsed()) {
			mob.stopMoving();
			Paperwork.LOGGER.info("[{}] gave up after {}", name, timeout);
			return TaskStatus.FAILURE;
		}
		return TaskStatus.RUNNING;
	}

	@Override
	public void stop(StopReason reason) {
		Paperwork.LOGGER.info("[{}] stop ({}), stop walking", name, reason);
		mob.stopMoving();
	}

	/// Same 2D distance rule the old MobEmployee.near used: ignores height.
	private boolean near(TilePosc target) {
		double dx = target.x() + 0.5 - mob.x;
		double dz = target.z() + 0.5 - mob.z;
		return Math.sqrt(dx * dx + dz * dz) <= interactionRadius;
	}
}

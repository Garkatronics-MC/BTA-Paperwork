package deus.paperwork.entity.employee.farmer;

import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.paperwork.core.ai.pathfinding.Reach;
import deus.paperwork.entity.base.CropWorldAccess;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.core.util.PoscArea;
import net.minecraft.core.world.pos.TilePos;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.core.world.pos.TilePosc;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/// Works the farm area: harvests ready crops first, then sows empty tiles.
/// Succeeds once the farm has nothing left to do; fails when no farm area is set.
///
/// The area is not a field of the mob anymore: it lives in the state of the
/// job, and the task reads it through the job itself
/// ({@link FarmerJob#farmArea(MobEmployee)}), so it does not know any concrete
/// farmer class. Walking to a tile goes through {@link Reach}.
public class FarmTask implements Task {

	private static final Logger LOGGER = LogManager.getLogger("paperwork");

	private static final double ACTION_REACH = 1.2;

	/// How long a walk to a tile may take before the task gives up.
	private static final int MOVE_TIMEOUT_TICKS = 200;

	private final MobEmployee mob;
	private Reach<TilePosc> reach;

	private TilePos currentTarget = null;
	private boolean isHarvestAction = false;

	public FarmTask(MobEmployee mob) {
		this.mob = mob;
	}

	@Override
	public void start() {
		currentTarget = null;
		isHarvestAction = false;
		reach = Reach.forEmployee(mob, ACTION_REACH, MOVE_TIMEOUT_TICKS);
	}

	@Override
	public TaskStatus tick() {
		if (reach == null) {
			reach = Reach.forEmployee(mob, ACTION_REACH, MOVE_TIMEOUT_TICKS);
		}
		Optional<PoscArea.Area2D> farmAreaOpt = farmArea();
		if (farmAreaOpt.isEmpty()) {
			LOGGER.info("[Farm] farm area is empty, nothing to do");
			return TaskStatus.FAILURE;
		}
		PoscArea.Area2D area = farmAreaOpt.get();

		// Already has a target — keep walking toward it
		if (currentTarget != null) {
			return workTowardsTarget();
		}

		// Scan harvestable
		List<TilePosc> harvestable = CropWorldAccess.getHarvestableBlocksInArea(mob, area).stream()
			.sorted(Comparator.comparingInt(TilePosc::z).thenComparingInt(TilePosc::x))
			.toList();

		if (!harvestable.isEmpty()) {
			TilePosc ground = harvestable.get(0);
			currentTarget = new TilePos(ground.x(), ground.y() + 1, ground.z());
			isHarvestAction = true;
			LOGGER.info("[Farm] Harvest target set: {} ({} crops ready)", currentTarget, harvestable.size());
			return workTowardsTarget();
		}

		// Scan sowable
		List<TilePosc> sowable = CropWorldAccess.getSowableBlocksInArea(mob, area).stream()
			.sorted(Comparator.comparingInt(TilePosc::z).thenComparingInt(TilePosc::x))
			.toList();

		if (!sowable.isEmpty()) {
			TilePosc ground = sowable.get(0);
			currentTarget = new TilePos(ground.x(), ground.y() + 1, ground.z());
			isHarvestAction = false;
			LOGGER.info("[Farm] Sow target set: {} ({} tiles available)", currentTarget, sowable.size());
			return workTowardsTarget();
		}

		// Nothing to do — farm is idle
		LOGGER.info("[Farm] No harvestable or sowable tiles found in area");
		return TaskStatus.SUCCESS;
	}

	/// One tick of the walk to the current tile: when Reach says arrived,
	/// harvests or sows it; when it says unreachable, the task gives up.
	private TaskStatus workTowardsTarget() {
		Reach.Outcome outcome = reach.stepTo(currentTarget);
		if (outcome == Reach.Outcome.MOVING) {
			return TaskStatus.RUNNING;
		}
		if (outcome == Reach.Outcome.UNREACHABLE) {
			LOGGER.info("[Farm] cannot reach the tile at {}", currentTarget);
			currentTarget = null;
			reach.reset();
			return TaskStatus.FAILURE;
		}
		TilePos tile = new TilePos(currentTarget.x(), currentTarget.y(), currentTarget.z());
		if (isHarvestAction) {
			boolean harvested = CropWorldAccess.harvest(mob, tile);
			LOGGER.info("[Farm] Harvest at {} -> {}", tile, harvested ? "OK" : "FAILED");
		} else {
			boolean seeded = CropWorldAccess.seed(mob, mob.inventory, tile);
			LOGGER.info("[Farm] Seed at {} -> {}", tile, seeded ? "OK" : "FAILED");
		}
		currentTarget = null;
		reach.reset();
		LOGGER.info("[Farm] Target cleared, next tick will scan");
		return TaskStatus.RUNNING;
	}

	@Override
	public void stop(StopReason reason) {
		LOGGER.info("[Farm] stop ({}) — clearing target", reason);
		currentTarget = null;
		reach = null;
		mob.stopMoving();
	}

	/// The plot the farmer works, read from the state of its job.
	///
	/// The job knows how to read its own state, so the task does not have to
	/// know the concrete type of the job state.
	private Optional<PoscArea.Area2D> farmArea() {
		return FarmerJob.farmArea(mob);
	}
}

package deus.paperwork.core.ai.pathfinding;

import de.bsommerfeld.pathetic.api.pathing.processing.ValidationProcessor;
import de.bsommerfeld.pathetic.api.pathing.processing.context.EvaluationContext;
import de.bsommerfeld.pathetic.api.wrapper.PathPosition;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicDoor;
import net.minecraft.core.block.BlockLogicFlower;
import net.minecraft.core.block.BlockLogicTrapDoor;
import net.minecraft.core.block.tag.BlockTags;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.joml.Vector3d;

import java.util.Optional;

public class EmployeeWalkValidator implements ValidationProcessor {

	/// Where the eyes of an employee are, above the feet.
	private static final double EYE_HEIGHT = 1.62;

	/// How far a block face is from the block centre when aiming at it.
	private static final double FACE_OFFSET = 0.51;

	/// Tiles around a target, in preference order: the four sides first (using
	/// a chest or furnace is more natural than standing on it), then the top,
	/// then the diagonals.
	private static final int[][] APPROACH_OFFSETS = {
		{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
		{0, 1, 0},
		{1, 0, 1}, {1, 0, -1}, {-1, 0, 1}, {-1, 0, -1}
	};

	private final World world;

	public EmployeeWalkValidator(World world) {
		this.world = world;
	}

	@Override
	public boolean isValid(EvaluationContext context) {
		PathPosition pos = context.getCurrentPathPosition();
		TilePos current = new TilePos().set(pos.getX(), pos.getY(),     pos.getZ());
		TilePos below   = new TilePos().set(pos.getX(), pos.getY() - 1, pos.getZ());
		TilePos below2  = new TilePos().set(pos.getX(), pos.getY() - 2, pos.getZ());
		TilePos head    = new TilePos().set(pos.getX(), pos.getY() + 1, pos.getZ());

		return isWalkable(world, current, below, below2, head);
	}

	/// A point is walkable when the feet and head are free, the floor is
	/// solid (or one block below, for a step down) and there is no lava/water.
	///
	/// The head check is essential: without it the search treats a wall at
	/// head height as walkable and the employee pushes straight into it.
	static boolean isWalkable(Block<?> current, Block<?> below, Block<?> below2, Block<?> head) {
		boolean currentPassable = isPassable(current);
		boolean headPassable = isPassable(head);
		boolean hasFloor = isSolidFloor(below) || below2.isCollidable();

		boolean lava = current.hasTag(BlockTags.IS_LAVA) || below.hasTag(BlockTags.IS_LAVA);
		boolean water = current.hasTag(BlockTags.IS_WATER) || below.hasTag(BlockTags.IS_WATER);

		return currentPassable && headPassable && hasFloor && !lava && !water;
	}

	private static boolean isWalkable(World world, TilePosc current, TilePosc below, TilePosc below2, TilePosc head) {
		Block<?> currentBlock = world.getBlockType(current);
		Block<?> belowBlock = world.getBlockType(below);
		Block<?> below2Block = world.getBlockType(below2);
		Block<?> headBlock = world.getBlockType(head);

		boolean currentPassable = isPassable(world, current, currentBlock);
		boolean headPassable = isPassable(world, head, headBlock);
		boolean hasFloor = isSolidFloor(belowBlock) || below2Block.isCollidable();

		boolean lava = currentBlock.hasTag(BlockTags.IS_LAVA) || belowBlock.hasTag(BlockTags.IS_LAVA);
		boolean water = currentBlock.hasTag(BlockTags.IS_WATER) || belowBlock.hasTag(BlockTags.IS_WATER);

		return currentPassable && headPassable && hasFloor && !lava && !water;
	}

	/// World-backed variant for callers that have a position but no blocks
	/// (for example, choosing the tile next to a chest).
	public static boolean isWalkable(World world, TilePosc feet) {
		if (world == null || feet == null) {
			return false;
		}
		int x = feet.x();
		int y = feet.y();
		int z = feet.z();
		return isWalkable(
			world,
			new TilePos(x, y,     z),
			new TilePos(x, y - 1, z),
			new TilePos(x, y - 2, z),
			new TilePos(x, y + 1, z)
		);
	}

	/// A tile where an employee can stand to use {@code target}, with a clear
	/// line of sight to it. Empty when every side is blocked (for example when
	/// the target is on the other side of a wall): callers must give up instead
	/// of walking around the building to push against that wall.
	public static Optional<TilePosc> approachTo(World world, TilePosc target) {
		if (world == null || target == null) {
			return Optional.empty();
		}
		for (int[] offset : APPROACH_OFFSETS) {
			TilePos candidate = new TilePos(
				target.x() + offset[0],
				target.y() + offset[1],
				target.z() + offset[2]
			);
			if (!isWalkable(world, candidate)) continue;
			if (!canUse(world, candidate.x() + 0.5, candidate.y(), candidate.z() + 0.5, target)) continue;
			return Optional.of(candidate);
		}
		return Optional.empty();
	}

	/// Whether an employee standing at {@code (x, y, z)} can see and use the
	/// block at {@code target} without a wall in between.
	public static boolean canUse(World world, double x, double y, double z, TilePosc target) {
		if (world == null || target == null) {
			return false;
		}
		Vector3d eye = new Vector3d(x, y + EYE_HEIGHT, z);
		return LineOfSight.clear(world, eye, interactionPoint(x, y, z, target));
	}

	/// The point of the target the employee reaches for: just outside the face
	/// that looks at the employee, so the ray does not end inside the target
	/// block (which would count as a wall).
	private static Vector3d interactionPoint(double x, double y, double z, TilePosc target) {
		double cx = target.x() + 0.5;
		double cy = target.y() + 0.5;
		double cz = target.z() + 0.5;

		double dx = x - cx;
		double dy = (y + 1.0) - cy;
		double dz = z - cz;
		double adx = Math.abs(dx);
		double ady = Math.abs(dy);
		double adz = Math.abs(dz);

		if (adx >= ady && adx >= adz) {
			return new Vector3d(cx + sign(dx) * FACE_OFFSET, cy, cz);
		}
		if (adz >= adx && adz >= ady) {
			return new Vector3d(cx, cy, cz + sign(dz) * FACE_OFFSET);
		}
		return new Vector3d(cx, cy + sign(dy) * FACE_OFFSET, cz);
	}

	private static double sign(double value) {
		return value < 0 ? -1.0 : 1.0;
	}

	private static boolean isPassable(Block<?> block) {
		return !block.isCollidable() || block.getLogic() instanceof BlockLogicFlower;
	}

	/// Passability that knows the block state: an open door or trapdoor is
	/// free air, and a closed wooden/glass door counts as passable because the
	/// employee opens it on contact. Closed iron/steel doors stay solid.
	private static boolean isPassable(World world, TilePosc pos, Block<?> block) {
		if (block.getLogic() instanceof BlockLogicDoor) {
			if (BlockLogicDoor.isOpen(world.getBlockData(pos))) return true;
			return EmployeeDoors.isOpenable(block);
		}
		if (block.getLogic() instanceof BlockLogicTrapDoor) {
			return BlockLogicTrapDoor.isTrapdoorOpen(world.getBlockData(pos));
		}
		return isPassable(block);
	}

	private static boolean isSolidFloor(Block<?> block) {
		return block.isCollidable() && !(block.getLogic() instanceof BlockLogicFlower);
	}
}

package deus.paperwork.core.ai.pathfinding;

import de.bsommerfeld.pathetic.api.pathing.processing.ValidationProcessor;
import de.bsommerfeld.pathetic.api.pathing.processing.context.EvaluationContext;
import de.bsommerfeld.pathetic.api.wrapper.PathPosition;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicFlower;
import net.minecraft.core.block.tag.BlockTags;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

public class EmployeeWalkValidator implements ValidationProcessor {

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

		return isWalkable(
			world.getBlockType(current),
			world.getBlockType(below),
			world.getBlockType(below2),
			world.getBlockType(head)
		);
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
			world.getBlockType(new TilePos(x, y,     z)),
			world.getBlockType(new TilePos(x, y - 1, z)),
			world.getBlockType(new TilePos(x, y - 2, z)),
			world.getBlockType(new TilePos(x, y + 1, z))
		);
	}

	private static boolean isPassable(Block<?> block) {
		return !block.isCollidable() || block.getLogic() instanceof BlockLogicFlower;
	}

	private static boolean isSolidFloor(Block<?> block) {
		return block.isCollidable() && !(block.getLogic() instanceof BlockLogicFlower);
	}
}

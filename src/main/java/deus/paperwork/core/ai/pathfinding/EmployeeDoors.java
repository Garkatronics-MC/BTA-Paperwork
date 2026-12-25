package deus.paperwork.core.ai.pathfinding;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicDoor;
import net.minecraft.core.block.BlockLogicTrapDoor;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

/// Doors and open trapdoors are passable for an employee even while a wooden
/// door is closed: the body opens doors on contact (see {@link #openAround}).
/// Iron and steel doors can not be opened by hand, so they stay solid unless
/// they were already open.
public final class EmployeeDoors {

	/// How far the body is nudged per tick towards the free half of an open
	/// door/trapdoor. The open panel is only 3/16 thick, but the remaining gap
	/// barely fits the 0.6-wide body when it walks through the tile centre, so
	/// the body clips the panel and stalls. A gentle slide fixes that.
	private static final double MAX_DOOR_NUDGE = 0.035;

	private EmployeeDoors() {}

	public static boolean isDoor(Block<?> block) {
		return block != null && block.getLogic() instanceof BlockLogicDoor;
	}

	/// Whether the door can be opened by hand: wood and glass can, iron and
	/// steel cannot (same rule the block uses for players).
	public static boolean isOpenable(Block<?> block) {
		if (!isDoor(block)) return false;
		Material material = block.getMaterial();
		return material != Materials.METAL && material != Materials.STEEL;
	}

	/// Opens every closed, openable door that overlaps {@code box}, grown by
	/// {@code margin} so the door opens just before the body touches it.
	public static void openAround(World world, AABBd box, double margin) {
		if (world == null || box == null) return;

		int minX = MathHelper.floor(box.minX - margin);
		int maxX = MathHelper.floor(box.maxX + margin);
		int minY = MathHelper.floor(box.minY);
		int maxY = MathHelper.floor(box.maxY);
		int minZ = MathHelper.floor(box.minZ - margin);
		int maxZ = MathHelper.floor(box.maxZ + margin);

		for (int y = minY; y <= maxY; y++) {
			for (int x = minX; x <= maxX; x++) {
				for (int z = minZ; z <= maxZ; z++) {
					TilePos pos = new TilePos(x, y, z);
					Block<?> block = world.getBlockType(pos);
					if (!(block.getLogic() instanceof BlockLogicDoor door)) continue;
					if (BlockLogicDoor.isOpen(world.getBlockData(pos))) continue;
					if (!isOpenable(block)) continue;
					// Toggles both halves, plays the sound and keeps the door
					// supported; the block does not need a player for it.
					door.onInteracted(world, pos, null, Side.NORTH, 0.5, 0.5);
				}
			}
		}
	}

	/// Slides an employee towards the free part of the open door/trapdoor
	/// panels its body overlaps. An open panel leaves a 13/16 gap; with the
	/// body walking the tile centre it only has 1/80 of clearance against the
	/// panel, so any drift makes it catch and stall in the doorway. When two
	/// panels overlap the body (double doors, stacked trapdoors), the target is
	/// the intersection of their free parts, not one panel or the other.
	public static void guideThrough(World world, Entity entity) {
		if (world == null || entity == null) return;

		AABBd box = entity.bb;
		int minX = MathHelper.floor(box.minX);
		int maxX = MathHelper.floor(box.maxX);
		int minY = MathHelper.floor(box.minY);
		int maxY = MathHelper.floor(box.maxY);
		int minZ = MathHelper.floor(box.minZ);
		int maxZ = MathHelper.floor(box.maxZ);

		double freeMinX = Double.NEGATIVE_INFINITY;
		double freeMaxX = Double.POSITIVE_INFINITY;
		double freeMinZ = Double.NEGATIVE_INFINITY;
		double freeMaxZ = Double.POSITIVE_INFINITY;
		boolean freeAlongX = false;
		boolean freeAlongZ = false;

		for (int y = minY; y <= maxY; y++) {
			for (int x = minX; x <= maxX; x++) {
				for (int z = minZ; z <= maxZ; z++) {
					TilePos pos = new TilePos(x, y, z);
					Block<?> block = world.getBlockType(pos);
					if (!isOpenPanel(world, pos, block)) continue;

					AABBdc bounds = block.getBoundsFromState(world, pos);
					double sizeX = bounds.maxX() - bounds.minX();
					double sizeY = bounds.maxY() - bounds.minY();
					double sizeZ = bounds.maxZ() - bounds.minZ();

					// Only a panel standing on a side leaves a free part along
					// X or Z. A horizontal hatch (thin in Y) is walked over,
					// not through, so it needs no sideways nudge.
					if (sizeX <= 0.5 && sizeX <= sizeY && sizeX <= sizeZ) {
						if (bounds.maxX() < 0.5) {
							freeMinX = Math.max(freeMinX, pos.x() + bounds.maxX());
							freeMaxX = Math.min(freeMaxX, pos.x() + 1.0);
						} else {
							freeMinX = Math.max(freeMinX, pos.x());
							freeMaxX = Math.min(freeMaxX, pos.x() + bounds.minX());
						}
						freeAlongX = true;
					} else if (sizeZ <= 0.5 && sizeZ <= sizeX && sizeZ <= sizeY) {
						if (bounds.maxZ() < 0.5) {
							freeMinZ = Math.max(freeMinZ, pos.z() + bounds.maxZ());
							freeMaxZ = Math.min(freeMaxZ, pos.z() + 1.0);
						} else {
							freeMinZ = Math.max(freeMinZ, pos.z());
							freeMaxZ = Math.min(freeMaxZ, pos.z() + bounds.minZ());
						}
						freeAlongZ = true;
					}
				}
			}
		}

		double targetX = entity.x;
		double targetZ = entity.z;
		if (freeAlongX && freeMaxX - freeMinX >= entity.bbWidth) {
			targetX = (freeMinX + freeMaxX) / 2.0;
		}
		if (freeAlongZ && freeMaxZ - freeMinZ >= entity.bbWidth) {
			targetZ = (freeMinZ + freeMaxZ) / 2.0;
		}

		double stepX = nudge(targetX - entity.x);
		double stepZ = nudge(targetZ - entity.z);
		if (Math.abs(stepX) > 1.0E-4 || Math.abs(stepZ) > 1.0E-4) {
			entity.setPos(entity.x + stepX, entity.y, entity.z + stepZ);
		}
	}

	/// Whether the block is an open door or an open trapdoor.
	private static boolean isOpenPanel(World world, TilePos pos, Block<?> block) {
		if (block.getLogic() instanceof BlockLogicDoor) {
			return BlockLogicDoor.isOpen(world.getBlockData(pos));
		}
		if (block.getLogic() instanceof BlockLogicTrapDoor) {
			return BlockLogicTrapDoor.isTrapdoorOpen(world.getBlockData(pos));
		}
		return false;
	}

	private static double nudge(double delta) {
		return Math.max(-MAX_DOOR_NUDGE, Math.min(MAX_DOOR_NUDGE, delta));
	}
}

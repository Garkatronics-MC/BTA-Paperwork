package deus.paperwork.core.ai.pathfinding;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/// Block line of sight between two points or entities.
///
/// It is used by targeting (do not shoot through a wall) and by the navigator
/// fallback (do not walk straight into a wall when no path is available).
public final class LineOfSight {

	private LineOfSight() {}

	public static boolean clear(World world, Vector3dc from, Vector3dc to) {
		if (world == null || from == null || to == null) {
			return false;
		}
		return world.checkBlockCollisionBetweenPoints(from, to) == null;
	}

	public static boolean clear(World world, Entity from, Entity to) {
		if (from == null || to == null) {
			return false;
		}
		return clear(world, eye(from), eye(to));
	}

	/// The point a mob sees from (and is aimed at).
	public static Vector3d eye(Entity entity) {
		return new Vector3d(entity.x, entity.y + entity.getHeadHeight(), entity.z);
	}
}

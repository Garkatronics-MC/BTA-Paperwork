package deus.paperwork.entity.big_paperplane;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityDispatcher;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/// Remembers which big paper plane a player was riding when their NBT was saved
/// and remounts them after the player joins the world again. The plane's own NBT
/// is stored inside the player's save so it also survives if the chunk entity
/// could not be reloaded.
public final class BigPaperPlaneRideRestore {

	public static final String TAG = "PaperworkRidingPlane";
	private static final Map<Player, Pending> PENDING = new WeakHashMap<>();

	private static final class Pending {
		final CompoundTag planeTag;
		EntityBigPaperPlane plane;

		Pending(CompoundTag planeTag) {
			this.planeTag = planeTag;
		}
	}

	private BigPaperPlaneRideRestore() {
	}

	public static void saveRidingPlane(Player player, CompoundTag playerTag) {
		if (player.world == null || player.world.isClientSide) {
			return;
		}
		if (player.vehicle instanceof EntityBigPaperPlane plane) {
			CompoundTag planeTag = new CompoundTag();
			if (plane.save(planeTag)) {
				playerTag.put(TAG, planeTag);
			}
		}
	}

	public static void readRidingPlane(Player player, CompoundTag playerTag) {
		if (playerTag.containsKey(TAG)) {
			CompoundTag planeTag = playerTag.getCompound(TAG);
			if (planeTag != null) {
				PENDING.put(player, new Pending(planeTag));
			}
		}
	}

	/// Called every server world tick: waits one tick after resolving/spawning the
	/// plane so the client receives the vehicle entity before the set-riding packet.
	public static void tickWorld(World world) {
		if (world.isClientSide || PENDING.isEmpty()) {
			return;
		}
		List<Player> players = new ArrayList<>(world.players);
		for (Player player : players) {
			Pending pending = PENDING.get(player);
			if (pending == null) {
				continue;
			}
			if (player.removed) {
				PENDING.remove(player);
				continue;
			}
			if (pending.plane == null) {
				EntityBigPaperPlane plane = findPlane(world, pending.planeTag, player);
				if (plane == null) {
					Entity created = EntityDispatcher.getInstance().createEntityFromNBT(pending.planeTag, world);
					if (!(created instanceof EntityBigPaperPlane bigPlane)) {
						PENDING.remove(player);
						continue;
					}
					plane = bigPlane;
					world.entityJoinedWorld(plane);
				}
				pending.plane = plane;
				continue;
			}
			PENDING.remove(player);
			if (!pending.plane.removed && player.vehicle == null) {
				player.startRiding(pending.plane);
			}
		}
	}

	private static EntityBigPaperPlane findPlane(World world, CompoundTag planeTag, Player player) {
		if (!planeTag.containsKey("PaperworkPlaneKey")) {
			return null;
		}
		long key = planeTag.getLong("PaperworkPlaneKey");
		for (Entity entity : world.getLoadedEntityList()) {
			if (entity instanceof EntityBigPaperPlane plane
				&& plane.getPlaneKey() == key
				&& (plane.passenger == null || plane.passenger == player)) {
				return plane;
			}
		}
		return null;
	}
}

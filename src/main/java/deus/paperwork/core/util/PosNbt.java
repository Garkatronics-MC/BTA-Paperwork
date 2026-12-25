package deus.paperwork.core.util;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;

import java.util.Optional;

/// The one place that writes and reads positions and zones in save tags.
///
/// A position is stored as a compound with X, Y and Z; a zone is stored as a
/// compound with the two corners under A and B.
public final class PosNbt {

	private static final String NBT_X = "X";
	private static final String NBT_Y = "Y";
	private static final String NBT_Z = "Z";
	private static final String NBT_A = "A";
	private static final String NBT_B = "B";

	private PosNbt() {}

	/// Writes a position under the given key (a compound with X, Y, Z).
	public static void writePos(CompoundTag tag, String key, TilePosc pos) {
		CompoundTag corner = new CompoundTag();
		corner.putInt(NBT_X, pos.x());
		corner.putInt(NBT_Y, pos.y());
		corner.putInt(NBT_Z, pos.z());
		tag.putCompound(key, corner);
	}

	/// Reads a position from the given key, empty when it is missing or broken.
	public static Optional<TilePosc> readPos(CompoundTag tag, String key) {
		if (tag == null || !tag.containsKey(key)) {
			return Optional.empty();
		}
		CompoundTag corner = tag.getCompound(key);
		if (corner == null) {
			return Optional.empty();
		}
		return Optional.of(new TilePos(
			corner.getInteger(NBT_X),
			corner.getInteger(NBT_Y),
			corner.getInteger(NBT_Z)
		));
	}

	/// Writes a zone under the given key (a compound with corners A and B).
	public static void writeArea(CompoundTag tag, String key, PoscArea.Area2D area) {
		CompoundTag zone = new CompoundTag();
		writePos(zone, NBT_A, area.a());
		writePos(zone, NBT_B, area.b());
		tag.putCompound(key, zone);
	}

	/// Reads a zone from the given key, empty when it is missing or has only
	/// one corner.
	public static Optional<PoscArea.Area2D> readArea(CompoundTag tag, String key) {
		if (tag == null || !tag.containsKey(key)) {
			return Optional.empty();
		}
		CompoundTag zone = tag.getCompound(key);
		if (zone == null) {
			return Optional.empty();
		}
		Optional<TilePosc> a = readPos(zone, NBT_A);
		Optional<TilePosc> b = readPos(zone, NBT_B);
		if (a.isEmpty() || b.isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(new PoscArea.Area2D(a.get(), b.get()));
	}
}

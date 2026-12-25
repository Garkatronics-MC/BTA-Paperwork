package deus.paperwork.item;

import deus.paperwork.core.util.PoscArea;
import net.minecraft.core.world.pos.TilePosc;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/// The two corners a holder has marked with a zone stick. Corners belong to
/// the holder, so two players marking zones never overwrite each other.
public final class AreaCorners {

	private record Pair(@Nullable TilePosc a, @Nullable TilePosc b) {
		Optional<PoscArea.Area2D> area() {
			return a == null || b == null ? Optional.empty() : Optional.of(new PoscArea.Area2D(a, b));
		}
	}

	private final Map<UUID, Pair> byHolder = new HashMap<>();

	/// Marks the first corner for this holder, dropping any half-built area.
	public void markA(UUID holder, TilePosc pos) {
		byHolder.put(holder, new Pair(pos, null));
	}

	/// Marks the second corner for this holder, keeping the first.
	public void markB(UUID holder, TilePosc pos) {
		Pair current = byHolder.getOrDefault(holder, new Pair(null, null));
		byHolder.put(holder, new Pair(current.a(), pos));
	}

	/// The area when the holder has marked both corners.
	public Optional<PoscArea.Area2D> area(UUID holder) {
		Pair pair = byHolder.get(holder);
		return pair == null ? Optional.empty() : pair.area();
	}

	public void clear(UUID holder) {
		byHolder.remove(holder);
	}
}

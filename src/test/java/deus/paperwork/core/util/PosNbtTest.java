package deus.paperwork.core.util;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PosNbtTest {

	@Test
	void aZoneSurvivesTheRoundTrip() {
		PoscArea.Area2D area = new PoscArea.Area2D(new TilePos(1, 64, -3), new TilePos(9, 70, 4));
		CompoundTag tag = new CompoundTag();

		PosNbt.writeArea(tag, "Zone", area);

		assertEquals(area, PosNbt.readArea(tag, "Zone").orElseThrow());
	}

	@Test
	void aPositionSurvivesTheRoundTrip() {
		CompoundTag tag = new CompoundTag();
		PosNbt.writePos(tag, "Spot", new TilePos(7, 12, -5));

		TilePos read = (TilePos) PosNbt.readPos(tag, "Spot").orElseThrow();
		assertEquals(7, read.x());
		assertEquals(12, read.y());
		assertEquals(-5, read.z());
	}

	@Test
	void aHalfWrittenZoneReadsAsMissing() {
		CompoundTag tag = new CompoundTag();
		CompoundTag zone = new CompoundTag();
		PosNbt.writePos(zone, "A", new TilePos(1, 2, 3));
		tag.putCompound("Zone", zone);

		assertTrue(PosNbt.readArea(tag, "Zone").isEmpty());
	}

	@Test
	void aMissingKeyReadsAsEmpty() {
		assertTrue(PosNbt.readArea(new CompoundTag(), "Nope").isEmpty());
		assertTrue(PosNbt.readPos(new CompoundTag(), "Nope").isEmpty());
	}
}

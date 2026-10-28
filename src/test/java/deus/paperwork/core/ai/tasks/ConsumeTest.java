package deus.paperwork.core.ai.tasks;

import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Eating requires being next to the chest, not merely above or below it.
///
/// The food place can be marked at the top of the chest block; a 2D-only
/// check made the employee "eat" from a chest four blocks below without
/// walking to it.
class ConsumeTest {

	@Test
	@DisplayName("un cofre al lado está dentro del alcance")
	void adjacentChestIsInReach() {
		assertTrue(Consume.withinEatReach(0.5, 8.0, 0.5, new TilePos(2, 8, 0)));
	}

	@Test
	@DisplayName("un cofre cuatro bloques por debajo no está dentro del alcance")
	void chestBelowTheBalconyIsOutOfReach() {
		assertFalse(Consume.withinEatReach(0.5, 12.0, 0.5, new TilePos(2, 8, 0)));
	}

	@Test
	@DisplayName("un cofre demasiado lejos en horizontal no está dentro del alcance")
	void farChestIsOutOfReach() {
		assertFalse(Consume.withinEatReach(0.5, 8.0, 0.5, new TilePos(10, 8, 0)));
	}
}

package deus.paperwork.item;

import deus.paperwork.core.util.PoscArea;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AreaCornersTest {

	private final TilePos a1 = new TilePos(0, 64, 0);
	private final TilePos b1 = new TilePos(2, 64, 2);
	private final TilePos a2 = new TilePos(10, 64, 10);
	private final TilePos b2 = new TilePos(11, 64, 11);

	@Test
	void twoHoldersKeepTheirOwnCorners() {
		AreaCorners corners = new AreaCorners();
		UUID alice = UUID.randomUUID();
		UUID bob = UUID.randomUUID();

		corners.markA(alice, a1);
		corners.markA(bob, a2);
		corners.markB(alice, b1);
		corners.markB(bob, b2);

		assertEquals(new PoscArea.Area2D(a1, b1), corners.area(alice).orElseThrow());
		assertEquals(new PoscArea.Area2D(a2, b2), corners.area(bob).orElseThrow());
	}

	@Test
	void oneHolderMarksTwoCornersAndGetsTheArea() {
		AreaCorners corners = new AreaCorners();
		UUID alice = UUID.randomUUID();

		corners.markA(alice, a1);
		assertFalse(corners.area(alice).isPresent());
		corners.markB(alice, b1);
		assertTrue(corners.area(alice).isPresent());
	}

	@Test
	void markingANewFirstCornerDropsTheOldSecondCorner() {
		AreaCorners corners = new AreaCorners();
		UUID alice = UUID.randomUUID();

		corners.markA(alice, a1);
		corners.markB(alice, b1);
		corners.markA(alice, a2);

		assertFalse(corners.area(alice).isPresent());
	}

	@Test
	void clearingOneHolderLeavesTheOtherAlone() {
		AreaCorners corners = new AreaCorners();
		UUID alice = UUID.randomUUID();
		UUID bob = UUID.randomUUID();
		corners.markA(alice, a1);
		corners.markB(alice, b1);
		corners.markA(bob, a2);
		corners.markB(bob, b2);

		corners.clear(alice);

		assertFalse(corners.area(alice).isPresent());
		assertTrue(corners.area(bob).isPresent());
	}
}

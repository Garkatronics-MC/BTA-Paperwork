package deus.paperwork.entity.big_paperplane;

import deus.paperwork.support.TestWorld;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityBigPaperPlaneTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void theRiderCannotGetOffWhileFlying() {
		TestWorld world = new TestWorld();
		EntityBigPaperPlane plane = new EntityBigPaperPlane(world);

		plane.onGround = false;
		assertFalse(plane.canDismountHere(), "airborne plane keeps the rider aboard");

		plane.onGround = true;
		assertTrue(plane.canDismountHere(), "grounded plane lets the rider off");

		plane.onGround = false;
		plane.remove();
		assertTrue(plane.canDismountHere(), "a removed plane must not trap its rider");
	}
}

package deus.paperwork.item.paperplane;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemPaperPlaneTest {

	@Test
	void thePlaneSpawnsFromTheRaisedHandInsteadOfTheFeet() {
		double feetY = 64.0D;
		float eyeHeight = 1.645F;
		double[] origin = ItemPaperPlane.throwOrigin(0.0D, feetY, 0.0D, 0.0F, 0.0F, eyeHeight);

		// Raised ahead of the eyes, on the player's right (right of yaw 0 is -X), forward (+Z).
		assertEquals(feetY + eyeHeight + 0.12D, origin[1], 0.0001D);
		assertTrue(origin[1] > feetY + 1.7D, "spawn height is at the raised hand, not the feet");
		assertEquals(-0.38D, origin[0], 0.0001D);
		assertEquals(0.48D, origin[2], 0.0001D);
	}

	@Test
	void theSpawnOriginFollowsLookDirection() {
		double[] forward = ItemPaperPlane.throwOrigin(10.0D, 70.0D, -5.0D, 0.0F, 0.0F, 1.645F);
		double[] up = ItemPaperPlane.throwOrigin(10.0D, 70.0D, -5.0D, 0.0F, -90.0F, 1.645F);

		assertTrue(up[1] > forward[1] + 0.3D, "looking up raises the spawn point");
		assertTrue(up[2] < forward[2] - 0.1D, "looking up moves the hand back over the head");
	}
}

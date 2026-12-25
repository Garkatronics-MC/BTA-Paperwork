package deus.paperwork.entity.paperplane;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.item.Items;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityPaperPlaneTest {

	private static final DyeColor RED = DyeColor.itemOrderedColors().stream()
		.filter(c -> c.colorID.equals("red")).findFirst().orElseThrow();

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void everyColourResolvesToItsOwnTextureAndNoColourToTheDefault() {
		assertTrue(EntityPaperPlane.texturePath(RED).endsWith("/paperplane/red.png"));
		assertTrue(EntityPaperPlane.texturePath(null).endsWith("/paperplane/paperplane.png"));
	}

	@Test
	void theColourSurvivesSaveAndLoad() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);
		plane.setColor(RED);
		CompoundTag tag = new CompoundTag();
		plane.addAdditionalSaveData(tag);

		EntityPaperPlane loaded = new EntityPaperPlane(world);
		loaded.readAdditionalSaveData(tag);

		assertEquals(RED, loaded.getColor());
		assertEquals(RED, plane.getColor());
	}

	@Test
	void anUncolouredPlaneLoadsAsWhite() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);
		plane.setColor(null);

		EntityPaperPlane loaded = new EntityPaperPlane(world);
		loaded.readAdditionalSaveData(new CompoundTag());

		assertEquals(DyeColor.WHITE, loaded.getColor());
		assertEquals(null, plane.getColor());
	}

	@Test
	void theDroppedPlaneCarriesTheColour() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);
		plane.setColor(RED);

		ItemStack stack = EntityPaperPlane.planeStack(Items.PAPER, plane.getColor());

		assertEquals(Items.PAPER, stack.getItem());
		assertNotNull(stack.getData());
		assertEquals(RED.itemMeta, stack.getData().getInteger("Color"));
	}

	@Test
	void aWetPlaneDriesWhenTheRainStops() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);
		CompoundTag wet = new CompoundTag();
		wet.putInt("CurrentTimeUnderRain", 150);
		plane.readAdditionalSaveData(wet);
		assertEquals(EntityPaperPlane.WetState.VERY_WET, plane.getWetState());

		plane.updateWet();

		assertEquals(EntityPaperPlane.WetState.DRY, plane.getWetState());
	}
	@Test
	void thePitchFollowsTheFlightDirectionAndStaysSlight() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);

		plane.xd = 0.4;
		plane.yd = 0.4;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() > 0, "climbing tilts the nose up: " + plane.getPitchDegrees());

		plane.yd = -0.8;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() < 0, "falling tilts the nose down: " + plane.getPitchDegrees());

		plane.xd = 0.4;
		plane.yd = 5.0;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() <= 20, "the tilt stays slight: " + plane.getPitchDegrees());
		plane.yd = -5.0;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() >= -20, "the tilt stays slight: " + plane.getPitchDegrees());
	}

	@Test
	void impactSpeedChecksBothAxesWithTheLoweredThreshold() {
		assertTrue(EntityPaperPlane.hasBreakImpactSpeed(0.07, 0.0, 0.0), "fast horizontal impact breaks");
		assertTrue(EntityPaperPlane.hasBreakImpactSpeed(0.0, -0.07, 0.0), "fast vertical impact breaks");
		assertTrue(EntityPaperPlane.hasBreakImpactSpeed(0.0, 0.0, 0.07), "fast z impact breaks");

		assertTrue(!EntityPaperPlane.hasBreakImpactSpeed(0.05, 0.0, 0.0), "slow horizontal impact does not break");
		assertTrue(!EntityPaperPlane.hasBreakImpactSpeed(0.0, -0.05, 0.0), "slow vertical impact does not break");
	}

	@Test
	void aStraightUpThrowPointsVerticalAndFallsNoseDown() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);
		plane.setThrowAim(-90.0F);

		plane.xd = 0.0;
		plane.zd = 0.0;
		plane.yd = 0.4;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() >= 70, "vertical climb points the nose up: " + plane.getPitchDegrees());

		plane.yd = -0.4;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() <= -70, "vertical fall points the nose down: " + plane.getPitchDegrees());
	}

	@Test
	void steepUpAndDownThrowsFollowTheTrajectory() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);
		plane.setThrowAim(75.0F);

		plane.xd = 0.2;
		plane.zd = 0.0;
		plane.yd = -0.5;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() <= -45, "steep downward throw points steeply down: " + plane.getPitchDegrees());

		plane.yd = 0.5;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() >= 45, "steep upward throw points steeply up: " + plane.getPitchDegrees());
	}

	@Test
	void aNormalThrowLosingHorizontalSpeedFallsNoseDown() {
		TestWorld world = new TestWorld();
		EntityPaperPlane plane = new EntityPaperPlane(world);

		plane.xd = 0.0;
		plane.zd = 0.0;
		plane.yd = -0.3;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() <= -70, "no horizontal speed leaves it pointing down: " + plane.getPitchDegrees());
	}
}

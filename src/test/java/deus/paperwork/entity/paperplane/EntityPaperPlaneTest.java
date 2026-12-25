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

		plane.xd = 0.01;
		plane.yd = 5.0;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() <= 20, "the tilt stays slight: " + plane.getPitchDegrees());
		plane.yd = -5.0;
		plane.updatePitch();
		assertTrue(plane.getPitchDegrees() >= -20, "the tilt stays slight: " + plane.getPitchDegrees());
	}
}

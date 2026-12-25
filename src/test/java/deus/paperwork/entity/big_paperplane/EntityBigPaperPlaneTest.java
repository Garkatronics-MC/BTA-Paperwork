package deus.paperwork.entity.big_paperplane;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.donut.EntityDonut;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityBigPaperPlaneTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void theRiderCanGetOffEvenInTheAir() {
		TestWorld world = new TestWorld();
		EntityBigPaperPlane plane = new EntityBigPaperPlane(world);
		plane.onGround = false;

		EntityDonut rider = new EntityDonut(world);
		rider.vehicle = plane;
		plane.passenger = rider;

		Entity ejected = plane.ejectRider();

		assertSame(rider, ejected);
		assertNull(plane.passenger);
		assertNull(rider.vehicle);
	}

	@Test
	void thePlaneBreaksAfterFlyingAndStoppingOnTheGround() {
		TestWorld world = new TestWorld();
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				world.setBlockType(new TilePos(x, 64, z), Blocks.STONE);
			}
		}
		boolean[] dropped = {false};
		EntityBigPaperPlane plane = new EntityBigPaperPlane(world) {
			@Override
			protected void dropOnHurt() {
				dropped[0] = true;
			}
		};
		plane.setPos(0.5D, 68.0D, 0.5D);
		plane.yd = -0.4D;

		for (int i = 0; i < 100 && !plane.removed; i++) {
			plane.tick();
		}

		assertTrue(plane.removed, "the plane breaks after landing and stopping");
		assertTrue(dropped[0], "the plane drops its item when it breaks");
	}

	@Test
	void thePlaneKeySurvivesSaveAndLoad() {
		TestWorld world = new TestWorld();
		EntityBigPaperPlane plane = new EntityBigPaperPlane(world);
		long key = plane.getPlaneKey();
		assertTrue(key != 0L);

		CompoundTag tag = new CompoundTag();
		plane.addAdditionalSaveData(tag);

		EntityBigPaperPlane loaded = new EntityBigPaperPlane(world);
		loaded.readAdditionalSaveData(tag);
		assertEquals(key, loaded.getPlaneKey());
	}
}

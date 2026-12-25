package deus.paperwork.entity.big_paperplane;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.donut.EntityDonut;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.entity.Entity;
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

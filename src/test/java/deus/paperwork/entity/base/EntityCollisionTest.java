package deus.paperwork.entity.base;

import deus.paperwork.entity.donut.EntityDonut;
import deus.paperwork.entity.office_chair.EntityOfficeChair;
import deus.paperwork.support.TestWorld;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityCollisionTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void donutsCollideWithEachOther() {
		TestWorld world = new TestWorld();
		EntityDonut a = new EntityDonut(world);
		EntityDonut b = new EntityDonut(world);
		EntityOfficeChair chair = new EntityOfficeChair(world);

		assertTrue(a.hasCollision());
		assertNotNull(a.getCollisionAABB());
		assertTrue(a.collidesWith(b));
		assertFalse(a.collidesWith(chair));
	}

	@Test
	void chairsCollideWithEachOther() {
		TestWorld world = new TestWorld();
		EntityOfficeChair a = new EntityOfficeChair(world);
		EntityOfficeChair b = new EntityOfficeChair(world);
		EntityDonut donut = new EntityDonut(world);

		assertTrue(a.hasCollision());
		assertNotNull(a.getCollisionAABB());
		assertTrue(a.collidesWith(b));
		assertFalse(a.collidesWith(donut));
	}
}

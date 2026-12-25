package deus.paperwork.entity.motion;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.cardboard_box.BoxSize;
import deus.paperwork.entity.cardboard_box.EntityCardboardBox;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.Side;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarriedEntityTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void creatingACarriedBoxNoLongerThrows() {
		TestWorld world = new TestWorld();
		TestEmployee holder = new TestEmployee(world);
		EntityCardboardBox box = new EntityCardboardBox(world);

		CarriedEntity carried = new CarriedEntity(holder, box);

		assertNotNull(carried.getCarried());
	}

	@Test
	void theWrapperSavesAndLoadsTheCarriedBoxWithItsContents() {
		TestWorld world = new TestWorld();
		TestEmployee holder = new TestEmployee(world);
		EntityCardboardBox box = new EntityCardboardBox(world);
		box.setBoxSize(BoxSize.SMALL);
		box.setItem(0, new ItemStack(Items.PAPER, 5));
		CarriedEntity carried = new CarriedEntity(holder, box).setXYZ(0.5f, -1.2f, -0.7f);

		CompoundTag tag = new CompoundTag();
		carried.writeToNBT(tag);
		assertEquals("entity", tag.getString("type"));

		CarriedEntity loaded = CarriedEntity.createAndLoad(holder, tag);

		assertInstanceOf(EntityCardboardBox.class, loaded.getCarried());
		EntityCardboardBox restored = (EntityCardboardBox) loaded.getCarried();
		assertEquals(BoxSize.SMALL, restored.getBoxSize());
		assertEquals(5, restored.getItem(0).stackSize);
		assertEquals(0.5f, loaded.getOffsetX(), 1e-6);
	}

	@Test
	void placingACarriedBoxSpawnsItBackIntoTheWorld() {
		TestWorld world = new TestWorld();
		TestEmployee holder = new TestEmployee(world);
		EntityCardboardBox box = new EntityCardboardBox(world);
		CarriedEntity carried = new CarriedEntity(holder, box);
		CompoundTag tag = new CompoundTag();
		carried.writeToNBT(tag);
		CarriedEntity loaded = CarriedEntity.createAndLoad(holder, tag);

		assertTrue(loaded.tryPlace(world, holder, 4, 64, 4, Side.TOP, 0.0, 0.0));
	}
}

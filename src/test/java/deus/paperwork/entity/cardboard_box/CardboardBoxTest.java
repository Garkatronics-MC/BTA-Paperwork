package deus.paperwork.entity.cardboard_box;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.clippy.MobClippy;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.block.entity.TileEntityDispatcher;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardboardBoxTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
		TileEntityDispatcher.init();
	}

	@Test
	void theContentsSurviveSaveAndLoad() {
		TestWorld world = new TestWorld();
		EntityCardboardBox written = new EntityCardboardBox(world);
		written.setBoxSize(BoxSize.SMALL);
		written.setItem(0, new ItemStack(Items.PAPER, 5));
		CompoundTag tag = new CompoundTag();
		written.addAdditionalSaveData(tag);

		EntityCardboardBox read = new EntityCardboardBox(world);
		read.readAdditionalSaveData(tag);

		assertEquals(BoxSize.SMALL, read.getBoxSize());
		assertEquals(9, read.getContainerSize());
		assertEquals(5, read.getItem(0).stackSize);
	}

	@Test
	void olderOrBrokenTagsLoadSafely() {
		TestWorld world = new TestWorld();
		CompoundTag broken = new CompoundTag();
		broken.putInt("BoxSize", 999);

		EntityCardboardBox box = new EntityCardboardBox(world);
		box.readAdditionalSaveData(broken);

		assertEquals(BoxSize.LARGE, box.getBoxSize());
		assertNull(box.getItem(0));
	}

	@Test
	void aCapturedBlockAndItsTileEntityComeBackOnBreak() {
		TestWorld world = new TestWorld();
		TilePos pos = new TilePos(5, 64, 6);
		TileEntityChest chest = new TileEntityChest();
		chest.setItem(0, new ItemStack(Items.COAL, 7));
		world.setBlockTypeDataEntity(pos, Blocks.CHEST_PLANKS_OAK, 0, chest);

		EntityCardboardBox written = new EntityCardboardBox(world);
		written.setBoxSize(BoxSize.REGULAR);
		written.setSavedBlockId(Blocks.CHEST_PLANKS_OAK.id());
		written.setSavedBlockMeta(0);
		written.setTileEntity(chest);
		assertTrue(written.isLocked(), "a box with a captured block is locked");

		CompoundTag tag = new CompoundTag();
		written.addAdditionalSaveData(tag);
		EntityCardboardBox read = new EntityCardboardBox(world);
		read.readAdditionalSaveData(tag);
		assertTrue(read.isLocked());

		assertTrue(read.restoreCaptured(world, pos.x(), pos.y(), pos.z()));

		assertEquals(Blocks.CHEST_PLANKS_OAK.id(), world.getBlockId(pos.x(), pos.y(), pos.z()));
		TileEntityChest restored = (TileEntityChest) world.getTileEntity(pos);
		assertEquals(7, restored.getItem(0).stackSize);
		assertFalse(read.isLocked(), "restoring releases the capture");
	}

	@Test
	void aCapturedMobComesBackWithItsState() {
		TestWorld world = new TestWorld();
		MobClippy clippy = new MobClippy(world);
		clippy.setSitting(true);
		EntityCardboardBox written = new EntityCardboardBox(world);
		written.setBoxSize(BoxSize.LARGE);
		written.setEntity(clippy);
		assertTrue(written.isLocked());

		CompoundTag tag = new CompoundTag();
		written.addAdditionalSaveData(tag);
		EntityCardboardBox read = new EntityCardboardBox(world);
		read.readAdditionalSaveData(tag);

		assertTrue(read.restoreCaptured(world, 10, 65, 10));

		List<MobClippy> restored = world.getEntitiesWithinAABB(MobClippy.class,
			new org.joml.primitives.AABBd(9, 64, 9, 12, 68, 12));
		assertFalse(restored.isEmpty(), "the captured clippy is back in the world");
		assertTrue(restored.get(0).isSitting(), "the restored clippy keeps its saved state");
	}
	@Test
	void theDefaultBoxCanUseEverySlotOfItsOwnSize() {
		TestWorld world = new TestWorld();
		EntityCardboardBox box = new EntityCardboardBox(world);
		assertEquals(BoxSize.LARGE, box.getBoxSize());
		assertEquals(BoxSize.LARGE.getSlots(), box.getContainerSize());

		box.setItem(47, new ItemStack(Items.PAPER, 3));

		assertEquals(3, box.getItem(47).stackSize);
		box.setBoxSize(BoxSize.SMALL);
		assertEquals(BoxSize.SMALL, box.getBoxSize());
		assertEquals(9, box.getContainerSize());
		assertNull(box.getItem(47));
	}
}

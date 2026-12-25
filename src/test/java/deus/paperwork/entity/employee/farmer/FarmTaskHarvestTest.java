package deus.paperwork.entity.employee.farmer;

import deus.brainless.task.TaskStatus;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.base.CropWorldAccess;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The farmer walks to each crop through Reach and harvests it, including in
/// a dense field where every neighbouring tile is another crop.
class FarmTaskHarvestTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void harvestsAGrownCrop() {
		TestWorld world = new TestWorld();
		TilePos farmland = new TilePos(0, 64, 0);
		TilePos crop = new TilePos(0, 65, 0);
		world.setBlockType(farmland, Blocks.FARMLAND_DIRT);
		world.setBlockType(crop, Blocks.CROPS_WHEAT);
		world.setBlockData(crop, 7);

		TestEmployee farmer = new TestEmployee(world);
		farmer.x = 2.5;
		farmer.y = 65;
		farmer.z = 0.5;
		farmer.assignWorkArea(new PoscArea.Area2D(new TilePos(-2, 64, -2), new TilePos(2, 64, 2)));

		FarmTask task = new FarmTask(farmer);
		task.start();
		TaskStatus status = null;
		for (int i = 0; i < 20; i++) {
			status = task.tick();
			if (status != TaskStatus.RUNNING) break;
		}

		assertEquals(TaskStatus.SUCCESS, status, "the farm had nothing left to do");
		assertTrue(!CropWorldAccess.isHarvestable(farmer, crop), "the grown crop should have been harvested");
		assertTrue(!world.dropped.isEmpty(), "the harvest dropped its wheat");
	}

	@Test
	void harvestsInADenseField() {
		TestWorld world = new TestWorld();
		for (int x = 0; x <= 2; x++) {
			for (int z = 0; z <= 2; z++) {
				world.setBlockType(new TilePos(x, 64, z), Blocks.FARMLAND_DIRT);
				world.setBlockType(new TilePos(x, 65, z), Blocks.CROPS_WHEAT);
				world.setBlockData(new TilePos(x, 65, z), 7);
			}
		}

		TestEmployee farmer = new TestEmployee(world);
		farmer.x = 4.5;
		farmer.y = 65;
		farmer.z = 1.5;
		farmer.assignWorkArea(new PoscArea.Area2D(new TilePos(-1, 64, -1), new TilePos(4, 64, 4)));

		FarmTask task = new FarmTask(farmer);
		task.start();
		TaskStatus status = null;
		for (int i = 0; i < 60; i++) {
			status = task.tick();
			if (status != TaskStatus.RUNNING) break;
		}
		long harvested = 0;
		for (int x = 0; x <= 2; x++) {
			for (int z = 0; z <= 2; z++) {
				if (!CropWorldAccess.isHarvestable(farmer, new TilePos(x, 65, z))) harvested++;
			}
		}
		assertEquals(TaskStatus.SUCCESS, status, "the whole field is harvested");
		assertEquals(9, harvested, "every grown crop in the field is harvested");
	}
}

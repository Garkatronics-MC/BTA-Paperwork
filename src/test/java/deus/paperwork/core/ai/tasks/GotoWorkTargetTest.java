package deus.paperwork.core.ai.tasks;

import deus.paperwork.core.ai.pathfinding.EmployeeWalkValidator;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The goto target of a workplace must be a tile the employee can stand on.
/// A farm area marked on the farmland block used to send the farmer to the
/// middle of the field at farmland level, which is not walkable: the
/// pathfinder gave up and the farmer pushed against the field until the goto
/// timed out without ever starting to harvest.
class GotoWorkTargetTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void aFarmAreaMarkedOnTheFarmlandLevelsGetsAStandableTarget() {
		World world = new TestWorld();
		for (int x = 0; x <= 2; x++) {
			for (int z = 0; z <= 2; z++) {
				world.setBlockType(new TilePos(x, 64, z), Blocks.FARMLAND_DIRT);
				world.setBlockType(new TilePos(x, 65, z), Blocks.CROPS_WHEAT);
				world.setBlockData(new TilePos(x, 65, z), 7);
			}
		}
		PoscArea.Area2D farm = new PoscArea.Area2D(new TilePos(0, 64, 0), new TilePos(2, 64, 2));

		TilePosc target = Goto.workTarget(world, farm, 0);

		assertTrue(farm.contains(target), "the target stays inside the farm: " + target);
		assertTrue(EmployeeWalkValidator.isWalkable(world, target),
			"the target must be walkable, was " + target);
	}

	@Test
	void aKitchenAreaWhoseCenterIsBlockedGetsAnotherTileInside() {
		World world = new TestWorld();
		for (int x = 0; x <= 4; x++) {
			for (int z = 0; z <= 4; z++) {
				world.setBlockType(new TilePos(x, 7, z), Blocks.STONE);
				world.setBlockType(new TilePos(x, 8, z), Blocks.AIR);
			}
		}
		world.setBlockType(new TilePos(2, 8, 2), Blocks.FURNACE_STONE_IDLE);
		PoscArea.Area2D kitchen = new PoscArea.Area2D(new TilePos(0, 8, 0), new TilePos(4, 8, 4));

		TilePosc target = Goto.workTarget(world, kitchen, 0);

		assertTrue(kitchen.contains(target), "the target stays inside the kitchen: " + target);
		assertTrue(EmployeeWalkValidator.isWalkable(world, target),
			"the target must be walkable, was " + target);
	}

	@Test
	void aWalkableCenterIsKept() {
		World world = new TestWorld();
		for (int x = 0; x <= 2; x++) {
			for (int z = 0; z <= 2; z++) {
				world.setBlockType(new TilePos(x, 7, z), Blocks.STONE);
				world.setBlockType(new TilePos(x, 8, z), Blocks.AIR);
			}
		}
		PoscArea.Area2D area = new PoscArea.Area2D(new TilePos(0, 8, 0), new TilePos(2, 8, 2));

		assertEquals(new TilePos(1, 8, 1), Goto.workTarget(world, area, 0));
	}
}

package deus.paperwork.core.ai.pathfinding;

import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicDoor;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The employee walk validator must treat the head block as part of the body.
///
/// It used to check only the feet and the floor: a wall at head height was
/// "walkable", so the pathfinder sent employees straight into it.
///
/// Doors and trapdoors are stateful: a closed wooden door is passable because
/// the body opens it on contact, an open door is free air, and closed iron
/// doors (or closed trapdoors) stay solid.
class EmployeeWalkValidatorTest {

	@BeforeAll
	static void initBlocks() {
		TestWorld.initGame();
	}

	@Test
	@DisplayName("un hueco de dos bloques con suelo es caminable")
	void openPassageIsWalkable() {
		assertTrue(EmployeeWalkValidator.isWalkable(
			Blocks.AIR, Blocks.STONE, Blocks.STONE, Blocks.AIR
		));
	}

	@Test
	@DisplayName("un bloque sólido a la altura de la cabeza no es caminable")
	void solidHeadBlockIsNotWalkable() {
		assertFalse(EmployeeWalkValidator.isWalkable(
			Blocks.AIR, Blocks.STONE, Blocks.STONE, Blocks.STONE
		));
	}

	@Test
	@DisplayName("un bloque sólido en los pies no es caminable")
	void solidFeetBlockIsNotWalkable() {
		assertFalse(EmployeeWalkValidator.isWalkable(
			Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.AIR
		));
	}

	@Test
	@DisplayName("sin suelo no es caminable")
	void missingFloorIsNotWalkable() {
		assertFalse(EmployeeWalkValidator.isWalkable(
			Blocks.AIR, Blocks.AIR, Blocks.AIR, Blocks.AIR
		));
	}

	@Test
	@DisplayName("un escalón hacia abajo sigue siendo caminable")
	void oneBlockDropIsWalkable() {
		assertTrue(EmployeeWalkValidator.isWalkable(
			Blocks.AIR, Blocks.AIR, Blocks.STONE, Blocks.AIR
		));
	}

	@Test
	@DisplayName("una puerta de madera cerrada es caminable: el empleado la abre")
	void closedWoodenDoorIsWalkable() {
		World world = doorWorld(Blocks.DOOR_PLANKS_OAK_BOTTOM, Blocks.DOOR_PLANKS_OAK_TOP, 0);
		assertTrue(EmployeeWalkValidator.isWalkable(world, new TilePos(0, 8, 0)));
	}

	@Test
	@DisplayName("una puerta de madera abierta es caminable")
	void openWoodenDoorIsWalkable() {
		int open = BlockLogicDoor.MASK_OPENED;
		World world = doorWorld(Blocks.DOOR_PLANKS_OAK_BOTTOM, Blocks.DOOR_PLANKS_OAK_TOP, open);
		assertTrue(EmployeeWalkValidator.isWalkable(world, new TilePos(0, 8, 0)));
	}

	@Test
	@DisplayName("una puerta de hierro cerrada sigue siendo un obstáculo")
	void closedIronDoorIsNotWalkable() {
		World world = doorWorld(Blocks.DOOR_IRON_BOTTOM, Blocks.DOOR_IRON_TOP, 0);
		assertFalse(EmployeeWalkValidator.isWalkable(world, new TilePos(0, 8, 0)));
	}

	@Test
	@DisplayName("una trampilla abierta es caminable y una cerrada no")
	void trapdoorPassageDependsOnItsState() {
		World closed = trapdoorWorld(false);
		assertFalse(EmployeeWalkValidator.isWalkable(closed, new TilePos(0, 8, 0)));

		World open = trapdoorWorld(true);
		assertTrue(EmployeeWalkValidator.isWalkable(open, new TilePos(0, 8, 0)));
	}

	// ------------------------------------------------------------------ helpers

	private static World doorWorld(Block<?> bottom, Block<?> top, int data) {
		World world = new TestWorld();
		setFloor(world);
		world.setBlockType(new TilePos(0, 8, 0), bottom);
		world.setBlockData(new TilePos(0, 8, 0), data);
		world.setBlockType(new TilePos(0, 9, 0), top);
		world.setBlockData(new TilePos(0, 9, 0), data);
		return world;
	}

	private static World trapdoorWorld(boolean open) {
		World world = new TestWorld();
		setFloor(world);
		int data = open ? net.minecraft.core.block.BlockLogicTrapDoor.MASK_OPEN : 0;
		world.setBlockType(new TilePos(0, 8, 0), Blocks.TRAPDOOR_PLANKS_OAK);
		world.setBlockData(new TilePos(0, 8, 0), data);
		return world;
	}

	private static void setFloor(World world) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				world.setBlockType(new TilePos(x, 7, z), Blocks.STONE);
				for (int y = 8; y <= 10; y++) {
					world.setBlockType(new TilePos(x, y, z), Blocks.AIR);
				}
			}
		}
	}
}

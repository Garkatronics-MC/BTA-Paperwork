package deus.paperwork.core.ai.pathfinding;

import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicDoor;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Employees open the closed wooden doors they walk into; iron doors are not
/// openable and must be left alone.
class EmployeeDoorsTest {

	private static final AABBd BODY = new AABBd(-0.3, 8, -0.3, 0.3, 9.8, 0.3);

	@BeforeAll
	static void initGame() {
		TestWorld.initGame();
	}

	@Test
	@DisplayName("una puerta de madera cerrada se abre al pasar")
	void woodenDoorOpens() {
		World world = doorWorld(Blocks.DOOR_PLANKS_OAK_BOTTOM, Blocks.DOOR_PLANKS_OAK_TOP);

		EmployeeDoors.openAround(world, BODY, 0.3);

		assertTrue(BlockLogicDoor.isOpen(world.getBlockData(new TilePos(0, 8, 0))));
		assertTrue(BlockLogicDoor.isOpen(world.getBlockData(new TilePos(0, 9, 0))));
	}

	@Test
	@DisplayName("una puerta de hierro cerrada no se abre")
	void ironDoorStaysClosed() {
		World world = doorWorld(Blocks.DOOR_IRON_BOTTOM, Blocks.DOOR_IRON_TOP);

		EmployeeDoors.openAround(world, BODY, 0.3);

		assertFalse(BlockLogicDoor.isOpen(world.getBlockData(new TilePos(0, 8, 0))));
		assertFalse(BlockLogicDoor.isOpen(world.getBlockData(new TilePos(0, 9, 0))));
	}

	@Test
	@DisplayName("una puerta lejana no se abre")
	void farDoorStaysClosed() {
		World world = new TestWorld();
		world.setBlockType(new TilePos(5, 8, 5), Blocks.DOOR_PLANKS_OAK_BOTTOM);
		world.setBlockType(new TilePos(5, 9, 5), Blocks.DOOR_PLANKS_OAK_TOP);

		EmployeeDoors.openAround(world, BODY, 0.3);

		assertFalse(BlockLogicDoor.isOpen(world.getBlockData(new TilePos(5, 8, 5))));
	}

	@Test
	@DisplayName("empuja el cuerpo hacia el lado libre de una puerta abierta")
	void guidesTheBodyThroughTheFreeHalf() {
		World world = doorWorld(Blocks.DOOR_PLANKS_OAK_BOTTOM, Blocks.DOOR_PLANKS_OAK_TOP);
		world.setBlockData(new TilePos(0, 8, 0), BlockLogicDoor.MASK_OPENED);
		world.setBlockData(new TilePos(0, 9, 0), BlockLogicDoor.MASK_OPENED);

		TestEmployee mob = new TestEmployee(world);
		mob.setPos(0.5, 8, 0.5);

		for (int i = 0; i < 10; i++) {
			EmployeeDoors.guideThrough(world, mob);
		}

		AABBdc bounds = Blocks.DOOR_PLANKS_OAK_BOTTOM.getBoundsFromState(world, new TilePos(0, 8, 0));
		double freeCentre = bounds.maxZ() < 0.5 ? (bounds.maxZ() + 1.0) / 2.0 : bounds.minZ() / 2.0;

		assertEquals(freeCentre, mob.z, 0.02, "the body slides to the free half");
		assertEquals(0.5, mob.x, 0.02, "the body does not drift along the doorway");
	}

	@Test
	@DisplayName("una puerta cerrada no empuja al cuerpo")
	void closedDoorDoesNotGuide() {
		World world = doorWorld(Blocks.DOOR_PLANKS_OAK_BOTTOM, Blocks.DOOR_PLANKS_OAK_TOP);
		TestEmployee mob = new TestEmployee(world);
		mob.setPos(0.5, 8, 0.5);

		EmployeeDoors.guideThrough(world, mob);

		assertEquals(0.5, mob.z, 0.001);
		assertEquals(0.5, mob.x, 0.001);
	}

	@Test
	@DisplayName("empuja el cuerpo hacia el lado libre de una trampilla abierta")
	void guidesTheBodyThroughAnOpenTrapdoor() {
		World world = new TestWorld();
		world.setBlockType(new TilePos(0, 8, 0), Blocks.TRAPDOOR_PLANKS_OAK);
		world.setBlockData(new TilePos(0, 8, 0),
			net.minecraft.core.block.BlockLogicTrapDoor.MASK_OPEN | 1);

		TestEmployee mob = new TestEmployee(world);
		mob.setPos(0.5, 8, 0.5);

		for (int i = 0; i < 10; i++) {
			EmployeeDoors.guideThrough(world, mob);
		}

		AABBdc bounds = Blocks.TRAPDOOR_PLANKS_OAK.getBoundsFromState(world, new TilePos(0, 8, 0));
		double freeCentre = (bounds.maxZ() + 1.0) / 2.0;

		assertEquals(freeCentre, mob.z, 0.02, "the body slides to the free half of the trapdoor");
		assertEquals(0.5, mob.x, 0.02);
	}

	@Test
	@DisplayName("con dos trampillas encontradas usa el hueco común, no el de una")
	void twoOpposedTrapdoorsUseTheCommonGap() {
		World world = new TestWorld();
		world.setBlockType(new TilePos(0, 8, 0), Blocks.TRAPDOOR_PLANKS_OAK);
		world.setBlockData(new TilePos(0, 8, 0),
			net.minecraft.core.block.BlockLogicTrapDoor.MASK_OPEN | 1); // panel at min Z
		world.setBlockType(new TilePos(1, 8, 0), Blocks.TRAPDOOR_PLANKS_OAK);
		world.setBlockData(new TilePos(1, 8, 0),
			net.minecraft.core.block.BlockLogicTrapDoor.MASK_OPEN); // panel at max Z

		TestEmployee mob = new TestEmployee(world);
		mob.setPos(1.0, 8, 0.55);

		for (int i = 0; i < 10; i++) {
			EmployeeDoors.guideThrough(world, mob);
		}

		assertEquals(0.5, mob.z, 0.02,
			"the body goes through the gap left by both panels");
	}

	private static World doorWorld(Block<?> bottom, Block<?> top) {
		World world = new TestWorld();
		// The door needs a solid floor under it: without support it drops as an
		// item, which needs game rules the test world does not have.
		world.setBlockType(new TilePos(0, 7, 0), Blocks.STONE);
		world.setBlockType(new TilePos(0, 8, 0), bottom);
		world.setBlockType(new TilePos(0, 9, 0), top);
		return world;
	}
}

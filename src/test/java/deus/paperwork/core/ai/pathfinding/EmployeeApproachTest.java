package deus.paperwork.core.ai.pathfinding;

import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A chest is a solid block: the employee must walk to a free tile beside it,
/// and only if it can actually see the chest from there. Otherwise it would
/// walk around the house to push against the wall behind the chest.
class EmployeeApproachTest {

	private static final TilePos CHEST = new TilePos(0, 8, 0);

	@BeforeAll
	static void initGame() {
		TestWorld.initGame();
	}

	@Test
	@DisplayName("el empleado se acerca por el lado libre, no por la pared")
	void approachUsesTheOpenSide() {
		World world = room();
		// The wall directly behind the chest (the side the chef used to walk to
		// from outside the house).
		wall(world, 1, 0);

		Optional<TilePosc> approach = EmployeeWalkValidator.approachTo(world, CHEST);

		assertTrue(approach.isPresent());
		assertEquals(new TilePos(-1, 8, 0), approach.get());
	}

	@Test
	@DisplayName("no se puede usar el cofre a través de una pared")
	void cannotUseThroughAWall() {
		World world = room();
		wall(world, 1, 0);

		assertTrue(EmployeeWalkValidator.canUse(world, -0.5, 8, 0.5, CHEST));
		assertFalse(EmployeeWalkValidator.canUse(world, 2.5, 8, 0.5, CHEST));
	}

	@Test
	@DisplayName("un cofre encerrado no tiene lado accesible")
	void enclosedChestHasNoApproach() {
		World world = room();
		wall(world, 1, 0);
		wall(world, -1, 0);
		wall(world, 0, 1);
		wall(world, 0, -1);
		wall(world, 1, 1);
		wall(world, 1, -1);
		wall(world, -1, 1);
		wall(world, -1, -1);
		// Also cover the chest so the top is not a walkable spot.
		world.setBlockType(new TilePos(0, 9, 0), Blocks.STONE);

		assertTrue(EmployeeWalkValidator.approachTo(world, CHEST).isEmpty());
	}

	// ------------------------------------------------------------------ helpers

	/// A stone floor with the chest on it and free air around.
	private static World room() {
		World world = new TestWorld();
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				world.setBlockType(new TilePos(x, 7, z), Blocks.STONE);
				world.setBlockType(new TilePos(x, 8, z), Blocks.AIR);
				world.setBlockType(new TilePos(x, 9, z), Blocks.AIR);
				world.setBlockType(new TilePos(x, 10, z), Blocks.AIR);
			}
		}
		world.setBlockType(CHEST, Blocks.CHEST_PLANKS_OAK);
		return world;
	}

	private static void wall(World world, int dx, int dz) {
		world.setBlockType(new TilePos(dx, 8, dz), Blocks.STONE);
		world.setBlockType(new TilePos(dx, 9, dz), Blocks.STONE);
	}
}

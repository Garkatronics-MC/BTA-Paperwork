package deus.paperwork.core.ai.pathfinding;

import net.minecraft.core.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The employee walk validator must treat the head block as part of the body.
///
/// It used to check only the feet and the floor: a wall at head height was
/// "walkable", so the pathfinder sent employees straight into it.
class EmployeeWalkValidatorTest {

	@BeforeAll
	static void initBlocks() {
		Blocks.init();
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
}

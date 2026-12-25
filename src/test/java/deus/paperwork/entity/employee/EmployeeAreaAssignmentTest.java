package deus.paperwork.entity.employee;

import deus.paperwork.core.util.PoscArea;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The area sticks only delegate to these four assignments; this guards the
/// behaviour they still own after the unregistered employee stick was removed.
class EmployeeAreaAssignmentTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void everyZoneStickAssignmentReachesTheEmployee() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		PoscArea.Area2D area = new PoscArea.Area2D(new TilePos(1, 2, 3), new TilePos(4, 5, 6));

		employee.assignWorkArea(area);
		employee.assignRestArea(area);
		employee.assignFoodArea(area);
		employee.assignHomeArea(area);

		assertEquals(area, employee.workArea.orElseThrow());
		assertTrue(employee.restArea.isPresent());
		assertTrue(employee.foodArea.isPresent());
		assertTrue(employee.homeArea.isPresent());
	}
}

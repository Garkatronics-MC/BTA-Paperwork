package deus.paperwork.entity.employee.farmer;

import deus.paperwork.core.util.PoscArea;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The plot the farmer is assigned is the plot the farmer works: both are the
/// base work area, and the job state no longer keeps a second copy.
class FarmerPlotTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void thePlotAssignedWithTheWorkAreaStickIsThePlotTheFarmerWorks() {
		TestEmployee farmer = new TestEmployee(new TestWorld());
		PoscArea.Area2D plot = new PoscArea.Area2D(new TilePos(3, 64, -7), new TilePos(11, 64, 5));

		farmer.assignWorkArea(plot);

		assertEquals(plot, FarmerJob.farmArea(farmer).orElseThrow());
	}

	@Test
	void aFarmerWithoutAWorkAreaHasNoPlot() {
		TestEmployee farmer = new TestEmployee(new TestWorld());

		assertEquals(java.util.Optional.empty(), FarmerJob.farmArea(farmer));
	}
}

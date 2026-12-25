package deus.paperwork.entity.employee.job;

import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.chef.ChefJob;
import deus.paperwork.entity.employee.farmer.FarmerJob;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JobRegistryAndReportTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
		EmployeeJobs.registerBuiltInJobs();
	}

	@Test
	void theRegistryOwnsTheIdsAndTheCycleOrder() {
		List<String> order = EmployeeJobs.all().stream().map(EmployeeJob::id).toList();
		assertEquals(List.of(
			EmployeeJobs.PLAIN_ID, EmployeeJobs.FARMER_ID, EmployeeJobs.CHEF_ID, EmployeeJobs.GUARD_ID
		), order);
	}

	@Test
	void theCycleWrapsBackToPlain() {
		assertEquals(EmployeeJobs.FARMER_ID, EmployeeJobs.nextJobId(EmployeeJobs.PLAIN_ID));
		assertEquals(EmployeeJobs.CHEF_ID, EmployeeJobs.nextJobId(EmployeeJobs.FARMER_ID));
		assertEquals(EmployeeJobs.GUARD_ID, EmployeeJobs.nextJobId(EmployeeJobs.CHEF_ID));
		assertEquals(EmployeeJobs.PLAIN_ID, EmployeeJobs.nextJobId(EmployeeJobs.GUARD_ID));
	}

	@Test
	void anUnknownJobStartsTheCycleFromTheFirstJob() {
		assertEquals(EmployeeJobs.PLAIN_ID, EmployeeJobs.nextJobId("no_such_job"));
	}

	@Test
	void theChefReportsAMissingFurnaceAndChest() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		PoscArea.Area2D area = new PoscArea.Area2D(new TilePos(0, 64, 0), new TilePos(5, 64, 3));

		String report = new ChefJob().workAreaReport(employee, area);

		assertTrue(report.contains("MISSING furnace/workbench"), report);
		assertTrue(report.contains("MISSING chest"), report);
	}

	@Test
	void theFarmerReportsMissingFarmland() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		PoscArea.Area2D area = new PoscArea.Area2D(new TilePos(0, 64, 0), new TilePos(2, 64, 2));

		assertEquals("[Work area check] MISSING farmland.", new FarmerJob().workAreaReport(employee, area));
	}

	@Test
	void thePlainJobHasNothingToReport() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		PoscArea.Area2D area = new PoscArea.Area2D(new TilePos(0, 64, 0), new TilePos(2, 64, 2));

		assertNull(new PlainJob().workAreaReport(employee, area));
	}
}

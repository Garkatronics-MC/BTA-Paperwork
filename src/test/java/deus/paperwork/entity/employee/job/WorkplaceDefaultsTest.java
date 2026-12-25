package deus.paperwork.entity.employee.job;

import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.chef.ChefJob;
import deus.paperwork.entity.employee.enums.EmployeeAlert;
import deus.paperwork.entity.employee.farmer.FarmerJob;
import deus.paperwork.entity.employee.guard.GuardJob;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The shared workplace rules of a job: written once in the interface, in
/// terms of "does this job have a workplace".
class WorkplaceDefaultsTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void aWorkplaceJobAsksForItsWorkplaceAndOthersDoNot() {
		TestEmployee employee = new TestEmployee(new TestWorld());

		assertEquals(Optional.of(EmployeeAlert.NO_WORKPLACE), new ChefJob().missingStationAlert(employee));
		assertEquals(Optional.of(EmployeeAlert.NO_WORKPLACE), new FarmerJob().missingStationAlert(employee));
		assertTrue(new GuardJob().missingStationAlert(employee).isEmpty());
		assertTrue(EmployeeJobs.plain().missingStationAlert(employee).isEmpty());

		employee.assignWorkArea(new PoscArea.Area2D(new TilePos(0, 0, 0), new TilePos(2, 0, 2)));
		assertTrue(new ChefJob().missingStationAlert(employee).isEmpty());
	}

	@Test
	void standingOnTheWorkplaceRestoresWork() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		employee.assignWorkArea(new PoscArea.Area2D(new TilePos(0, 0, 0), new TilePos(2, 0, 2)));
		employee.x = 1;
		employee.y = 0;
		employee.z = 1;
		EmployeeStats stats = new EmployeeStats();
		stats.work = 0.2;

		new ChefJob().recharge(employee, stats);

		assertEquals(0.203, stats.work, 1e-9);
	}

	@Test
	void awayFromTheWorkplaceWorkIsNotRestored() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		employee.assignWorkArea(new PoscArea.Area2D(new TilePos(100, 64, 100), new TilePos(102, 64, 102)));
		EmployeeStats stats = new EmployeeStats();
		stats.work = 0.2;

		new ChefJob().recharge(employee, stats);

		assertEquals(0.2, stats.work, 1e-9);
	}

	@Test
	void aJobWithoutAWorkplaceNeitherAsksNorRecharges() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		employee.assignWorkArea(new PoscArea.Area2D(new TilePos(0, 0, 0), new TilePos(2, 0, 2)));
		EmployeeStats stats = new EmployeeStats();
		stats.work = 0.2;

		new GuardJob().recharge(employee, stats);

		assertEquals(0.2, stats.work, 1e-9);
	}

	@Test
	void clearingStationsClearsTheWorkplaceOfAWorkplaceJob() {
		TestEmployee employee = new TestEmployee(new TestWorld());
		employee.assignWorkArea(new PoscArea.Area2D(new TilePos(0, 0, 0), new TilePos(2, 0, 2)));

		new FarmerJob().clearStations(employee);

		assertTrue(employee.workArea.isEmpty());
	}
}

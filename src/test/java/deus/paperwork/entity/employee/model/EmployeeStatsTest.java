package deus.paperwork.entity.employee.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The social bar is a loneliness need: it rises over time and conversation
/// lowers it. The drive reads high values as "lonely", so a bar that only
/// falls would make employees socialise once and never again.
class EmployeeStatsTest {

	@Test
	@DisplayName("la soledad sube con el tiempo")
	void lonelinessRisesOverTime() {
		EmployeeStats stats = new EmployeeStats();
		stats.social = 0.5;

		stats.tick();

		assertTrue(stats.social > 0.5, "social must rise, not fall");
	}

	@Test
	@DisplayName("la soledad se queda en 1 como máximo")
	void lonelinessIsClampedAtOne() {
		EmployeeStats stats = new EmployeeStats();
		stats.social = 1.0;

		stats.tick();

		assertEquals(1.0, stats.social, 1e-9);
	}

	@Test
	@DisplayName("hablar baja la soledad")
	void chatLowersLoneliness() {
		EmployeeStats stats = new EmployeeStats();
		stats.social = 0.5;

		stats.chat(0.1);

		assertEquals(0.4, stats.social, 1e-9);
	}
}

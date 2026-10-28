package deus.paperwork.core.ai.pathfinding;

import de.bsommerfeld.pathetic.api.pathing.NeighborStrategies;
import de.bsommerfeld.pathetic.api.pathing.configuration.PathfinderConfiguration;
import de.bsommerfeld.pathetic.api.pathing.heuristic.HeuristicStrategies;
import de.bsommerfeld.pathetic.api.provider.NavigationPointProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The employee pathfinding configuration is a contract: the mixin only
/// installs it, these assertions say what it must contain.
class EmployeePathfindingTest {

	private static final NavigationPointProvider PROVIDER = (position, context) -> () -> true;

	@Test
	void employeeConfigurationIsTunedFor3dTerrain() {
		PathfinderConfiguration config = EmployeePathfinding.configure(null, PROVIDER);

		assertEquals(10_000, config.getMaxIterations());
		assertEquals(128, config.getMaxLength());
		assertTrue(config.isAsync(), "pathfinding runs off the server thread");
		assertTrue(config.isFallback(), "keep the last good path when a new one fails");
		assertSame(NeighborStrategies.DIAGONAL_3D, config.getNeighborStrategy());
		assertSame(HeuristicStrategies.LINEAR, config.getHeuristicStrategy());
		assertEquals(EmployeePathfinding.HEURISTIC_WEIGHTS, config.getHeuristicWeights());
	}

	@Test
	void employeeConfigurationUsesTheEmployeeWalkValidator() {
		PathfinderConfiguration config = EmployeePathfinding.configure(null, PROVIDER);

		assertEquals(1, config.getNodeValidationProcessors().size());
		assertInstanceOf(EmployeeWalkValidator.class, config.getNodeValidationProcessors().get(0));
	}
}

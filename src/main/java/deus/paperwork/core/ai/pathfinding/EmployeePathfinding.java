package deus.paperwork.core.ai.pathfinding;

import de.bsommerfeld.pathetic.api.pathing.NeighborStrategies;
import de.bsommerfeld.pathetic.api.pathing.configuration.PathfinderConfiguration;
import de.bsommerfeld.pathetic.api.pathing.heuristic.HeuristicStrategies;
import de.bsommerfeld.pathetic.api.pathing.heuristic.HeuristicWeights;
import de.bsommerfeld.pathetic.api.provider.NavigationPointProvider;
import net.minecraft.core.world.World;

import java.util.List;

/// The Pathetic configuration used by employee navigators.
///
/// It lives in a plain class (instead of inside the mixin) so the values can
/// be inspected and tested without loading Minecraft.
public final class EmployeePathfinding {

	public static final int MAX_ITERATIONS = 10_000;
	public static final int MAX_LENGTH = 128;

	/// (Manhattan, Octile, Perpendicular, Height). Octile allows natural
	/// diagonal movement; height is damped so paths avoid unnecessary climbs;
	/// perpendicular is the strongest so paths hug walls instead of zig-zagging.
	public static final HeuristicWeights HEURISTIC_WEIGHTS =
		HeuristicWeights.create(0.0, 1.0, 4.0, 3.0);

	private EmployeePathfinding() {}

	public static PathfinderConfiguration configure(World world, NavigationPointProvider provider) {
		return PathfinderConfiguration.builder()
			.async(true)
			.fallback(true)
			.maxIterations(MAX_ITERATIONS)
			.maxLength(MAX_LENGTH)
			.neighborStrategy(NeighborStrategies.DIAGONAL_3D)
			.validationProcessors(List.of(new EmployeeWalkValidator(world)))
			.provider(provider)
			.heuristicWeights(HEURISTIC_WEIGHTS)
			.heuristicStrategy(HeuristicStrategies.LINEAR)
			.build();
	}
}

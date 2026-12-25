package deus.paperwork.core.mixin;

import de.bsommerfeld.pathetic.api.pathing.configuration.PathfinderConfiguration;
import de.bsommerfeld.pathetic.api.provider.NavigationPointProvider;
import deus.brainless.body.MobBody;
import deus.brainless.pathfinding.MobNavigator;
import deus.paperwork.core.ai.pathfinding.EmployeePathfinding;
import deus.paperwork.core.ai.pathfinding.LineOfSight;
import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.world.pos.TilePos;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Gives the employee navigator a Pathetic configuration tuned for 3D
/// terrain. Brainless builds its navigator internally and its
/// {@code configPathfinding()} is final, so the configuration is replaced at
/// the end of that method instead of subclassing the navigator.
///
/// Only employee navigators are touched; every other Brainless mob keeps the
/// library defaults.
@Mixin(value = MobNavigator.class, remap = false)
public abstract class MobNavigatorMixin {

	@Shadow
	@Final
	private MobBody mob;

	@Shadow
	protected NavigationPointProvider provider;

	@Shadow
	private TilePos targetTilePos;

	@Inject(method = "configPathfinding", at = @At("RETURN"), cancellable = true)
	private void paperwork$configureEmployeePathfinding(CallbackInfoReturnable<PathfinderConfiguration> cir) {
		if (!(mob instanceof MobEmployee employee)) {
			return;
		}
		cir.setReturnValue(EmployeePathfinding.configure(employee.world, provider));
	}

	/// The navigator falls back to a straight line when it has no path (yet).
	/// For an employee, walking that line into a wall looks like trying to
	/// phase through it: stop instead and let the pathfinder find a route.
	@Inject(method = "straightLine", at = @At("HEAD"), cancellable = true)
	private void paperwork$stopAtWalls(CallbackInfoReturnable<MobNavigator.Intent> cir) {
		if (!(mob instanceof MobEmployee employee) || targetTilePos == null) {
			return;
		}
		Vector3d destination = new Vector3d(
			targetTilePos.x + 0.5,
			targetTilePos.y + 1.0,
			targetTilePos.z + 0.5
		);
		if (!LineOfSight.clear(employee.world, LineOfSight.eye(employee), destination)) {
			cir.setReturnValue(new MobNavigator.Intent(employee.yRot, 0f, false));
		}
	}
}

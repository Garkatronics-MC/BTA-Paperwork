package deus.paperwork.core.mixin;

import de.bsommerfeld.pathetic.api.pathing.configuration.PathfinderConfiguration;
import de.bsommerfeld.pathetic.api.provider.NavigationPointProvider;
import deus.brainless.pathfinding.MobNavigator;
import deus.paperwork.core.ai.pathfinding.EmployeePathfinding;
import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.entity.Mob;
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
	private Mob mob;

	@Shadow
	protected NavigationPointProvider provider;

	@Inject(method = "configPathfinding", at = @At("RETURN"), cancellable = true)
	private void paperwork$configureEmployeePathfinding(CallbackInfoReturnable<PathfinderConfiguration> cir) {
		if (!(mob instanceof MobEmployee employee)) {
			return;
		}
		cir.setReturnValue(EmployeePathfinding.configure(employee.world, provider));
	}
}

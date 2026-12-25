package deus.paperwork.core.mixin;

import deus.paperwork.entity.big_paperplane.BigPaperPlaneRideRestore;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Drives pending big-paper-plane rider restoration from the server world tick.
@Mixin(value = World.class, remap = false)
public class WorldRideRestoreMixin {

	@Inject(method = "tick", at = @At("HEAD"), remap = false)
	private void paperwork$restoreBigPlaneRiders(CallbackInfo ci) {
		BigPaperPlaneRideRestore.tickWorld((World) (Object) this);
	}
}

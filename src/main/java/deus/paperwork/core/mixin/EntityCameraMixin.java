package deus.paperwork.core.mixin;

import deus.paperwork.entity.big_paperplane.EntityBigPaperPlane;
import net.minecraft.client.render.camera.EntityCamera;
import net.minecraft.core.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/// Tilts the player's view with the big paper plane while riding it. Positive
/// plane pitch is nose-up, while positive camera xRot looks down, so it is
/// subtracted from the camera pitch.
@Mixin(value = EntityCamera.class, remap = false)
public abstract class EntityCameraMixin {

	@Shadow
	@Final
	public Mob mob;

	@Inject(method = "getXRot(F)D", at = @At("RETURN"), cancellable = true, remap = false)
	private void paperwork$tiltWithBigPaperPlane(float partialTick, CallbackInfoReturnable<Double> cir) {
		if (this.mob.vehicle instanceof EntityBigPaperPlane plane) {
			double pitch = cir.getReturnValueD() - plane.getRenderPitchDegrees(partialTick);
			// BTA's camera uses xRot in [-90, 90]; going past vertical flips the view.
			double clamped = Math.max(-90.0D, Math.min(90.0D, pitch));
			cir.setReturnValue(clamped);
		}
	}
}

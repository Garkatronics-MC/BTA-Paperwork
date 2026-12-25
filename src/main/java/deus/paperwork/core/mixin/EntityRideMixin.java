package deus.paperwork.core.mixin;

import deus.paperwork.entity.big_paperplane.EntityBigPaperPlane;
import net.minecraft.core.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/// Keeps a big-paper-plane rider in the normal ride tick while its plane is
/// airborne, so pressing sneak mid-flight does not skip rider positioning or
/// eject them into the air. Once grounded/in water the sneak check works again.
@Mixin(value = Entity.class, remap = false)
public class EntityRideMixin {

	@Redirect(
		method = "rideTick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/Entity;isSneaking()Z"),
		remap = false
	)
	private boolean paperwork$keepBigPlaneRiderAboard(Entity self) {
		if (self.vehicle instanceof EntityBigPaperPlane plane && !plane.canDismountHere()) {
			return false;
		}
		return self.isSneaking();
	}
}

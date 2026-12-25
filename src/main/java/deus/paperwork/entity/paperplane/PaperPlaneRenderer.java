package deus.paperwork.entity.paperplane;

import deus.paperwork.entity.base.EntityRendererDefault;
import net.minecraft.client.render.renderer.GLRenderer;
import org.useless.dragonfly.models.entity.StaticEntityModel;

public class PaperPlaneRenderer extends EntityRendererDefault<EntityPaperPlane> {

	@Override
	protected void loadTexture(EntityPaperPlane entity) {
		this.bindTexture(EntityPaperPlane.texturePath(entity.getColor()));

		switch (entity.getWetState()) {
			case DRY:
				GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 1.0F);
				break;
			case WET:
				GLRenderer.setColor4f(0.7F, 0.7F, 0.7F, 1.0F);
				break;
			case VERY_WET:
				GLRenderer.setColor4f(0.4F, 0.4F, 0.4F, 1.0F);
				break;
		}
	}

	@Override
	protected StaticEntityModel getModel(EntityPaperPlane entity, float partialTick) {
		return this.getModel("main");
	}

	@Override
	protected void applyTransform(EntityPaperPlane entity, double x, double y, double z, float yaw, float partialTick) {
		GLRenderer.modelM4f().translate((float) x, (float) y, (float) z);
		GLRenderer.modelM4f().rotateY(org.joml.Math.toRadians(-yaw));
		// The nose is the model's -Z after the z-flip; a positive X rotation
		// would point it down, so the pitch is negated to nose-up on climb.
		GLRenderer.modelM4f().rotateX(org.joml.Math.toRadians(-entity.getRenderPitchDegrees(partialTick)));
		GLRenderer.modelM4f().scale(0.0625F, 0.0625F, -0.0625F);
	}
}



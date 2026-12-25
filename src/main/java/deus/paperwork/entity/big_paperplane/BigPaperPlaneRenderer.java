package deus.paperwork.entity.big_paperplane;

import deus.paperwork.entity.base.EntityRendererDefault;
import deus.paperwork.entity.paperplane.EntityPaperPlane;
import net.minecraft.client.render.renderer.GLRenderer;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/// Renders the big paper plane: the same plane model, bigger, with its own
/// renderer so the size does not depend on the base plane renderer.
public class BigPaperPlaneRenderer extends EntityRendererDefault<EntityBigPaperPlane> {

	@Override
	protected void loadTexture(EntityBigPaperPlane entity) {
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
	protected StaticEntityModel getModel(EntityBigPaperPlane entity, float partialTick) {
		return this.getModel("main");
	}

	@Override
	protected void applyTransform(EntityBigPaperPlane entity, double x, double y, double z, float yaw, float partialTick) {
		// Same orientation rules as the normal plane (the default transform),
		// only bigger.
		GLRenderer.modelM4f().translate((float) x, (float) y, (float) z);
		GLRenderer.modelM4f().rotateY(org.joml.Math.toRadians(-yaw));
		GLRenderer.modelM4f().rotateX(org.joml.Math.toRadians(-entity.getRenderPitchDegrees(partialTick)));
		GLRenderer.modelM4f().scale(0.1625F, 0.1625F, -0.1625F);
	}
}

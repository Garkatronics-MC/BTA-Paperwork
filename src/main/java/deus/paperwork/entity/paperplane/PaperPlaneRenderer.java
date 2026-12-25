package deus.paperwork.entity.paperplane;

import deus.paperwork.entity.base.EntityRendererDefault;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.Tessellator;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.lwjgl.opengl.GL11;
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
}



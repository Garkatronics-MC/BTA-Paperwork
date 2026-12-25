package deus.paperwork.entity.donut;

import deus.paperwork.entity.base.EntityRendererDefault;
import org.useless.dragonfly.models.entity.StaticEntityModel;

public class EntityDonutRenderer extends EntityRendererDefault<EntityDonut> {


	@Override
	protected void loadTexture(EntityDonut entity) {
		this.bindTexture(entity.getEntityTexture());
	}

	@Override
	protected StaticEntityModel getModel(EntityDonut entity, float partialTick) {
		return this.getModel("main");
	}
}

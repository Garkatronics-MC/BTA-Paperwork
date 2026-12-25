package deus.paperwork.entity.office_chair;

import deus.paperwork.entity.base.EntityRendererDefault;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/// Draws the office chair with the model of models.json and the chair texture.
public class EntityOfficeChairRenderer extends EntityRendererDefault<EntityOfficeChair> {

	private static final String TEXTURE = "/assets/paperwork/textures/entity/office_chair/office_chair.png";


	@Override
	protected void loadTexture(EntityOfficeChair entity) {
		this.bindTexture(TEXTURE);
	}

	@Override
	protected StaticEntityModel getModel(EntityOfficeChair entity, float partialTick) {
		return this.getModel("main");
	}
}

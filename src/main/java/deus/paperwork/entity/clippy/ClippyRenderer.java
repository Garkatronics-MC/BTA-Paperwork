package deus.paperwork.entity.clippy;

import deus.paperwork.entity.base.EntityRendererDefault;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/// Draws Clippy: a flat sprite plane with the normal texture while standing
/// and the sitting texture when it sits.
public class ClippyRenderer extends EntityRendererDefault<MobClippy> {

	private static final String TEXTURE_STANDING = "/assets/paperwork/textures/entity/clippy/clippy.png";
	private static final String TEXTURE_SITTING = "/assets/paperwork/textures/entity/clippy/sit_clippy.png";

	@Override
	protected void loadTexture(MobClippy entity) {
		this.bindTexture(entity.isSitting() ? TEXTURE_SITTING : TEXTURE_STANDING);
	}

	@Override
	protected StaticEntityModel getModel(MobClippy entity, float partialTick) {
		return this.getModel("main");
	}
}

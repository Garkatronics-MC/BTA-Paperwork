package deus.paperwork.entity.pigeon;

import deus.paperwork.Paperwork;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

@Environment(EnvType.CLIENT)
public class MobPigeonRenderer extends MobRenderer<MobPigeon> {

	public MobPigeonRenderer() {
		super(0.2f);
	}


	@Override
	protected @Nullable StaticEntityModel getAndSetupModelForLayer(@NotNull MobPigeon entity, float brightness, float partialTick, int layer) {
		StaticEntityModel model = this.getModel("main");
		this.bindTexture(entity.getEntityTexture());

		model.resetBones();
		float limbSwing = this.getLimbSwing(entity, partialTick);
		float limbYaw = this.getLimbYaw(entity, partialTick);
		float limbPitch = this.getLimbPitch(entity, partialTick);

		BoneTransform leg0 = model.getTransform("left_leg");
		BoneTransform leg1 = model.getTransform("right_leg");

		if (leg0 != null) {
			leg0.rotX = (double)(MathHelper.cos(limbSwing * 0.6662F) * 1.4F * limbYaw);
		}
		if (leg1 != null) {
			leg1.rotX = (double)(MathHelper.cos(limbSwing * 0.6662F + (float)Math.PI) * 1.4F * limbYaw);
		}

		applyWingFlap(model, limbPitch);

		return model;
	}

	/// The pigeon's wings are modelled swept back (rest rotation on the wing
	/// bones), so a flap turns them around X (up and down) around their rest
	/// pose instead of copying the chicken's Z-axis flap, which would only spin
	/// the swept wings around their own axis.
	static void applyWingFlap(StaticEntityModel model, float limbPitch) {
		BoneTransform wing0 = model.getTransform("left_swing");
		BoneTransform wing1 = model.getTransform("left_swing2");
		if (wing0 != null) {
			wing0.rotX += limbPitch;
		}
		if (wing1 != null) {
			wing1.rotX += limbPitch;
		}
	}

	protected float getLimbPitch(@NotNull MobPigeon entity, float partialTick) {
		float flap = MathHelper.lerp(entity.oFlap, entity.flap, partialTick);
		float flapSpeed = MathHelper.lerp(entity.oFlapSpeed, entity.flapSpeed, partialTick);
		return (MathHelper.sin(flap) + 1.0F) * flapSpeed;
	}
}

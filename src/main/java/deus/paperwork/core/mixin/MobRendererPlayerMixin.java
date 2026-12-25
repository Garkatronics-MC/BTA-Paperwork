package deus.paperwork.core.mixin;

import deus.paperwork.entity.big_paperplane.EntityBigPaperPlane;
import deus.paperwork.entity.motion.CarriedEntity;
import deus.paperwork.item.paperplane.ItemPaperPlane;
import net.minecraft.client.Minecraft;

import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.Lighting;
import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.MathHelper;
import org.joml.Matrix4f;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MobRendererPlayer.class, remap = false)
public class MobRendererPlayerMixin {

	@Inject(
		method = "preRenderTransform(Lnet/minecraft/core/entity/player/Player;DDDFF)V",
		at = @At("RETURN"),
		remap = false
	)
	private void paperwork$tiltWithBigPaperPlane(Player player, double x, double y, double z,
	                                             float yaw, float partialTick, CallbackInfo ci) {
		if (!(player.vehicle instanceof EntityBigPaperPlane plane)) {
			return;
		}
		Matrix4f model = GLRenderer.modelM4f();
		float tx = model.m30();
		float ty = model.m31();
		float tz = model.m32();
		Matrix4f local = new Matrix4f(model).setTranslation(0.0F, 0.0F, 0.0F);

		float planeYaw = (float) Math.toRadians(-plane.yRot);
		float planePitch = (float) Math.toRadians(-plane.getRenderPitchDegrees(partialTick));
		// Rotate the whole rider model around the plane's lateral axis: RY(yaw) * RX(pitch) * RY(-yaw).
		Matrix4f tilted = new Matrix4f()
			.rotateY(planeYaw)
			.rotateX(planePitch)
			.rotateY(-planeYaw)
			.mul(local);
		tilted.setTranslation(tx, ty, tz);
		model.set(tilted);
	}

	@Redirect(
		method = "drawFirstPersonHand",
		at = @At(value = "INVOKE", target = "Lorg/useless/dragonfly/models/entity/StaticEntityModel;resetBones()V"),
		remap = false
	)
	private void paperwork$poseFirstPersonHand(StaticEntityModel model) {
		model.resetBones();
		Minecraft mc = Minecraft.getMinecraft();
		Player player = mc == null ? null : mc.thePlayer;
		if (player == null) {
			return;
		}
		ItemStack held = player.getHeldItem();
		if (held == null || !(held.getItem() instanceof ItemPaperPlane)) {
			return;
		}
		float swing = player.getSwingProgress(mc.timer.partialTicks);
		float snap = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) java.lang.Math.PI);
		double raise = java.lang.Math.toRadians(60.0D + 20.0D * snap);
		BoneTransform right = model.getTransform("rightArm");
		if (right != null) {
			right.rotZ = raise;
		}
		BoneTransform left = model.getTransform("leftArm");
		if (left != null) {
			left.rotZ = -raise;
		}
	}

	@Inject(
		method = "setupAnimations(Lnet/minecraft/core/entity/player/Player;Lorg/useless/dragonfly/models/entity/StaticEntityModel;FI)Lorg/useless/dragonfly/models/entity/StaticEntityModel;",
		at = @At("RETURN"),
		remap = false
	)
	private void paperwork$posePaperPlaneArm(Player player, StaticEntityModel model, float partialTick, int layer,
	                                         CallbackInfoReturnable<StaticEntityModel> cir) {
		StaticEntityModel posed = cir.getReturnValue();
		if (posed == null) {
			return;
		}
		ItemStack held = player.getHeldItem();
		if (held == null || !(held.getItem() instanceof ItemPaperPlane)) {
			return;
		}
		BoneTransform arm = posed.getTransform(player.isLeftHanded() ? "leftArm" : "rightArm");
		if (arm == null) {
			return;
		}
		float swing = player.getSwingProgress(partialTick);
		float snap = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) java.lang.Math.PI);
		// Arm held high while idle, then swings forward/down like a throw on use.
		arm.rotX = java.lang.Math.toRadians(-125.0D) + java.lang.Math.toRadians(55.0D) * snap;
	}

	@Inject(method = "drawHeldObject", at = @At("HEAD"), remap = false)
	public void test(Player player, float partialTick, CallbackInfo ci) {
		Object held = player.getHeldObject();

		if (held instanceof CarriedEntity carriedBlock) {

			TessellatorGeneral tessellator = GLRenderer.getTessellator();
			tessellator.setTranslation(0.0, 0.0, 0.0);

			Minecraft mc = Minecraft.getMinecraft();
			TextureRegistry.worldAtlas.bind();
			Lighting.disable();
			GL11.glPushMatrix();
			GL11.glBlendFunc(770, 771);
			GL11.glEnable(3042);
			GL11.glDisable(2884);
			if (mc.isFullbrightEnabled()) {
				GL11.glShadeModel(7425);
			} else {
				GL11.glShadeModel(7424);
			}

			GL11.glScalef(0.55F, -0.55F, 0.55F);
			GL11.glTranslatef(carriedBlock.getOffsetX(), carriedBlock.getOffsetY(), carriedBlock.getOffsetZ());

			Entity carried = carriedBlock.getCarried();
			if (carried != null) {
				EntityRendererDispatcher.instance.getRenderer(carried)
					.render(tessellator, carriedBlock.getCarried(), 0.0, 0.0, 0.0, 0.0f, partialTick);
			}

			GL11.glPopMatrix();
			GL11.glEnable(2896);
			GL11.glEnable(16384);
			GL11.glEnable(16385);
			GL11.glEnable(2903);
		}
	}


}

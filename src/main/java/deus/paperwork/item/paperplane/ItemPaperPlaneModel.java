package deus.paperwork.item.paperplane;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.ItemRenderer;
import net.minecraft.client.render.PlayerSkinParser;
import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.CompareFunc;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.Shaders;
import net.minecraft.client.render.renderer.State;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemPaintBrush;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DyeColor;
import net.minecraft.core.util.helper.MathHelper;
import org.joml.Matrix4f;
import org.joml.Math;
import org.useless.dragonfly.DisplayPos;

/// Item model for the small paper plane: the plane is held raised while
/// idle (with a visible first-person hand), and the use animation thrusts it
/// forward like a throw. Colour variants are painted with a paintbrush.
@Environment(EnvType.CLIENT)
public class ItemPaperPlaneModel extends ItemModelStandard {

	public static IconCoordinate emptyIcon = TextureRegistry.getTexture("paperwork:item/paperplane/paperplane");
	public static IconCoordinate[] paintbrushIcons = new IconCoordinate[16];

	static {
		for (DyeColor color : DyeColor.itemOrderedColors()) {
			paintbrushIcons[color.itemMeta] = TextureRegistry.getTexture("paperwork:item/paperplane/" + color.colorID);
		}
	}

	public ItemPaperPlaneModel(Item item) {
		super(item);
	}

	public ItemPaperPlaneModel(Item item, String namespace) {
		super(item, namespace);
	}

	@Override
	public IconCoordinate getIcon(Entity entity, ItemStack itemStack) {
		DyeColor color = ItemPaintBrush.getColor(itemStack);
		return color == null ? emptyIcon : paintbrushIcons[color.itemMeta];
	}

	@Override
	public void renderFirstPerson(TessellatorGeneral tessellator, ItemRenderer itemRenderer, Player player,
	                              ItemStack stack, byte light, float partialTick) {
		GLRenderer.pushFrame();
		float equip = 1.0F - itemRenderer.getEquippedProgress(partialTick);
		float swing = player.getSwingProgress(partialTick);
		// Fast out-and-back thrust for the throw; peak around a quarter of the swing.
		float snap = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) java.lang.Math.PI);
		float swirl = MathHelper.sin(swing * swing * (float) java.lang.Math.PI);
		float arc = MathHelper.sin(swing * (float) java.lang.Math.PI);

		// The held-item path does not draw an arm in BTA; draw the raised hand behind the item.
		renderFirstPersonHand(tessellator, player, light, equip, snap, arc);

		GLRenderer.setShader(Shaders.ITEM);
		GLRenderer.enableState(State.BLEND);
		GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
		GLRenderer.enableState(State.CULL_FACE);
		Matrix4f model = GLRenderer.modelM4f();

		if (player.isLeftHanded()) {
			model.translate(snap * 0.16F, arc * 0.08F, -snap * 0.32F);
			model.translate(-0.42F, -0.10F - equip * 0.6F, -0.725F);
			model.scale(-1.0F, 1.0F, 1.0F);
			model.rotateY(Math.toRadians(45.0F));
			model.rotateY(-Math.toRadians(swirl * 20.0F));
			model.rotateZ(-Math.toRadians(snap * 25.0F));
			model.rotateX(-Math.toRadians(snap * 80.0F));
			model.rotateY(Math.toRadians(-45.0F));
			model.scale(-1.0F, 1.0F, 1.0F);
			model.scale(0.55F, 0.55F, 0.55F);
			this.render(tessellator, player, stack, DisplayPos.FIRST_PERSON_LEFT_HAND, true, 1, light, partialTick, true);
		} else {
			model.translate(-snap * 0.16F, arc * 0.08F, -snap * 0.32F);
			model.translate(0.42F, -0.10F - equip * 0.6F, -0.725F);
			model.rotateY(Math.toRadians(45.0F));
			model.rotateY(-Math.toRadians(swirl * 20.0F));
			model.rotateZ(-Math.toRadians(snap * 25.0F));
			model.rotateX(-Math.toRadians(snap * 80.0F));
			model.rotateY(Math.toRadians(-45.0F));
			model.scale(0.55F, 0.55F, 0.55F);
			this.render(tessellator, player, stack, DisplayPos.FIRST_PERSON_RIGHT_HAND, true, 1, light, partialTick, false);
		}

		GLRenderer.popFrame();
	}

	/// Mirrors ItemRenderer's empty-hand first-person arm setup, raised to meet
	/// the plane's held position and using the same throw translation.
	private void renderFirstPersonHand(TessellatorGeneral tessellator, Player player, byte light,
	                                   float equip, float snap, float arc) {
		Minecraft mc = Minecraft.getMinecraft();
		GLRenderer.pushFrame();
		GLRenderer.setShader(Shaders.ENTITY);
		GLRenderer.enableState(State.BLEND);
		GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
		GLRenderer.enableState(State.DEPTH_TEST);
		GLRenderer.setDepthFunc(CompareFunc.LESS);
		GLRenderer.enableState(State.CULL_FACE);
		GLRenderer.setLightmapCoord1i(light);
		GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		mc.textureManager.bindDownloadableTexture(player.skinURL, player.getEntityTexture(),
			player.slimModel ? PlayerSkinParser.instanceAlex : PlayerSkinParser.instanceSteve);

		Matrix4f model = GLRenderer.modelM4f();
		boolean left = player.isLeftHanded();
		if (left) {
			model.scale(-1.0F, 1.0F, 1.0F);
		}
		// Same translation animation as the plane item so hand and plane move together.
		model.translate(-snap * 0.16F, arc * 0.08F, -snap * 0.32F);
		// Slightly raised hand position (default empty-hand base is 0.64, -0.6, -0.72);
		// the arm bone rotation lifts the hand without bringing the whole arm on screen.
		model.translate(0.69F, -0.45F - equip * 0.6F, -0.72F);
		model.rotateY(Math.toRadians(45.0F));
		model.translate(-1.0F, 3.6F, 3.5F);
		model.rotateZ(Math.toRadians(120.0F));
		model.rotateX(Math.toRadians(200.0F));
		model.rotateY(Math.toRadians(-135.0F));
		model.translate(5.6F, 0.0F, 0.0F);
		if (left) {
			model.scale(-1.0F, 1.0F, 1.0F);
		}
		model.scale(0.0625F, 0.0625F, -0.0625F);
		model.translate(0.0F, 16.0F, 0.0F);
		model.rotateX(Math.toRadians(180.0F));
		model.translate(0.0F, -16.0F, 0.0F);
		model.translate(0.0F, 8.0F, 0.0F);

		MobRendererPlayer renderer = (MobRendererPlayer) EntityRendererDispatcher.instance.getRenderer(player);
		renderer.drawFirstPersonHand(tessellator, player, left);
		GLRenderer.popFrame();
	}
}

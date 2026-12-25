package deus.paperwork.item.paperplane;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.ItemRenderer;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.renderer.BlendFactor;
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
/// idle, and the use animation thrusts it forward like a throw.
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
		GLRenderer.setShader(Shaders.ITEM);
		GLRenderer.enableState(State.BLEND);
		GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
		GLRenderer.enableState(State.CULL_FACE);

		float swing = player.getSwingProgress(partialTick);
		// Fast out-and-back thrust for the throw; peak around a quarter of the swing.
		float snap = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) java.lang.Math.PI);
		float swirl = MathHelper.sin(swing * swing * (float) java.lang.Math.PI);
		float arc = MathHelper.sin(swing * (float) java.lang.Math.PI);
		float equip = 1.0F - itemRenderer.getEquippedProgress(partialTick);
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
			this.render(tessellator, player, stack, DisplayPos.FIRST_PERSON_LEFT_HAND, true, 1, light, partialTick, true);
		} else {
			model.translate(-snap * 0.16F, arc * 0.08F, -snap * 0.32F);
			model.translate(0.42F, -0.10F - equip * 0.6F, -0.725F);
			model.rotateY(Math.toRadians(45.0F));
			model.rotateY(-Math.toRadians(swirl * 20.0F));
			model.rotateZ(-Math.toRadians(snap * 25.0F));
			model.rotateX(-Math.toRadians(snap * 80.0F));
			model.rotateY(Math.toRadians(-45.0F));
			this.render(tessellator, player, stack, DisplayPos.FIRST_PERSON_RIGHT_HAND, true, 1, light, partialTick, false);
		}

		GLRenderer.popFrame();
	}
}

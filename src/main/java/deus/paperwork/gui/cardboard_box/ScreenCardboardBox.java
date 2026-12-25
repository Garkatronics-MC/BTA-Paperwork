package deus.paperwork.gui.cardboard_box;

import deus.paperwork.entity.cardboard_box.BoxSize;
import net.minecraft.client.gui.container.ScreenContainerAbstract;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.container.ContainerInventory;
import org.lwjgl.opengl.GL11;

/// The screen of a cardboard box: the background depends on the box size,
/// and a locked box (it holds a captured block or mob) shows the locked
/// container background instead of the item slots.
public class ScreenCardboardBox extends ScreenContainerAbstract {

	private final Container boxContainer;
	private final BoxSize boxSize;
	private final boolean locked;

	public ScreenCardboardBox(ContainerInventory inventory, Container boxContainer, BoxSize boxSize, boolean locked) {
		super(new MenuCardboardBox(inventory, boxContainer, boxSize, locked));
		this.boxContainer = boxContainer;
		this.boxSize = boxSize;
		this.locked = locked;
		this.xSize = 176;
		this.ySize = 226;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks) {
		if (!locked) {
			String background = switch (boxSize) {
				case SMALL -> "/assets/paperwork/textures/gui/container/cardboard_box/container0.png";
				case MEDIUM -> "/assets/paperwork/textures/gui/container/cardboard_box/container1.png";
				case LARGE -> "/assets/paperwork/textures/gui/container/cardboard_box/container2.png";
				case REGULAR -> "/assets/paperwork/textures/gui/container/cardboard_box/container3.png";
			};
			this.mc.textureManager.loadTexture(background).bind();
		} else {
			this.mc.textureManager.loadTexture("/assets/paperwork/textures/gui/container/cardboard_box/mob_container.png").bind();
		}

		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		int xGui = (this.width - this.xSize) / 2;
		int yGui = (this.height - this.ySize) / 2;
		this.drawTexturedModalRect(xGui, yGui, 0, 0, this.xSize, this.ySize);

		if (!locked) {
			int numberOfRows = boxContainer.getContainerSize() / 9;
			for (int row = 0; row < numberOfRows; row++) {
				for (int col = 0; col < 9; col++) {
					int xSlot = xGui + 7 + col * 18;
					int ySlot = yGui + 17 + row * 18;
					drawGuiIcon(xSlot, ySlot, 18, 18, TextureRegistry.getTexture("paperwork:gui/sprites/cardboard_slot"));
				}
			}
		}
	}
}

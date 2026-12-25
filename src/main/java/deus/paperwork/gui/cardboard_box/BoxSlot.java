package deus.paperwork.gui.cardboard_box;

import deus.paperwork.entity.cardboard_box.BoxSize;
import deus.paperwork.item.ItemCardboardBox;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.slot.Slot;

/// A slot of the cardboard box screen: locked boxes take nothing, and a box
/// item can only go into a strictly larger box (never into a box of the same
/// size or smaller, so boxes cannot nest forever).
public class BoxSlot extends Slot {

	private final BoxSize boxSize;
	private final boolean locked;

	public BoxSlot(Container container, BoxSize boxSize, boolean locked, int index, int x, int y) {
		super(container, index, x, y);
		this.boxSize = boxSize;
		this.locked = locked;
	}

	@Override
	public boolean mayPlace(ItemStack itemstack) {
		if (itemstack == null || itemstack.stackSize <= 0 || locked) {
			return false;
		}
		if (itemstack.getItem() instanceof ItemCardboardBox itemBox) {
			return itemBox.getBoxSize().ordinal() < boxSize.ordinal();
		}
		return true;
	}
}

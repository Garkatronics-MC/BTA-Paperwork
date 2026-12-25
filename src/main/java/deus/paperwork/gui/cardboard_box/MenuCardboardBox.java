package deus.paperwork.gui.cardboard_box;

import deus.paperwork.entity.cardboard_box.BoxSize;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.InventoryAction;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.menu.MenuAbstract;
import net.minecraft.core.player.inventory.slot.Slot;
import org.jetbrains.annotations.NotNull;

/// The menu of a cardboard box: the box slots (one row per 9 slots of its
/// size) and the player inventory below. A locked box has no item slots.
public class MenuCardboardBox extends MenuAbstract {

	private final Container boxContainer;
	private final int numberOfRows;
	private final int numberOfSlots = 9;

	public MenuCardboardBox(Container playerContainer, Container boxContainer, BoxSize boxSize, boolean locked) {
		this.boxContainer = boxContainer;
		this.numberOfRows = boxContainer.getContainerSize() / 9;

		if (locked) {
			return;
		}

		int i = (this.numberOfRows - 4) * 18;

		for (int row = 0; row < this.numberOfRows; ++row) {
			for (int col = 0; col < numberOfSlots; ++col) {
				this.addSlot(new BoxSlot(boxContainer, boxSize, false, col + row * 9, 8 + col * 18, 18 + row * 18));
			}
		}

		for (int row = 0; row < 3; ++row) {
			for (int col = 0; col < 9; ++col) {
				this.addSlot(new Slot(playerContainer, col + row * 9 + 9, 8 + col * 18, 103 + row * 18 + i));
			}
		}

		for (int col = 0; col < 9; ++col) {
			this.addSlot(new Slot(playerContainer, col, 8 + col * 18, 161 + i));
		}
	}

	@Override
	public IntList getMoveSlots(@NotNull InventoryAction inventoryAction, @NotNull Slot slot, int i, Player player) {
		int chestSize = this.numberOfRows * 9;
		if (slot.index >= 0 && slot.index < chestSize) {
			return this.getSlots(0, chestSize, false);
		}
		if (inventoryAction == InventoryAction.MOVE_ALL) {
			if (slot.index >= chestSize && slot.index < chestSize + 27) {
				return this.getSlots(chestSize, 27, false);
			}
			if (slot.index >= chestSize + 27 && slot.index < chestSize + 36) {
				return this.getSlots(chestSize + 27, 9, false);
			}
		} else if (slot.index >= chestSize && slot.index < chestSize + 36) {
			return this.getSlots(chestSize, 36, false);
		}
		return null;
	}

	@Override
	public IntList getTargetSlots(@NotNull InventoryAction inventoryAction, @NotNull Slot slot, int i, Player player) {
		int chestSize = this.numberOfRows * 9;
		return slot.index < chestSize ? this.getSlots(chestSize, 36, true) : this.getSlots(0, chestSize, false);
	}

	@Override
	public boolean stillValid(Player entityplayer) {
		return this.boxContainer.stillValid(entityplayer);
	}
}

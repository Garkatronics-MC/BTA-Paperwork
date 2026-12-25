package deus.paperwork.entity.employee.inventory;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/// The adapter of {@link ItemStore} over any {@link Container}: the slots of
/// the employee, a chest, a test container.
final class ContainerItemStore implements ItemStore {

	private final Container container;

	ContainerItemStore(Container container) {
		this.container = container;
	}

	@Override
	public int count(Predicate<ItemStack> kind) {
		int total = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (stack != null && stack.stackSize > 0 && kind.test(stack)) {
				total += stack.stackSize;
			}
		}
		return total;
	}

	@Override
	public @Nullable ItemStack find(Predicate<ItemStack> kind) {
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (stack != null && stack.stackSize > 0 && kind.test(stack)) {
				return stack;
			}
		}
		return null;
	}

	@Override
	public @Nullable ItemStack take(Predicate<ItemStack> kind, int max) {
		if (max <= 0) {
			return null;
		}
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (stack == null || stack.stackSize <= 0 || !kind.test(stack)) {
				continue;
			}
			int taken = Math.min(max, stack.stackSize);
			ItemStack part = stack.copy();
			part.stackSize = taken;
			stack.stackSize -= taken;
			if (stack.stackSize <= 0) {
				container.setItem(i, null);
			}
			return part;
		}
		return null;
	}

	@Override
	public int insertInEmptySlot(ItemStack stack) {
		for (int i = 0; i < container.getContainerSize(); i++) {
			if (container.getItem(i) == null) {
				ItemStack copy = stack.copy();
				copy.stackSize = 1;
				container.setItem(i, copy);
				return i;
			}
		}
		return -1;
	}

	@Override
	public int insert(ItemStack stack) {
		int original = stack.stackSize;
		// Merge into existing stacks first.
		for (int i = 0; i < container.getContainerSize() && stack.stackSize > 0; i++) {
			ItemStack existing = container.getItem(i);
			if (existing != null && existing.canStackWith(stack)) {
				int transfer = Math.min(stack.stackSize, existing.getMaxStackSize() - existing.stackSize);
				if (transfer <= 0) {
					continue;
				}
				transfer = Math.min(transfer, stack.getMaxStackSize());
				existing.stackSize += transfer;
				stack.stackSize -= transfer;
			}
		}
		// Then fill empty slots.
		for (int i = 0; i < container.getContainerSize() && stack.stackSize > 0; i++) {
			if (container.getItem(i) != null) {
				continue;
			}
			int transfer = Math.min(stack.stackSize, stack.getMaxStackSize());
			ItemStack copy = stack.copy();
			copy.stackSize = transfer;
			container.setItem(i, copy);
			stack.stackSize -= transfer;
		}
		return original - stack.stackSize;
	}
}

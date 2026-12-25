package deus.paperwork.entity.employee.inventory;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.player.inventory.container.Container;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/// A place that holds item stacks, seen only as "count, take and insert an
/// item kind".
///
/// Every caller that needs to count, take or put items goes through this
/// interface, so the slot scanning and the stack splitting rules live in one
/// adapter ({@link ContainerItemStore}) instead of being rewritten per need.
/// The employee's slots and a chest are both {@link Container}s, so the same
/// adapter serves both.
public interface ItemStore {

	/// How many items of the given kind are in the store (sum of the stacks).
	int count(Predicate<ItemStack> kind);

	/// The first stack of the given kind, or null. The stack is live: it
	/// belongs to the store.
	@Nullable ItemStack find(Predicate<ItemStack> kind);

	/// Removes up to {@code max} items of the given kind from the first
	/// matching stack and returns them as a new stack, or null when there is
	/// none. Never more than one stack's worth is taken.
	@Nullable ItemStack take(Predicate<ItemStack> kind, int max);

	/// Puts as much of {@code stack} as fits into the store, merging into
	/// existing stacks first and then into empty slots. The stack is mutated:
	/// its size is reduced by what was inserted. Returns how many were
	/// inserted.
	int insert(ItemStack stack);

	/// Moves up to {@code max} items of a kind from one store to another.
	/// Returns how many were moved; whatever does not fit stays in the source.
	static int transfer(ItemStore from, ItemStore to, Predicate<ItemStack> kind, int max) {
		ItemStack part = from.take(kind, max);
		if (part == null) {
			return 0;
		}
		int moved = to.insert(part);
		if (part.stackSize > 0) {
			from.insert(part);
		}
		return moved;
	}

	/// Puts a fresh single copy of {``stack``} into the first empty slot.
	/// Returns the slot index, or -1 when the store is full.
	int insertInEmptySlot(ItemStack stack);

	/// The store over any inventory container.
	static ItemStore of(Container container) {
		return new ContainerItemStore(container);
	}
}

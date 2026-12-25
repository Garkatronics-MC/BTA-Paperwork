package deus.paperwork.entity.employee.inventory;

import deus.paperwork.entity.base.ContainerMob;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ItemStoreTest {

	private static final Predicate<ItemStack> COAL = stack -> stack.getItem() == Items.COAL;
	private static final Predicate<ItemStack> IRON = stack -> stack.getItem() == Items.INGOT_IRON;
	private static final Predicate<ItemStack> ANY = stack -> true;

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	private static ContainerMob container(int size) {
		return new ContainerMob("test", size);
	}

	@Test
	void countsTheItemsOfAKindAcrossSlots() {
		ContainerMob chest = container(9);
		chest.setItem(0, new ItemStack(Items.COAL, 5));
		chest.setItem(4, new ItemStack(Items.INGOT_IRON, 3));
		chest.setItem(7, new ItemStack(Items.COAL, 12));

		ItemStore store = ItemStore.of(chest);

		assertEquals(17, store.count(COAL));
		assertEquals(3, store.count(IRON));
		assertEquals(20, store.count(ANY));
	}

	@Test
	void takeRemovesUpToTheLimitFromTheFirstMatchingStack() {
		ContainerMob employee = container(9);
		employee.setItem(1, new ItemStack(Items.COAL, 10));

		ItemStore store = ItemStore.of(employee);
		ItemStack taken = store.take(COAL, 4);

		assertEquals(4, taken.stackSize);
		assertEquals(6, employee.getItem(1).stackSize);
		assertEquals(6, store.count(COAL));
	}

	@Test
	void takingTheWholeStackEmptiesTheSlot() {
		ContainerMob employee = container(9);
		employee.setItem(0, new ItemStack(Items.INGOT_IRON, 2));

		ItemStack taken = ItemStore.of(employee).take(IRON, 64);

		assertEquals(2, taken.stackSize);
		assertNull(employee.getItem(0));
	}

	@Test
	void takeReturnsNullWhenThereIsNothingOfThatKind() {
		assertNull(ItemStore.of(container(9)).take(COAL, 1));
	}

	@Test
	void insertMergesIntoExistingStacksThenFillsEmptySlots() {
		ContainerMob chest = container(2);
		chest.setItem(0, new ItemStack(Items.COAL, 60));
		ItemStack incoming = new ItemStack(Items.COAL, 10);

		int inserted = ItemStore.of(chest).insert(incoming);

		assertEquals(10, inserted);
		assertEquals(0, incoming.stackSize);
		assertEquals(64, chest.getItem(0).stackSize, "merged up to the max stack size");
		assertEquals(6, chest.getItem(1).stackSize, "overflow went to the empty slot");
	}

	@Test
	void insertLeavesTheOverflowInTheGivenStackWhenFull() {
		ContainerMob employee = container(1);
		employee.setItem(0, new ItemStack(Items.INGOT_IRON, 64));
		ItemStack incoming = new ItemStack(Items.INGOT_IRON, 10);

		int inserted = ItemStore.of(employee).insert(incoming);

		assertEquals(0, inserted);
		assertEquals(10, incoming.stackSize);
	}

	@Test
	void anEmployeeAndAChestShareTheSameRules() {
		ContainerMob employeeSlots = container(9);
		ContainerMob chest = container(27);
		ItemStack raw = new ItemStack(Items.INGOT_IRON, 8);
		ItemStore.of(chest).insert(raw);

		ItemStack moved = ItemStore.of(chest).take(IRON, 8);
		int inserted = ItemStore.of(employeeSlots).insert(moved);

		assertEquals(8, inserted);
		assertEquals(0, ItemStore.of(chest).count(IRON));
		assertEquals(8, ItemStore.of(employeeSlots).count(IRON));
	}
	private static final Predicate<ItemStack> SEEDS = stack -> stack.getItem() == Items.SEEDS_WHEAT;

	private static TileEntityChest chestWith(ItemStack stack) {
		TileEntityChest chest = new TileEntityChest();
		chest.setItem(0, stack);
		return chest;
	}

	@Test
	void transferMovesSeedsFromAChestToTheEmployeeAndKeepsTheRest() {
		ContainerMob employee = container(9);
		TileEntityChest chest = chestWith(new ItemStack(Items.SEEDS_WHEAT, 30));

		int moved = ItemStore.transfer(ItemStore.of(chest), ItemStore.of(employee), SEEDS, 16);

		assertEquals(16, moved);
		assertEquals(16, ItemStore.of(employee).count(SEEDS));
		assertEquals(14, chest.getItem(0).stackSize);
	}

	@Test
	void transferLeavesTheChestUntouchedWhenTheEmployeeIsFull() {
		ContainerMob employee = container(1);
		ItemStore.of(employee).insert(new ItemStack(Items.WHEAT, 64));
		TileEntityChest chest = chestWith(new ItemStack(Items.SEEDS_WHEAT, 30));

		int moved = ItemStore.transfer(ItemStore.of(chest), ItemStore.of(employee), SEEDS, 16);

		assertEquals(0, moved);
		assertEquals(30, chest.getItem(0).stackSize);
	}

	@Test
	void transferOfAKindTheChestDoesNotHaveMovesNothing() {
		ContainerMob employee = container(9);
		TileEntityChest chest = chestWith(new ItemStack(Items.WHEAT, 30));

		assertEquals(0, ItemStore.transfer(ItemStore.of(chest), ItemStore.of(employee), SEEDS, 16));
	}
	@Test
	void arrowsAndWheatAreCountedAndTakenByKind() {
		ContainerMob employee = container(9);
		employee.setItem(2, new ItemStack(Items.AMMO_ARROW, 7));
		employee.setItem(5, new ItemStack(Items.WHEAT, 12));

		ItemStore store = ItemStore.of(employee);

		assertEquals(7, store.count(s -> s.getItem() == Items.AMMO_ARROW));
		assertEquals(12, store.count(s -> s.getItem() == Items.WHEAT));
		assertEquals(1, store.take(s -> s.getItem() == Items.AMMO_ARROW, 1).stackSize);
		assertEquals(6, store.count(s -> s.getItem() == Items.AMMO_ARROW));
		assertEquals(12, store.take(s -> s.getItem() == Items.WHEAT, 64).stackSize);
		assertEquals(0, store.count(s -> s.getItem() == Items.WHEAT));
	}

	@Test
	void insertInEmptySlotReturnsTheSlotOrMinusOne() {
		ContainerMob employee = container(2);
		ItemStore store = ItemStore.of(employee);

		assertEquals(0, store.insertInEmptySlot(new ItemStack(Items.TOOL_BOW, 1)));
		assertEquals(1, store.insertInEmptySlot(new ItemStack(Items.TOOL_SWORD_IRON, 1)));
		assertEquals(-1, store.insertInEmptySlot(new ItemStack(Items.COAL, 4)));
		assertEquals(1, employee.getItem(0).stackSize, "a fresh slot holds a single copy");
	}

}

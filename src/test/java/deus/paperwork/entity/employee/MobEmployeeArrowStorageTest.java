package deus.paperwork.entity.employee;

import deus.paperwork.entity.base.ContainerMob;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// Handing arrows to a guard must store the whole stack, not one arrow per
/// right-click. The guard had a bow and seven arrows, fired seven shots and
/// fell back to melee; a player who gives a stack expects the stack.
class MobEmployeeArrowStorageTest {

	@BeforeAll
	static void initItems() {
		Items.init();
	}

	@Test
	@DisplayName("un stack de flechas entra entero, no de una en una")
	void aStackOfArrowsIsStoredAsAStack() {
		ContainerMob inventory = new ContainerMob("test_inventory", MobEmployee.INVENTORY_SIZE);
		ItemStack held = new ItemStack(Items.AMMO_ARROW, 64);

		int stored = MobEmployee.storeArrows(inventory, held);

		assertEquals(64, stored);
		assertEquals(64, totalArrows(inventory));
		assertEquals(64, held.stackSize, "the caller consumes the stored amount afterwards");
	}

	@Test
	@DisplayName("las flechas se apilan en un stack existente")
	void arrowsMergeIntoExistingStacks() {
		ContainerMob inventory = new ContainerMob("test_inventory", MobEmployee.INVENTORY_SIZE);
		inventory.setItem(0, new ItemStack(Items.AMMO_ARROW, 10));
		ItemStack held = new ItemStack(Items.AMMO_ARROW, 5);

		int stored = MobEmployee.storeArrows(inventory, held);

		assertEquals(5, stored);
		assertEquals(15, inventory.getItem(0).stackSize);
	}

	@Test
	@DisplayName("si el inventario está lleno no se guarda nada")
	void aFullInventoryStoresNothing() {
		ContainerMob inventory = new ContainerMob("test_inventory", 1);
		inventory.setItem(0, new ItemStack(Items.STICK, 1));
		ItemStack held = new ItemStack(Items.AMMO_ARROW, 5);

		assertEquals(0, MobEmployee.storeArrows(inventory, held));
		assertEquals(5, held.stackSize);
	}

	private static int totalArrows(ContainerMob inventory) {
		int total = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (stack != null && stack.getItem() == Items.AMMO_ARROW) {
				total += stack.stackSize;
			}
		}
		return total;
	}
}

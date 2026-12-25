package deus.paperwork.entity.employee.guard;

import deus.paperwork.entity.employee.EmployeeRecord;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/// The guard's weapon presentation travels through the job data bytes of the
/// synced data and its held item is the inventory stack at the weapon slot.
class GuardHeldItemTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void equippingAWeaponPublishesItAndIsHeld() {
		TestEmployee guard = new TestEmployee(new TestWorld());
		guard.setJobState(new GuardJobState());
		ItemStack bow = new ItemStack(Items.TOOL_BOW, 1);
		guard.inventory.setItem(3, bow);

		GuardJob.equipWeapon(guard, GuardWeapon.BOW, 3);

		assertEquals(EmployeeRecord.encode(GuardWeapon.BOW), guard.jobData(0));
		assertEquals((byte) 3, guard.jobData(1));
		assertEquals(bow, new GuardJob().heldItem(guard));
	}

	@Test
	void droppingEverythingClearsTheHeldWeapon() {
		TestEmployee guard = new TestEmployee(new TestWorld());
		guard.setJobState(new GuardJobState());
		guard.inventory.setItem(1, new ItemStack(Items.TOOL_SWORD_IRON, 1));
		GuardJob.equipWeapon(guard, GuardWeapon.SWORD, 1);

		new GuardJob().onInventoryCleared(guard);

		assertNull(new GuardJob().heldItem(guard));
		assertEquals(EmployeeRecord.encode(GuardWeapon.NONE), guard.jobData(0));
		assertEquals((byte) -1, guard.jobData(1));
	}

	@Test
	void loadingAStatePublishesTheSavedWeapon() {
		TestEmployee guard = new TestEmployee(new TestWorld());
		GuardJobState state = new GuardJobState();
		state.setWeapon(GuardWeapon.SWORD, 2);
		guard.setJobState(state);

		new GuardJob().onStateLoaded(guard);

		assertEquals(EmployeeRecord.encode(GuardWeapon.SWORD), guard.jobData(0));
		assertEquals((byte) 2, guard.jobData(1));
	}
}

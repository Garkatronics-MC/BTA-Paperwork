package deus.paperwork.entity.employee;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeSyncLayoutTest {

	@Test
	void slotsStartAfterTheVanillaOnesAndAreContiguous() {
		EmployeeSyncLayout layout = new EmployeeSyncLayout(9, 4);

		assertEquals(EmployeeSyncLayout.VANILLA_RESERVED, layout.jobId);
		assertEquals(layout.progress + 1, layout.inventoryStart);
		assertEquals(layout.inventoryStart + 9, layout.hairStyle);
		assertEquals(layout.hairStyle + 1, layout.armorStart);
		assertEquals(layout.armorStart + 4, layout.jobDataStart);
		assertEquals(layout.jobDataStart + EmployeeSyncLayout.JOB_DATA_SLOTS, layout.slotCount);
	}

	@Test
	void changingASizeMovesLaterSlotsWithoutTouchingEarlierOnes() {
		EmployeeSyncLayout small = new EmployeeSyncLayout(9, 4);
		EmployeeSyncLayout large = new EmployeeSyncLayout(20, 4);

		assertEquals(small.jobId, large.jobId);
		assertEquals(small.progress, large.progress);
		assertEquals(small.inventoryStart, large.inventoryStart);
		assertEquals(small.hairStyle + 11, large.hairStyle);
		assertEquals(small.armorStart + 11, large.armorStart);
		assertEquals(small.jobDataStart + 11, large.jobDataStart);
	}

	@Test
	void everySlotIsDistinct() {
		EmployeeSyncLayout layout = new EmployeeSyncLayout(9, 4);
		boolean[] used = new boolean[layout.slotCount];
		int[] slots = {
			layout.jobId, layout.isWoman, layout.alert, layout.state, layout.emotion,
			layout.progress, layout.hairStyle, layout.jobDataStart
		};
		for (int slot : slots) {
			assertTrue(slot >= EmployeeSyncLayout.VANILLA_RESERVED && slot < layout.slotCount);
			assertTrue(!used[slot], "slot " + slot + " is used twice");
			used[slot] = true;
		}
	}
}

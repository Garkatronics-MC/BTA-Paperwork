package deus.paperwork.entity.employee;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.core.clothing.HairStyle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The employee record owns what an employee remembers: its saved data is
/// round-tripped here without a world.
class EmployeeRecordTest {

	@Test
	void appearanceSurvivesSaveAndLoad() {
		EmployeeRecord saved = new EmployeeRecord(true, HairStyle.PONYTAIL);
		CompoundTag tag = new CompoundTag();
		saved.saveTo(tag);

		// The fallback is a fresh server roll; the saved record must win.
		EmployeeRecord loaded = EmployeeRecord.loadFrom(tag, new EmployeeRecord(false, HairStyle.HEAD));

		assertTrue(loaded.isWoman());
		assertEquals(HairStyle.PONYTAIL, loaded.hairStyle());
	}

	@Test
	void olderDataWithoutHairstyleLoadsWithTheDefinedFallback() {
		CompoundTag old = new CompoundTag();
		old.putBoolean(EmployeeRecord.NBT_WOMAN, true);

		EmployeeRecord loaded = EmployeeRecord.loadFrom(old, new EmployeeRecord(false, HairStyle.HEAD));

		assertTrue(loaded.isWoman());
		assertEquals(HairStyle.HEAD, loaded.hairStyle());
	}

	@Test
	void emptyDataLoadsWithTheFallback() {
		EmployeeRecord fallback = new EmployeeRecord(true, HairStyle.HEAD);

		EmployeeRecord loaded = EmployeeRecord.loadFrom(new CompoundTag(), fallback);

		assertTrue(loaded.isWoman());
		assertEquals(HairStyle.HEAD, loaded.hairStyle());
	}

	@Test
	void anUnknownHairstyleNameFallsBackInsteadOfFailing() {
		CompoundTag tag = new CompoundTag();
		tag.putString(EmployeeRecord.NBT_HAIR_STYLE, "hair_from_a_future_version");

		EmployeeRecord loaded = EmployeeRecord.loadFrom(tag, new EmployeeRecord(false, HairStyle.NONE));

		assertFalse(loaded.isWoman());
		assertEquals(HairStyle.NONE, loaded.hairStyle());
	}
}

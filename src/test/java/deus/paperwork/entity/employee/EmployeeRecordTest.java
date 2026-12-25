package deus.paperwork.entity.employee;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.core.clothing.HairStyle;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.chef.ChefJobState;
import net.minecraft.core.world.pos.TilePos;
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
	@Test
	void aJobStateSavesAndLoadsThroughTheSameRecord() {
		ChefJobState written = new ChefJobState();
		written.setSourceChest(new TilePos(1, 64, 2));
		written.setCookPhase("COOK");
		written.setSmeltTicks(123);
		CompoundTag tag = new CompoundTag();
		new EmployeeRecord(false, HairStyle.HEAD).saveTo(tag, written);

		ChefJobState read = new ChefJobState();
		EmployeeRecord loaded = EmployeeRecord.loadFrom(
			tag, new EmployeeRecord(true, HairStyle.PONYTAIL), read);

		assertEquals(new TilePos(1, 64, 2), read.sourceChest().orElseThrow());
		assertEquals("COOK", read.cookPhase());
		assertEquals(123, read.smeltTicks());
		assertEquals(HairStyle.HEAD, loaded.hairStyle());
	}

	@Test
	void aJobStateTagLoadsWithoutTheAppearancePresent() {
		ChefJobState written = new ChefJobState();
		written.setDestChest(new TilePos(5, 64, 5));
		EmployeeRecord record = new EmployeeRecord(true, HairStyle.NONE);
		CompoundTag saved = new CompoundTag();
		record.saveTo(saved, written);
		// Old saves may carry the job state under JobState without the newer hair key.
		CompoundTag full = new CompoundTag();
		full.putCompound(EmployeeRecord.NBT_JOB_STATE, saved.getCompound(EmployeeRecord.NBT_JOB_STATE));

		ChefJobState read = new ChefJobState();
		EmployeeRecord.loadFrom(full, new EmployeeRecord(false, HairStyle.HEAD), read);

		assertEquals(new TilePos(5, 64, 5), read.destChest().orElseThrow());
	}
	@Test
	void theGuardStateRoundTripsThroughTheRecord() {
		deus.paperwork.entity.employee.guard.GuardJobState written =
			new deus.paperwork.entity.employee.guard.GuardJobState();
		written.setWeapon(deus.paperwork.entity.employee.guard.GuardWeapon.BOW, 4);
		CompoundTag tag = new CompoundTag();
		new EmployeeRecord(false, HairStyle.HEAD).saveTo(tag, written);

		deus.paperwork.entity.employee.guard.GuardJobState read =
			new deus.paperwork.entity.employee.guard.GuardJobState();
		EmployeeRecord.loadFrom(tag, new EmployeeRecord(true, HairStyle.NONE), read);

		assertEquals(deus.paperwork.entity.employee.guard.GuardWeapon.BOW, read.weapon());
		assertEquals(4, read.weaponSlot());
	}

}

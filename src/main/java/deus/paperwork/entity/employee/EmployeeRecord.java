package deus.paperwork.entity.employee;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.core.clothing.HairStyle;

/// What an employee remembers across a world reload. The record is the one
/// owner of the saved encoding: callers hand it the current values to save,
/// and a fallback record to use when the data does not contain a value.
public final class EmployeeRecord {

	public static final String NBT_WOMAN = "Woman";
	public static final String NBT_HAIR_STYLE = "HairStyle";

	private final boolean woman;
	private final HairStyle hairStyle;

	public EmployeeRecord(boolean woman, HairStyle hairStyle) {
		this.woman = woman;
		this.hairStyle = hairStyle == null ? HairStyle.NONE : hairStyle;
	}

	public boolean isWoman() {
		return woman;
	}

	public HairStyle hairStyle() {
		return hairStyle;
	}

	/// Writes the record into a save tag.
	public void saveTo(CompoundTag tag) {
		tag.putBoolean(NBT_WOMAN, woman);
		tag.putString(NBT_HAIR_STYLE, hairStyle.name());
	}

	/// Reads a record from a save tag. Anything the tag does not carry (older
	/// data) comes from {@code fallback}.
	public static EmployeeRecord loadFrom(CompoundTag tag, EmployeeRecord fallback) {
		boolean woman = tag.containsKey(NBT_WOMAN) ? tag.getBoolean(NBT_WOMAN) : fallback.woman;
		HairStyle style = fallback.hairStyle;
		if (tag.containsKey(NBT_HAIR_STYLE)) {
			style = parseHairStyle(tag.getString(NBT_HAIR_STYLE), fallback.hairStyle);
		}
		return new EmployeeRecord(woman, style);
	}

	private static HairStyle parseHairStyle(String name, HairStyle fallback) {
		for (HairStyle style : HairStyle.values()) {
			if (style.name().equals(name)) {
				return style;
			}
		}
		return fallback;
	}
}

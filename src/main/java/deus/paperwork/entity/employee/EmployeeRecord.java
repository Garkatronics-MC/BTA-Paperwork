package deus.paperwork.entity.employee;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.core.clothing.HairStyle;
import deus.paperwork.entity.employee.job.EmployeeJobState;
import org.jetbrains.annotations.Nullable;

/// What an employee remembers across a world reload. The record is the one
/// owner of the saved encoding: callers hand it the current values to save,
/// and a fallback record to use when the data does not contain a value.
public final class EmployeeRecord {

	public static final String NBT_WOMAN = "Woman";
	public static final String NBT_HAIR_STYLE = "HairStyle";
	public static final String NBT_JOB_STATE = "JobState";

	private final boolean woman;
	private final HairStyle hairStyle;

	public EmployeeRecord(boolean woman, HairStyle hairStyle) {
		this.woman = woman;
		this.hairStyle = hairStyle == null ? HairStyle.NONE : hairStyle;
	}

	/// Encodes an enum value for the synched data.
	public static byte encode(Enum<?> value) {
		return (byte) value.ordinal();
	}

	/// Decodes an enum value from the synched data: an ordinal out of range
	/// falls back to the neutral value.
	public static <E extends Enum<E>> E decode(E[] values, byte raw, E fallback) {
		int ordinal = raw & 0xFF;
		return ordinal < values.length ? values[ordinal] : fallback;
	}

	/// The hairstyle of the synched data. A value out of range means no hair.
	public static HairStyle decodeHairStyle(byte raw) {
		return decode(HairStyle.values(), raw, HairStyle.NONE);
	}

	public boolean isWoman() {
		return woman;
	}

	public HairStyle hairStyle() {
		return hairStyle;
	}

	/// Writes the record into a save tag (appearance only).
	public void saveTo(CompoundTag tag) {
		saveTo(tag, null);
	}

	/// Writes the record into a save tag, and hands the job state its child
	/// tag: this is the one place that knows how a job state is stored.
	public void saveTo(CompoundTag tag, @Nullable EmployeeJobState jobState) {
		tag.putBoolean(NBT_WOMAN, woman);
		tag.putString(NBT_HAIR_STYLE, hairStyle.name());
		if (jobState != null) {
			CompoundTag stateTag = new CompoundTag();
			jobState.saveToNBT(stateTag);
			tag.putCompound(NBT_JOB_STATE, stateTag);
		}
	}

	/// Reads a record from a save tag (appearance only). Anything the tag does
	/// not carry (older data) comes from {@code fallback}.
	public static EmployeeRecord loadFrom(CompoundTag tag, EmployeeRecord fallback) {
		return loadFrom(tag, fallback, null);
	}

	/// Reads a record from a save tag and loads the job state from the same
	/// tag when the data has one. Anything the tag does not carry (older data)
	/// comes from {@code fallback}.
	public static EmployeeRecord loadFrom(CompoundTag tag, EmployeeRecord fallback, @Nullable EmployeeJobState jobState) {
		boolean woman = tag.containsKey(NBT_WOMAN) ? tag.getBoolean(NBT_WOMAN) : fallback.woman;
		HairStyle style = fallback.hairStyle;
		if (tag.containsKey(NBT_HAIR_STYLE)) {
			style = parseHairStyle(tag.getString(NBT_HAIR_STYLE), fallback.hairStyle);
		}
		if (jobState != null && tag.containsKey(NBT_JOB_STATE)) {
			CompoundTag stateTag = tag.getCompound(NBT_JOB_STATE);
			if (stateTag != null) {
				jobState.loadFromNBT(stateTag);
			}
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

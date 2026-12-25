package deus.paperwork.entity.employee.chef;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.core.util.PosNbt;
import deus.paperwork.entity.employee.job.EmployeeJobState;
import net.minecraft.core.world.pos.TilePosc;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/// The mutable state of the chef job: the workplace area and the last
/// source/destination chests used by the cook task.
///
/// One instance lives in every chef (the job itself is a shared singleton),
/// and it is saved with the mob: the area and the chest choices survive a
/// reload of the world.
public class ChefJobState extends EmployeeJobState {

	public static final String NBT_SOURCE_CHEST = "SourceChest";
	public static final String NBT_DEST_CHEST = "DestChest";
	public static final String NBT_COOK_PHASE = "CookPhase";
	public static final String NBT_COOK_STATION = "CookStation";
	public static final String NBT_CURRENT_TARGET = "CurrentTarget";
	public static final String NBT_FUEL_CHEST = "FuelChest";
	public static final String NBT_SMELT_TICKS = "SmeltTicks";

	/// The last chest the chef took raw ingredients from.
	private Optional<TilePosc> sourceChest = Optional.empty();

	/// The last chest the chef deposited cooked food into (never the same as
	/// sourceChest).
	private Optional<TilePosc> destChest = Optional.empty();

	/// The phase the cook task was in when it was interrupted.
	private String cookPhase = "SCAN_SOURCE";

	/// The cook station the chef is currently using.
	private Optional<TilePosc> cookStationPos = Optional.empty();

	/// The chest or station the chef is currently walking to.
	private Optional<TilePosc> currentTarget = Optional.empty();

	/// The chest the chef is taking coal from.
	private Optional<TilePosc> fuelChest = Optional.empty();

	/// Ticks spent waiting for the current furnace to finish smelting.
	private int smeltTicks = 0;

	public Optional<TilePosc> sourceChest() {
		return sourceChest;
	}

	public void setSourceChest(@Nullable TilePosc pos) {
		this.sourceChest = Optional.ofNullable(pos);
	}

	public Optional<TilePosc> destChest() {
		return destChest;
	}

	public void setDestChest(@Nullable TilePosc pos) {
		this.destChest = Optional.ofNullable(pos);
	}

	public void clearDestChest() {
		this.destChest = Optional.empty();
	}

	/// The phase the cook task was in.
	public String cookPhase() { return cookPhase; }
	public void setCookPhase(String phase) { this.cookPhase = phase == null ? "SCAN_SOURCE" : phase; }

	/// The cook station the chef is currently using.
	public Optional<TilePosc> cookStationPos() { return cookStationPos; }
	public void setCookStationPos( TilePosc pos) { this.cookStationPos = Optional.ofNullable(pos); }
	public void clearCookStationPos() { this.cookStationPos = Optional.empty(); }

	/// The chest or station the chef is currently walking to.
	public Optional<TilePosc> currentTarget() { return currentTarget; }
	public void setCurrentTarget( TilePosc pos) { this.currentTarget = Optional.ofNullable(pos); }
	public void clearCurrentTarget() { this.currentTarget = Optional.empty(); }

	/// The chest the chef is taking coal from.
	public Optional<TilePosc> fuelChest() { return fuelChest; }
	public void setFuelChest( TilePosc pos) { this.fuelChest = Optional.ofNullable(pos); }
	public void clearFuelChest() { this.fuelChest = Optional.empty(); }

	/// Ticks spent waiting for the current furnace to finish smelting.
	public int smeltTicks() { return smeltTicks; }
	public void setSmeltTicks(int ticks) { this.smeltTicks = ticks; }

	// ------------------------------------------------------------------ NBT

	@Override
	public void saveToNBT(CompoundTag tag) {
		sourceChest.ifPresent(pos -> PosNbt.writePos(tag, NBT_SOURCE_CHEST, pos));
		destChest.ifPresent(pos -> PosNbt.writePos(tag, NBT_DEST_CHEST, pos));
		tag.putString(NBT_COOK_PHASE, cookPhase);
		cookStationPos.ifPresent(pos -> PosNbt.writePos(tag, NBT_COOK_STATION, pos));
		currentTarget.ifPresent(pos -> PosNbt.writePos(tag, NBT_CURRENT_TARGET, pos));
		fuelChest.ifPresent(pos -> PosNbt.writePos(tag, NBT_FUEL_CHEST, pos));
		tag.putInt(NBT_SMELT_TICKS, smeltTicks);
	}

	@Override
	public void loadFromNBT(CompoundTag tag) {
		sourceChest = Optional.empty();
		destChest = Optional.empty();
		cookPhase = "SCAN_SOURCE";
		cookStationPos = Optional.empty();
		currentTarget = Optional.empty();
		fuelChest = Optional.empty();
		smeltTicks = 0;

		if (tag == null) {
			return;
		}

		sourceChest = PosNbt.readPos(tag, NBT_SOURCE_CHEST);
		destChest = PosNbt.readPos(tag, NBT_DEST_CHEST);

		cookPhase = tag.containsKey(NBT_COOK_PHASE) ? tag.getString(NBT_COOK_PHASE) : "SCAN_SOURCE";
		if (cookPhase == null || cookPhase.isBlank()) cookPhase = "SCAN_SOURCE";

		cookStationPos = PosNbt.readPos(tag, NBT_COOK_STATION);
		currentTarget = PosNbt.readPos(tag, NBT_CURRENT_TARGET);
		fuelChest = PosNbt.readPos(tag, NBT_FUEL_CHEST);

		smeltTicks = tag.containsKey(NBT_SMELT_TICKS) ? tag.getInteger(NBT_SMELT_TICKS) : 0;
	}
}

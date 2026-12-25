package deus.paperwork.entity.employee.chef;

import net.minecraft.core.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/// The decisions of a cook cycle, taken from plain facts: no world, no mob and
/// no ticking. The cook task only reads the facts and performs the step the
/// plan returns.
public final class KitchenPlan {

	/// How many raw items the chef puts into one furnace per trip. Small on
	/// purpose: the batch is spread over the empty furnaces of the kitchen so
	/// several of them smelt in parallel instead of filling a single one.
	public static final int BATCH_PER_FURNACE = 8;

	private KitchenPlan() {}

	// ------------------------------------------------------------------ fuel

	/// What to do about the fuel of the current station.
	public enum FuelStep {
		/// No fuel is needed: the station is a workbench, the furnace is
		/// already fuelled, or it has a result waiting to be collected.
		PROCEED,
		/// The furnace needs fuel and the chef already carries coal.
		REFUEL_FROM_INVENTORY,
		/// The furnace needs fuel and a chest in the kitchen holds coal.
		FETCH_COAL_FROM_CHEST,
		/// The furnace needs fuel and there is no coal anywhere: give up.
		NO_FUEL_SOURCE
	}

	/// The facts the fuel decision is taken from.
	public record FuelFacts(
		boolean stationIsFurnace,
		boolean resultWaiting,
		boolean furnaceHasFuel,
		boolean carriesCoal,
		boolean chestHasCoal
	) {}

	public static FuelStep decideFuel(FuelFacts facts) {
		if (!facts.stationIsFurnace() || facts.resultWaiting() || facts.furnaceHasFuel()) {
			return FuelStep.PROCEED;
		}
		if (facts.carriesCoal()) {
			return FuelStep.REFUEL_FROM_INVENTORY;
		}
		if (facts.chestHasCoal()) {
			return FuelStep.FETCH_COAL_FROM_CHEST;
		}
		return FuelStep.NO_FUEL_SOURCE;
	}

	// ------------------------------------------------------------------ stations

	/// Which kind of station the chef should walk to next, best first.
	public enum StationKind {
		EMPTY_FURNACE,
		FURNACE_WITH_ROOM,
		FURNACE_TO_WAIT,
		WORKBENCH,
		NONE
	}

	/// Picks the kind of station to go to: an empty furnace first (so the raw
	/// spreads over the kitchen), then a furnace with room for the raw it
	/// carries, then any furnace to wait on, and a workbench only as a last
	/// resort when there is no furnace at all.
	public static StationKind chooseStation(
		boolean emptyFurnace,
		boolean furnaceWithRoom,
		boolean anyFurnace,
		boolean workbench
	) {
		if (emptyFurnace) return StationKind.EMPTY_FURNACE;
		if (furnaceWithRoom) return StationKind.FURNACE_WITH_ROOM;
		if (anyFurnace) return StationKind.FURNACE_TO_WAIT;
		if (workbench) return StationKind.WORKBENCH;
		return StationKind.NONE;
	}

	/// What to do after loading the current furnace.
	public enum NextAfterLoad {
		LOAD_ANOTHER_FURNACE,
		WAIT_FOR_SMELT
	}

	/// While raw is left and another empty furnace exists, load it before
	/// waiting: several furnaces cook in parallel.
	public static NextAfterLoad afterLoading(boolean rawLeft, boolean anotherEmptyFurnace) {
		return rawLeft && anotherEmptyFurnace ? NextAfterLoad.LOAD_ANOTHER_FURNACE : NextAfterLoad.WAIT_FOR_SMELT;
	}

	/// Whether the chef should walk back to the source chest for another load
	/// while the current furnace cooks.
	public static boolean shouldFetchMoreRaw(boolean hasRaw, boolean emptyFurnaceExists, boolean chestHasRaw) {
		return !hasRaw && emptyFurnaceExists && chestHasRaw;
	}

	// ------------------------------------------------------------------ batches

	/// How many raw items to put into one furnace: never more than the batch
	/// per furnace and never more than the free space of its ingredient slot.
	public static int batchToInsert(int available, int freeSpace) {
		return Math.max(0, Math.min(Math.min(available, freeSpace), BATCH_PER_FURNACE));
	}

	/// Whether a furnace is empty (nothing waiting to smelt and nothing to
	/// collect).
	public static boolean isFurnaceEmpty(@Nullable ItemStack ingredient, @Nullable ItemStack result) {
		boolean noIngredient = ingredient == null || ingredient.stackSize <= 0;
		boolean noResult = result == null || result.stackSize <= 0;
		return noIngredient && noResult;
	}
}

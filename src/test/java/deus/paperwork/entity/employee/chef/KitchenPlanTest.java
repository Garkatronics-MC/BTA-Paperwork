package deus.paperwork.entity.employee.chef;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The kitchen decisions with hand-built facts: no world, no mob, no ticks.
class KitchenPlanTest {

	// ------------------------------------------------------------------ fuel

	private static KitchenPlan.FuelFacts fuel(boolean furnace, boolean result, boolean hasFuel, boolean coal, boolean chest) {
		return new KitchenPlan.FuelFacts(furnace, result, hasFuel, coal, chest);
	}

	@Test
	void aWorkbenchNeedsNoFuel() {
		assertEquals(KitchenPlan.FuelStep.PROCEED, KitchenPlan.decideFuel(fuel(false, false, false, false, false)));
	}

	@Test
	void aResultWaitingIsCollectedBeforeRefuelling() {
		assertEquals(KitchenPlan.FuelStep.PROCEED, KitchenPlan.decideFuel(fuel(true, true, false, false, false)));
	}

	@Test
	void aFurnaceThatAlreadyHasFuelProceeds() {
		assertEquals(KitchenPlan.FuelStep.PROCEED, KitchenPlan.decideFuel(fuel(true, false, true, false, false)));
	}

	@Test
	void coalCarriedRefuelsWithoutWalkingToAChest() {
		assertEquals(KitchenPlan.FuelStep.REFUEL_FROM_INVENTORY, KitchenPlan.decideFuel(fuel(true, false, false, true, true)));
	}

	@Test
	void coalInAChestIsFetched() {
		// The scenario of a resumed fuel check: the station is a furnace with
		// no fuel, the chef carries nothing, one live chest has coal.
		assertEquals(KitchenPlan.FuelStep.FETCH_COAL_FROM_CHEST, KitchenPlan.decideFuel(fuel(true, false, false, false, true)));
		// A saved fuel step pointing at a removed chest is the same: the fact
		// that matters is only whether a live chest has coal.
		assertEquals(KitchenPlan.FuelStep.FETCH_COAL_FROM_CHEST, KitchenPlan.decideFuel(fuel(true, false, false, false, true)));
	}

	@Test
	void aFurnaceWithIngredientAndNoFuelStillFetchesCoal() {
		assertEquals(KitchenPlan.FuelStep.FETCH_COAL_FROM_CHEST, KitchenPlan.decideFuel(fuel(true, false, false, false, true)));
	}

	@Test
	void noCoalAnywhereIsAGiveUp() {
		assertEquals(KitchenPlan.FuelStep.NO_FUEL_SOURCE, KitchenPlan.decideFuel(fuel(true, false, false, false, false)));
	}

	// ------------------------------------------------------------------ stations

	@Test
	void emptyFurnacesAreChosenBeforeAnythingElse() {
		assertEquals(KitchenPlan.StationKind.EMPTY_FURNACE,
			KitchenPlan.chooseStation(true, true, true, true));
	}

	@Test
	void aPartiallyFilledFurnaceComesBeforeWaitingOnAFullOne() {
		assertEquals(KitchenPlan.StationKind.FURNACE_WITH_ROOM,
			KitchenPlan.chooseStation(false, true, true, true));
	}

	@Test
	void aFurnaceComesBeforeAWorkbench() {
		assertEquals(KitchenPlan.StationKind.FURNACE_TO_WAIT,
			KitchenPlan.chooseStation(false, false, true, true));
	}

	@Test
	void aWorkbenchIsTheLastResort() {
		assertEquals(KitchenPlan.StationKind.WORKBENCH,
			KitchenPlan.chooseStation(false, false, false, true));
		assertEquals(KitchenPlan.StationKind.NONE,
			KitchenPlan.chooseStation(false, false, false, false));
	}

	// ------------------------------------------------------------------ parallel

	@Test
	void rawLeftWithAnotherEmptyFurnaceLoadsItBeforeWaiting() {
		assertEquals(KitchenPlan.NextAfterLoad.LOAD_ANOTHER_FURNACE,
			KitchenPlan.afterLoading(true, true));
		assertEquals(KitchenPlan.NextAfterLoad.WAIT_FOR_SMELT,
			KitchenPlan.afterLoading(true, false));
		assertEquals(KitchenPlan.NextAfterLoad.WAIT_FOR_SMELT,
			KitchenPlan.afterLoading(false, true));
	}

	@Test
	void moreRawIsFetchedOnlyWithAnEmptyFurnaceAndARawChest() {
		assertTrue(KitchenPlan.shouldFetchMoreRaw(false, true, true));
		assertFalse(KitchenPlan.shouldFetchMoreRaw(true, true, true));
		assertFalse(KitchenPlan.shouldFetchMoreRaw(false, true, false));
		assertFalse(KitchenPlan.shouldFetchMoreRaw(false, false, true));
	}
}

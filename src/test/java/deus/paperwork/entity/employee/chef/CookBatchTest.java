package deus.paperwork.entity.employee.chef;

import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The pure pieces of the multi-furnace cook loop.
///
/// The real parallelism needs a World with several TileEntityFurnace, so these
/// tests protect the decision that makes it possible: never put the whole raw
/// stack into one furnace (spread it in small batches), and only fill furnaces
/// that have nothing pending.
class CookBatchTest {

	@BeforeAll
	static void initItems() {
		Items.init();
	}

	@Test
	@DisplayName("un horno recibe como mucho el batch por horno, no el stack entero")
	void neverDumpsTheWholeStackIntoOneFurnace() {
		// 64 disponibles y 64 de espacio: aun así sólo entran BATCH_PER_FURNACE.
		assertEquals(KitchenPlan.BATCH_PER_FURNACE, KitchenPlan.batchToInsert(64, 64));
		assertEquals(KitchenPlan.BATCH_PER_FURNACE, KitchenPlan.batchToInsert(64, 64));
	}

	@Test
	@DisplayName("el batch respeta lo disponible y el espacio libre")
	void batchRespectsAvailableAndFreeSpace() {
		assertEquals(3, KitchenPlan.batchToInsert(3, 64));
		assertEquals(5, KitchenPlan.batchToInsert(64, 5));
		assertEquals(2, KitchenPlan.batchToInsert(2, 2));
	}

	@Test
	@DisplayName("sin crudo o sin espacio no se inserta nada")
	void noBatchWithoutInputOrSpace() {
		assertEquals(0, KitchenPlan.batchToInsert(0, 64));
		assertEquals(0, KitchenPlan.batchToInsert(64, 0));
		assertEquals(0, KitchenPlan.batchToInsert(-1, 64));
		assertEquals(0, KitchenPlan.batchToInsert(64, -1));
	}

	@Test
	@DisplayName("un horno sin ingrediente ni resultado está vacío")
	void emptyFurnaceHasNothingPending() {
		assertTrue(KitchenPlan.isFurnaceEmpty(null, null));
		assertTrue(KitchenPlan.isFurnaceEmpty(new ItemStack(Items.WHEAT, 0), null));
		assertTrue(KitchenPlan.isFurnaceEmpty(null, new ItemStack(Items.WHEAT, 0)));
	}

	@Test
	@DisplayName("un horno con ingrediente o resultado no está vacío")
	void loadedFurnaceIsNotEmpty() {
		assertFalse(KitchenPlan.isFurnaceEmpty(new ItemStack(Items.WHEAT, 1), null));
		assertFalse(KitchenPlan.isFurnaceEmpty(null, new ItemStack(Items.WHEAT, 1)));
		assertFalse(KitchenPlan.isFurnaceEmpty(new ItemStack(Items.WHEAT, 1), new ItemStack(Items.WHEAT, 1)));
	}
}

package deus.paperwork.entity.employee.chef;

import deus.brainless.task.TaskStatus;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/// Resuming a saved cook cycle must never leave the chef stuck: the saved fuel
/// step may point at a chest the player has since removed, and a saved furnace
/// station must still be treated as a furnace that needs fuel.
///
/// The world fixture is the kitchen of the reported save: the furnace bank, a
/// live coal chest and a dead fuel-chest position (air).
class CookFuelRecoveryTest {

	private static final TilePos FURNACE = new TilePos(-17, 8, -62);
	private static final TilePos COAL_CHEST = new TilePos(-15, 8, -62);
	private static final TilePos REMOVED_CHEST = new TilePos(-13, 10, -66);

	@BeforeAll
	static void initGame() {
		TestWorld.initGame();
	}

	@Test
	@DisplayName("un cofre de carbón borrado no deja al chef fallando para siempre")
	void aRemovedCoalChestDoesNotBrickTheCookCycle() {
		Kitchen kitchen = new Kitchen();
		assertNull(kitchen.world.getTileEntity(REMOVED_CHEST), "the remembered chest is gone");

		kitchen.state.setCookPhase("TAKE_FUEL");
		kitchen.state.setFuelChest(REMOVED_CHEST);
		kitchen.state.setCookStationPos(FURNACE);

		kitchen.runCookCycle();

		ItemStack fuel = fuel(kitchen.furnace);
		assertNotNull(fuel, "the chef put coal into the furnace");
		assertEquals(Items.COAL, fuel.getItem());
		assertEquals(1, fuel.stackSize);
		assertEquals(48, kitchen.coalChest.getItem(0).stackSize, "the coal came from the live chest");
	}

	@Test
	@DisplayName("un ciclo reanudado en el chequeo de combustible vuelve a echar carbón")
	void aResumedFuelCheckStillFuelsTheFurnace() {
		Kitchen kitchen = new Kitchen();
		// A cycle saved while standing at the furnace, before refuelling.
		kitchen.state.setCookPhase("REFUEL_CHECK");
		kitchen.state.setCookStationPos(FURNACE);

		kitchen.runCookCycle();

		ItemStack fuel = fuel(kitchen.furnace);
		assertNotNull(fuel, "the resumed furnace was refuelled");
		assertEquals(Items.COAL, fuel.getItem());
		assertEquals(48, kitchen.coalChest.getItem(0).stackSize);
	}

	@Test
	@DisplayName("un horno con comida pero sin combustible se reposta en vez de esperar")
	void aCookingFurnaceWithoutFuelIsRefuelled() {
		Kitchen kitchen = new Kitchen();
		kitchen.furnace.setItem(0, new ItemStack(Items.FOOD_PORKCHOP_RAW, 3));
		// A cycle saved while the furnace already had an ingredient.
		kitchen.state.setCookPhase("COOKING");
		kitchen.state.setCookStationPos(FURNACE);

		kitchen.runCookCycle();

		ItemStack fuel = fuel(kitchen.furnace);
		assertNotNull(fuel, "the waiting furnace was refuelled");
		assertEquals(Items.COAL, fuel.getItem());
	}

	// ------------------------------------------------------------------ fixture

	private static ItemStack fuel(TileEntityFurnace furnace) {
		return furnace.getItem(1);
	}

	/// A loaded kitchen with one empty furnace and one chest of 49 coal.
	private static final class Kitchen {
		final World world = new TestWorld();
		final TileEntityFurnace furnace = new TileEntityFurnace();
		final TileEntityChest coalChest = new TileEntityChest();
		final MobEmployee mob;
		final ChefJobState state = new ChefJobState();

		Kitchen() {
			world.setBlockTypeDataEntity(FURNACE, Blocks.FURNACE_STONE_IDLE, 0, furnace);
			coalChest.setItem(0, new ItemStack(Items.COAL, 49));
			world.setBlockTypeDataEntity(COAL_CHEST, Blocks.CHEST_PLANKS_OAK, 0, coalChest);

			mob = new TestEmployee(world);
			mob.x = -15.5;
			mob.y = 8;
			mob.z = -62.5;
			mob.workArea = Optional.of(new PoscArea.Area2D(
				new TilePos(-22, 8, -66), new TilePos(-13, 12, -62)));
			mob.setJobState(state);
		}

		/// Runs until the furnace has fuel (the cycle reached REFUEL_FURNACE).
		void runCookCycle() {
			CookTask task = new CookTask(mob);
			task.start();
			for (int i = 0; i < 8 && fuel(furnace) == null; i++) {
				assertEquals(TaskStatus.RUNNING, task.tick(), "the cook cycle must not fail");
			}
		}
	}
}

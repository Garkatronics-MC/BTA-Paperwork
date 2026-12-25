package deus.paperwork.entity.employee.chef;

import deus.brainless.task.TaskStatus;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.support.TestEmployee;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.data.registry.recipe.RecipeRegistry;
import net.minecraft.core.data.registry.recipe.RecipeSymbol;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryFurnace;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The cook loop must spread a trip's raw items over the empty furnaces so
/// several of them smelt at the same time, instead of filling one and waiting.
class CookParallelTest {

	private static final TilePos SOURCE_CHEST = new TilePos(-13, 8, -66);
	private static final TilePos COAL_CHEST = new TilePos(-15, 8, -62);
	private static final TilePos[] FURNACES = {
		new TilePos(-20, 8, -62), new TilePos(-19, 8, -62),
		new TilePos(-18, 8, -62), new TilePos(-17, 8, -62)
	};

	@BeforeAll
	static void initGame() {
		TestWorld.initGame();
		if (Registries.RECIPES == null) {
			Registries.RECIPES = new RecipeRegistry();
		}
		Registries.RECIPES.FURNACE.register("paperwork_test_porkchop", new RecipeEntryFurnace(
			new RecipeSymbol((char) 0, new ItemStack(Items.FOOD_PORKCHOP_RAW)),
			new ItemStack(Items.FOOD_PORKCHOP_COOKED)));
	}

	@Test
	@DisplayName("un viaje de crudo llena varios hornos, no uno solo")
	void oneTripLoadsSeveralFurnaces() {
		World world = new TestWorld();
		floor(world);

		TileEntityChest source = new TileEntityChest();
		source.setItem(0, new ItemStack(Items.FOOD_PORKCHOP_RAW, 4));
		source.setItem(1, new ItemStack(Items.FOOD_PORKCHOP_RAW, 4));
		source.setItem(2, new ItemStack(Items.FOOD_PORKCHOP_RAW, 4));
		world.setBlockTypeDataEntity(SOURCE_CHEST, Blocks.CHEST_PLANKS_OAK, 0, source);

		TileEntityChest coal = new TileEntityChest();
		coal.setItem(0, new ItemStack(Items.COAL, 49));
		world.setBlockTypeDataEntity(COAL_CHEST, Blocks.CHEST_PLANKS_OAK, 0, coal);

		List<TileEntityFurnace> furnaces = new ArrayList<>();
		for (TilePos pos : FURNACES) {
			TileEntityFurnace furnace = new TileEntityFurnace();
			world.setBlockTypeDataEntity(pos, Blocks.FURNACE_STONE_IDLE, 0, furnace);
			furnaces.add(furnace);
		}

		MobEmployee mob = new TestEmployee(world);
		mob.x = -16;
		mob.y = 8;
		mob.z = -63.5;
		mob.workArea = Optional.of(new PoscArea.Area2D(
			new TilePos(-22, 8, -66), new TilePos(-13, 12, -62)));
		mob.setJobState(new ChefJobState());

		CookTask task = new CookTask(mob);
		task.start();
		for (int i = 0; i < 120 && loadedFurnaces(furnaces) < 2; i++) {
			assertEquals(TaskStatus.RUNNING, task.tick(), "the cook cycle must not fail");
		}

		assertTrue(loadedFurnaces(furnaces) >= 2,
			"the raw items were spread over several furnaces");
		assertTrue(furnaces.stream()
				.filter(f -> f.getItem(0) != null)
				.allMatch(f -> f.getItem(1) != null && f.getItem(1).getItem() == Items.COAL),
			"every loaded furnace was refuelled with coal");
	}

	@Test
	@DisplayName("vuelve al cofre por más crudo mientras queden hornos vacíos")
	void keepsFetchingRawWhileFurnacesAreEmpty() {
		World world = new TestWorld();
		floor(world);

		TileEntityChest source = new TileEntityChest();
		for (int slot = 0; slot < 12; slot++) {
			source.setItem(slot, new ItemStack(Items.FOOD_PORKCHOP_RAW, 4));
		}
		world.setBlockTypeDataEntity(SOURCE_CHEST, Blocks.CHEST_PLANKS_OAK, 0, source);

		TileEntityChest coal = new TileEntityChest();
		coal.setItem(0, new ItemStack(Items.COAL, 49));
		world.setBlockTypeDataEntity(COAL_CHEST, Blocks.CHEST_PLANKS_OAK, 0, coal);

		// Twelve furnaces: one trip (8 stacks of 4) only fills eight of them,
		// so the chef has to go back to the chest for the last four.
		List<TileEntityFurnace> furnaces = new ArrayList<>();
		for (int x = -20; x <= -17; x++) {
			for (int z = -65; z <= -63; z++) {
				TilePos pos = new TilePos(x, 8, z);
				TileEntityFurnace furnace = new TileEntityFurnace();
				world.setBlockTypeDataEntity(pos, Blocks.FURNACE_STONE_IDLE, 0, furnace);
				furnaces.add(furnace);
			}
		}

		MobEmployee mob = new TestEmployee(world);
		mob.x = -16;
		mob.y = 8;
		mob.z = -63.5;
		mob.workArea = Optional.of(new PoscArea.Area2D(
			new TilePos(-22, 8, -66), new TilePos(-13, 12, -62)));
		mob.setJobState(new ChefJobState());

		CookTask task = new CookTask(mob);
		task.start();
		for (int i = 0; i < 400 && loadedFurnaces(furnaces) < furnaces.size(); i++) {
			assertEquals(TaskStatus.RUNNING, task.tick(), "the cook cycle must not fail");
		}

		assertEquals(furnaces.size(), loadedFurnaces(furnaces),
			"the chef went back to the chest to fill the remaining furnaces");
	}

	@Test
	@DisplayName("reposta todos los hornos cargados, no sólo el actual")
	void refuelsEveryLoadedFurnace() {
		World world = new TestWorld();
		floor(world);

		TileEntityChest coal = new TileEntityChest();
		coal.setItem(0, new ItemStack(Items.COAL, 49));
		world.setBlockTypeDataEntity(COAL_CHEST, Blocks.CHEST_PLANKS_OAK, 0, coal);

		List<TileEntityFurnace> furnaces = new ArrayList<>();
		for (int x = -20; x <= -17; x++) {
			TilePos pos = new TilePos(x, 8, -62);
			TileEntityFurnace furnace = new TileEntityFurnace();
			furnace.setItem(0, new ItemStack(Items.FOOD_FISH_RAW, 3));
			world.setBlockTypeDataEntity(pos, Blocks.FURNACE_STONE_IDLE, 0, furnace);
			furnaces.add(furnace);
		}

		MobEmployee mob = new TestEmployee(world);
		mob.x = -16;
		mob.y = 8;
		mob.z = -63.5;
		mob.workArea = Optional.of(new PoscArea.Area2D(
			new TilePos(-22, 8, -66), new TilePos(-13, 12, -62)));
		ChefJobState state = new ChefJobState();
		state.setCookPhase("COOKING");
		state.setCookStationPos(new TilePos(-20, 8, -62));
		mob.setJobState(state);

		CookTask task = new CookTask(mob);
		task.start();
		for (int i = 0; i < 80 && !allFuelled(furnaces); i++) {
			assertEquals(TaskStatus.RUNNING, task.tick(), "the cook cycle must not fail");
		}

		assertTrue(allFuelled(furnaces), "every loaded furnace was refuelled");
	}

	@Test
	@DisplayName("un horno inalcanzable se ignora al decidir si hay trabajo")
	void ignoresUnreachableFurnaces() {
		World world = new TestWorld();
		floor(world);

		// A furnace walled in on every side: no walkable tile to stand on.
		TilePos sealed = new TilePos(-20, 8, -62);
		TileEntityFurnace sealedFurnace = new TileEntityFurnace();
		sealedFurnace.setItem(0, new ItemStack(Items.FOOD_FISH_RAW, 3));
		sealedFurnace.setItem(1, new ItemStack(Items.COAL, 1));
		world.setBlockTypeDataEntity(sealed, Blocks.FURNACE_STONE_IDLE, 0, sealedFurnace);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (dx == 0 && dz == 0) continue;
				wall(world, -20 + dx, -62 + dz);
			}
		}
		world.setBlockType(new TilePos(-20, 9, -62), Blocks.STONE);

		MobEmployee mob = new TestEmployee(world);
		mob.x = -16;
		mob.y = 8;
		mob.z = -63.5;
		PoscArea.Area2D area = new PoscArea.Area2D(
			new TilePos(-22, 8, -66), new TilePos(-13, 12, -62));

		assertFalse(CookTask.hasCookableWork(mob, area),
			"a furnace with no reachable side is not work");

		// The same furnace with one free side is work again.
		world.setBlockType(new TilePos(-19, 8, -62), Blocks.AIR);
		world.setBlockType(new TilePos(-19, 9, -62), Blocks.AIR);
		assertTrue(CookTask.hasCookableWork(mob, area),
			"a reachable furnace is work");
	}

	/// A solid two-high wall column.
	private static void wall(World world, int x, int z) {
		world.setBlockType(new TilePos(x, 8, z), Blocks.STONE);
		world.setBlockType(new TilePos(x, 9, z), Blocks.STONE);
		world.setBlockType(new TilePos(x, 10, z), Blocks.STONE);
	}

	private static boolean allFuelled(List<TileEntityFurnace> furnaces) {
		return furnaces.stream().allMatch(f -> {
			ItemStack fuel = f.getItem(1);
			return fuel != null && fuel.getItem() == Items.COAL && fuel.stackSize > 0;
		});
	}

	private static long loadedFurnaces(List<TileEntityFurnace> furnaces) {
		return furnaces.stream().filter(f -> f.getItem(0) != null).count();
	}

	/// A stone floor under the whole kitchen.
	private static void floor(World world) {
		for (int x = -22; x <= -13; x++) {
			for (int z = -66; z <= -62; z++) {
				world.setBlockType(new TilePos(x, 7, z), Blocks.STONE);
			}
		}
	}
}

package deus.paperwork.entity.employee.chef;

import com.mojang.nbt.tags.CompoundTag;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.paperwork.entity.base.MobWorldAccess;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.core.ai.pathfinding.EmployeeWalkValidator;
import deus.paperwork.core.util.PoscArea;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntityChest;
import net.minecraft.core.block.entity.TileEntityFurnace;
import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryFurnace;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/// Cooks raw ingredients taken from a chest inside the chef's workplace and
/// deposits the cooked result into a different chest.
///
/// Before cooking, the chef makes sure the furnace has fuel: if it does not,
/// it looks for a chest with coal inside the workplace, takes one piece of
/// coal and puts it into the furnace fuel slot.
///
/// The task runs as an internal state machine:
/// <ul>
///   <li>{@link Phase#SCAN_SOURCE} — find a chest inside the workplace that holds items.</li>
///   <li>{@link Phase#MOVE_TO_SOURCE} — walk to that chest.</li>
///   <li>{@link Phase#TAKE_RAW} — take one raw item into the chef's inventory.</li>
///   <li>{@link Phase#SCAN_COOK_STATION} — find a furnace or workbench inside the workplace.</li>
///   <li>{@link Phase#MOVE_TO_COOK} — walk to the cook station.</li>
///   <li>{@link Phase#REFUEL_CHECK} — if the station is a furnace without fuel,
///       look for coal in a chest; otherwise proceed to cook.</li>
///   <li>{@link Phase#SCAN_FUEL_SOURCE} — find a chest with coal inside the workplace.</li>
///   <li>{@link Phase#MOVE_TO_FUEL_SOURCE} — walk to the coal chest.</li>
///   <li>{@link Phase#TAKE_FUEL} — take one piece of coal into the inventory.</li>
///   <li>{@link Phase#REFUEL_FURNACE} — put the coal into the furnace fuel slot.</li>
///   <li>{@link Phase#COOKING} — put one raw item into the furnace ingredient
///       slot (or prepare the recipe result directly on a workbench).</li>
///   <li>{@link Phase#WAIT_FOR_SMELT} — wait for the furnace to finish and take
///       the result out.</li>
///   <li>{@link Phase#SCAN_DEST} — find a chest inside the workplace that is NOT the source chest.</li>
///   <li>{@link Phase#WAITING_FOR_DEST} — no destination chest yet; keep the cooked food in the
///       inventory and re-scan every tick until one appears.</li>
///   <li>{@link Phase#MOVE_TO_DEST} — walk to the destination chest.</li>
///   <li>{@link Phase#DEPOSIT} — put the cooked food into the destination chest.</li>
/// </ul>
///
/// Succeeds once the cooked food has been deposited; fails when the workplace
/// is missing, too small/too large, has no source chest with items, or has no
/// cook station. Runs (RUNNING) while waiting for a destination chest.
public class CookTask implements Task {

	/// The task logs under the mod's logger name, without forcing the mod
	/// bootstrap (HalpLibe/Fabric) to initialize just to log.
	private static final Logger LOGGER = LogManager.getLogger("paperwork");

	/// NBT key used to mark an item stack as "cooked" so the chef can tell
	/// cooked food apart from raw ingredients in its inventory.
	private static final String NBT_COOKED = "cooked";

	/// Slot index of the ingredient, fuel and result slots inside a furnace.
	private static final int FURNACE_SLOT_INGREDIENT = 0;
	private static final int FURNACE_SLOT_FUEL = 1;
	private static final int FURNACE_SLOT_RESULT = 2;

	/// How long the chef waits for a furnace to finish smelting before giving
	/// up on the current item (vanilla smelting takes 200 ticks).
	private static final int SMELT_TIMEOUT_TICKS = 400;

	/// How many raw items the chef puts into one furnace per trip. Small on
	/// purpose: the batch is spread over the empty furnaces of the kitchen so
	/// several of them smelt in parallel instead of filling a single one.
	public static final int BATCH_PER_FURNACE = 8;

	/// How many raw items the chef carries per trip: enough to fill several
	/// furnaces so the kitchen really cooks in parallel.
	private static final int MAX_RAW_PER_TRIP = BATCH_PER_FURNACE * 8;

	/// How many chest stacks are picked per trip. Keeps a free inventory slot
	/// for the coal the chef fetches between furnaces.
	private static final int MAX_RAW_STACKS_PER_TRIP = 8;

	/// How long a walk to a chest or furnace may take before the chef gives up
	/// and re-plans, instead of orbiting the building forever.
	private static final int MOVE_TIMEOUT_TICKS = 200;

	/// How close to a chest or cook station counts as being there.
	private static final double ACTION_REACH = 1.5;

	/// Minimum / maximum side length of the workplace area.
	private static final int MIN_WIDTH = 3;
	private static final int MIN_LENGTH = 6;
	private static final int MAX_SIDE = 16;

	private final MobEmployee mob;

	private Phase phase = Phase.SCAN_SOURCE;
	private TilePosc currentTarget = null;
	private TilePosc sourceChest = null;
	private TilePosc destChest = null;
	/// Position of the furnace/cook station currently being used (remembered
	/// when the chef leaves to fetch coal).
	private TilePosc cookStationPos = null;
	/// Whether the current cook station is a furnace (needs fuel) or a
	/// workbench (does not need fuel).
	private boolean currentStationIsFurnace = false;
	/// Guards the size warning so an invalid area is reported once per task,
	/// not sixty times a second.
	private boolean sizeWarned = false;
	/// The chest the chef is currently taking coal from (kept apart from
	/// {@link #currentTarget}, which is cleared once the chef arrives).
	private TilePosc fuelChest = null;
	/// Ticks spent waiting for the current furnace smelt.
	private int smeltTicks = 0;
	/// The walkable tile the chef walks to instead of the solid chest/furnace,
	/// and the target it belongs to.
	private TilePosc approachTarget = null;
	private TilePosc approachFor = null;
	/// Ticks spent in the current walking phase.
	private int moveTicks = 0;
	/// The phase seen on the previous tick, to reset {@link #moveTicks} when a
	/// new walk starts.
	private Phase observedPhase = null;

	public CookTask(MobEmployee mob) {
		this.mob = mob;
	}

	@Override
	public void start() {
		// Restore the interrupted cook cycle from the job state, if any.
		if (mob.jobState() instanceof ChefJobState state) {
			try {
				phase = Phase.valueOf(state.cookPhase());
			} catch (IllegalArgumentException e) {
				phase = Phase.SCAN_SOURCE;
			}
			currentTarget = state.currentTarget().orElse(null);
			cookStationPos = state.cookStationPos().orElse(null);
			fuelChest = state.fuelChest().orElse(null);
			smeltTicks = state.smeltTicks();
			sourceChest = state.sourceChest().orElse(null);
			destChest = state.destChest().orElse(null);
		} else {
			phase = Phase.SCAN_SOURCE;
			currentTarget = null;
			cookStationPos = null;
			fuelChest = null;
			smeltTicks = 0;
			sourceChest = null;
			destChest = null;
		}
		currentStationIsFurnace = cookStationPos != null && isFurnace(cookStationPos);
		sizeWarned = false;
		// A saved fuel step may point at a chest the player has since removed
		// or emptied. Drop it here instead of failing in the same tick forever.
		if ((phase == Phase.SCAN_FUEL_SOURCE || phase == Phase.TAKE_FUEL) && !fuelChestUsable()) {
			abandonFuelFetch("coal chest is gone or empty");
		}
		persistState();
	}

	@Override
	public TaskStatus tick() {
		Optional<PoscArea.Area2D> areaOpt = workArea();
		if (areaOpt.isEmpty()) {
			LOGGER.info("[Cook] no work area assigned");
			return TaskStatus.FAILURE;
		}
		PoscArea.Area2D area = areaOpt.get();
		if (!validateWorkArea(area)) {
			return TaskStatus.FAILURE;
		}

		if (phase != observedPhase) {
			observedPhase = phase;
			moveTicks = 0;
		}

		switch (phase) {
			case SCAN_SOURCE -> {
				LOGGER.info("[Cook] SCAN_SOURCE cooked={} smeltable={} sourceChest={}", hasCookedInInventory(), hasSmeltableInInventory(), sourceChest);
				if (hasCookedInInventory()) {
					// Leftover cooked food from an interrupted cycle: deposit it
					// before starting a new cook.
					phase = Phase.SCAN_DEST;
				persistState();
					return TaskStatus.RUNNING;
				}
				// A finished result can always be collected, even when the chef
				// is still carrying raw items: collect first so the furnaces do
				// not sit full while the chef keeps loading more.
				TilePosc ready = nearestFurnaceWithResult(area, null);
				if (ready != null) {
					cookStationPos = ready;
					currentStationIsFurnace = true;
					currentTarget = ready;
					phase = Phase.MOVE_TO_COOK;
					persistState();
					if (!navigateToApproach(ready)) return TaskStatus.FAILURE;
					return TaskStatus.RUNNING;
				}
				if (hasSmeltableInInventory()) {
					// Already holding raw ingredients: load the next free furnace.
					phase = Phase.SCAN_COOK_STATION;
				persistState();
					return TaskStatus.RUNNING;
				}
				TilePosc loadedFurnace = nearestLoadedFurnace(area);
				if (loadedFurnace != null) {
					// A furnace already holds an ingredient or a result: go
					// finish that job instead of looking for more raw food.
					cookStationPos = loadedFurnace;
					currentStationIsFurnace = true;
					currentTarget = loadedFurnace;
					phase = Phase.MOVE_TO_COOK;
				persistState();
					if (!navigateToApproach(loadedFurnace)) return TaskStatus.FAILURE;
					return TaskStatus.RUNNING;
				}
				if (sourceChest != null && chestHasSmeltable(sourceChest)) {
					currentTarget = sourceChest;
					phase = Phase.MOVE_TO_SOURCE;
				persistState();
					if (!navigateToApproach(sourceChest)) return TaskStatus.FAILURE;
					return TaskStatus.RUNNING;
				}
				TilePosc source = nearestChestWithSmeltable(area);
				if (source == null) {
					LOGGER.info("[Cook] no source chest with smeltable items in area");
					return TaskStatus.FAILURE;
				}
				LOGGER.info("[Cook] source chest selected at {}", source);
				sourceChest = source;
				persistSourceChest(sourceChest);
				currentTarget = sourceChest;
				phase = Phase.MOVE_TO_SOURCE;
				persistState();
				if (!navigateToApproach(sourceChest)) return TaskStatus.FAILURE;
				return TaskStatus.RUNNING;
			}
			case MOVE_TO_SOURCE -> {
				if (currentTarget == null) return TaskStatus.FAILURE;
				if (!navigateToApproach(currentTarget)) return TaskStatus.FAILURE;
				if (atUsableTarget(currentTarget)) {
					mob.stopMoving();
					currentTarget = null;
					phase = Phase.TAKE_RAW;
				persistState();
				} else if (moveTimedOut(currentTarget)) {
					return TaskStatus.FAILURE;
				}
				return TaskStatus.RUNNING;
			}
			case TAKE_RAW -> {
				if (sourceChest == null) {
					LOGGER.info("[Cook] no source chest remembered");
					return TaskStatus.FAILURE;
				}
				TileEntityChest chest = MobWorldAccess.getChest(mob.world, sourceChest);
				if (chest == null) {
					LOGGER.info("[Cook] source chest at {} is gone", sourceChest);
					return TaskStatus.FAILURE;
				}
				int taken = takeSmeltableItems(chest);
				if (taken <= 0) {
					LOGGER.info("[Cook] source chest at {} has no smeltable item", sourceChest);
					return TaskStatus.FAILURE;
				}
				LOGGER.info("[Cook] took {} raw item(s) from source chest", taken);
				chest.setChanged();
				phase = Phase.SCAN_COOK_STATION;
				persistState();
				return TaskStatus.RUNNING;
			}
			case SCAN_COOK_STATION -> {
				ItemStack rawHint = firstSmeltableInInventory();
				// Prefer an empty furnace so the raw is spread over the kitchen;
				// only fall back to a partially filled one when there is no empty
				// furnace left.
				TilePosc station = nearestEmptyFurnace(area, null);
				if (station == null) {
					station = nearestAvailableCookStation(area, rawHint);
				}
				if (station == null) {
					// No furnace with free space: prefer an existing furnace to
					// wait on it, and only fall back to a workbench if there is
					// no furnace at all.
					TilePosc furnace = nearestMatching(area, p -> isFurnace(p) && canApproach(p));
					if (furnace != null) {
						station = furnace;
					} else {
						station = nearestMatching(area,
							p -> mob.world.getBlockType(p).id() == Blocks.WORKBENCH.id() && canApproach(p));
					}
				}
				if (station == null) {
					LOGGER.info("[Cook] no furnace or workbench in area");
					return TaskStatus.FAILURE;
				}
				cookStationPos = station;
				currentStationIsFurnace = isFurnace(station);
				currentTarget = station;
				phase = Phase.MOVE_TO_COOK;
				persistState();
				if (!navigateToApproach(station)) return TaskStatus.FAILURE;
				return TaskStatus.RUNNING;
			}
			case MOVE_TO_COOK -> {
				if (currentTarget == null) return TaskStatus.FAILURE;
				if (!navigateToApproach(currentTarget)) return TaskStatus.FAILURE;
				if (atUsableTarget(currentTarget)) {
					mob.stopMoving();
					currentTarget = null;
					phase = Phase.REFUEL_CHECK;
				persistState();
				} else if (moveTimedOut(currentTarget)) {
					return TaskStatus.FAILURE;
				}
				return TaskStatus.RUNNING;
			}
			case REFUEL_CHECK -> {
				if (cookStationPos == null) return TaskStatus.FAILURE;
				if (!currentStationIsFurnace) {
					// Workbench does not need fuel: proceed to cook.
					phase = Phase.COOKING;
				persistState();
					return TaskStatus.RUNNING;
				}
				TileEntityFurnace furnace = getFurnace(cookStationPos);
				if (furnace != null) {
					ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
					if (result != null && result.stackSize > 0) {
						// There is already something to collect: no need to
						// refuel first.
						phase = Phase.COOKING;
				persistState();
						return TaskStatus.RUNNING;
					}
				}
				if (furnaceHasFuel(cookStationPos)) {
					// Furnace already has fuel: proceed to cook.
					phase = Phase.COOKING;
				persistState();
					return TaskStatus.RUNNING;
				}
				// Furnace needs fuel: look for a chest with coal.
				TilePosc fuelSource = nearestChestWithCoal(area);
				if (fuelSource == null) {
					LOGGER.info("[Cook] no chest with coal in area to refuel furnace");
					return TaskStatus.FAILURE;
				}
				currentTarget = fuelSource;
				fuelChest = fuelSource;
				phase = Phase.SCAN_FUEL_SOURCE;
				persistState();
				return TaskStatus.RUNNING;
			}
			case SCAN_FUEL_SOURCE -> {
				if (currentTarget == null) return TaskStatus.FAILURE;
				if (!navigateToApproach(currentTarget)) return TaskStatus.FAILURE;
				if (atUsableTarget(currentTarget)) {
					mob.stopMoving();
					currentTarget = null;
					phase = Phase.TAKE_FUEL;
				persistState();
				} else if (moveTimedOut(currentTarget)) {
					return TaskStatus.FAILURE;
				}
				return TaskStatus.RUNNING;
			}
			case TAKE_FUEL -> {
				TileEntityChest chest = fuelChest == null
					? null
					: MobWorldAccess.getChest(mob.world, fuelChest);
				if (chest == null) {
					abandonFuelFetch(fuelChest == null
						? "lost track of the coal chest"
						: "coal chest at " + fuelChest + " is gone");
					return TaskStatus.RUNNING;
				}
				ItemStack coal = takeOneItemOf(chest, Items.COAL);
				if (coal == null) {
					abandonFuelFetch("coal chest at " + fuelChest + " has no coal");
					return TaskStatus.RUNNING;
				}
				mob.inventory.insertItem(coal);
				if (coal.stackSize > 0) {
					// No room for the coal: put it back instead of deleting it.
					insertIntoChest(chest, coal);
				}
				chest.setChanged();
				fuelChest = null;
				// Return to the furnace to put the coal in.
				if (cookStationPos == null) return TaskStatus.FAILURE;
				currentTarget = cookStationPos;
				phase = Phase.REFUEL_FURNACE;
				persistState();
				if (!navigateToApproach(cookStationPos)) return TaskStatus.FAILURE;
				return TaskStatus.RUNNING;
			}
			case REFUEL_FURNACE -> {
				if (cookStationPos == null) return TaskStatus.FAILURE;
				// Walk back to the furnace before putting the coal in.
				if (!atUsableTarget(cookStationPos)) {
					if (!navigateToApproach(cookStationPos)) return TaskStatus.FAILURE;
					if (moveTimedOut(cookStationPos)) return TaskStatus.FAILURE;
					return TaskStatus.RUNNING;
				}
				mob.stopMoving();
				TileEntityFurnace furnace = getFurnace(cookStationPos);
				if (furnace == null) return TaskStatus.FAILURE;
				ItemStack coal = removeCoalFromInventory();
				if (coal == null) {
					LOGGER.info("[Cook] coal vanished from the inventory before refuelling");
					return TaskStatus.FAILURE;
				}
				ItemStack fuel = furnace.getItem(FURNACE_SLOT_FUEL);
				if (fuel == null) {
					furnace.setItem(FURNACE_SLOT_FUEL, coal);
				} else if (fuel.canStackWith(coal)) {
					fuel.stackSize += coal.stackSize;
					furnace.setItem(FURNACE_SLOT_FUEL, fuel);
				} else {
					// Another item is already in the fuel slot: put the coal
					// back instead of deleting it.
					mob.inventory.insertItem(coal);
					LOGGER.info("[Cook] furnace fuel slot holds another item, cannot refuel");
					return TaskStatus.FAILURE;
				}
				furnace.setChanged();
				phase = Phase.COOKING;
				persistState();
				return TaskStatus.RUNNING;
			}
			case COOKING -> {
				TileEntityFurnace furnace = cookStationPos != null ? getFurnace(cookStationPos) : null;
				LOGGER.info("[Cook] COOKING furnace={} ingredient={} result={} rawHint={}", furnace != null, furnace == null ? null : furnace.getItem(FURNACE_SLOT_INGREDIENT), furnace == null ? null : furnace.getItem(FURNACE_SLOT_RESULT), firstSmeltableInInventory());
				if (furnace != null) {
					// Real furnace: leave one smeltable item in the ingredient
					// slot and let the world smelt it.
					ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
					if (result != null && result.stackSize > 0) {
						takeFurnaceResult(furnace);
						// Recoge también los demás hornos que ya terminaron antes
						// de ir al cofre de destino.
						TilePosc more = nearestFurnaceWithResult(area, cookStationPos);
						if (more != null) {
							cookStationPos = more;
							currentStationIsFurnace = true;
							currentTarget = more;
							phase = Phase.MOVE_TO_COOK;
							persistState();
							if (!navigateToApproach(more)) return TaskStatus.FAILURE;
							return TaskStatus.RUNNING;
						}
						phase = Phase.SCAN_DEST;
				persistState();
						return TaskStatus.RUNNING;
					}
					// An ingredient that is not burning will never smelt: go
					// refuel the furnace instead of waiting on it forever.
					if (!furnaceHasFuel(cookStationPos)) {
						phase = Phase.REFUEL_CHECK;
						persistState();
						return TaskStatus.RUNNING;
					}

					ItemStack ingredient = furnace.getItem(FURNACE_SLOT_INGREDIENT);
					ItemStack rawHint = firstSmeltableInInventory();

					// Nothing to insert: the inventory is empty. First refuel any
					// other loaded furnace that is sitting idle, then go back
					// for another load if there are empty furnaces to fill.
					if (rawHint == null) {
						if (goRefuelAnotherFurnace(area)) return TaskStatus.RUNNING;
						if (goFetchMoreRaw(area)) return TaskStatus.RUNNING;
						return TaskStatus.RUNNING;
					}

					// If the current furnace cannot accept more of this raw item,
					// try another furnace that still has space before giving up.
					boolean canAccept = (ingredient == null || ingredient.stackSize <= 0)
						|| (ingredient.getItem().equals(rawHint.getItem())
							&& ingredient.stackSize < ingredient.getMaxStackSize());
					if (!canAccept) {
						TilePosc next = nearestAvailableCookStation(area, rawHint);
						if (next != null && !next.equals(cookStationPos)) {
							cookStationPos = next;
							currentTarget = next;
							phase = Phase.MOVE_TO_COOK;
				persistState();
							if (!navigateToApproach(next)) return TaskStatus.FAILURE;
							return TaskStatus.RUNNING;
						}
						// No furnace with space: wait for this one to finish.
						return TaskStatus.RUNNING;
					}

					if (ingredient == null || ingredient.stackSize <= 0) {
						// Reparte el crudo: sólo un batch pequeño por horno para
						// que los demás hornos vacíos también reciban trabajo.
						ItemStack raw = removeSmeltableUpTo(BATCH_PER_FURNACE);
						if (raw == null) {
							LOGGER.info("[Cook] no smeltable item in inventory to cook (rawHint={})", rawHint);
							phase = Phase.SCAN_SOURCE;
							persistState();
							return TaskStatus.FAILURE;
						}
						LOGGER.info("[Cook] inserting {} x{} into furnace", raw.getItem(), raw.stackSize);
						furnace.setItem(FURNACE_SLOT_INGREDIENT, raw);
						furnace.setChanged();
					} else if (rawHint != null && ingredient.getItem().equals(rawHint.getItem())
							&& ingredient.stackSize < ingredient.getMaxStackSize()) {
						// Top up the ingredient slot, but only a batch per trip.
						int space = batchToInsert(rawHint.stackSize,
							ingredient.getMaxStackSize() - ingredient.stackSize);
						ItemStack raw = removeSmeltableUpTo(space);
						if (raw != null) {
							ingredient.stackSize += raw.stackSize;
							furnace.setItem(FURNACE_SLOT_INGREDIENT, ingredient);
							furnace.setChanged();
						}
					}
					smeltTicks = 0;
					// Si aún queda crudo y hay otro horno vacío, ve a llenarlo
					// antes de esperar: varios hornos cuecen en paralelo.
					TilePosc nextEmpty = hasSmeltableInInventory()
						? nearestEmptyFurnace(area, cookStationPos)
						: null;
					phase = nextEmpty != null ? Phase.SCAN_COOK_STATION : Phase.WAIT_FOR_SMELT;
				persistState();
					return TaskStatus.RUNNING;
				}
				// Workbench station: no real smelting, produce the recipe
				// result directly as a fallback.
				ItemStack raw = removeSmeltableFromInventory();
				if (raw == null) {
					LOGGER.info("[Cook] no smeltable item in inventory to cook");
					phase = Phase.SCAN_SOURCE;
					persistState();
					return TaskStatus.FAILURE;
				}
				ItemStack cooked = furnaceResultFor(raw);
				if (cooked == null) cooked = raw.copy();
				cooked.stackSize = 1;
				markCooked(cooked);
				mob.inventory.insertItem(cooked);
				phase = Phase.SCAN_DEST;
				persistState();
				return TaskStatus.RUNNING;
			}
			case WAIT_FOR_SMELT -> {
				if (cookStationPos == null) return TaskStatus.FAILURE;
				TileEntityFurnace furnace = getFurnace(cookStationPos);
				if (furnace == null) {
					LOGGER.info("[Cook] furnace at {} is gone", cookStationPos);
					return TaskStatus.FAILURE;
				}
				ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
				if (result != null && result.stackSize > 0) {
					takeFurnaceResult(furnace);
					phase = Phase.SCAN_DEST;
				persistState();
					return TaskStatus.RUNNING;
				}

				// Otro horno ya terminó: ve a recogerlo (paralelismo).
				TilePosc ready = nearestFurnaceWithResult(area, cookStationPos);
				if (ready != null) {
					cookStationPos = ready;
					currentStationIsFurnace = true;
					currentTarget = ready;
					smeltTicks = 0;
					phase = Phase.MOVE_TO_COOK;
					persistState();
					if (!navigateToApproach(ready)) return TaskStatus.FAILURE;
					return TaskStatus.RUNNING;
				}

				// Un horno con ingrediente y sin combustible no va a terminar
				// nunca: repostarlo antes de seguir esperando.
				ItemStack waitingIngredient = furnace.getItem(FURNACE_SLOT_INGREDIENT);
				if (waitingIngredient != null && waitingIngredient.stackSize > 0
						&& !furnaceHasFuel(cookStationPos)) {
					phase = Phase.REFUEL_CHECK;
					persistState();
					return TaskStatus.RUNNING;
				}

				// Otro horno cargado pero sin combustible: ve a repostarlo
				// mientras éste cuece, para que toda la batería arranque en
				// paralelo (si no, se queda esperando aquí y los demás siguen
				// apagados).
				if (goRefuelAnotherFurnace(area)) {
					return TaskStatus.RUNNING;
				}

				// Sin crudo en la mochila pero con el cofre lleno y hornos
				// vacíos: vuelve a por otra tanda en vez de esperar de brazos
				// cruzados a que termine el horno actual.
				if (goFetchMoreRaw(area)) {
					return TaskStatus.RUNNING;
				}

				// Aún llevamos crudo y hay un horno vacío: cárgalo mientras
				// éste cuece, en vez de esperar de brazos cruzados.
				if (hasSmeltableInInventory()) {
					TilePosc empty = nearestEmptyFurnace(area, cookStationPos);
					if (empty != null) {
						phase = Phase.SCAN_COOK_STATION;
						persistState();
						return TaskStatus.RUNNING;
					}
				}

				// El horno actual no tiene nada: no hay nada que esperar.
				ItemStack ingredient = furnace.getItem(FURNACE_SLOT_INGREDIENT);
				if (ingredient == null || ingredient.stackSize <= 0) {
					phase = Phase.SCAN_SOURCE;
					persistState();
					return TaskStatus.RUNNING;
				}

				smeltTicks++;
				if (smeltTicks > SMELT_TIMEOUT_TICKS) {
					LOGGER.info("[Cook] furnace at {} did not smelt the item in time", cookStationPos);
					// Give the stuck ingredient back instead of deleting it.
					ItemStack stuck = furnace.getItem(FURNACE_SLOT_INGREDIENT);
					if (stuck != null && stuck.stackSize > 0) {
						furnace.setItem(FURNACE_SLOT_INGREDIENT, null);
						mob.inventory.insertItem(stuck);
						furnace.setChanged();
					}
					return TaskStatus.FAILURE;
				}
				persistState();
				return TaskStatus.RUNNING;
			}
			case SCAN_DEST -> {
				TilePosc dest = (destChest != null && !destChest.equals(sourceChest)
						&& !isSameDoubleChest(sourceChest, destChest)
						&& !positionHasSmeltable(destChest))
					? destChest
					: nearestOtherChest(area, sourceChest);
				if (dest == null) {
					// No destination chest yet: keep the cooked food in the
					// inventory and wait until one appears.
					phase = Phase.WAITING_FOR_DEST;
				persistState();
					return TaskStatus.RUNNING;
				}
				destChest = dest;
				persistDestChest(destChest);
				currentTarget = destChest;
				phase = Phase.MOVE_TO_DEST;
				persistState();
				if (!navigateToApproach(destChest)) return TaskStatus.FAILURE;
				return TaskStatus.RUNNING;
			}
			case WAITING_FOR_DEST -> {
				TilePosc dest = nearestOtherChest(area, sourceChest);
				if (dest != null) {
					destChest = dest;
					persistDestChest(destChest);
					currentTarget = destChest;
					phase = Phase.MOVE_TO_DEST;
				persistState();
					if (!navigateToApproach(destChest)) return TaskStatus.FAILURE;
				}
				return TaskStatus.RUNNING;
			}
			case MOVE_TO_DEST -> {
				if (currentTarget == null) return TaskStatus.FAILURE;
				if (!navigateToApproach(currentTarget)) return TaskStatus.FAILURE;
				if (atUsableTarget(currentTarget)) {
					mob.stopMoving();
					currentTarget = null;
					phase = Phase.DEPOSIT;
				persistState();
				} else if (moveTimedOut(currentTarget)) {
					return TaskStatus.FAILURE;
				}
				return TaskStatus.RUNNING;
			}
			case DEPOSIT -> {
				if (destChest == null) return TaskStatus.FAILURE;
				TileEntityChest chest = MobWorldAccess.getChest(mob.world, destChest);
				if (chest == null) return TaskStatus.FAILURE;
				ItemStack cooked = removeCookedStackFromInventory();
				if (cooked == null) return TaskStatus.FAILURE;
				insertIntoChest(chest, cooked);
				chest.setChanged();
				phase = Phase.SCAN_SOURCE;
				persistState();
				cookStationPos = null;
				currentStationIsFurnace = false;
				return TaskStatus.RUNNING;
			}
		}
		return TaskStatus.FAILURE;
	}

	private void persistState() {
		if (mob.jobState() instanceof ChefJobState state) {
			state.setCookPhase(phase.name());
			state.setCurrentTarget(currentTarget);
			state.setCookStationPos(cookStationPos);
			state.setFuelChest(fuelChest);
			state.setSmeltTicks(smeltTicks);
			state.setSourceChest(sourceChest);
			state.setDestChest(destChest);
		}
	}

	@Override
	public void stop(StopReason reason) {
		LOGGER.info("[Cook] stop ({}) — clearing target", reason);
		currentTarget = null;
		cookStationPos = null;
		currentStationIsFurnace = false;
		if (reason == StopReason.FAILED) {
			// Never resume a failed cycle from the middle: the saved phase can
			// point at a chest or station that no longer exists, so every retry
			// would fail again in the same tick.
			phase = Phase.SCAN_SOURCE;
			fuelChest = null;
			smeltTicks = 0;
			persistState();
		}
		mob.stopMoving();
	}

	@Override
	public boolean interruptible() {
		return Task.super.interruptible();
	}

	// ------------------------------------------------------------------ helpers

	/// Whether there is a walkable, visible tile next to {@code pos}. Chests
	/// and stations with no such side are not usable and must not be selected.
	///
	/// ! Unreachable stations are ignored on purpose (no alert). If the player
	/// ! should ever be warned about a furnace or chest that cannot be reached,
	/// ! this is the place to raise it: every selection skips through here.
	private boolean canApproach(TilePosc pos) {
		return EmployeeWalkValidator.approachTo(mob.world, pos).isPresent();
	}

	/// Walks to another loaded furnace that has an ingredient but no fuel, so
	/// the whole bank starts burning in parallel instead of the chef waiting on
	/// one furnace while the rest stay cold. Returns false when every other
	/// loaded furnace is already fuelled.
	private boolean goRefuelAnotherFurnace(PoscArea.Area2D area) {
		TilePosc next = nearestMatching(area, p -> {
			if (cookStationPos != null && p.equals(cookStationPos)) return false;
			if (!isFurnace(p)) return false;
			if (!canApproach(p)) return false;
			TileEntityFurnace furnace = getFurnace(p);
			if (furnace == null) return false;
			ItemStack ingredient = furnace.getItem(FURNACE_SLOT_INGREDIENT);
			ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
			if (ingredient == null || ingredient.stackSize <= 0) return false;
			if (result != null && result.stackSize > 0) return false;
			return !furnaceHasFuel(p);
		});
		if (next == null) return false;

		LOGGER.info("[Cook] refuelling idle furnace at {}", next);
		cookStationPos = next;
		currentStationIsFurnace = true;
		currentTarget = next;
		smeltTicks = 0;
		phase = Phase.MOVE_TO_COOK;
		persistState();
		return true;
	}

	/// When the inventory has no raw left but the source chest still holds
	/// some and there is an empty furnace, walks back to the chest for another
	/// load. Without this the chef waits on the current furnace while the rest
	/// of the bank stays empty, even with a full raw-food chest.
	private boolean goFetchMoreRaw(PoscArea.Area2D area) {
		if (hasSmeltableInInventory()) return false;
		// Include the current station: it may be empty and waiting for a load.
		if (nearestEmptyFurnace(area, null) == null) return false;

		if (sourceChest == null || !chestHasSmeltable(sourceChest)) {
			sourceChest = nearestChestWithSmeltable(area);
			if (sourceChest == null) return false;
			persistSourceChest(sourceChest);
		}

		LOGGER.info("[Cook] fetching more raw from {} for the empty furnaces", sourceChest);
		currentTarget = sourceChest;
		phase = Phase.MOVE_TO_SOURCE;
		persistState();
		return true;
	}

	/// Walks to the walkable tile next to {@code target} instead of the solid
	/// block itself: pathfinding to a chest or furnace is what made the chef
	/// go around the house and push against the wall behind it. Returns false
	/// when the target has no usable side, so the caller can give up.
	private boolean navigateToApproach(TilePosc target) {
		if (target == null) return false;
		if (approachFor == null || !approachFor.equals(target)) {
			approachFor = target;
			approachTarget = EmployeeWalkValidator.approachTo(mob.world, target).orElse(null);
			moveTicks = 0;
			if (approachTarget == null) {
				LOGGER.info("[Cook] {} has no walkable side to stand on", target);
			}
		}
		if (approachTarget == null) return false;
		mob.navigateTo(approachTarget.x(), approachTarget.y(), approachTarget.z());
		return true;
	}

	/// Whether the chef is close enough to use {@code target} and can actually
	/// see it (not through a wall).
	private boolean atUsableTarget(TilePosc target) {
		return mob.near(target, ACTION_REACH)
			&& EmployeeWalkValidator.canUse(mob.world, mob.x, mob.y, mob.z, target);
	}

	/// Advances the walk timer; true when this walk took too long and the
	/// cycle should fail instead of orbiting the building.
	private boolean moveTimedOut(TilePosc target) {
		moveTicks++;
		if (moveTicks <= MOVE_TIMEOUT_TICKS) return false;
		LOGGER.info("[Cook] gave up walking to {} after {} ticks", target, MOVE_TIMEOUT_TICKS);
		return true;
	}

	private Optional<PoscArea.Area2D> workArea() {
		return mob.workArea;
	}

	/// A valid kitchen is between 3 and 16 blocks on each side, with the long
	/// side at least 6. The area can be marked in either orientation, so a
	/// 6x4 plot (4 wide, 6 long) is valid too.
	public static boolean isValidSize(PoscArea.Area2D area) {
		int width = Math.abs(area.a().x() - area.b().x()) + 1;
		int length = Math.abs(area.a().z() - area.b().z()) + 1;
		if (width > MAX_SIDE || length > MAX_SIDE) return false;
		return (width >= MIN_WIDTH && length >= MIN_LENGTH)
			|| (width >= MIN_LENGTH && length >= MIN_WIDTH);
	}

	/// Reports an invalid kitchen size once and tells the caller the area is
	/// unusable, so the task fails instead of looping and spamming the log.
	private boolean validateWorkArea(PoscArea.Area2D area) {
		if (isValidSize(area)) {
			return true;
		}
		if (!sizeWarned) {
			sizeWarned = true;
			int width = Math.abs(area.a().x() - area.b().x()) + 1;
			int length = Math.abs(area.a().z() - area.b().z()) + 1;
			LOGGER.info("[Cook] work area {}x{} out of bounds (min {}x{} or {}x{}, max {}x{})",
				width, length, MIN_WIDTH, MIN_LENGTH, MIN_LENGTH, MIN_WIDTH, MAX_SIDE, MAX_SIDE);
		}
		return false;
	}

	/// Whether the chef is holding at least one item a furnace can smelt.
	private boolean hasSmeltableInInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && !isCooked(stack) && isSmeltable(stack)) {
				return true;
			}
		}
		return false;
	}

	/// Whether the chef is holding cooked food that still needs a chest.
	private boolean hasCookedInInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && isCooked(stack)) {
				return true;
			}
		}
		return false;
	}

	/// Whether an item stack has a furnace recipe.
	private static boolean isSmeltable(ItemStack stack) {
		return furnaceResultFor(stack) != null;
	}

	/// Whether there is anything for the chef to do right now. Used to keep the
	/// work drive from proposing when the kitchen has nothing to cook, so the
	/// employee wanders instead of retrying a doomed cook forever.
	///
	/// It counts pending work too (cooked food waiting to be deposited, a
	/// furnace already burning or loaded) so the cook loop is not interrupted.
	/// A raw item only counts when it could actually be cooked: there is a
	/// station and enough fuel or a coal chest to run it.
	public static boolean hasCookableWork(MobEmployee mob, PoscArea.Area2D area) {
		if (mob == null) return false;

		boolean hasRaw = false;
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack == null || stack.stackSize <= 0) continue;
			// Cooked food waiting for a destination chest: still pending work.
			if (isCooked(stack)) return true;
			if (isSmeltable(stack)) hasRaw = true;
		}

		boolean hasFurnace = false;
		boolean hasWorkbench = false;
		boolean furnaceReady = false;
		boolean hasCoalChest = false;
		boolean pendingResult = false;
		boolean pendingIngredient = false;

		for (TilePosc p : MobWorldAccess.getBlocksInArea3D(area)) {
			int id = mob.world.getBlockType(p).id();
			if (id == Blocks.FURNACE_STONE_IDLE.id() || id == Blocks.FURNACE_STONE_ACTIVE.id()) {
				// ! Unreachable furnaces are ignored on purpose, so the work
				// ! drive can turn off instead of retrying a furnace the chef
				// ! can never use. This is the alert point if one is wanted.
				if (EmployeeWalkValidator.approachTo(mob.world, p).isEmpty()) continue;
				hasFurnace = true;
				net.minecraft.core.block.entity.TileEntity te = mob.world.getTileEntity(p);
				if (te instanceof TileEntityFurnace furnace) {
					if (furnace.isBurning()) furnaceReady = true;
					ItemStack fuel = furnace.getItem(FURNACE_SLOT_FUEL);
					if (fuel != null && fuel.stackSize > 0) furnaceReady = true;
					ItemStack ingredient = furnace.getItem(FURNACE_SLOT_INGREDIENT);
					ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
					if (result != null && result.stackSize > 0) pendingResult = true;
					if (ingredient != null && ingredient.stackSize > 0) pendingIngredient = true;
				}
			} else if (id == Blocks.WORKBENCH.id()) {
				hasWorkbench = true;
			}

			TileEntityChest chest = MobWorldAccess.getChest(mob.world, p);
			if (chest == null) continue;
			// A chest with no reachable side is not work: the chef can not use
			// it, so it must not keep the work drive alive forever.
			if (EmployeeWalkValidator.approachTo(mob.world, p).isEmpty()) continue;
			if (!hasRaw && chestHasSmeltable(chest)) hasRaw = true;
			if (!hasCoalChest && chestHasItem(chest, Items.COAL)) hasCoalChest = true;
		}

		// A finished result can always be collected.
		if (pendingResult) return true;

		boolean canCook = hasWorkbench || furnaceReady || hasCoalChest;
		if (pendingIngredient) return canCook;
		return hasRaw && (hasFurnace || hasWorkbench) && canCook;
	}

	private static boolean chestHasItem(TileEntityChest chest, net.minecraft.core.item.Item item) {
		for (int i = 0; i < chest.getContainerSize(); i++) {
			ItemStack stack = chest.getItem(i);
			if (stack != null && stack.stackSize > 0 && stack.getItem().equals(item)) return true;
		}
		return false;
	}

	/// The furnace output for an input stack, or null when there is no recipe.
	@Nullable
	private static ItemStack furnaceResultFor(ItemStack input) {
		if (input == null || input.stackSize <= 0) return null;
		for (RecipeEntryFurnace recipe : Registries.RECIPES.getAllFurnaceRecipes()) {
			if (recipe != null && recipe.matches(input)) {
				ItemStack output = recipe.getOutput();
				return output == null ? null : output.copy();
			}
		}
		return null;
	}

	/// Removes one unit of the first smeltable item from the inventory.
	@Nullable
	private ItemStack removeSmeltableFromInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && !isCooked(stack) && isSmeltable(stack)) {
				ItemStack part = stack.copy();
				part.stackSize = 1;
				stack.stackSize--;
				if (stack.stackSize <= 0) {
					mob.inventory.setItem(i, null);
				}
				return part;
			}
		}
		return null;
	}

	/// Removes up to {@code amount} units of the first smeltable stack from the
	/// inventory. Used to fill several furnaces with a small batch each instead
	/// of dumping the whole stack into one.
	@Nullable
	private ItemStack removeSmeltableUpTo(int amount) {
		if (amount <= 0) return null;
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && !isCooked(stack) && isSmeltable(stack)) {
				int take = Math.min(amount, stack.stackSize);
				ItemStack part = stack.copy();
				part.stackSize = take;
				stack.stackSize -= take;
				if (stack.stackSize <= 0) {
					mob.inventory.setItem(i, null);
				}
				return part;
			}
		}
		return null;
	}

	/// How many raw items to put into one furnace: never more than the batch
	/// per furnace and never more than the free space of its ingredient slot.
	/// Pure so it can be tested without a World.
	public static int batchToInsert(int available, int freeSpace) {
		return Math.max(0, Math.min(Math.min(available, freeSpace), BATCH_PER_FURNACE));
	}

	/// Whether a furnace is empty (nothing waiting to smelt and nothing to
	/// collect). Pure so it can be tested without a World.
	public static boolean isFurnaceEmpty(@Nullable ItemStack ingredient, @Nullable ItemStack result) {
		boolean noIngredient = ingredient == null || ingredient.stackSize <= 0;
		boolean noResult = result == null || result.stackSize <= 0;
		return noIngredient && noResult;
	}

	/// Removes one piece of coal from the inventory.
	@Nullable
	private ItemStack removeCoalFromInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && stack.getItem().equals(Items.COAL)) {
				ItemStack part = stack.copy();
				part.stackSize = 1;
				stack.stackSize--;
				if (stack.stackSize <= 0) {
					mob.inventory.setItem(i, null);
				}
				return part;
			}
		}
		return null;
	}

	/// Removes one unit of the first cooked item stack from the inventory.
	private ItemStack removeCookedFromInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && isCooked(stack)) {
				ItemStack copy = stack.copy();
				copy.stackSize = 1;
				stack.stackSize--;
				if (stack.stackSize <= 0) {
					mob.inventory.setItem(i, null);
				}
				return copy;
			}
		}
		// Tolerant fallback: take any item if none is explicitly marked cooked.
		return removeOneFromInventory();
	}

	/// Removes the whole stack of cooked food from the inventory, so it can be
	/// deposited in one go (up to the max stack size of the item).
	@Nullable
	private ItemStack removeCookedStackFromInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && isCooked(stack)) {
				ItemStack copy = stack.copy();
				mob.inventory.setItem(i, null);
				return copy;
			}
		}
		// Tolerant fallback: take any stack if none is explicitly marked cooked.
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0) {
				ItemStack copy = stack.copy();
				mob.inventory.setItem(i, null);
				return copy;
			}
		}
		return null;
	}

	/// Removes one unit of the first item stack from the inventory (any kind).
	private ItemStack removeOneFromInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0) {
				ItemStack copy = stack.copy();
				copy.stackSize = 1;
				stack.stackSize--;
				if (stack.stackSize <= 0) {
					mob.inventory.setItem(i, null);
				}
				return copy;
			}
		}
		return null;
	}

	/// Marks an item stack as cooked by writing an NBT flag.
	private void markCooked(ItemStack stack) {
		CompoundTag data = stack.getData();
		if (data == null) {
			data = new CompoundTag();
			stack.setData(data);
		}
		data.putBoolean(NBT_COOKED, true);
	}

	/// Whether an item stack carries the "cooked" NBT flag.
	private static boolean isCooked(ItemStack stack) {
		CompoundTag data = stack.getData();
		return data != null && data.getBoolean(NBT_COOKED);
	}

	/// Takes raw items from the chest into the chef's inventory. It takes
	/// several stacks (not only the first) so the chef can fill several
	/// furnaces in one trip and they smelt in parallel. Stops at the trip cap,
	/// after the stack cap, or when the inventory has no room left.
	private int takeSmeltableItems(TileEntityChest chest) {
		int taken = 0;
		int stacks = 0;
		for (int i = 0; i < chest.getContainerSize(); i++) {
			if (taken >= MAX_RAW_PER_TRIP || stacks >= MAX_RAW_STACKS_PER_TRIP) break;

			ItemStack stack = chest.getItem(i);
			if (stack == null || stack.stackSize <= 0 || isCooked(stack) || !isSmeltable(stack)) continue;

			ItemStack part = stack.copy();
			part.stackSize = Math.min(part.stackSize, MAX_RAW_PER_TRIP - taken);
			int wanted = part.stackSize;

			mob.inventory.insertItem(part);

			int inserted = wanted - part.stackSize;
			if (inserted <= 0) {
				// The inventory is full: leave the rest for the next trip.
				break;
			}
			stack.stackSize -= inserted;
			if (stack.stackSize <= 0) {
				chest.setItem(i, null);
			}
			taken += inserted;
			stacks++;
		}
		return taken;
	}

	/// Moves the furnace result into the chef's inventory in one go (whatever
	/// fits), marking it as cooked. Keeps any overflow in the furnace.
	private void takeFurnaceResult(TileEntityFurnace furnace) {
		ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
		if (result == null || result.stackSize <= 0) return;

		int before = result.stackSize;
		ItemStack part = result.copy();
		markCooked(part);
		mob.inventory.insertItem(part);

		int moved = before - part.stackSize;
		if (moved <= 0) {
			// The inventory is full: leave the result in the furnace.
			return;
		}
		result.stackSize -= moved;
		furnace.setItem(FURNACE_SLOT_RESULT, result.stackSize <= 0 ? null : result);
		furnace.setChanged();
	}

	/// Takes one unit of a specific item kind from a chest.
	private ItemStack takeOneItemOf(TileEntityChest chest, net.minecraft.core.item.Item item) {
		if (item == null) return null;
		for (int i = 0; i < chest.getContainerSize(); i++) {
			ItemStack stack = chest.getItem(i);
			if (stack != null && stack.stackSize > 0 && stack.getItem().equals(item)) {
				ItemStack part = stack.copy();
				part.stackSize = 1;
				stack.stackSize--;
				if (stack.stackSize <= 0) {
					chest.setItem(i, null);
				}
				return part;
			}
		}
		return null;
	}

	private void insertIntoChest(TileEntityChest chest, ItemStack stack) {
		// Try to stack with existing items first.
		for (int i = 0; i < chest.getContainerSize(); i++) {
			ItemStack existing = chest.getItem(i);
			if (existing != null && existing.canStackWith(stack)) {
				int space = existing.getMaxStackSize() - existing.stackSize;
				int transfer = Math.min(stack.stackSize, space);
				existing.stackSize += transfer;
				stack.stackSize -= transfer;
				if (stack.stackSize <= 0) {
					return;
				}
			}
		}
		// Otherwise put it in an empty slot.
		for (int i = 0; i < chest.getContainerSize(); i++) {
			if (chest.getItem(i) == null) {
				int transfer = Math.min(stack.stackSize, stack.getMaxStackSize());
				ItemStack copy = stack.copy();
				copy.stackSize = transfer;
				chest.setItem(i, copy);
				stack.stackSize -= transfer;
				if (stack.stackSize <= 0) {
					return;
				}
			}
		}
	}

	private boolean chestHasSmeltable(TilePosc pos) {
		TileEntityChest chest = MobWorldAccess.getChest(mob.world, pos);
		return chest != null && chestHasSmeltable(chest);
	}

	/// Whether a chest position (or the other half of its double chest) holds
	/// raw/smelted items. Double chests share a physical block but have two
	/// separate inventories, so the neighbour half must be checked too.
	private boolean positionHasSmeltable(TilePosc pos) {
		if (chestHasSmeltable(pos)) return true;
		if (pos == null) return false;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				if (Math.abs(dx) + Math.abs(dz) != 1) continue;
				TilePosc neighbour = new TilePos(pos.x() + dx, pos.y(), pos.z() + dz);
				if (chestHasSmeltable(neighbour)) return true;
			}
		}
		return false;
	}

	private static boolean chestHasSmeltable(TileEntityChest chest) {
		for (int i = 0; i < chest.getContainerSize(); i++) {
			ItemStack stack = chest.getItem(i);
			if (stack != null && stack.stackSize > 0 && !isCooked(stack) && isSmeltable(stack)) return true;
		}
		return false;
	}

	private boolean chestHasCoal(TilePosc pos) {
		TileEntityChest chest = MobWorldAccess.getChest(mob.world, pos);
		if (chest == null) return false;
		for (int i = 0; i < chest.getContainerSize(); i++) {
			ItemStack stack = chest.getItem(i);
			if (stack != null && stack.stackSize > 0 && stack.getItem().equals(Items.COAL)) {
				return true;
			}
		}
		return false;
	}

	/// Whether the remembered fuel chest can still supply a piece of coal.
	/// A saved cook cycle can outlive the chest it pointed at.
	private boolean fuelChestUsable() {
		if (fuelChest == null) return false;
		TileEntityChest chest = MobWorldAccess.getChest(mob.world, fuelChest);
		return chest != null && chestHasItem(chest, Items.COAL);
	}

	/// Drops a fuel-fetch step that can no longer be completed (the chest was
	/// removed or emptied) and goes back to the fuel check, which re-scans the
	/// kitchen for coal. Without this, a saved TAKE_FUEL pointing at a gone
	/// chest fails on every retry, so the chef never refuels a furnace again.
	private void abandonFuelFetch(String reason) {
		LOGGER.info("[Cook] {} — re-scanning for coal", reason);
		fuelChest = null;
		currentTarget = null;
		currentStationIsFurnace = cookStationPos != null && isFurnace(cookStationPos);
		phase = hasCookStation() ? Phase.REFUEL_CHECK : Phase.SCAN_SOURCE;
		persistState();
	}

	/// Whether the remembered cook station is still a station (a furnace or a
	/// workbench). A removed station must not be treated as a workbench, which
	/// would "cook" without smelting anything.
	private boolean hasCookStation() {
		if (cookStationPos == null) return false;
		return isFurnace(cookStationPos) || isWorkbench(cookStationPos);
	}

	private boolean isWorkbench(TilePosc pos) {
		return mob.world.getBlockType(pos).id() == Blocks.WORKBENCH.id();
	}

	private TilePosc nearestChestWithSmeltable(PoscArea.Area2D area) {
		TilePosc best = null;
		double bestDist = Double.MAX_VALUE;
		double mx = mob.x, mz = mob.z;
		for (TilePosc p : MobWorldAccess.getBlocksInArea3D(area)) {
			if (!chestHasSmeltable(p)) continue;
			if (!canApproach(p)) continue;
			double dx = p.x() + 0.5 - mx;
			double dz = p.z() + 0.5 - mz;
			double dist = dx * dx + dz * dz;
			if (dist < bestDist) {
				bestDist = dist;
				best = p;
			}
		}
		return best;
	}

	private TilePosc nearestChestWithCoal(PoscArea.Area2D area) {
		TilePosc best = null;
		double bestDist = Double.MAX_VALUE;
		double mx = mob.x, mz = mob.z;
		for (TilePosc p : MobWorldAccess.getBlocksInArea3D(area)) {
			if (!chestHasCoal(p)) continue;
			if (!canApproach(p)) continue;
			double dx = p.x() + 0.5 - mx;
			double dz = p.z() + 0.5 - mz;
			double dist = dx * dx + dz * dz;
			if (dist < bestDist) {
				bestDist = dist;
				best = p;
			}
		}
		return best;
	}

	private boolean isFurnace(TilePosc pos) {
		int id = mob.world.getBlockType(pos).id();
		return id == Blocks.FURNACE_STONE_IDLE.id() || id == Blocks.FURNACE_STONE_ACTIVE.id();
	}

	private boolean furnaceHasFuel(TilePosc pos) {
		TileEntityFurnace furnace = getFurnace(pos);
		if (furnace == null) return false;
		// A furnace that is already burning is working even when the fuel slot
		// is momentarily empty.
		if (furnace.isBurning()) return true;
		ItemStack fuel = furnace.getItem(FURNACE_SLOT_FUEL);
		return fuel != null && fuel.stackSize > 0;
	}

	@Nullable
	private TileEntityFurnace getFurnace(TilePosc pos) {
		net.minecraft.core.block.entity.TileEntity te = mob.world.getTileEntity(pos);
		if (te instanceof TileEntityFurnace furnace) {
			return furnace;
		}
		return null;
	}

	/// The closest furnace that already holds an ingredient or a result.
	private TilePosc nearestLoadedFurnace(PoscArea.Area2D area) {
		TilePosc best = null;
		double bestDist = Double.MAX_VALUE;
		double mx = mob.x, mz = mob.z;
		for (TilePosc p : MobWorldAccess.getBlocksInArea3D(area)) {
			if (!isFurnace(p)) continue;
			if (!canApproach(p)) continue;
			TileEntityFurnace furnace = getFurnace(p);
			if (furnace == null) continue;
			ItemStack ingredient = furnace.getItem(FURNACE_SLOT_INGREDIENT);
			ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
			boolean loaded = (ingredient != null && ingredient.stackSize > 0)
				|| (result != null && result.stackSize > 0);
			if (!loaded) continue;
			double dx = p.x() + 0.5 - mx;
			double dz = p.z() + 0.5 - mz;
			double dist = dx * dx + dz * dz;
			if (dist < bestDist) {
				bestDist = dist;
				best = p;
			}
		}
		return best;
	}

	/// The closest cook station: a furnace is always preferred because it can
	/// smelt for real; the workbench is only a fallback.
	private TilePosc nearestCookStation(PoscArea.Area2D area) {
		TilePosc furnace = nearestMatching(area, p -> isFurnace(p) && canApproach(p));
		if (furnace != null) return furnace;
		return nearestMatching(area, p -> mob.world.getBlockType(p).id() == Blocks.WORKBENCH.id() && canApproach(p));
	}

	/// The nearest furnace that still has room for more of the given raw item
	/// (empty ingredient slot, or same item with free space). Workbenches are
	/// not considered here because they do not queue items.
	private TilePosc nearestAvailableCookStation(PoscArea.Area2D area, ItemStack rawHint) {
		TilePosc best = null;
		double bestDist = Double.MAX_VALUE;
		double mx = mob.x, mz = mob.z;
		for (TilePosc p : MobWorldAccess.getBlocksInArea3D(area)) {
			if (!isFurnace(p)) continue;
			if (!canApproach(p)) continue;
			TileEntityFurnace furnace = getFurnace(p);
			if (furnace == null) continue;
			ItemStack result = furnace.getItem(FURNACE_SLOT_RESULT);
			if (result != null && result.stackSize > 0) continue; // collect first
			ItemStack ingredient = furnace.getItem(FURNACE_SLOT_INGREDIENT);
			boolean hasSpace = (ingredient == null || ingredient.stackSize <= 0)
				|| (rawHint != null && ingredient.getItem().equals(rawHint.getItem())
					&& ingredient.stackSize < ingredient.getMaxStackSize());
			if (!hasSpace) continue;
			double dx = p.x() + 0.5 - mx;
			double dz = p.z() + 0.5 - mz;
			double dist = dx * dx + dz * dz;
			if (dist < bestDist) {
				bestDist = dist;
				best = p;
			}
		}
		return best;
	}

	/// The nearest completely empty furnace (no ingredient, no result), skipping
	/// {@code exclude}. These are the ones filled first, so the raw batch is
	/// spread over the whole kitchen and several furnaces smelt in parallel.
	private TilePosc nearestEmptyFurnace(PoscArea.Area2D area, @Nullable TilePosc exclude) {
		return nearestMatching(area, p -> {
			if (exclude != null && p.equals(exclude)) return false;
			if (!isFurnace(p)) return false;
			if (!canApproach(p)) return false;
			TileEntityFurnace furnace = getFurnace(p);
			return furnace != null
				&& isFurnaceEmpty(furnace.getItem(FURNACE_SLOT_INGREDIENT), furnace.getItem(FURNACE_SLOT_RESULT));
		});
	}

	/// The nearest furnace with something to collect, skipping {@code exclude}.
	private TilePosc nearestFurnaceWithResult(PoscArea.Area2D area, @Nullable TilePosc exclude) {
		return nearestMatching(area, p -> {
			if (exclude != null && p.equals(exclude)) return false;
			if (!isFurnace(p)) return false;
			if (!canApproach(p)) return false;
			TileEntityFurnace furnace = getFurnace(p);
			ItemStack result = furnace == null ? null : furnace.getItem(FURNACE_SLOT_RESULT);
			return result != null && result.stackSize > 0;
		});
	}

	/// The first smeltable stack currently in the chef's inventory, or null.
	private ItemStack firstSmeltableInInventory() {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && !isCooked(stack) && isSmeltable(stack)) {
				return stack;
			}
		}
		return null;
	}

	private TilePosc nearestMatching(PoscArea.Area2D area, java.util.function.Predicate<TilePosc> matches) {
		TilePosc best = null;
		double bestDist = Double.MAX_VALUE;
		double mx = mob.x, mz = mob.z;
		for (TilePosc p : MobWorldAccess.getBlocksInArea3D(area)) {
			if (!matches.test(p)) continue;
			double dx = p.x() + 0.5 - mx;
			double dz = p.z() + 0.5 - mz;
			double dist = dx * dx + dz * dz;
			if (dist < bestDist) {
				bestDist = dist;
				best = p;
			}
		}
		return best;
	}

	private TilePosc nearestOtherChest(PoscArea.Area2D area, TilePosc exclude) {
		// Prefer a chest that does not hold raw/smelted items, so cooked food
		// is not mixed with raw ingredients. Fall back to any other chest.
		TilePosc bestClean = null;
		double bestCleanDist = Double.MAX_VALUE;
		TilePosc bestAny = null;
		double bestAnyDist = Double.MAX_VALUE;
		double mx = mob.x, mz = mob.z;
		for (TilePosc p : MobWorldAccess.getBlocksInArea3D(area)) {
			if (exclude != null && (p.equals(exclude) || isSameDoubleChest(exclude, p))) continue;
			TileEntityChest chest = MobWorldAccess.getChest(mob.world, p);
			if (chest == null) continue;
			if (!canApproach(p)) continue;
			double dx = p.x() + 0.5 - mx;
			double dz = p.z() + 0.5 - mz;
			double dist = dx * dx + dz * dz;
			boolean hasRaw = positionHasSmeltable(p);
			if (!hasRaw && dist < bestCleanDist) {
				bestCleanDist = dist;
				bestClean = p;
			}
			if (dist < bestAnyDist) {
				bestAnyDist = dist;
				bestAny = p;
			}
		}
		return bestClean != null ? bestClean : bestAny;
	}

	/// Whether two positions are the two halves of the same double chest.
	private static boolean isSameDoubleChest(TilePosc a, TilePosc b) {
		if (a == null || b == null) return false;
		if (a.y() != b.y()) return false;
		int dx = Math.abs(a.x() - b.x());
		int dz = Math.abs(a.z() - b.z());
		return (dx == 1 && dz == 0) || (dx == 0 && dz == 1);
	}

	private void persistSourceChest(TilePosc pos) {
		if (mob.jobState() instanceof ChefJobState state) {
			state.setSourceChest(pos);
		}
	}

	private void persistDestChest(TilePosc pos) {
		if (mob.jobState() instanceof ChefJobState state) {
			state.setDestChest(pos);
		}
	}

	private enum Phase {
		SCAN_SOURCE, MOVE_TO_SOURCE, TAKE_RAW,
		SCAN_COOK_STATION, MOVE_TO_COOK, REFUEL_CHECK,
		SCAN_FUEL_SOURCE, MOVE_TO_FUEL_SOURCE, TAKE_FUEL, REFUEL_FURNACE,
		COOKING, WAIT_FOR_SMELT,
		SCAN_DEST, WAITING_FOR_DEST, MOVE_TO_DEST, DEPOSIT
	}
}

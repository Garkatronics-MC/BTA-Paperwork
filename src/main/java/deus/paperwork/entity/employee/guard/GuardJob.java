package deus.paperwork.entity.employee.guard;

import deus.brainless.agent.Agent;
import deus.brainless.agent.Snapshot;
import deus.paperwork.Paperwork;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.EmployeeRecord;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.entity.employee.enums.EmployeeAlert;
import deus.paperwork.entity.employee.job.EmployeeAccessory;
import deus.paperwork.entity.employee.job.EmployeeJob;
import deus.paperwork.entity.employee.job.EmployeeJobState;
import deus.paperwork.entity.employee.job.EmployeeJobs;
import deus.paperwork.entity.employee.job.EmployeeModelSpec;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.entity.employee.model.EmployeeTraits;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.net.command.TextFormatting;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;

import java.util.List;
import java.util.Optional;

/// El oficio guard: un empleado que persigue y ataca a los mobs hostiles.
///
/// El guardia puede llevar equipada una espada o un arco (del inventario del
/// empleado, entregada por un jugador con clic derecho). Según el arma, el
/// tipo de objetivo (creeper obliga a distancia) y la distancia al objetivo,
/// el cerebro alterna entre pelea cuerpo a cuerpo y pelea a distancia.
///
/// El oficio es un singleton sin estado: todo lo mutable vive en el
/// {@link GuardJobState} del mob.
public final class GuardJob implements EmployeeJob {

	/// Stable id del oficio ("guard"), persistido en NBT y sincronizado al cliente.

	@Override
	public String id() {
		return EmployeeJobs.GUARD_ID;
	}

	/// El guardia no tiene accesorio de modelo todavía: lleva el aspecto base del empleado.
	@Override
	public List<EmployeeAccessory> accessories() {
		return List.of();
	}

	/// El esqueleto base no tiene huesos extra, no hay nada que alternar.
	@Override
	public EmployeeModelSpec modelSpec(MobEmployee mob) {
		return EmployeeModelSpec.empty();
	}

	@Override
	public Agent buildAgent(MobEmployee mob, EmployeeTraits traits, EmployeeStats stats, EmployeeStations stations) {
		return GuardAgent.build(mob, traits, stats, stations);
	}

	/// Las estaciones de un guardia son las base: no necesita zona de trabajo.
	@Override
	public EmployeeStations stations(MobEmployee mob, EmployeeStations base) {
		return base;
	}

	/// El guardia no recarga nada especial: pelea donde esté.
	@Override
	public void recharge(MobEmployee mob, EmployeeStats stats) {}

	/// Lee el mundo antes de que el cerebro evalúe:
	/// <ul>
	///   <li>Elige (o conserva) el objetivo hostil más cercano.</li>
	///   <li>Determina el modo de combate (cuerpo a cuerpo / a distancia)
	///       según el arma, el tipo de mob y la distancia.</li>
	///   <li>Alimenta al agente con el modo y la distancia preferida.</li>
	/// </ul>
	@Override
	public void sense(MobEmployee mob, Snapshot.Builder senses) {
		if (mob == null || senses == null) {
			return;
		}

		if (mob.jobState() instanceof GuardJobState state) {
			state.tickIgnore();
		}

		Entity target = mob.getTarget();
		if (!GuardTargeting.canKeepTarget(mob, target)) {
			target = GuardTargeting.findNearestHostile(mob).orElse(null);
			mob.setTarget(target);
		} else if (!GuardTargeting.inAttackRange(mob, target)) {
			// Mientras se acerca, un hostil claramente más cercano (por ejemplo
			// uno recién aparecido en su zona de trabajo) tiene prioridad sobre
			// el que persigue: así no se queda clavado tras un mob inalcanzable.
			Entity candidate = GuardTargeting.findNearestHostile(mob).orElse(null);
			if (GuardTargeting.shouldSwitchTarget(mob, target, candidate)) {
				target = candidate;
				mob.setTarget(target);
			}
		}

		GuardWeapon weapon = weaponOf(mob);
		boolean hasArrows = hasArrows(mob);
		if (target != null) {
			int swordSlot = weaponSlotInInventory(mob, GuardWeapon.SWORD);
			int bowSlot = weaponSlotInInventory(mob, GuardWeapon.BOW);
			GuardWeapon desired = chooseWeapon(
				weapon,
				target.distanceTo(mob),
				swordSlot >= 0,
				bowSlot >= 0,
				hasArrows,
				GuardTargeting.isCreeper(target)
			);
			if (desired != weapon) {
				int slot = desired == GuardWeapon.SWORD ? swordSlot : bowSlot;
				if (slot >= 0) {
					equipWeapon(mob, desired, slot);
					weapon = desired;
				}
			}
		}

		boolean hasTarget = target != null;
		senses.set(GuardAgent.GUARD_HAS_TARGET_INPUT, hasTarget ? 1.0 : 0.0);

		if (target != null) {
			boolean hasBow = weapon == GuardWeapon.BOW;
			// Ranged solo si tiene arco Y flechas. Un creeper sin arco ni
			// flechas ni siquiera llega a ser objetivo (GuardTargeting lo
			// filtra), así que todo creeper perseguido cae en modo distancia.
			boolean ranged = hasBow && hasArrows;
			senses.set(GuardAgent.GUARD_MODE_INPUT, ranged ? 1.0 : 0.0);
			senses.set(GuardAgent.GUARD_DIST_INPUT,
				GuardTargeting.preferredDistance(mob, target, weapon));
		} else {
			senses.set(GuardAgent.GUARD_MODE_INPUT, 0.0);
			senses.set(GuardAgent.GUARD_DIST_INPUT, GuardTargeting.NORMAL_KEEP_DISTANCE);
		}
	}

	/// El ataque ocurre a través del cerebro; el hook per-tick no hace nada extra.
	@Override
	public void work(MobEmployee mob) {}

	/// Un guardia es útil sin zona de trabajo: nunca pide una.
	@Override
	public Optional<EmployeeAlert> missingStationAlert(MobEmployee mob) {
		return Optional.empty();
	}

	/// El guardia no tiene estación propia que limpiar (el mob limpia las zonas base).
	@Override
	public void clearStations(MobEmployee mob) {}

	/// El guardia no necesita nada concreto en su zona de trabajo.
	@Override
	public String missingZoneItems(MobEmployee mob, PoscArea.Area2D workArea) {
		return null;
	}

	/// Hay trabajo mientras el guardia tenga un objetivo hostil a quien perseguir.
	@Override
	public boolean hasWorkToDo(MobEmployee mob) {
		return mob != null && GuardTargeting.canKeepTarget(mob, mob.getTarget());
	}

	/// Estado nuevo y vacío para un mob con este oficio.
	@Override
	public EmployeeJobState createState() {
		return new GuardJobState();
	}

	// ------------------------------------------------------------------ presentation and interaction

	/// The job data bytes of the guard: the weapon drawn and its inventory slot.
	private static final int SYNC_WEAPON = 0;
	private static final int SYNC_WEAPON_SLOT = 1;

	/// Publishes the weapon of the guard to the client, so the renderer can
	/// draw the sword or the bow it is holding.
	public static void publishWeapon(MobEmployee mob) {
		if (mob == null) {
			return;
		}
		GuardWeapon weapon = weaponOf(mob);
		mob.setJobData(SYNC_WEAPON, EmployeeRecord.encode(weapon == null ? GuardWeapon.NONE : weapon));
		mob.setJobData(SYNC_WEAPON_SLOT, (byte) weaponSlotOf(mob));
	}

	/// The weapon the guard holds: the server reads the job state, the client
	/// mirrors it from the job data bytes.
	@Override
	public ItemStack heldItem(MobEmployee mob) {
		if (mob == null) {
			return null;
		}
		GuardWeapon weapon;
		int slot;
		if (mob.world != null && mob.world.isClientSide) {
			weapon = EmployeeRecord.decode(
				GuardWeapon.values(), mob.jobData(SYNC_WEAPON), GuardWeapon.NONE);
			slot = mob.jobData(SYNC_WEAPON_SLOT);
		} else {
			weapon = weaponOf(mob);
			slot = weaponSlotOf(mob);
		}
		if (weapon == null || weapon == GuardWeapon.NONE) {
			return null;
		}
		if (slot < 0 || slot >= mob.inventory.getContainerSize()) {
			return null;
		}
		return mob.inventory.getItem(slot);
	}

	@Override
	public void onJobChanged(MobEmployee mob) {
		publishWeapon(mob);
	}

	@Override
	public void onStateLoaded(MobEmployee mob) {
		publishWeapon(mob);
	}

	@Override
	public void onInventoryCleared(MobEmployee mob) {
		equipWeapon(mob, GuardWeapon.NONE, -1);
	}

	/// Hands the guard a bow, a sword or arrows from the player's hand.
	@Override
	public boolean interactItem(MobEmployee mob, ItemStack held, Player player) {
		Item item = held.getItem();
		if (isBow(item)) {
			takeWeapon(mob, held, player, GuardWeapon.BOW, "bow");
			return true;
		}
		if (isSword(item)) {
			takeWeapon(mob, held, player, GuardWeapon.SWORD, "sword");
			return true;
		}
		if (isArrow(item)) {
			int stored = MobEmployee.storeArrows(mob.inventory, held);
			if (stored <= 0) {
				return inventoryFull(player);
			}
			consume(held, player, stored);
			Paperwork.LOGGER.info("[Employee] guard {} got {} arrow(s)", mob.id, stored);
			if (!player.world.isClientSide) {
				player.sendMessage(TextFormatting.Base.GREEN,
					"[Employee] guard got " + stored + (stored == 1 ? " arrow." : " arrows."));
			}
			return true;
		}
		return false;
	}

	private static void takeWeapon(MobEmployee mob, ItemStack held, Player player, GuardWeapon weapon, String name) {
		int slot = putInInventory(mob, held);
		if (slot < 0) {
			inventoryFull(player);
			return;
		}
		equipWeapon(mob, weapon, slot);
		consume(held, player, 1);
		Paperwork.LOGGER.info("[Employee] guard {} equipped a {}", mob.id, name);
		if (!player.world.isClientSide) {
			player.sendMessage(TextFormatting.Base.GREEN, "[Employee] guard equipped a " + name + ".");
		}
	}

	private static int putInInventory(MobEmployee mob, ItemStack held) {
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			if (mob.inventory.getItem(i) == null) {
				ItemStack copy = held.copy();
				copy.stackSize = 1;
				mob.inventory.setItem(i, copy);
				return i;
			}
		}
		return -1;
	}

	private static boolean inventoryFull(Player player) {
		if (!player.world.isClientSide) {
			player.sendMessage(TextFormatting.Base.RED, "[Employee] the employee'''s inventory is full.");
		}
		return true;
	}

	private static void consume(ItemStack held, Player player, int amount) {
		held.stackSize -= amount;
		if (held.stackSize <= 0) {
			int slot = player.inventory.getCurrentSlot();
			player.inventory.setItem(slot, null);
		}
	}

	// ------------------------------------------------------------------ armas

	/// Distancia a la que un guardia con arco saca la espada: dentro del
	/// alcance de la espada más un margen para que el golpe conecte.
	static final double DRAW_SWORD_DISTANCE = GuardTargeting.SWORD_REACH + 1.0;

	/// Distancia a la que un guardia con espada vuelve a sacar el arco. Es
	/// mayor que {@link #DRAW_SWORD_DISTANCE} para que no parpadee cuando el
	/// objetivo se queda entre las dos.
	static final double DRAW_BOW_DISTANCE = DRAW_SWORD_DISTANCE + 2.0;

	/// El primer slot del inventario que lleva el arma pedida, o {@code -1}.
	static int weaponSlotInInventory(MobEmployee mob, GuardWeapon weapon) {
		if (mob == null || weapon == null || weapon == GuardWeapon.NONE) {
			return -1;
		}
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack == null || stack.stackSize <= 0) {
				continue;
			}
			Item item = stack.getItem();
			if (weapon == GuardWeapon.BOW && isBow(item)) {
				return i;
			}
			if (weapon == GuardWeapon.SWORD && isSword(item)) {
				return i;
			}
		}
		return -1;
	}

	/// Elige el arma para el objetivo actual.
	///
	/// Un creeper siempre pide el arco; en el resto, el guardia saca la espada
	/// cuando el objetivo se acerca y vuelve al arco cuando se aleja. Las dos
	/// distancias no coinciden (histéresis) para que no cambie cada tick en la
	/// franja intermedia. Sin el arma alternativa, conserva la que lleva.
	static GuardWeapon chooseWeapon(
		GuardWeapon current,
		double distance,
		boolean hasSword,
		boolean hasBow,
		boolean hasArrows,
		boolean creeper
	) {
		if (creeper) {
			return hasBow && hasArrows ? GuardWeapon.BOW : current;
		}
		if (current == GuardWeapon.BOW) {
			return distance <= DRAW_SWORD_DISTANCE && hasSword ? GuardWeapon.SWORD : current;
		}
		if (current == GuardWeapon.SWORD) {
			return distance >= DRAW_BOW_DISTANCE && hasBow && hasArrows ? GuardWeapon.BOW : current;
		}
		return current;
	}

	/// El arma equipada del guardia, o {@code null} si el job state no es de guardia.
	public static GuardWeapon weaponOf(MobEmployee mob) {
		if (mob == null) {
			return null;
		}
		if (mob.jobState() instanceof GuardJobState state) {
			return state.weapon();
		}
		return null;
	}

	/// El slot del inventario donde está el arma equipada, o {@code -1}.
	public static int weaponSlotOf(MobEmployee mob) {
		if (mob == null || !(mob.jobState() instanceof GuardJobState state)) {
			return -1;
		}
		return state.weaponSlot();
	}

	/// Equipa un arma al guardia, tomándola de su propio inventario.
	///
	/// {@code weapon} {@link GuardWeapon#NONE} desequipa cualquier arma.
	public static void equipWeapon(MobEmployee mob, GuardWeapon weapon, int slot) {
		if (mob == null) {
			return;
		}
		if (mob.jobState() instanceof GuardJobState state) {
			state.setWeapon(weapon, slot);
		}
		publishWeapon(mob);
	}

	/// Devuelve el ItemStack del arma equipada, o null si no hay.
	public static ItemStack equippedWeaponStack(MobEmployee mob) {
		if (mob == null) {
			return null;
		}
		GuardWeapon w = weaponOf(mob);
		if (w == GuardWeapon.NONE) {
			return null;
		}
		int slot = weaponSlotOf(mob);
		if (slot < 0 || slot >= mob.inventory.getContainerSize()) {
			return null;
		}
		return mob.inventory.getItem(slot);
	}

	/// Si un ítem es un arco.
	public static boolean isBow(Item item) {
		return item == Items.TOOL_BOW;
	}

	/// Si un ítem es una espada.
	///
	/// Solo las espadas reales de BTA cuentan. No se usa {@code getDamageVsEntity}
	/// porque devuelve 1 por defecto para CUALQUIER ítem, lo que hacía que el
	/// empleado se "tragara" el palo de asignación.
	public static boolean isSword(Item item) {
		return item == Items.TOOL_SWORD_WOOD
			|| item == Items.TOOL_SWORD_STONE
			|| item == Items.TOOL_SWORD_IRON
			|| item == Items.TOOL_SWORD_GOLD
			|| item == Items.TOOL_SWORD_DIAMOND
			|| item == Items.TOOL_SWORD_STEEL;
	}

	// ------------------------------------------------------------------ flechas

	/// Si un ítem es una flecha.
	public static boolean isArrow(Item item) {
		return item == Items.AMMO_ARROW
			|| item == Items.AMMO_ARROW_GOLD
			|| item == Items.AMMO_ARROW_PURPLE
			|| item == Items.AMMO_ARROW_FLAMING;
	}

	/// Si el guardia tiene al menos una flecha en su inventario.
	public static boolean hasArrows(MobEmployee mob) {
		if (mob == null) {
			return false;
		}
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && isArrow(stack.getItem())) {
				return true;
			}
		}
		return false;
	}

	/// Consume una flecha del inventario del guardia y devuelve el ítem
	/// consumido, o {@code null} si no tiene ninguna.
	public static Item consumeArrow(MobEmployee mob) {
		if (mob == null) {
			return null;
		}
		for (int i = 0; i < mob.inventory.getContainerSize(); i++) {
			ItemStack stack = mob.inventory.getItem(i);
			if (stack != null && stack.stackSize > 0 && isArrow(stack.getItem())) {
				Item arrow = stack.getItem();
				stack.stackSize--;
				if (stack.stackSize <= 0) {
					mob.inventory.setItem(i, null);
				}
				return arrow;
			}
		}
		return null;
	}
}

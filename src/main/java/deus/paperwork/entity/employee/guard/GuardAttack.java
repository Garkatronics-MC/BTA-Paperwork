package deus.paperwork.entity.employee.guard;

import deus.brainless.Brainless;
import deus.brainless.agent.AgentMob;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.brainless.utils.Timer;
import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.DamageType;

/**
 * Ataca al objetivo actual. Respeta el modo de combate del guardia usando el
 * mismo alcance que {@link GuardApproach}:
 * <ul>
 *   <li>Con arco y flechas: dispara en cuanto el objetivo entra en el alcance
 *       del arco.</li>
 *   <li>Con espada, sin arma (o con arco sin flechas): golpea cuerpo a cuerpo
 *       en cuanto el acercamiento termina.</li>
 * </ul>
 *
 * <p>El ataque nunca se queda esperando para siempre: si no puede conectar
 * (objetivo que se aleja, objetivo inalcanzable, creeper sin arco) falla y el
 * cerebro vuelve a planificar. Antes no tenía timeout ni comprobaba el mismo
 * alcance que el acercamiento, así que un guardia con espada se plantaba a 3.0
 * bloques sin golpear ni moverse nunca más.
 */
public class GuardAttack implements Task {

	/// Si el objetivo está más lejos que el alcance + este margen, se suelta
	/// para volver a acercarse.
	private static final double ABANDON_MARGIN = 3.0;

	/// Ticks que el ataque puede quedarse en RUNNING sin conectar antes de
	/// devolver el control al cerebro.
	private static final long MAX_RUNNING_TICKS = 60;

	private final AgentMob mob;
	private final Timer timeout = Timer.fromTicks(MAX_RUNNING_TICKS);

	public GuardAttack(AgentMob mob) {
		this.mob = mob;
	}

	@Override
	public void start() {
		timeout.reset();
	}

	@Override
	public TaskStatus tick() {
		timeout.tick();

		Entity target = mob.getTarget();
		if (target == null || !target.isAlive()) return TaskStatus.SUCCESS;

		mob.face(target);

		double distance = mob.distanceTo(target);
		GuardWeapon weapon = weaponOf(mob);
		boolean hasArrows = mob instanceof MobEmployee employee && GuardJob.hasArrows(employee);
		double reach = GuardTargeting.attackReach(weapon, hasArrows, GuardTargeting.isCreeper(target));

		// Un creeper sin arco (o cualquier objetivo que no sepamos dañar) no se
		// ataca: mejor soltarlo que quedarse mirándolo para siempre.
		if (reach <= 0.0) {
			Brainless.LOGGER.debug("[guard] strike cannot engage {}", target.getClass().getSimpleName());
			return TaskStatus.FAILURE;
		}

		if (distance > reach + ABANDON_MARGIN) {
			Brainless.LOGGER.debug("[guard] strike lost target dist={} reach={}", distance, reach);
			return TaskStatus.FAILURE;
		}

		if (distance <= reach) {
			// Con arco, flechas y dentro del alcance de disparo: ataque a distancia.
			if (weapon == GuardWeapon.BOW && hasArrows) {
				shoot((MobEmployee) mob, target);
				Brainless.LOGGER.debug("[guard] bow shot at {} dist={}", target.getClass().getSimpleName(), distance);
				return TaskStatus.SUCCESS;
			}

			// Cuerpo a cuerpo: no golpear si el objetivo es un creeper demasiado
			// cerca (solo puede pasar si no hay arco, y entonces reach sería 0).
			if (!GuardTargeting.tooCloseToCreeper(target, mob)) {
				mob.attack(target, (float) distance);
				Brainless.LOGGER.debug("[guard] melee hit {} dist={}", target.getClass().getSimpleName(), distance);
				return TaskStatus.SUCCESS;
			}
		}

		if (timeout.hasElapsed()) {
			Brainless.LOGGER.debug("[guard] strike stuck dist={} reach={}, replanning", distance, reach);
			return TaskStatus.FAILURE;
		}
		return TaskStatus.RUNNING;
	}

	@Override
	public void stop(StopReason reason) {}

	/// Dispara el arco: aplica daño directo al objetivo (BTA 8.0.1 no tiene
	/// entidad de flecha separada, por tanto el impacto se resuelve como daño
	/// directo al alcance del arco).
	private static void shoot(MobEmployee mob, Entity target) {
		// Consume una flecha del inventario antes de disparar.
		GuardJob.consumeArrow(mob);
		int damage = bowDamage(mob);
		target.hurt(mob, damage, DamageType.COMBAT);
	}

	private static int bowDamage(MobEmployee employee) {
		GuardWeapon w = GuardJob.weaponOf(employee);
		if (w == GuardWeapon.BOW && employee.jobState() instanceof GuardJobState state) {
			int slot = state.weaponSlot();
			if (slot >= 0) {
				ItemStack stack = employee.inventory.getItem(slot);
				if (stack != null) {
					// Daño base del arco + un poco.
					return 5;
				}
			}
		}
		return 4;
	}

	private static GuardWeapon weaponOf(AgentMob mob) {
		if (mob instanceof MobEmployee employee) {
			GuardWeapon w = GuardJob.weaponOf(employee);
			if (w != null) {
				return w;
			}
		}
		return GuardWeapon.NONE;
	}
}

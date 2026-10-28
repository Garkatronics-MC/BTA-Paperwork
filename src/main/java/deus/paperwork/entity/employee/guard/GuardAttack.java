package deus.paperwork.entity.employee.guard;

import deus.brainless.Brainless;
import deus.brainless.agent.AgentMob;
import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.brainless.utils.Timer;
import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.projectile.ProjectileArrow;
import net.minecraft.core.entity.projectile.ProjectileArrowFlaming;
import net.minecraft.core.entity.projectile.ProjectileArrowGolden;
import net.minecraft.core.entity.projectile.ProjectileArrowPurple;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.Items;

/**
 * Ataca al objetivo actual. Respeta el modo de combate del guardia usando el
 * mismo alcance que {@link GuardApproach}:
 * <ul>
 *   <li>Con arco y flechas: lanza una {@link ProjectileArrow} real del tipo de
 *       flecha consumida, con una cadencia de un disparo por segundo.</li>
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

	/// Ticks entre dos flechas: un disparo por segundo, como un arco dibujado.
	private static final int BOW_COOLDOWN_TICKS = 20;

	/// Velocidad de la flecha. Es mayor que la del arco del jugador para que la
	/// caída por gravedad no haga fallar los tiros a la distancia del arco.
	private static final float ARROW_SPEED = 2.5f;

	private final AgentMob mob;
	private final Timer timeout = Timer.fromTicks(MAX_RUNNING_TICKS);
	private int bowCooldown = 0;

	public GuardAttack(AgentMob mob) {
		this.mob = mob;
	}

	@Override
	public void start() {
		timeout.reset();
		bowCooldown = 0;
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
			// Con arco, flechas y dentro del alcance de disparo: lanza una
			// flecha real y espera la cadencia antes de la siguiente.
			if (weapon == GuardWeapon.BOW && hasArrows) {
				if (bowCooldown > 0) {
					bowCooldown--;
					return TaskStatus.RUNNING;
				}
				if (mob instanceof MobEmployee employee) {
					if (!GuardTargeting.hasLineOfSight(employee, target)) {
						Brainless.LOGGER.debug("[guard] bow lost sight of {}, replanning",
							target.getClass().getSimpleName());
						return TaskStatus.FAILURE;
					}
					if (shoot(employee, target)) {
						bowCooldown = BOW_COOLDOWN_TICKS;
						timeout.reset();
						Brainless.LOGGER.debug("[guard] bow shot at {} dist={}",
							target.getClass().getSimpleName(), distance);
						return TaskStatus.RUNNING;
					}
				}
				Brainless.LOGGER.debug("[guard] bow has no arrow to shoot");
				return TaskStatus.FAILURE;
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

	/// Consume una flecha y lanza el proyectil del tipo correspondiente hacia
	/// el objetivo. Devuelve false si no había flecha que disparar.
	private static boolean shoot(MobEmployee mob, Entity target) {
		if (mob.world == null || mob.world.isClientSide) {
			return false;
		}

		Item arrowItem = GuardJob.consumeArrow(mob);
		if (arrowItem == null) {
			return false;
		}

		ProjectileArrow arrow = spawnArrow(mob, arrowItem);
		if (arrow == null) {
			return false;
		}

		double dx = target.x - arrow.x;
		double dy = (target.y + target.getHeadHeight()) - arrow.y;
		double dz = target.z - arrow.z;
		arrow.setHeadingPrecise(dx, dy, dz, ARROW_SPEED);

		mob.world.entityJoinedWorld(arrow);
		mob.world.playSoundAtEntity(mob, mob, "random.bow", 0.5f,
			0.8f + mob.random().nextFloat() * 0.4f);
		return true;
	}

	/// El proyectil que corresponde a la flecha consumida.
	private static ProjectileArrow spawnArrow(MobEmployee mob, Item arrowItem) {
		if (arrowItem == Items.AMMO_ARROW_GOLD) {
			return new ProjectileArrowGolden(mob.world, mob, false);
		}
		if (arrowItem == Items.AMMO_ARROW_PURPLE) {
			return new ProjectileArrowPurple(mob.world, mob, false);
		}
		if (arrowItem == Items.AMMO_ARROW_FLAMING) {
			return new ProjectileArrowFlaming(mob.world, mob, false);
		}
		return new ProjectileArrow(mob.world, mob, false, ProjectileArrow.TYPE_NORMAL);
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

package deus.paperwork.entity.employee.guard;

import deus.paperwork.core.ai.pathfinding.LineOfSight;
import deus.paperwork.core.util.PoscArea;
import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.monster.Enemy;
import net.minecraft.core.entity.monster.MobCreeper;
import net.minecraft.core.util.helper.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.joml.primitives.AABBd;

import java.util.Optional;

/// Cómo busca y pelea el guardia: qué hostile considerar objetivo, a qué
/// distancia quiere estar según el tipo de mob y si puede conservar el
/// objetivo que ya persigue.
public final class GuardTargeting {

	/// Radio de detección de un nuevo hostil (bloques).
	public static final double DETECTION_RADIUS = 24.0;

	/// Radio máximo antes de abandonar la persecución (bloques).
	public static final double LEASH_RADIUS = 36.0;

	/// Radio máximo, medido desde el guardia, al que se busca un hostil dentro
	/// de su zona de trabajo. Evita que un área enorme mande al guardia al otro
	/// lado del mapa o genere una consulta de entidades gigante.
	public static final double MAX_PATROL_PURSUIT = 64.0;

	/// Distancia preferida para luchar contra un creeper: se queda más lejos
	/// para evitar la explosión.
	public static final double CREEPER_KEEP_DISTANCE = 8.0;

	/// Distancia preferida contra un hostil normal (bloques).
	public static final double NORMAL_KEEP_DISTANCE = 5.0;

	/// Alcance del ataque a distancia con el arco (bloques).
	public static final double BOW_REACH = 10.0;

	/// Alcance del ataque cuerpo a cuerpo con espada (bloques).
	public static final double SWORD_REACH = 3.0;

	/// Alcance del ataque a puñetazos (sin arma).
	public static final double FIST_REACH = 2.5;

	/// Margen que el guardia deja al acercarse: se detiene un poco dentro del
	/// alcance de ataque para que el golpe siempre pueda conectar. Sin este
	/// margen, con espada se paraba en 3.0 y solo golpeaba a 2.5, quedándose
	/// quieto para siempre con el objetivo delante.
	public static final double APPROACH_MARGIN = 0.5;

	/// Diferencia mínima (bloques) para cambiar de objetivo por uno más
	/// cercano. Evita que dos hostiles a distancia parecida hagan dudar al
	/// guardia en cada tick.
	private static final double RETARGET_MARGIN = 4.0;

	/// Margen alrededor de la zona de trabajo dentro del cual el guardia sigue
	/// considerando un hostil. Fuera de ahí no persigue: su puesto manda.
	static final double PATROL_MARGIN = 8.0;

	/// Diferencia vertical máxima entre el guardia y un candidato (bloques).
	private static final double VERTICAL_REACH = 8.0;

	/// Distancia mínima a la que se detiene (nunca pegado al objetivo).
	private static final double MIN_APPROACH_DISTANCE = 0.5;

	private GuardTargeting() {}

	/// El hostil más cercano que el guardia puede atacar.
	///
	/// Con zona de trabajo, se busca dentro de ella (más un margen de
	/// patrulla): el guardia defiende su puesto y no se va a cazar lejos. Sin
	/// zona, se usa el radio de detección alrededor del guardia.
	public static Optional<Entity> findNearestHostile(MobEmployee mob) {
		if (mob == null || mob.world == null) {
			return Optional.empty();
		}

		GuardWeapon weapon = GuardJob.weaponOf(mob);
		boolean hasArrows = GuardJob.hasArrows(mob);
		GuardJobState state = mob.jobState() instanceof GuardJobState s ? s : null;
		AABBd box = searchBox(mob);

		Entity nearest = null;
		double nearestDistance = Double.MAX_VALUE;
		double maxPursuitSq = MAX_PATROL_PURSUIT * MAX_PATROL_PURSUIT;

		for (Entity candidate : mob.world.getEntitiesWithinAABB(Entity.class, box)) {
			if (!isHostile(candidate)) {
				continue;
			}
			if (attackReach(weapon, hasArrows, isCreeper(candidate)) <= 0.0) {
				// No hay forma de dañarlo (p. ej. un creeper sin arco): ignorarlo
				// en vez de perseguirlo y quedarse plantado a distancia.
				continue;
			}
			if (state != null && state.isTargetIgnored(candidate)) {
				// Se intentó alcanzar hace poco y no se pudo: dejar paso a
				// otros hostiles (o a comer) durante un rato.
				continue;
			}

			double distance = candidate.distanceToSqr(mob);
			if (distance > maxPursuitSq) {
				continue;
			}
			if (!isWatched(mob, candidate)) {
				continue;
			}
			if (!hasLineOfSight(mob, candidate)) {
				// Un hostil detrás de una pared no es un objetivo: el guardia
				// no debe dispararle ni intentar atravesar el muro para llegar.
				continue;
			}
			if (distance < nearestDistance) {
				nearestDistance = distance;
				nearest = candidate;
			}
		}

		return Optional.ofNullable(nearest);
	}

	/// Caja de búsqueda.
	///
	/// Con zona de trabajo, solo su área (más el margen de patrulla): el
	/// guardia no sale a cazar fuera de su puesto. Sin zona, el radio de
	/// detección alrededor del propio guardia.
	private static AABBd searchBox(MobEmployee mob) {
		if (mob.workArea.isEmpty()) {
			return MathHelper.aabbGrow(
				mob.bb,
				DETECTION_RADIUS,
				VERTICAL_REACH,
				DETECTION_RADIUS,
				new AABBd()
			);
		}

		PoscArea.Area2D area = mob.workArea.get();
		double minX = Math.min(area.a().x(), area.b().x()) - 0.5 - PATROL_MARGIN;
		double maxX = Math.max(area.a().x(), area.b().x()) + 1.5 + PATROL_MARGIN;
		double minZ = Math.min(area.a().z(), area.b().z()) - 0.5 - PATROL_MARGIN;
		double maxZ = Math.max(area.a().z(), area.b().z()) + 1.5 + PATROL_MARGIN;

		// Una zona enorme no debe traducirse en una consulta de entidades por
		// todo el mundo: se recorta al radio de persecución alrededor del mob.
		minX = Math.max(minX, mob.x - MAX_PATROL_PURSUIT);
		maxX = Math.min(maxX, mob.x + MAX_PATROL_PURSUIT);
		minZ = Math.max(minZ, mob.z - MAX_PATROL_PURSUIT);
		maxZ = Math.min(maxZ, mob.z + MAX_PATROL_PURSUIT);
		if (minX > maxX || minZ > maxZ) {
			// Sin solape: caja vacía, no hay candidatos.
			return new AABBd(mob.x, mob.y, mob.z, mob.x, mob.y, mob.z);
		}

		return new AABBd(
			minX, mob.y - VERTICAL_REACH, minZ,
			maxX, mob.y + VERTICAL_REACH, maxZ
		);
	}

	/// Si el candidato está dentro del área de vigilancia del guardia: su zona
	/// de trabajo (con margen) o, si no tiene, el radio de detección.
	private static boolean isWatched(MobEmployee mob, Entity candidate) {
		if (Math.abs(candidate.y - mob.y) > VERTICAL_REACH) {
			return false;
		}

		if (mob.workArea.isPresent()) {
			return isInsidePatrolZone(mob, candidate);
		}

		double dx = candidate.x - mob.x;
		double dz = candidate.z - mob.z;
		return dx * dx + dz * dz <= DETECTION_RADIUS * DETECTION_RADIUS;
	}

	/// Si el candidato cae dentro de la zona de trabajo más el margen de
	/// patrulla (solo X/Z: la altura ya la limita {@link #isWatched}).
	private static boolean isInsidePatrolZone(MobEmployee mob, Entity candidate) {
		return mob.workArea
			.map(area -> insidePatrolZone(area, candidate.x, candidate.z))
			.orElse(true);
	}

	/// La regla pura de {@link #isInsidePatrolZone(MobEmployee, Entity)}:
	/// dentro del rectángulo del área, con {@link #PATROL_MARGIN} de holgura.
	static boolean insidePatrolZone(PoscArea.Area2D area, double x, double z) {
		int minX = Math.min(area.a().x(), area.b().x());
		int maxX = Math.max(area.a().x(), area.b().x());
		int minZ = Math.min(area.a().z(), area.b().z());
		int maxZ = Math.max(area.a().z(), area.b().z());
		return x >= minX - PATROL_MARGIN
			&& x < maxX + 1.0 + PATROL_MARGIN
			&& z >= minZ - PATROL_MARGIN
			&& z < maxZ + 1.0 + PATROL_MARGIN;
	}

	/// Si el objetivo ya perseguido sigue válido, atacable y dentro del puesto.
	///
	/// Con zona de trabajo, el límite es la zona más el margen de patrulla: si
	/// el mob huye de ahí, el guardia lo deja ir y vuelve a su puesto. Sin
	/// zona, se aplica el lazo radial de siempre.
	public static boolean canKeepTarget(MobEmployee mob, @Nullable Entity target) {
		if (mob == null || target == null || !isHostile(target)) {
			return false;
		}
		if (mob.jobState() instanceof GuardJobState state && state.isTargetIgnored(target)) {
			return false;
		}
		if (attackReach(mob, target) <= 0.0) {
			return false;
		}
		if (!hasLineOfSight(mob, target)) {
			return false;
		}
		if (mob.workArea.isPresent()) {
			return isInsidePatrolZone(mob, target);
		}
		return target.distanceToSqr(mob) <= LEASH_RADIUS * LEASH_RADIUS;
	}

	/// Si conviene dejar el objetivo actual por otro hostil más cercano.
	///
	/// Se cambia solo cuando el actual todavía no está al alcance y el nuevo
	/// está claramente más cerca: un guardia que ya está golpeando termina lo
	/// que tiene delante. Esto evita quedarse clavado persiguiendo un mob
	/// inalcanzable mientras aparecen otros al lado.
	public static boolean shouldSwitchTarget(MobEmployee mob, @Nullable Entity current, @Nullable Entity candidate) {
		if (mob == null || current == null || candidate == null || candidate == current) {
			return false;
		}
		if (!canKeepTarget(mob, candidate)) {
			return false;
		}
		if (current.distanceTo(mob) <= attackReach(mob, current) + 1.0) {
			return false;
		}
		double candidateDist = candidate.distanceToSqr(mob);
		double margin = RETARGET_MARGIN;
		return candidateDist + margin * margin < current.distanceToSqr(mob);
	}

	/// Si el mob es un creeper.
	public static boolean isCreeper(@Nullable Entity entity) {
		return entity instanceof MobCreeper;
	}

	/// A qué distancia quiere mantenerse el guardia del objetivo.
	///
	/// Un creeper siempre obliga a distancia de seguridad. Con arco se prefiere
	/// distancia de disparo; con espada o sin arma, distancia de cuerpo a cuerpo.
	public static double preferredDistance(MobEmployee mob, Entity target, GuardWeapon weapon) {
		if (isCreeper(target)) {
			return CREEPER_KEEP_DISTANCE;
		}
		return switch (weapon) {
			case BOW -> BOW_REACH;
			case SWORD -> SWORD_REACH;
			default -> FIST_REACH;
		};
	}

	/// Alcance real de ataque del guardia contra un objetivo concreto.
	///
	/// Es la única fuente de verdad: lo usan tanto el acercamiento como el
	/// ataque, de modo que no puede haber una franja en la que el guardia ya
	/// dejó de caminar pero todavía no puede golpear.
	public static double attackReach(MobEmployee mob, Entity target) {
		if (mob == null) {
			return 0.0;
		}
		return attackReach(GuardJob.weaponOf(mob), GuardJob.hasArrows(mob), isCreeper(target));
	}

	/// Variante pura (sin mob) del alcance de ataque.
	///
	/// {@code creeper} obliga a usar el arco: sin flechas no hay ataque
	/// posible y el alcance es 0 (el objetivo se ignora).
	public static double attackReach(GuardWeapon weapon, boolean hasArrows, boolean creeper) {
		if (creeper) {
			return weapon == GuardWeapon.BOW && hasArrows ? BOW_REACH : 0.0;
		}
		if (weapon == GuardWeapon.BOW) {
			// Un arco sin flechas se usa como puño: nunca se queda esperando
			// una flecha que no tiene.
			return hasArrows ? BOW_REACH : FIST_REACH;
		}
		return weapon == GuardWeapon.SWORD ? SWORD_REACH : FIST_REACH;
	}

	/// Distancia a la que el guardia deja de caminar hacia el objetivo.
	///
	/// Siempre queda un poco dentro de {@link #attackReach}: el ataque empieza
	/// en cuanto termina el acercamiento.
	public static double approachStopDistance(GuardWeapon weapon, boolean hasArrows, boolean creeper) {
		double reach = attackReach(weapon, hasArrows, creeper);
		if (reach <= 0.0) {
			return 0.0;
		}
		return Math.max(MIN_APPROACH_DISTANCE, reach - APPROACH_MARGIN);
	}

	/// Distancia de parada del guardia para su objetivo actual.
	public static double approachStopDistance(MobEmployee mob) {
		if (mob == null) {
			return NORMAL_KEEP_DISTANCE;
		}
		Entity target = mob.getTarget();
		return approachStopDistance(
			GuardJob.weaponOf(mob),
			GuardJob.hasArrows(mob),
			isCreeper(target)
		);
	}

	/// Si el guardia está lo suficientemente cerca del objetivo para atacar.
	public static boolean inAttackRange(MobEmployee mob, Entity target) {
		return target != null && target.distanceTo(mob) <= attackReach(mob, target);
	}

	/// Si el objetivo está demasiado cerca de un creeper y debe alejarse.
	public static boolean tooCloseToCreeper(Entity target, Entity mob) {
		return isCreeper(target) && target.distanceTo(mob) < CREEPER_KEEP_DISTANCE;
	}

	/// Si el guardia puede ver al objetivo (sin bloques sólidos en medio).
	///
	/// Se mide desde los ojos de ambos: un muro, un techo o una pared entre
	/// ellos invalida el objetivo, aunque esté dentro del radio de detección.
	public static boolean hasLineOfSight(MobEmployee mob, @Nullable Entity target) {
		return mob != null && target != null && LineOfSight.clear(mob.world, mob, target);
	}

	public static boolean isHostile(@Nullable Entity entity) {
		return entity instanceof Enemy && entity.isAlive() && !entity.isRemoved();
	}
}

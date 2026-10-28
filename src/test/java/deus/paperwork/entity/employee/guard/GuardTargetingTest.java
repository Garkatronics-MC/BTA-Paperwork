package deus.paperwork.entity.employee.guard;

import deus.paperwork.core.util.PoscArea;
import net.minecraft.core.world.pos.TilePos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Los alcances del combate, sin un World.
///
/// Protegen el bug que dejaba al guardia congelado: el acercamiento se
/// detenía a una distancia mayor que el alcance del ataque, así que el mob se
/// quedaba quieto con el objetivo delante, sin golpearlo y sin volver a
/// planificar (y con el hambre suprimida por tener objetivo). El acercamiento
/// debe terminar SIEMPRE dentro del alcance de ataque.
class GuardTargetingTest {

	@Test
	@DisplayName("con espada el acercamiento termina dentro del alcance del golpe")
	void swordStopsInsideSwordReach() {
		double reach = GuardTargeting.attackReach(GuardWeapon.SWORD, false, false);
		double stop = GuardTargeting.approachStopDistance(GuardWeapon.SWORD, false, false);

		assertEquals(GuardTargeting.SWORD_REACH, reach, 1e-9);
		assertTrue(stop > 0.0, "stop distance must be positive");
		assertTrue(stop < reach,
			"sword stop=" + stop + " must be inside reach=" + reach
				+ " or the guard freezes in the gap");
	}

	@Test
	@DisplayName("con arco y flechas el acercamiento termina dentro del alcance del arco")
	void bowStopsInsideBowReach() {
		double reach = GuardTargeting.attackReach(GuardWeapon.BOW, true, false);
		double stop = GuardTargeting.approachStopDistance(GuardWeapon.BOW, true, false);

		assertEquals(GuardTargeting.BOW_REACH, reach, 1e-9);
		assertTrue(stop > 0.0);
		assertTrue(stop < reach, "bow stop=" + stop + " must be inside reach=" + reach);
	}

	@Test
	@DisplayName("un arco sin flechas se usa como puño, no se queda esperando")
	void bowWithoutArrowsFallsBackToFist() {
		double reach = GuardTargeting.attackReach(GuardWeapon.BOW, false, false);
		double stop = GuardTargeting.approachStopDistance(GuardWeapon.BOW, false, false);

		assertEquals(GuardTargeting.FIST_REACH, reach, 1e-9);
		assertTrue(stop < reach);
	}

	@Test
	@DisplayName("sin arma el acercamiento también termina dentro del alcance")
	void fistsStopInsideFistReach() {
		double reach = GuardTargeting.attackReach(GuardWeapon.NONE, false, false);
		double stop = GuardTargeting.approachStopDistance(GuardWeapon.NONE, false, false);

		assertEquals(GuardTargeting.FIST_REACH, reach, 1e-9);
		assertTrue(stop < reach);
	}

	@Test
	@DisplayName("un creeper sin arco no tiene alcance: se ignora en vez de congelarse")
	void creeperWithoutBowHasNoReach() {
		assertEquals(0.0, GuardTargeting.attackReach(GuardWeapon.NONE, false, true), 1e-9);
		assertEquals(0.0, GuardTargeting.attackReach(GuardWeapon.SWORD, false, true), 1e-9);
		assertEquals(0.0, GuardTargeting.attackReach(GuardWeapon.BOW, false, true), 1e-9);
		assertEquals(0.0, GuardTargeting.approachStopDistance(GuardWeapon.SWORD, false, true), 1e-9);
	}

	@Test
	@DisplayName("un creeper con arco y flechas se ataca a distancia")
	void creeperWithBowIsRanged() {
		double reach = GuardTargeting.attackReach(GuardWeapon.BOW, true, true);
		double stop = GuardTargeting.approachStopDistance(GuardWeapon.BOW, true, true);

		assertEquals(GuardTargeting.BOW_REACH, reach, 1e-9);
		assertTrue(stop > GuardTargeting.CREEPER_KEEP_DISTANCE,
			"the guard must shoot a creeper from a safe distance");
		assertTrue(stop < reach);
	}

	@Test
	@DisplayName("todo alcance atacable tiene una parada estrictamente menor")
	void everyEngageableReachStopsInside() {
		for (GuardWeapon weapon : GuardWeapon.values()) {
			for (boolean arrows : new boolean[]{false, true}) {
				for (boolean creeper : new boolean[]{false, true}) {
					double reach = GuardTargeting.attackReach(weapon, arrows, creeper);
					double stop = GuardTargeting.approachStopDistance(weapon, arrows, creeper);
					if (reach <= 0.0) {
						assertEquals(0.0, stop, 1e-9, weapon + " arrows=" + arrows + " creeper=" + creeper);
					} else {
						assertTrue(stop < reach,
							weapon + " arrows=" + arrows + " creeper=" + creeper
								+ ": stop=" + stop + " reach=" + reach);
					}
				}
			}
		}
	}

	@Test
	@DisplayName("la zona de patrulla incluye un margen, pero no se extiende sin límite")
	void patrolZoneHasAMarginButNotUnlimited() {
		PoscArea.Area2D area = new PoscArea.Area2D(
			new TilePos(0, 64, 0),
			new TilePos(4, 64, 4)
		);
		double margin = GuardTargeting.PATROL_MARGIN;

		// Dentro del área.
		assertTrue(GuardTargeting.insidePatrolZone(area, 0, 0));
		assertTrue(GuardTargeting.insidePatrolZone(area, 4, 4));

		// Justo dentro del margen.
		assertTrue(GuardTargeting.insidePatrolZone(area, -margin + 0.01, 2));
		assertTrue(GuardTargeting.insidePatrolZone(area, 4 + 1 + margin - 0.01, 2));

		// Fuera del margen: el guardia no debe salir a perseguir tan lejos.
		assertFalse(GuardTargeting.insidePatrolZone(area, -margin - 1, 2));
		assertFalse(GuardTargeting.insidePatrolZone(area, 4 + 1 + margin + 1, 2));
		assertFalse(GuardTargeting.insidePatrolZone(area, 2, -margin - 1));
		assertFalse(GuardTargeting.insidePatrolZone(area, 2, 4 + 1 + margin + 1));
	}
}

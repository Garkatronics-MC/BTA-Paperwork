package deus.paperwork.entity.employee.guard;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The guard switches weapons with the distance to the target: sword when it
/// is close enough to hit, bow when it runs away. The two thresholds differ so
/// it does not flicker in the middle. A creeper always wants the bow.
class GuardWeaponChoiceTest {

	@Test
	@DisplayName("con el objetivo encima, el arco se cambia por la espada")
	void closeTargetDrawsTheSword() {
		assertEquals(
			GuardWeapon.SWORD,
			GuardJob.chooseWeapon(GuardWeapon.BOW, 3.0, true, true, true, false)
		);
	}

	@Test
	@DisplayName("en la franja intermedia el arco se queda quieto")
	void middleBandKeepsTheBow() {
		assertEquals(
			GuardWeapon.BOW,
			GuardJob.chooseWeapon(GuardWeapon.BOW, 5.0, true, true, true, false)
		);
	}

	@Test
	@DisplayName("en la franja intermedia la espada también se queda quieta")
	void middleBandKeepsTheSword() {
		assertEquals(
			GuardWeapon.SWORD,
			GuardJob.chooseWeapon(GuardWeapon.SWORD, 5.0, true, true, true, false)
		);
	}

	@Test
	@DisplayName("si el objetivo se aleja, la espada se cambia por el arco")
	void farTargetDrawsTheBow() {
		assertEquals(
			GuardWeapon.BOW,
			GuardJob.chooseWeapon(GuardWeapon.SWORD, 7.0, true, true, true, false)
		);
	}

	@Test
	@DisplayName("sin espada el arco sigue siendo el arma")
	void noSwordKeepsTheBow() {
		assertEquals(
			GuardWeapon.BOW,
			GuardJob.chooseWeapon(GuardWeapon.BOW, 2.0, false, true, true, false)
		);
	}

	@Test
	@DisplayName("sin flechas la espada sigue siendo el arma")
	void noArrowsKeepsTheSword() {
		assertEquals(
			GuardWeapon.SWORD,
			GuardJob.chooseWeapon(GuardWeapon.SWORD, 8.0, true, true, false, false)
		);
	}

	@Test
	@DisplayName("contra un creeper siempre se prefiere el arco")
	void creeperPrefersTheBow() {
		assertEquals(
			GuardWeapon.BOW,
			GuardJob.chooseWeapon(GuardWeapon.SWORD, 2.0, true, true, true, true)
		);
	}

	@Test
	@DisplayName("un creeper sin arco no cambia la espada")
	void creeperWithoutBowKeepsTheSword() {
		assertEquals(
			GuardWeapon.SWORD,
			GuardJob.chooseWeapon(GuardWeapon.SWORD, 2.0, true, false, false, true)
		);
	}
}

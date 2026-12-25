package deus.paperwork.entity.employee;

import deus.brainless.drive.Drive;
import deus.brainless.drive.Drives;
import deus.brainless.drive.Proposal;
import deus.brainless.limbic.Psyche;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The "can I actually satisfy this need?" inputs, without a World.
///
/// These protect the two loops that made employees retry impossible plans
/// forever:
/// - hunger without a stocked food place kept selecting goto_food, which
///   failed instantly with "target empty";
/// - laziness alone kept selecting rest even at almost zero fatigue, so the
///   employee walked to the bed, found the rest already satisfied, and
///   immediately planned the same trip again.
class EmployeeNeedsTest {

	@Test
	@DisplayName("sin comida disponible no se propone el drive de hambre")
	void noFoodDoesNotProposeHunger() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("hunger", 1.0);
		psyche.set("food_available", 0.0);

		assertFalse(hasDrive(psyche.proposals(), Drives.HUNGER), "hungry but nowhere to eat");
	}

	@Test
	@DisplayName("con comida disponible el hambre sí propone comer")
	void foodProposesHunger() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("hunger", 1.0);
		psyche.set("food_available", 1.0);

		assertTrue(hasDrive(psyche.proposals(), Drives.HUNGER), "hungry with food available");
	}

	@Test
	@DisplayName("la pereza sola no propone descansar si no hay fatiga")
	void lazinessAloneDoesNotProposeRest() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("fatigue", 0.001);
		psyche.set("trait_lazy", 1.0);
		psyche.set("rest_available", 1.0);

		assertFalse(hasDrive(psyche.proposals(), Drives.FATIGUE), "lazy but not tired");
	}

	@Test
	@DisplayName("con fatiga real se propone descansar")
	void fatigueProposesRest() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("fatigue", 1.0);
		psyche.set("rest_available", 1.0);

		assertTrue(hasDrive(psyche.proposals(), Drives.FATIGUE), "tired with a rest place");
	}

	@Test
	@DisplayName("sin zona de descanso no se propone descansar")
	void noRestPlaceDoesNotProposeRest() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("fatigue", 1.0);
		psyche.set("rest_available", 0.0);

		assertFalse(hasDrive(psyche.proposals(), Drives.FATIGUE), "tired but nowhere to rest");
	}

	private static boolean hasDrive(List<Proposal> proposals, Drive drive) {
		return proposals.stream().anyMatch(p -> p.drive().equals(drive));
	}
}

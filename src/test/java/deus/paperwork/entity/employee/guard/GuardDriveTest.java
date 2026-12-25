package deus.paperwork.entity.employee.guard;

import deus.brainless.drive.Drive;
import deus.brainless.drive.Drives;
import deus.brainless.drive.Proposal;
import deus.brainless.limbic.Psyche;
import deus.brainless.limbic.Temperament;
import deus.paperwork.core.ai.PaperworkDrives;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The guard drive selection, without a World.
///
/// These are the pure inputs the job feeds the agent every tick: whether
/// there is a target and which weapon mode is active. They protect two bugs
/// that are invisible in a screenshot but make the guard stand still:
/// - a melee target must propose the melee drive (the old formula multiplied
///   by -1 and clamped it to zero, so the melee drive never fired);
/// - no target must propose neither guard drive, so the fallback wander can
///   move the employee.
class GuardDriveTest {

	@Test
	@DisplayName("sin objetivo no se propone ningún drive de guardia (deja vagar)")
	void noTargetProposesNoGuardDrive() {
		Psyche psyche = new Psyche(GuardAgent.buildTemperament().compile());
		psyche.set(GuardAgent.GUARD_MODE_INPUT, 0.0);
		// guard_has_target keeps its default of 0: there is nothing to fight.

		List<Proposal> proposals = psyche.proposals();

		assertFalse(hasDrive(proposals, PaperworkDrives.GUARD_MELEE), "melee without target");
		assertFalse(hasDrive(proposals, PaperworkDrives.GUARD_RANGED), "ranged without target");
	}

	@Test
	@DisplayName("objetivo cuerpo a cuerpo propone el drive melee, no el ranged")
	void meleeTargetProposesMelee() {
		Psyche psyche = new Psyche(GuardAgent.buildTemperament().compile());
		psyche.set(GuardAgent.GUARD_HAS_TARGET_INPUT, 1.0);
		psyche.set(GuardAgent.GUARD_MODE_INPUT, 0.0);

		List<Proposal> proposals = psyche.proposals();

		assertTrue(hasDrive(proposals, PaperworkDrives.GUARD_MELEE), "melee target");
		assertFalse(hasDrive(proposals, PaperworkDrives.GUARD_RANGED), "melee target must not be ranged");
	}

	@Test
	@DisplayName("objetivo a distancia propone el drive ranged, no el melee")
	void rangedTargetProposesRanged() {
		Psyche psyche = new Psyche(GuardAgent.buildTemperament().compile());
		psyche.set(GuardAgent.GUARD_HAS_TARGET_INPUT, 1.0);
		psyche.set(GuardAgent.GUARD_MODE_INPUT, 1.0);

		List<Proposal> proposals = psyche.proposals();

		assertTrue(hasDrive(proposals, PaperworkDrives.GUARD_RANGED), "ranged target");
		assertFalse(hasDrive(proposals, PaperworkDrives.GUARD_MELEE), "ranged target must not be melee");
	}

	@Test
	@DisplayName("con objetivo, el hambre no aparta al guardia del combate")
	void aTargetSuppressesHunger() {
		Psyche psyche = new Psyche(GuardAgent.buildTemperament().compile());
		psyche.set("hunger", 1.0);

		// Without a target, extreme hunger proposes HUNGER as usual.
		psyche.set(GuardAgent.GUARD_HAS_TARGET_INPUT, 0.0);
		assertTrue(hasDrive(psyche.proposals(), Drives.HUNGER), "hungry without target");

		// With a hostile nearby, a healthy guard keeps fighting: even if hunger
		// is proposed, combat wins arbitration.
		psyche.set(GuardAgent.GUARD_HAS_TARGET_INPUT, 1.0);
		psyche.set(GuardAgent.GUARD_MODE_INPUT, 0.0);
		List<Proposal> inCombat = psyche.proposals();
		Proposal melee = proposal(inCombat, PaperworkDrives.GUARD_MELEE);
		Proposal hunger = proposal(inCombat, Drives.HUNGER);
		assertNotNull(melee, "a healthy guard must keep the combat drive");
		assertTrue(hunger == null || melee.priority() > hunger.priority(),
			"combat must outrank hunger while healthy");
	}

	@Test
	@DisplayName("herido, el guardia quiere comer aunque tenga un objetivo delante")
	void lowHealthWithTargetProposesHunger() {
		Psyche psyche = new Psyche(GuardAgent.buildTemperament().compile());
		psyche.set("hunger", 0.3);
		psyche.set("health", 0.2);
		psyche.set("low_health", 0.8);
		psyche.set(GuardAgent.GUARD_HAS_TARGET_INPUT, 1.0);
		psyche.set(GuardAgent.GUARD_MODE_INPUT, 0.0);

		List<Proposal> proposals = psyche.proposals();

		Proposal hunger = proposal(proposals, Drives.HUNGER);
		Proposal melee = proposal(proposals, PaperworkDrives.GUARD_MELEE);
		assertNotNull(hunger, "a badly hurt guard must want to eat even with a target");
		assertNotNull(melee, "the guard drive must still be proposed");
		assertTrue(hunger.priority() > melee.priority(),
			"eating (priority=" + hunger.priority() + ") must outrank combat (priority="
				+ melee.priority() + ") when health is low");
	}

	@Test
	@DisplayName("a mitad de vida el guardia ya prioriza comer sobre pelear")
	void halfHealthWithTargetPrefersEating() {
		Psyche psyche = new Psyche(GuardAgent.buildTemperament().compile());
		psyche.set("hunger", 0.5);
		psyche.set("health", 0.5);
		psyche.set("low_health", 0.5);
		psyche.set(GuardAgent.GUARD_HAS_TARGET_INPUT, 1.0);
		psyche.set(GuardAgent.GUARD_MODE_INPUT, 0.0);

		List<Proposal> proposals = psyche.proposals();

		Proposal hunger = proposal(proposals, Drives.HUNGER);
		Proposal melee = proposal(proposals, PaperworkDrives.GUARD_MELEE);
		assertNotNull(hunger, "a guard at half health must want to eat");
		assertNotNull(melee);
		assertTrue(hunger.priority() > melee.priority(),
			"eating must outrank combat at half health");
	}

	private static Proposal proposal(List<Proposal> proposals, Drive drive) {
		return proposals.stream()
			.filter(p -> p.drive().equals(drive))
			.findFirst()
			.orElse(null);
	}

	private static boolean hasDrive(List<Proposal> proposals, Drive drive) {
		return proposals.stream().anyMatch(p -> p.drive().equals(drive));
	}
}

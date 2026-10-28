package deus.paperwork.entity.employee.guard;

import deus.brainless.drive.Drive;
import deus.brainless.limbic.Temperament;
import deus.paperwork.core.ai.PaperworkDrives;
import deus.paperwork.entity.employee.EmployeeBrain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The guard's drives and inputs must stay inside the guard brain.
///
/// A job extension always runs on a copy of the shared employee template. This
/// is the regression guard for a leaked drive making every plain employee want
/// to fight (or rest, or eat) like a specialised job.
class GuardBrainIsolationTest {

	@Test
	@DisplayName("los drives de guardia viven en el cerebro del guardia")
	void guardBrainContainsItsOwnDrives() {
		Temperament guard = GuardAgent.buildTemperament();

		assertTrue(guard.declaredDrives().contains(PaperworkDrives.GUARD_MELEE), "guard_melee missing");
		assertTrue(guard.declaredDrives().contains(PaperworkDrives.GUARD_RANGED), "guard_ranged missing");
		assertTrue(guard.getNodes().containsKey(GuardAgent.GUARD_HAS_TARGET_INPUT),
			"guard_has_target missing");
	}

	@Test
	@DisplayName("extender el cerebro con el guardia no filtra sus drives al template base")
	void guardExtensionDoesNotLeakIntoTheBaseTemplate() {
		// Build a guard brain first: a leak would have mutated the shared
		// template before this point.
		GuardAgent.buildTemperament();

		Temperament base = EmployeeBrain.temperament(t -> {});
		Set<Drive> baseDrives = base.declaredDrives();

		assertFalse(baseDrives.contains(PaperworkDrives.GUARD_MELEE), "guard_melee leaked into the base template");
		assertFalse(baseDrives.contains(PaperworkDrives.GUARD_RANGED), "guard_ranged leaked into the base template");
		assertFalse(base.getNodes().containsKey(GuardAgent.GUARD_HAS_TARGET_INPUT),
			"guard_has_target leaked into the base template");
	}
}

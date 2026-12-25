package deus.paperwork.entity.employee;

import deus.brainless.drive.Drive;
import deus.brainless.drive.Proposal;
import deus.brainless.limbic.Psyche;
import deus.paperwork.core.ai.PaperworkDrives;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The social drive selection, without a World.
///
/// It protects the two halves of the feature: an isolated employee must not
/// propose the drive (there is nobody to talk to), and sociability must make
/// the same loneliness feel more urgent.
class SocialDriveTest {

	@Test
	@DisplayName("sin otro empleado cerca no se propone el drive social")
	void noPartnerProposesNoSocialDrive() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("loneliness", 1.0);
		psyche.set(MobEmployeeAgent.SOCIAL_PARTNER_INPUT, 0.0);

		assertFalse(hasDrive(psyche.proposals(), PaperworkDrives.SOCIAL),
			"alone in the world must not want to socialise");
	}

	@Test
	@DisplayName("con otro empleado cerca y soledad alta se propone el drive social")
	void lonelyWithPartnerProposesSocial() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("loneliness", 1.0);
		psyche.set(MobEmployeeAgent.SOCIAL_PARTNER_INPUT, 1.0);

		assertTrue(hasDrive(psyche.proposals(), PaperworkDrives.SOCIAL), "lonely employee with a partner");
	}

	@Test
	@DisplayName("sin soledad no se propone socializar")
	void satisfiedEmployeeDoesNotProposeSocial() {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("loneliness", 0.05);
		psyche.set("trait_social", 1.0);
		psyche.set(MobEmployeeAgent.SOCIAL_PARTNER_INPUT, 1.0);

		assertFalse(hasDrive(psyche.proposals(), PaperworkDrives.SOCIAL), "low loneliness must end the drive");
	}

	@Test
	@DisplayName("un empleado más sociable siente más urgencia social")
	void sociabilityRaisesSocialPriority() {
		Proposal shy = socialProposal(0.3);
		Proposal outgoing = socialProposal(1.0);

		assertTrue(outgoing.priority() > shy.priority(),
			"outgoing priority=" + outgoing.priority() + " must beat shy priority=" + shy.priority());
	}

	private static Proposal socialProposal(double sociability) {
		Psyche psyche = new Psyche(MobEmployeeAgent.buildTemperament().compile());
		psyche.set("loneliness", 0.9);
		psyche.set("trait_social", sociability);
		psyche.set(MobEmployeeAgent.SOCIAL_PARTNER_INPUT, 1.0);

		return psyche.proposals().stream()
			.filter(p -> p.drive().equals(PaperworkDrives.SOCIAL))
			.findFirst()
			.orElseThrow(() -> new AssertionError("social drive not proposed for sociability " + sociability));
	}

	private static boolean hasDrive(List<Proposal> proposals, Drive drive) {
		return proposals.stream().anyMatch(p -> p.drive().equals(drive));
	}
}

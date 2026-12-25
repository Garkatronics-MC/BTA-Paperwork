package deus.paperwork.entity.employee.job;

import deus.paperwork.entity.employee.chef.ChefJob;
import deus.paperwork.entity.employee.farmer.FarmerJob;
import deus.paperwork.entity.employee.guard.GuardJob;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Each job names its own uniform and the bones its accessories follow, so the
/// employee and the renderer never switch on a job id.
class JobPresentationTest {

	private static final String DEFAULT_UNIFORM =
		"/assets/paperwork/textures/entity/employee/uniforms/default.png";

	@Test
	void eachJobNamesItsUniform() {
		assertEquals("/assets/paperwork/textures/entity/employee/uniforms/chef.png",
			new ChefJob().uniformTexture());
		assertEquals("/assets/paperwork/textures/entity/employee/uniforms/farmer.png",
			new FarmerJob().uniformTexture());
		assertEquals(DEFAULT_UNIFORM, new PlainJob().uniformTexture());
		assertEquals(DEFAULT_UNIFORM, new GuardJob().uniformTexture());
	}

	@Test
	void theChefHatBoneFollowsTheHead() {
		EmployeeModelSpec spec = new ChefJob().modelSpec(null);

		assertEquals("toque", spec.headFollowBone());
		assertTrue(spec.bones().isEmpty());
	}

	@Test
	void theFarmerBagDoesNotFollowTheHead() {
		assertNull(new FarmerJob().modelSpec(null).headFollowBone());
	}

	@Test
	void aSpecWithoutABoneToFollowHasNone() {
		assertNull(EmployeeModelSpec.empty().headFollowBone());
		assertNull(new EmployeeModelSpec(java.util.List.of()).headFollowBone());
	}
	@Test
	void eachJobReturnsItsAccessorySet() {
		assertTrue(new PlainJob().accessories().isEmpty());
		assertTrue(new GuardJob().accessories().isEmpty());
		assertEquals("toque", new ChefJob().accessories().get(0).model());
		assertEquals("farmer_bag", new FarmerJob().accessories().get(0).model());
	}

}

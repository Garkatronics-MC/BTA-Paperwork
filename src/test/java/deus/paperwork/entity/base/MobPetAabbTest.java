package deus.paperwork.entity.base;

import deus.paperwork.entity.clippy.MobClippy;
import deus.paperwork.support.TestWorld;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobPetAabbTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void thePetAiRunsWithoutTheAabbClassCastCrash() {
		TestWorld world = new TestWorld();
		MobClippy pet = new MobClippy(world);
		// The sheep search branch triggers with probability 1/100 per AI tick:
		// a few hundred ticks are enough to hit it deterministically enough.
		for (int i = 0; i < 600; i++) {
			pet.updateAI();
		}
	}

	@Test
	void theBigPaperPlaneHasItsOwnRendererModelEntry() throws Exception {
		try (InputStream in = getClass().getResourceAsStream("/assets/paperwork/models/entity/models.json")) {
			assertNotNull(in);
			String models = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			int entry = models.indexOf("\"paperwork:entity_big_paperplane\"");
			assertTrue(entry >= 0, "models.json declares the big paper plane renderer entry");
			assertTrue(models.substring(entry, models.indexOf('}', entry)).contains("geometry.paperwork.paperplane"));
		}
	}
}

package deus.paperwork.entity.clippy;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.support.TestWorld;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobClippyTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void sittingTamedAndOwnerSurviveSaveAndLoad() {
		TestWorld world = new TestWorld();
		UUID owner = UUID.randomUUID();
		MobClippy pet = new MobClippy(world);
		pet.setTamed(true);
		pet.setSitting(true);
		pet.setOwner(owner);

		CompoundTag tag = new CompoundTag();
		pet.addAdditionalSaveData(tag);

		MobClippy loaded = new MobClippy(world);
		loaded.readAdditionalSaveData(tag);

		assertTrue(loaded.isTamed());
		assertTrue(loaded.isSitting());
		assertEquals(owner, loaded.getOwner());
	}

	@Test
	void theClippyModelAndBothTexturesAreDeclared() throws Exception {
		String models = read("/assets/paperwork/models/entity/models.json");
		assertTrue(models.contains("\"paperwork:clippy\""), "models.json declares the clippy renderer entry");
		assertTrue(models.contains("geometry.paperwork.clippy"), "models.json maps clippy to its model");
		String geo = read("/assets/paperwork/models/entity/clippy.geo.json");
		assertTrue(geo.contains("\"identifier\": \"geometry.paperwork.clippy\""), "the geo file declares the clippy model");
		assertNotNull(getClass().getResource("/assets/paperwork/textures/entity/clippy/clippy.png"));
		assertNotNull(getClass().getResource("/assets/paperwork/textures/entity/clippy/sit_clippy.png"));
	}

	private static String read(String path) throws Exception {
		try (InputStream in = MobClippyTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing resource " + path);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}

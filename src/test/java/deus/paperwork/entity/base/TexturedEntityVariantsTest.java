package deus.paperwork.entity.base;

import com.mojang.nbt.tags.CompoundTag;
import deus.paperwork.entity.donut.EntityDonut;
import deus.paperwork.entity.pigeon.MobPigeon;
import deus.paperwork.support.TestWorld;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Texture paths and variant persistence of the textured entities (pigeon and
/// donut). The test world's skin accessor always answers "0", so the path is
/// checked for the correct directory and extension.
class TexturedEntityVariantsTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void aDonutTextureResolvesToAnExistingFileWithoutTheOneSuffix() {
		EntityDonut donut = new EntityDonut(new TestWorld());

		assertTrue(donut.getEntityTexture().endsWith("/donut/0.png"), donut.getEntityTexture());
	}

	@Test
	void aDonutVariantSurvivesSaveAndLoad() {
		TestWorld world = new TestWorld();
		EntityDonut donut = new EntityDonut(world);
		donut.setSkinVariant(2);
		CompoundTag tag = new CompoundTag();
		donut.addAdditionalSaveData(tag);

		EntityDonut loaded = new EntityDonut(world);
		loaded.readAdditionalSaveData(tag);

		assertEquals(2, loaded.getSkinVariant());
	}

	@Test
	void aPigeonTextureResolvesToItsOwnDirectory() {
		MobPigeon pigeon = new MobPigeon(new TestWorld());

		assertTrue(pigeon.getEntityTexture().endsWith("/pigeon/0.png"), pigeon.getEntityTexture());
	}

	@Test
	void aPigeonVariantSurvivesSaveAndLoad() {
		TestWorld world = new TestWorld();
		MobPigeon pigeon = new MobPigeon(world);
		pigeon.setSkinVariant(2);
		CompoundTag tag = new CompoundTag();
		pigeon.addAdditionalSaveData(tag);

		MobPigeon loaded = new MobPigeon(world);
		loaded.readAdditionalSaveData(tag);

		assertEquals(2, loaded.getSkinVariant());
	}
}

package deus.paperwork;

import deus.paperwork.entity.cardboard_box.EntityCardboardBox;
import deus.paperwork.entity.clippy.MobClippy;
import deus.paperwork.entity.donut.EntityDonut;
import deus.paperwork.entity.office_chair.EntityOfficeChair;
import deus.paperwork.entity.paperplane.EntityPaperPlane;
import deus.paperwork.entity.pigeon.MobPigeon;
import deus.paperwork.entity.big_paperplane.EntityBigPaperPlane;
import deus.paperwork.entity.stapler_projectile.StaplerProjectile;
import deus.paperwork.support.TestWorld;
import deus.utils.initializers.EntityInitializer;
import net.minecraft.core.entity.EntityDispatcher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Registration of every non-employee entity gives it a stable id and a
/// translation key that the language file carries.
class EntityRegistrationTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
		EntityInitializer.initialize("deus.paperwork.entity");
	}

	@Test
	void everyEntityIsRegisteredWithItsNameKey() throws Exception {
		String lang;
		try (InputStream in = getClass().getResourceAsStream("/assets/paperwork/lang/en_US/en_US.lang")) {
			assertNotNull(in);
			lang = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		Object[][] entities = {
			{EntityPaperPlane.class, "paperplane"},
			{EntityBigPaperPlane.class, "entity_big_paperplane"},
			{EntityCardboardBox.class, "cardboard_box"},
			{EntityDonut.class, "donut"},
			{EntityOfficeChair.class, "office_chair"},
			{MobPigeon.class, "pigeon"},
			{MobClippy.class, "clippy"},
			{StaplerProjectile.class, "entity_stapler_projectile"}
		};
		for (Object[] pair : entities) {
			Class<?> entityClass = (Class<?>) pair[0];
			String id = (String) pair[1];
			EntityDispatcher.EntityDispatcherEntry<?> entry =
				EntityDispatcher.getInstance().entryForClass((Class) entityClass);
			assertNotNull(entry, entityClass.getSimpleName() + " is not registered");
			assertEquals(id, entry.namespaceID.value());
			assertEquals("entity.paperwork." + id + ".name", entry.nameKey);
			assertTrue(lang.contains(entry.nameKey + "="), "missing translation key " + entry.nameKey);
		}
	}

	@Test
	void theCommonStartupHookDoesNotReferenceClientTextures() throws Exception {
		try (InputStream in = Paperwork.class.getResourceAsStream("Paperwork.class")) {
			assertNotNull(in);
			String bytecode = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
			assertTrue(!bytecode.contains("TextureRegistry"),
				"Paperwork (common entrypoint) must not reference the client texture registry");
		}
	}
}

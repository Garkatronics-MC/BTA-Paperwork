package deus.paperwork;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The language file has to live where BTA loads it
/// (assets/<namespace>/lang/en_US/*.lang) and carry the keys the mod uses.
class LanguageFileTest {

	private static final String LANG_PATH = "/assets/paperwork/lang/en_US/en_US.lang";

	private static final String[] ITEM_KEYS = {
		"newsprint", "cardboard", "cardboard_tube",
		"armor_helmet_cardboard", "armor_chestplate_cardboard",
		"armor_leggings_cardboard", "armor_boots_cardboard",
		"paperplane", "big_paperplane",
		"cardboard_box_small", "cardboard_box_regular", "cardboard_box_medium", "cardboard_box_large",
		"letter", "closed_letter", "stapler", "iron_nugget", "pencil", "donut",
		"coffe_mug", "office_chair", "job", "work_area", "rest_area", "home_area", "food_area"
	};

	private static final String[] ENTITY_IDS = {
		"pigeon", "clippy", "donut", "paperplane", "entity_big_paperplane",
		"cardboard_box", "office_chair", "entity_stapler_projectile"
	};

	@Test
	void theLanguageFileIsWhereBtaLoadsIt() throws Exception {
		try (InputStream in = getClass().getResourceAsStream(LANG_PATH)) {
			assertNotNull(in, "the en_US lang file must be at " + LANG_PATH);
		}
		assertNull(getClass().getResource("/lang/paperwork/en_US.lang"), "the old unloaded path is gone");
	}

	@Test
	void everyItemEntityAndSubtitleIsTranslated() throws Exception {
		Set<String> keys = new HashSet<>();
		try (InputStream in = getClass().getResourceAsStream(LANG_PATH)) {
			assertNotNull(in);
			for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
				if (line.isBlank() || line.startsWith("#")) continue;
				int eq = line.indexOf('=');
				if (eq > 0) keys.add(line.substring(0, eq));
			}
		}

		for (String item : ITEM_KEYS) {
			String prefix = item.equals("letter") || item.equals("closed_letter") || item.equals("stapler")
				? "item.paperwork." : "item.";
			assertTrue(keys.contains(prefix + item + ".name"), "missing " + prefix + item + ".name");
		}
		for (String entity : ENTITY_IDS) {
			assertTrue(keys.contains("entity.paperwork." + entity + ".name"),
				"missing entity.paperwork." + entity + ".name");
		}
		assertTrue(keys.contains("subtitles.entity.donut.eaten"), "missing donut subtitle");
		assertTrue(keys.contains("subtitles.material.paper.put"), "missing paper subtitle");
		assertTrue(keys.contains("tile.paperwork.printer.name"), "missing printer block name");
	}

	@Test
	void theDeclaredModelsAllResolve() throws Exception {
		JsonObject models = readJson("/assets/paperwork/models/entity/models.json");
		Set<String> declared = new HashSet<>();
		for (JsonElement pathElement : models.getAsJsonArray("model_paths")) {
			String path = pathElement.getAsString();
			assertNotNull(getClass().getResource(path), "missing model path " + path);
			JsonObject geo = readJson(path);
			for (JsonElement geometry : geo.getAsJsonArray("minecraft:geometry")) {
				declared.add(geometry.getAsJsonObject().getAsJsonObject("description").get("identifier").getAsString());
			}
		}
		for (Map.Entry<String, JsonElement> renderer : models.getAsJsonObject("renderers").entrySet()) {
			for (Map.Entry<String, JsonElement> model : renderer.getValue().getAsJsonObject().entrySet()) {
				JsonElement value = model.getValue();
				String id = value.isJsonObject() ? value.getAsJsonObject().get("model").getAsString() : value.getAsString();
				if (id.startsWith("geometry.humanoid.")) continue;
				assertTrue(declared.contains(id),
					renderer.getKey() + " -> " + model.getKey() + " points at unknown model " + id);
			}
		}
	}

	private static JsonObject readJson(String path) throws Exception {
		try (InputStream in = LanguageFileTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing resource " + path);
			return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}
}

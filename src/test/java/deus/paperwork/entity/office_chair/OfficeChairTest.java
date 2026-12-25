package deus.paperwork.entity.office_chair;

import deus.paperwork.item.base.ItemSpawner;
import deus.paperwork.support.TestWorld;
import deus.utils.annotations.RegisterEntityRenderer;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfficeChairTest {

	@BeforeAll
	static void init() {
		TestWorld.initGame();
	}

	@Test
	void theChairHasARegisteredRenderer() {
		assertTrue(EntityOfficeChair.class.isAnnotationPresent(RegisterEntityRenderer.class),
			"the office chair must carry its renderer registration");
	}

	@Test
	void ejectingWithNoRiderIsASafeNoOp() {
		EntityOfficeChair chair = new EntityOfficeChair(new TestWorld());

		assertDoesNotThrow(chair::ejectRider);
		assertNull(chair.passenger);
	}

	@Test
	void theSpawnerPlacesTheChairEvenWithoutAPlayer() {
		TestWorld world = new TestWorld();
		ItemSpawner spawner = new ItemSpawner("office_chair_test", "paperwork:item/office_chair", 23099)
			.withEntity(EntityOfficeChair.class);

		assertTrue(spawner.placeAt(world, new ItemStack(Items.PAPER, 1), null, 3, 64, 4));
	}

	@Test
	void theChairModelAndTexturesArePresent() throws Exception {
		String models = read("/assets/paperwork/models/entity/models.json");
		assertTrue(models.contains("\"paperwork:office_chair\""), "the office chair renderer entry exists");
		assertTrue(models.contains("geometry.paperwork.office_chair"), "the office chair model is mapped");
		assertNotNull(getClass().getResource("/assets/paperwork/models/entity/office_chair.geo.json"));
		assertNotNull(getClass().getResource("/assets/paperwork/textures/entity/office_chair/office_chair.png"));
		assertNotNull(getClass().getResource("/assets/paperwork/textures/item/office_chair.png"));
	}

	private static String read(String path) throws Exception {
		try (InputStream in = OfficeChairTest.class.getResourceAsStream(path)) {
			assertNotNull(in, "missing resource " + path);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}

package deus.paperwork.gui.cardboard_box;

import deus.paperwork.entity.cardboard_box.BoxSize;
import deus.paperwork.entity.cardboard_box.EntityCardboardBox;
import deus.paperwork.item.ItemCardboardBox;
import deus.paperwork.support.TestWorld;
import net.minecraft.core.player.inventory.container.ContainerSimple;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoxSlotTest {

	private static ItemCardboardBox smallItem;
	private static ItemCardboardBox regularItem;
	private static ItemCardboardBox largeItem;

	@BeforeAll
	static void init() {
		TestWorld.initGame();
		smallItem = new ItemCardboardBox("box_test_small", "paperwork:item/cardboard_box_small", 23090, BoxSize.SMALL);
		regularItem = new ItemCardboardBox("box_test_regular", "paperwork:item/cardboard_box_regular", 23091, BoxSize.REGULAR);
		largeItem = new ItemCardboardBox("box_test_large", "paperwork:item/cardboard_box_large", 23092, BoxSize.LARGE);
	}

	private static ContainerSimple container(BoxSize size) {
		return new ContainerSimple("box", size.getSlots());
	}

	private static EntityCardboardBox box(BoxSize size) {
		EntityCardboardBox box = new EntityCardboardBox(new TestWorld());
		box.setBoxSize(size);
		return box;
	}

	@Test
	void aSmallBoxTakesAnythingButAnotherBox() {
		BoxSlot slot = new BoxSlot(container(BoxSize.SMALL), BoxSize.SMALL, false, 0, 0, 0);

		assertTrue(slot.mayPlace(new ItemStack(Items.PAPER, 1)));
		assertFalse(slot.mayPlace(new ItemStack(smallItem, 1)));
		assertFalse(slot.mayPlace(new ItemStack(regularItem, 1)));
		assertFalse(slot.mayPlace(new ItemStack(largeItem, 1)));
	}

	@Test
	void aLargerBoxTakesSmallerBoxesButNotItsOwnSizeOrBigger() {
		BoxSlot large = new BoxSlot(container(BoxSize.LARGE), BoxSize.LARGE, false, 0, 0, 0);

		assertTrue(large.mayPlace(new ItemStack(smallItem, 1)));
		assertTrue(large.mayPlace(new ItemStack(regularItem, 1)));
		assertFalse(large.mayPlace(new ItemStack(largeItem, 1)));

		BoxSlot regular = new BoxSlot(container(BoxSize.REGULAR), BoxSize.REGULAR, false, 0, 0, 0);
		assertTrue(regular.mayPlace(new ItemStack(smallItem, 1)));
		assertFalse(regular.mayPlace(new ItemStack(regularItem, 1)));
	}

	@Test
	void aLockedBoxTakesNothing() {
		BoxSlot slot = new BoxSlot(container(BoxSize.LARGE), BoxSize.LARGE, true, 0, 0, 0);

		assertFalse(slot.mayPlace(new ItemStack(Items.PAPER, 1)));
	}

	@Test
	void theClientPlayerMixinIsRegistered() throws Exception {
		try (InputStream in = getClass().getResourceAsStream("/paperwork.mixins.json")) {
			assertNotNull(in);
			String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			assertTrue(json.contains("PlayerLocalMixin"), "the cardboard box screen mixin is registered");
		}
	}
}

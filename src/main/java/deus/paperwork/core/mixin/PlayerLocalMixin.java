package deus.paperwork.core.mixin;

import deus.paperwork.block.printer.TileEntityPrinter;
import deus.paperwork.core.api.IPaperworkDisplay;
import deus.paperwork.entity.cardboard_box.BoxSize;
import deus.paperwork.entity.cardboard_box.EntityCardboardBox;
import deus.paperwork.gui.cardboard_box.ScreenCardboardBox;
import deus.paperwork.gui.printer.ScreenPrinter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.container.ContainerSimple;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// Lets the client player open the mod's screens. The interface lives in core
/// so server and common code only depend on IPaperworkDisplay, never on the
/// client screen classes.
@Mixin(value = PlayerLocal.class)
public class PlayerLocalMixin implements IPaperworkDisplay {

	@Override
	public void paperwork$displayPrinterScreen(TileEntityPrinter printer) {
		Minecraft mc = Minecraft.getMinecraft();
		mc.displayScreen(new ScreenPrinter(mc.thePlayer.inventory, printer));
	}

	@Override
	public void paperwork$displayCardboardBoxScreen(EntityCardboardBox cardboardBox) {
		Minecraft mc = Minecraft.getMinecraft();
		mc.displayScreen(new ScreenCardboardBox(mc.thePlayer.inventory, cardboardBox, cardboardBox.getBoxSize(), cardboardBox.isLocked()));
	}

	/// The server opens cardboard boxes with the native container sync; show
	/// the box screen for that synced container instead of the generic chest.
	@Inject(method = "displayContainerScreen", at = @At("HEAD"), cancellable = true, remap = false)
	private void paperwork$openCardboardBoxScreen(Container container, CallbackInfo ci) {
		if (!(container instanceof ContainerSimple)) {
			return;
		}
		String title = container.getNameTranslationKey();
		if (title == null || !title.startsWith("entity.paperwork.cardboard_box")) {
			return;
		}
		boolean locked = title.endsWith(".locked.name");
		BoxSize size = switch (container.getContainerSize()) {
			case 9 -> BoxSize.SMALL;
			case 27 -> BoxSize.REGULAR;
			case 36 -> BoxSize.MEDIUM;
			default -> BoxSize.LARGE;
		};
		Minecraft mc = Minecraft.getMinecraft();
		mc.displayScreen(new ScreenCardboardBox(mc.thePlayer.inventory, container, size, locked));
		ci.cancel();
	}
}

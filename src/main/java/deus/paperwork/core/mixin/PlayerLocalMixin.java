package deus.paperwork.core.mixin;

import deus.paperwork.block.printer.TileEntityPrinter;
import deus.paperwork.core.api.IPaperworkDisplay;
import deus.paperwork.entity.cardboard_box.EntityCardboardBox;
import deus.paperwork.gui.cardboard_box.ScreenCardboardBox;
import deus.paperwork.gui.printer.ScreenPrinter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocal;
import org.spongepowered.asm.mixin.Mixin;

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
		mc.displayScreen(new ScreenCardboardBox(mc.thePlayer.inventory, cardboardBox));
	}
}

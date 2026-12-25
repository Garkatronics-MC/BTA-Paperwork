package deus.paperwork.core.api;

import deus.paperwork.block.printer.TileEntityPrinter;
import deus.paperwork.entity.cardboard_box.EntityCardboardBox;

public interface IPaperworkDisplay {
	void paperwork$displayPrinterScreen(TileEntityPrinter printer);
	void paperwork$displayCardboardBoxScreen(EntityCardboardBox cardboardBox);

}

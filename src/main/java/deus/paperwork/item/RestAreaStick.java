package deus.paperwork.item;

import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.core.util.PoscArea;
import deus.utils.annotations.RegisterItemModel;
import net.minecraft.client.render.item.model.ItemModelStandard;
import org.jetbrains.annotations.NotNull;

/// Right-click a block to mark point A, sneak+right-click another block to
/// mark point B, then right-click an employee to assign the area as its rest
/// zone.
@RegisterItemModel(model = ItemModelStandard.class)
public class RestAreaStick extends AreaStick {

	public RestAreaStick(@NotNull String translationKey, @NotNull String namespaceId, int id) {
		super(translationKey, namespaceId, id);
	}

	@Override
	protected boolean isMarkBlock(int blockId) {
		return true;
	}

	@Override
	protected String invalidBlockMessage() {
		return "Employee stick: click any block to mark a rest area corner.";
	}

	@Override
	protected void assignArea(MobEmployee employee, PoscArea.Area2D area) {
		employee.assignRestArea(area);
	}

	@Override
	protected String assignedMessage(PoscArea.Area2D area) {
		return "Employee got a rest area " + fmt(area.a()) + " -> " + fmt(area.b()) + ".";
	}

	@Override
	protected String invalidEmployeeMessage(MobEmployee employee) {
		return null;
	}

	@Override
	protected String logName() {
		return "RestAreaStick";
	}
}

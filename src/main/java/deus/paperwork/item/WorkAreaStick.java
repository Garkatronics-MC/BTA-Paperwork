package deus.paperwork.item;

import deus.brainless.Brainless;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.core.util.PoscArea;
import deus.utils.annotations.RegisterItemModel;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.net.command.TextFormatting;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/// Right-click a block to mark point A, sneak+right-click another block to
/// mark point B, then right-click an employee to assign the area as its work
/// zone.
@RegisterItemModel(model = ItemModelStandard.class)
public class WorkAreaStick extends AreaStick {

	public WorkAreaStick(@NotNull String translationKey, @NotNull String namespaceId, int id) {
		super(translationKey, namespaceId, id);
	}

	@Override
	protected boolean isMarkBlock(int blockId) {
		return true; // any block can mark a corner
	}

	@Override
	protected String invalidBlockMessage() {
		return "Employee stick: click any block to mark a work area corner.";
	}

	@Override
	protected void assignArea(MobEmployee employee, PoscArea.Area2D area) {
		employee.assignWorkArea(area);
	}

	@Override
	protected String assignedMessage(PoscArea.Area2D area) {
		return "Employee got a work area " + fmt(area.a()) + " -> " + fmt(area.b()) + ".";
	}

	@Override
	protected String invalidEmployeeMessage(MobEmployee employee) {
		return null; // any employee can have a work area
	}

	@Override
	protected String logName() {
		return "WorkAreaStick";
	}

	/// Reports what the employee's job says about the assigned area.
	@Override
	protected String areaReport(MobEmployee employee, PoscArea.Area2D area) {
		return employee.job().workAreaReport(employee, area);
	}
}

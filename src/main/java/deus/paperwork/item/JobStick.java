package deus.paperwork.item;

import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.entity.employee.job.EmployeeJobs;
import deus.utils.annotations.RegisterItemModel;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.net.command.TextFormatting;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/// Right-clicking an employee cycles it through every registered job, in
/// registration order: the next job after the current one, wrapping around
/// when it passes the last one. No UI, no state: one stick, one click, one job.
@RegisterItemModel(model = JobStickModel.class)
public class JobStick extends Item {

	public JobStick(@NotNull String translationKey, @NotNull String namespaceId, int id) {
		super(translationKey, namespaceId, id);
	}

	@Override
	public boolean useOnEntity(@NotNull ItemStack selfStack, @NotNull Player player, @NotNull Mob mob) {
		if (!(mob instanceof MobEmployee employee)) return false;

		// The registry owns the ids and the order the jobs cycle in.
		String current = employee.jobId();
		String next = EmployeeJobs.nextJobId(current);
		employee.setJob(next);
		if (!player.world.isClientSide) {
			say(player, TextFormatting.Base.GREEN, "Employee is now a \"" + next + "\" employee"
				+ (next.equals(EmployeeJobs.PLAIN_ID) ? " (back to the first job)." : "."));
		}
		return true;
	}

	private void say(Player player, TextFormatting.Base color, String message) {
		player.sendMessage(color, "[Job] " + message);
	}
}

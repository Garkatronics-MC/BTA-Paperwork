package deus.paperwork.entity.employee;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.net.command.TextFormatting;

/// The small talk of the employees. Deliberately simple for now: a bag of
/// random lines with no context, no memory and no conversation state. A real
/// dialogue system can replace this later without touching the socialize task.
public final class EmployeeChat {

	/// Players farther than this don't hear the employee (blocks).
	private static final double HEARING_RADIUS = 32.0;

	private static final String[] LINES = {
		"So... how's the paperwork going?",
		"Nice weather today, huh?",
		"I've been staring at these forms all morning.",
		"Did you hear about the new guy?",
		"Coffee break soon?",
		"I'm sure the boss isn't watching.",
		"Back in my day, we filed things by hand.",
		"Have you seen the stapler?",
		"I think the printer is jammed again.",
		"Do you ever wonder why we're here?",
		"This place is a mess.",
		"Let's grab lunch later.",
		"Another day, another stack of papers.",
		"I heard someone got promoted. Not me, obviously."
	};

	private EmployeeChat() {}

	/// Makes the employee say a random line to the players around it.
	public static void sayRandom(MobEmployee speaker) {
		if (speaker == null || speaker.world == null || speaker.world.isClientSide) {
			return;
		}

		String line = LINES[speaker.random().nextInt(LINES.length)];
		for (Player player : speaker.world.players) {
			if (!player.isAlive()) {
				continue;
			}
			if (player.distanceTo(speaker) > HEARING_RADIUS) {
				continue;
			}
			player.sendMessage(TextFormatting.Base.YELLOW, "[Employee] " + line);
		}
	}
}

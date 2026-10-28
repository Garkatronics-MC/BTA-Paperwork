package deus.paperwork.core.ai;

import deus.brainless.drive.Drive;

public final class PaperworkDrives {
	private PaperworkDrives() { }
	public static final Drive WORK = Drive.of("work");
	public static final Drive SOCIAL = Drive.of("social");
	public static final Drive GUARD_MELEE  = Drive.of("guard_melee");
	public static final Drive GUARD_RANGED = Drive.of("guard_ranged");
}

package deus.paperwork.entity.employee;

/// The synched data slots of an employee, allocated in order from one cursor.
///
/// Adding a synced field means adding a line here; the numbers of the fields
/// after it follow automatically, so two fields can never collide.
public final class EmployeeSyncLayout {

	/// Slots 0, 1 and 2 belong to vanilla (shared flags, skin variant, health).
	public static final int VANILLA_RESERVED = 3;

	/// How many bytes jobs can synchronise through the employee.
	public static final int JOB_DATA_SLOTS = 2;

	/// The layout of the employee: the sizes are the inventory and armor sizes.
	public static final EmployeeSyncLayout DEFAULT = new EmployeeSyncLayout(9, 4);

	public final int jobId;
	public final int isWoman;
	public final int alert;
	public final int state;
	public final int emotion;
	public final int progress;
	public final int inventoryStart;
	public final int hairStyle;
	public final int armorStart;
	/// The start of the generic job data bytes: a job decides what they mean.
	public final int jobDataStart;

	/// The first slot after the last employee slot.
	public final int slotCount;

	public EmployeeSyncLayout(int inventorySize, int armorSize) {
		int next = VANILLA_RESERVED;
		jobId = next++;
		isWoman = next++;
		alert = next++;
		state = next++;
		emotion = next++;
		progress = next++;
		inventoryStart = next;
		next += inventorySize;
		hairStyle = next++;
		armorStart = next;
		next += armorSize;
		jobDataStart = next;
		next += JOB_DATA_SLOTS;
		slotCount = next;
	}
}

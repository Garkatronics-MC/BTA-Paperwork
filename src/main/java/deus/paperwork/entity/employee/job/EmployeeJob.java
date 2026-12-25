package deus.paperwork.entity.employee.job;

import deus.brainless.agent.Agent;
import deus.brainless.agent.Snapshot;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.entity.employee.enums.EmployeeAlert;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.core.util.PoscArea;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import deus.paperwork.entity.employee.model.EmployeeTraits;

import java.util.List;
import java.util.Optional;

/// A job is a strategy: it owns both faces of a profession - the server logic
/// (extra station, recharge tick, own state, own alert) and the presentation
/// (the accessory layers it adds, which bones are shown or posed).
///
/// Jobs are singletons without state: everything mutable lives in the mob or
/// in its {@link EmployeeJobState}. The id is a stable string ("plain",
/// "farmer") because it is persisted in NBT and synced to the client.
///
/// Common code must never reference client-only classes: the model is
/// applied by {@code EmployeeModelApplier} (client only) from the pure
/// {@link EmployeeModelSpec} this interface returns.
public interface EmployeeJob {

	/// How close to the workplace counts as standing on the job (drives the
	/// shared per-tick work recharge).
	double WORK_NEAR_RANGE = 2.5;
	double NEAR_WORK_RELIEF = 0.003;

	/// Stable id of the job ("plain", "farmer"). Used in NBT and in synched data.
	String id();

	/// The accessory layers this job adds on top of the employee: its own
	/// models (the bag of the farmer, ...) with the texture of each one.
	///
	/// Every employee shares the same base model, the same uniform and the same
	/// hair; the job is what makes it look like its profession. Default: none.
	default List<EmployeeAccessory> accessories() {
		return List.of();
	}

	/// Whether this job works in a work area. Jobs with a workplace get the
	/// shared recharge while standing on it and the NO_WORKPLACE alert when it
	/// is missing. Default: no workplace.
	default boolean hasWorkplace() {
		return false;
	}

	/// The uniform this job wears, as the path of its texture. Jobs that do not
	/// override it wear the default uniform of every employee.
	default String uniformTexture() {
		return "/assets/paperwork/textures/entity/employee/uniforms/default.png";
	}

	/// Presentation data of this job's own models (bones to show/hide, poses).
	/// Computed from the mob; the job keeps no state of its own. Default: none.
	default EmployeeModelSpec modelSpec(MobEmployee mob) {
		return EmployeeModelSpec.empty();
	}

	/// The brain of a mob with this job.
	///
	/// The signature repeats data the mob already has (the traits and the
	/// stats): it stays because the spec fixes that exact signature for the
	/// recharge ("the strategy needs both the stats and the distance test")
	/// and the same reasoning applies to the agent.
	Agent buildAgent(MobEmployee mob, EmployeeTraits traits, EmployeeStats stats, EmployeeStations stations);

	/// The stations of the job: the base ones (food/rest) plus the job's own
	/// (workplace). Default: the base ones, unchanged.
	default EmployeeStations stations(MobEmployee mob, EmployeeStations base) {
		return base;
	}

	/// Job specific recharge; applied AFTER the base one (food/rest).
	///
	/// The shared rule: standing on your workplace pays the work deficit. Jobs
	/// without a workplace have nothing to recharge here.
	default void recharge(MobEmployee mob, EmployeeStats stats) {
		if (!hasWorkplace() || mob == null) {
			return;
		}
		Optional<PoscArea.Area2D> area = mob.workArea;
		if (area.isPresent() && mob.near(area.get().center(), WORK_NEAR_RANGE)) {
			stats.restoreWork(NEAR_WORK_RELIEF);
		}
	}

	/// Job specific sensing, applied BEFORE the brain evaluates the world.
	///
	/// This is the hook for the jobs that have to read something the base
	/// employee does not (a guard looking for monsters, for instance) and write
	/// it into the tick snapshot. It runs on the server, every tick.
	///
	/// The default does nothing: most jobs only need the base inputs.
	default void sense(MobEmployee mob, Snapshot.Builder senses) {}

	/// What the employee does with the world because of its profession. It runs
	/// on the server, every tick.
	///
	/// The farmer gathers what is around it here; the plain employee has
	/// nothing to do. Default: nothing.
	default void work(MobEmployee mob) {}

	/// Alert to show when the job's own station is missing; empty if the job has
	/// none. Default: a job with a workplace asks for it.
	default Optional<EmployeeAlert> missingStationAlert(MobEmployee mob) {
		if (hasWorkplace() && mob != null && mob.workArea.isEmpty()) {
			return Optional.of(EmployeeAlert.NO_WORKPLACE);
		}
		return Optional.empty();
	}

	/// The item this job holds in the employee's hand, as the renderer draws it.
	/// Default: nothing in hand.
	default ItemStack heldItem(MobEmployee mob) {
		return null;
	}

	/// Called when a player right-clicks the employee with an item in hand,
	/// after armor has been offered. Returns true when the job took the item.
	/// Default: the job takes nothing.
	default boolean interactItem(MobEmployee mob, ItemStack held, Player player) {
		return false;
	}

	/// Called after the employee changed to this job with a fresh state: the
	/// job publishes whatever the client needs of its state.
	default void onJobChanged(MobEmployee mob) {}

	/// Called after the job state was loaded from saved data.
	default void onStateLoaded(MobEmployee mob) {}

	/// Called when the employee dropped everything it carried.
	default void onInventoryCleared(MobEmployee mob) {}

	/// The report the work-area stick shows after a zone is assigned to an
	/// employee of this job (whether the zone has what the job needs).
	/// Null or blank means the job has nothing to report.
	default String workAreaReport(MobEmployee mob, PoscArea.Area2D workArea) {
		return null;
	}

	/// Clears the job's own stations (firing the employee). Default: clears the
	/// work area of a job that has a workplace.
	default void clearStations(MobEmployee mob) {
		if (hasWorkplace() && mob != null) {
			mob.workArea = Optional.empty();
		}
	}

	/// Describes what is missing in the given work area for this job, or null
	/// when the area has everything the job needs. Used for the per-minute
	/// excuse messages. Default: nothing to check.
	default String missingZoneItems(MobEmployee mob, PoscArea.Area2D workArea) {
		return null;
	}

	/// Whether this job has real work available right now. While the employee
	/// idles it keeps wandering, but as soon as this turns true the stroll is
	/// cut short so the work drive can take over.
	///
	/// It must stay cheap enough to be polled, and it must never have side
	/// effects: it only looks at the world.
	default boolean hasWorkToDo(MobEmployee mob) {
		return false;
	}

	/// Fresh (and empty) mutable state for a mob with this job.
	EmployeeJobState createState();
}

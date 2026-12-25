package deus.paperwork.entity.employee.farmer;

import deus.brainless.agent.Agent;
import deus.brainless.agent.DriveGoals;
import deus.brainless.goap.Goal;
import deus.brainless.goap.GoapAction;
import deus.paperwork.core.ai.PaperworkDrives;
import deus.paperwork.core.ai.tasks.Goto;
import deus.paperwork.entity.employee.EmployeeBrain;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.entity.employee.model.EmployeeTraits;

import java.util.Optional;

/// The farmer brain: the employee brain extended with the farm actions and the
/// binding of the work drive to the farm.
///
/// The work drive itself lives in the employee brain, so the farmer needs no
/// temperament layer; it only adds `goto_farm`/`farm` and binds
/// {@link PaperworkDrives#WORK} to `farmed`.
///
/// The farmer's extra actions and goal binding are unchanged: this migration
/// only changes where they are declared, not what they do.
public final class FarmerAgent {

	/// Farm: walk to the farm area, then work it (the task re-checks the real
	/// world itself and succeeds once the area has nothing left).
	private static GoapAction gotoFarm(MobEmployee mob, EmployeeStations stations) {
		return new GoapAction("goto_farm",
			s -> s.get("farmed") < 1f && s.get("atFarm") < 1f,
			s -> s.set("atFarm", 1f),
			s -> 1.0,
			body -> Goto.fromArea(mob, stations.workPlace(), "farm", 2.5, 0));
	}

	private static GoapAction farm(MobEmployee mob) {
		return new GoapAction("farm",
			s -> s.get("atFarm") >= 1f && s.get("farmed") < 1f,
			s -> s.set("farmed", 1f),
			s -> 2.0,
			body -> new FarmTask(mob));
	}

	/// The farmer's extra goals: only the work drive, bound to `farmed`. The
	/// builder consults the base employee goals first, so nothing else belongs
	/// here.
	private static final DriveGoals GOALS = (drive, world) -> drive == PaperworkDrives.WORK
		? Optional.of(Goal.of(s -> s.get("farmed") >= 1f, world))
		: Optional.empty();

	private FarmerAgent() {}

	/// Builds the farmer brain wired to {@code mob} through the single
	/// composition seam. Same contract as {@link EmployeeBrain#compose}:
	/// constants written once, stats re-sensed every tick by the owner.
	public static Agent build(MobEmployee mob, EmployeeTraits traits, EmployeeStats stats, EmployeeStations stations) {
		EmployeeBrain.Extension extension = EmployeeBrain.Extension.builder()
			.action(gotoFarm(mob, stations))
			.action(farm(mob))
			.goals(GOALS)
			.build();

		return EmployeeBrain.compose(mob, traits, stats, stations, extension);
	}
}

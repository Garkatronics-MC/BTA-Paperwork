package deus.paperwork.entity.employee.job;

import deus.brainless.agent.Agent;
import deus.paperwork.entity.employee.MobEmployee;
import deus.paperwork.entity.employee.MobEmployeeAgent;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.entity.employee.model.EmployeeTraits;

/// The generic employee: no profession, no workplace, just the base life
/// (eat, rest, wander, fight).
///
/// It is the job every employee starts with, and the only one the base knows
/// how to build. It only brings its brain: everything else is the default of
/// {@link EmployeeJob}.
public final class PlainJob implements EmployeeJob {

	@Override
	public String id() {
		return EmployeeJobs.PLAIN_ID;
	}

	@Override
	public Agent buildAgent(MobEmployee mob, EmployeeTraits traits, EmployeeStats stats, EmployeeStations stations) {
		return MobEmployeeAgent.build(mob, traits, stats, stations);
	}

	@Override
	public EmployeeJobState createState() {
		return new EmployeeJobState();
	}
}

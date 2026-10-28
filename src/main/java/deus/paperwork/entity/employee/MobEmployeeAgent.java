package deus.paperwork.entity.employee;

import deus.brainless.agent.Agent;
import deus.brainless.agent.AgentMob;
import deus.brainless.limbic.Temperament;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.entity.employee.model.EmployeeTraits;

/// The plain employee brain. It is a facade over {@link EmployeeBrain}: the
/// composition seam lives there, this class only keeps the public constants
/// and the plain entry point.
public final class MobEmployeeAgent {

	/// Input written by the mob: 1 when there is another employee nearby to
	/// socialise with, 0 when it is alone.
	public static final String SOCIAL_PARTNER_INPUT = EmployeeBrain.SOCIAL_PARTNER_INPUT;

	private MobEmployeeAgent() {}

	/// Builds the plain employee brain through the single composition seam.
	public static Agent build(AgentMob mob, EmployeeTraits traits, EmployeeStats stats, EmployeeStations stations) {
		return EmployeeBrain.compose(mob, traits, stats, stations, EmployeeBrain.Extension.NONE);
	}

	/// The base temperament, copied so tests can wrap it in a Psyche without
	/// sharing mutable state with the composition seam.
	static Temperament buildTemperament() {
		return EmployeeBrain.temperamentCopy();
	}
}

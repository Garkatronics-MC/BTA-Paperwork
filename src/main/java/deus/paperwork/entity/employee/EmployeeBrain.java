package deus.paperwork.entity.employee;

import deus.brainless.agent.Agent;
import deus.brainless.agent.AgentMob;
import deus.brainless.agent.DriveGoals;
import deus.brainless.agent.Goal;
import deus.brainless.drive.Drive;
import deus.brainless.drive.Drives;
import deus.brainless.goap.GoapAction;
import deus.brainless.goap.GoapPlanner;
import deus.brainless.goap.arbitration.ArbiterConfig;
import deus.brainless.goap.arbitration.GoapArbiter;
import deus.brainless.goap.arbitration.HighestPriorityProposalSelector;
import deus.brainless.limbic.Psyche;
import deus.brainless.limbic.Temperament;
import deus.brainless.task.Task;
import deus.brainless.task.TaskFactory;
import deus.brainless.task.Tasks;
import deus.brainless.task.behaviour.Approach;
import deus.brainless.task.behaviour.Attack;
import deus.brainless.task.behaviour.Flee;
import deus.brainless.task.behaviour.Recover;
import deus.brainless.task.behaviour.Wander;
import deus.brainless.utils.Timer;
import deus.paperwork.core.ai.PaperworkDrives;
import deus.paperwork.core.ai.tasks.Consume;
import deus.paperwork.core.ai.tasks.Goto;
import deus.paperwork.core.ai.tasks.Socialize;
import deus.paperwork.core.ai.tasks.Stay;
import deus.paperwork.core.ai.tasks.WanderArea;
import deus.paperwork.entity.employee.model.EmployeeStats;
import deus.paperwork.entity.employee.model.EmployeeStations;
import deus.paperwork.entity.employee.model.EmployeeTraits;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/// The single composition seam of an employee brain.
///
/// Every job — plain, farmer, chef, guard — is the same employee brain plus a
/// small {@link Extension}: extra temperament layers, planner actions, goal
/// bindings and task overrides. This class owns the one wiring recipe
/// ({@code Psyche -> GoapArbiter -> Agent}) so a job never copies it.
///
/// The base temperament is immutable-by-default: extensions always run on a
/// fresh {@link Temperament#extend() copy}, so a job cannot leak its drives
/// into plain employees.
public final class EmployeeBrain {

	public static final Drive WANDER = Drive.of("wander");

	/// Input written by the mob: 1 when there is another employee nearby to
	/// socialise with, 0 when it is alone.
	public static final String SOCIAL_PARTNER_INPUT = "social_partner";

	private static final Temperament TEMPERAMENT = buildTemperament();
	private static final GoapPlanner PLANNER = buildPlanner();
	private static final DriveGoals GOALS = buildGoals();

	private EmployeeBrain() {}

	/// Builds the brain wired to {@code mob}. {@code traits} are written once
	/// (they are constants); {@code stats} get their first feed here and must
	/// be re-sensed by the owner each tick (see MobEmployee.sense).
	public static Agent compose(
		AgentMob mob,
		EmployeeTraits traits,
		EmployeeStats stats,
		EmployeeStations stations,
		Extension extension
	) {
		Temperament temperament = TEMPERAMENT.extend();
		extension.temperament().accept(temperament);

		Psyche psyche = new Psyche(temperament);
		GoapArbiter arbiter = new GoapArbiter(
			new HighestPriorityProposalSelector(),
			new ArbiterConfig(0.0, WANDER)
		);

		GoapPlanner planner = new GoapPlanner(PLANNER.actions());
		extension.actions().forEach(planner::addAction);

		DriveGoals goals = composeGoals(extension.goals());
		TaskFactory<GoapAction> tasks = action -> {
			TaskFactory<GoapAction> override = extension.tasks().get(action.id());
			return override != null
				? override.create(action)
				: employeeTask(action, mob, stations, stats);
		};

		Agent agent = new Agent(
			psyche,
			arbiter,
			planner,
			goals,
			tasks,
			mob.controller(),
			Timer.fromTicks(3)
		);
		traits.set(agent);   // constant personality inputs
		stats.set(agent);    // first feed; living inputs keep coming each tick
		return agent;
	}

	/// A fresh deep copy of the shared employee temperament. Callers may extend
	/// it freely: the base template is never exposed for mutation.
	static Temperament temperamentCopy() {
		return TEMPERAMENT.extend();
	}

	/// A fresh deep copy of the shared employee temperament with {@code extension}
	/// applied. Job agents use this for the pure temperament seam their drive
	/// tests exercise without a World.
	public static Temperament temperament(Consumer<Temperament> extension) {
		Temperament copy = temperamentCopy();
		extension.accept(copy);
		return copy;
	}

	/// Task mapping for the plain employee life. Specialised jobs override the
	/// actions they own and fall back here for everything else.
	private static Task employeeTask(GoapAction action, AgentMob mob, EmployeeStations stations, EmployeeStats stats) {
		return switch (action.id()) {
			// fight behaviour (Brainless built-ins, all entity-targeted)
			case "approach" -> new Approach(mob);
			case "strike"   -> new Attack(mob);
			case "retreat"  -> new Flee(mob);
			case "recover"  -> new Recover(mob, 60);
			case "wander"   -> wanderTask(mob, stations);
			case "socialize" -> socializeTask(mob);

			// employee life (station-targeted tasks rewritten from the old jobs)
			case "goto_food" -> Goto.fromArea(mob, stations.foodPlace(), "food", 2.5, 0);
			case "eat"       -> new Consume(mob, stations.foodSource());
			case "goto_rest" -> Goto.fromArea(mob, stations.restPlace(), "rest", 2.0, 0);
			case "rest"      -> new Stay(mob, "rest", () -> stats.fatigue, 0.2);
			default          -> Tasks.waitFor(1);
		};
	}

	/// The extra behavior a job layers on top of the employee brain.
	///
	/// Temperament extensions always receive a fresh copy of the base template.
	/// Goals are consulted only when the base employee has no goal for the
	/// drive. Task overrides are keyed by action id and fall back to the base
	/// employee task when the id is not present.
	public record Extension(
		Consumer<Temperament> temperament,
		List<GoapAction> actions,
		DriveGoals goals,
		Map<String, TaskFactory<GoapAction>> tasks
	) {

		public Extension {
			temperament = temperament == null ? t -> {} : temperament;
			actions = actions == null ? List.of() : List.copyOf(actions);
			goals = goals == null ? (drive, world) -> Optional.empty() : goals;
			tasks = tasks == null ? Map.of() : Map.copyOf(tasks);
		}

		/// The plain employee: no extra drive, action, goal or task.
		public static final Extension NONE =
			new Extension(t -> {}, List.of(), (drive, world) -> Optional.empty(), Map.of());

		public static Builder builder() {
			return new Builder();
		}

		public static final class Builder {

			private Consumer<Temperament> temperament = t -> {};
			private final List<GoapAction> actions = new ArrayList<>();
			private DriveGoals goals;
			private final Map<String, TaskFactory<GoapAction>> tasks = new LinkedHashMap<>();

			private Builder() {}

			/// Layers/mixes this job adds (or edits) on the copied base template.
			public Builder temperament(Consumer<Temperament> extension) {
				this.temperament = extension;
				return this;
			}

			/// An action this job adds to the employee planner.
			public Builder action(GoapAction action) {
				actions.add(action);
				return this;
			}

			/// Goals for the drives this job proposes; the base goals win when
			/// they already know the drive.
			public Builder goals(DriveGoals extension) {
				this.goals = extension;
				return this;
			}

			/// Overrides the task for one action id; every other id falls back
			/// to the base employee task.
			public Builder task(String actionId, TaskFactory<GoapAction> task) {
				tasks.put(actionId, task);
				return this;
			}

			public Extension build() {
				return new Extension(temperament, actions, goals, tasks);
			}
		}
	}

	private static DriveGoals composeGoals(DriveGoals extension) {
		return (drive, world) -> {
			Optional<Goal> goal = GOALS.goalFor(drive, world);
			return goal.isPresent() ? goal : extension.goalFor(drive, world);
		};
	}

	/// The idle stroll: an employee with a workplace circles inside it and
	/// stops as soon as its job has work; without one it wanders as usual.
	private static Task wanderTask(AgentMob mob, EmployeeStations stations) {
		if (mob instanceof MobEmployee employee) {
			return new WanderArea(mob, stations.workPlace(), () -> employee.job().hasWorkToDo(employee));
		}
		return new Wander(mob);
	}

	/// Socialising needs the employee stats (both bars), so only real
	/// employees can do it. Other AgentMobs simply wait a tick.
	private static Task socializeTask(AgentMob mob) {
		if (mob instanceof MobEmployee employee) {
			return new Socialize(employee);
		}
		return Tasks.waitFor(1);
	}

	static Temperament buildTemperament() {
		Temperament t = new Temperament();
		t.inputs(in -> {
			in.declare("targetDist", 1.0);   // health comes from EmployeeStats.declare below
			in.declare("work_available", 1.0);   // 0 when the job has nothing to do
			in.declare("food_available", 1.0);   // 0 when there is no stocked food place
			in.declare("rest_available", 1.0);   // 0 when there is no rest place
			in.declare(SOCIAL_PARTNER_INPUT, 0.0); // 1 when another employee is nearby
			EmployeeTraits.declare(in);   // trait_social, trait_brave, trait_hardworking, trait_lazy
			EmployeeStats.declare(in);    // low_health, loneliness, health, danger, fatigue, hunger, work
		});

		// Mixes must live in a layer: probe() only computes layers, so a mix
		// declared with t.mix() outside one is never evaluated.
		t.layer("drives", layer -> {
			// --- protection (kept from the fight example) ---
			// proximity = 1 - targetDist
			layer.mix("proximity")
				.bias(1.0)
				.sub("targetDist", 1.0);

			// anger = proximity * health: close and healthy -> attack.
			layer.mix("anger")
				.bias(1.0)
				.mul("proximity", 1.0)
				.mul("health", 1.0)
				.onHigh(Drives.ANGER);

			// weak = 1 - health
			layer.mix("weak")
				.bias(1.0)
				.sub("health", 1.0);

			// fear = proximity * weak: close and hurt -> flee.
			layer.mix("fear")
				.bias(1.0)
				.mul("proximity", 1.0)
				.mul("weak", 1.0)
				.onHigh(Drives.FEAR);

			// --- employee life (drives fire off stats, colored by traits) ---

			// hunger to eat: fed by hunger & poor health, damped by danger/fatigue.
			// Without a stocked food place the employee has nowhere to eat: the
			// drive must disappear instead of failing goto_food every few ticks.
			layer.mix("desire_eat")
				.add("hunger", 1.2)
				.add("low_health", 1.5)
				.sub("danger", 0.5)
				.sub("fatigue", 0.2)
				.mul("food_available", 1.0)
				.sigmoid(7)
				.onHigh(Drives.HUNGER);

			// Laziness scales how quickly an employee wants to rest, but it must
			// not create fatigue out of nothing: the desire is the fatigue level
			// multiplied by the lazy factor, not fatigue plus a constant.
			layer.mix("lazy_factor")
				.bias(0.5)
				.add("trait_lazy", 1.0);

			// desire to rest: needs sleep, made stronger by laziness.
			layer.mix("desire_rest")
				.bias(1.0)
				.mul("fatigue", 1.0)
				.mul("lazy_factor", 1.0)
				.sub("hunger", 0.3)
				.sub("danger", 0.5)
				.mul("rest_available", 1.0)
				.sigmoid(6)
				.onHigh(Drives.FATIGUE);

			// sociability scales how lonely an employee can get: two employees
			// with the same bar do not feel the same need to talk.
			layer.mix("social_factor")
				.bias(0.5)
				.add("trait_social", 1.0);

			// desire to socialise: fed by loneliness, scaled by sociability,
			// damped by hunger/fatigue/danger. Without anybody nearby there is
			// nobody to talk to, so the whole desire is muted.
			layer.mix("desire_social")
				.bias(1.0)
				.mul("loneliness", 1.0)
				.mul("social_factor", 1.0)
				.sub("hunger", 0.5)
				.sub("fatigue", 0.3)
				.sub("danger", 0.8)
				.mul(SOCIAL_PARTNER_INPUT, 1.0)
				.sigmoid(6)
				.onHigh(PaperworkDrives.SOCIAL);

			layer.mix("desire_work")
				.add("work", 1.0)
				.add("trait_hardworking", 0.6)
				.add("health", 0.2)
				.sub("hunger", 0.9)
				.sub("fatigue", 0.4)
				.sub("danger", 0.7)
				.sub("loneliness", 0.2)
				// No work to do -> no desire to work: the fallback drive takes
				// over and the employee wanders around its workplace.
				.mul("work_available", 1.0)
				.sigmoid(5)
				.onHigh(PaperworkDrives.WORK);
		});

		return t;
	}

	private static GoapPlanner buildPlanner() {
		return new GoapPlanner()
			.addAction(new GoapAction("approach",
				s -> s.get("targetDist") > 0.05f,
				s -> s.set("targetDist", Math.max(0f, s.get("targetDist") - 0.4f)),
				s -> 1.0))
			.addAction(new GoapAction("strike",
				s -> s.get("targetDist") <= 0.05f && s.get("attacked") < 1f,
				s -> s.set("attacked", 1f),
				s -> 2.0))
			.addAction(new GoapAction("retreat",
				s -> s.get("fled") < 1f,
				s -> s.set("fled", 1f),
				s -> 1.0))
			.addAction(new GoapAction("recover",
				s -> s.get("fled") >= 1f && s.get("safe") < 1f,
				s -> s.set("safe", 1f),
				s -> 3.0))
			.addAction(new GoapAction("wander",
				s -> s.get("wandered") < 1f,
				s -> s.set("wandered", 1f),
				s -> 1.0))
			// socialise: walk to a nearby employee and stay with them until the
			// loneliness bar is low (the task also fills the partner's bar).
			.addAction(new GoapAction("socialize",
				s -> s.get("socialized") < 1f,
				s -> s.set("socialized", 1f),
				s -> 1.0))

			// eat: walk to the food station, then bite from a chest there.
			// The plan-fiction flags (atFood/ate) order the steps; the tasks
			// re-check the real world themselves, so sloppy fiction is safe.
			.addAction(new GoapAction("goto_food",
				s -> s.get("ate") < 1f && s.get("atFood") < 1f,
				s -> s.set("atFood", 1f),
				s -> 1.0))
			.addAction(new GoapAction("eat",
				s -> s.get("atFood") >= 1f && s.get("ate") < 1f,
				s -> s.set("ate", 1f),
				s -> 1.0))

			// rest: walk to the rest station, then stay put until the fatigue
			// drains away (the mob feeds stats.rest() while near the bed).
			.addAction(new GoapAction("goto_rest",
				s -> s.get("rested") < 1f && s.get("atRest") < 1f,
				s -> s.set("atRest", 1f),
				s -> 1.0))
			.addAction(new GoapAction("rest",
				s -> s.get("atRest") >= 1f && s.get("rested") < 1f,
				s -> s.set("rested", 1f),
				s -> 2.0));
	}

	private static DriveGoals buildGoals() {
		return (drive, world) -> {
			Optional<Goal> goal;
			if (drive == Drives.HUNGER) goal = Optional.of(Goal.of(s -> s.get("ate") >= 1f, world));
			else if (drive == Drives.FATIGUE) goal = Optional.of(Goal.of(s -> s.get("rested") >= 1f, world));
			else if (drive == PaperworkDrives.SOCIAL) goal = Optional.of(Goal.of(s -> s.get("socialized") >= 1f, world));
			else if (drive == Drives.ANGER) goal = Optional.of(Goal.of(s -> s.get("attacked") >= 1f, world));
			else if (drive == Drives.FEAR) goal = Optional.of(Goal.of(s -> s.get("safe") >= 1f, world));
			else if (drive == WANDER) goal = Optional.of(Goal.of(s -> s.get("wandered") >= 1f, world));
			else goal = Optional.empty();

			return goal;
		};
	}
}

package deus.paperwork.core.ai.tasks;

import deus.brainless.task.StopReason;
import deus.brainless.task.Task;
import deus.brainless.task.TaskStatus;
import deus.paperwork.Paperwork;
import deus.paperwork.entity.employee.EmployeeChat;
import deus.paperwork.entity.employee.MobEmployee;

/// Looks for another employee nearby, walks to it and stays close for a while.
///
/// While the two are together both loneliness bars go down, so a conversation
/// is useful to both of them. The task ends once the initiator has filled its
/// bar (or the partner disappears / cannot be reached).
public class Socialize implements Task {

	/// Same radius the employee uses to sense whether socialising is possible.
	private static final double SEARCH_RADIUS = MobEmployee.SOCIAL_RADIUS;

	/// Close enough to consider the conversation started (blocks).
	private static final double NEAR_DISTANCE = 2.0;

	/// Loneliness removed per tick while standing together. A full bar takes
	/// about ten seconds to drain, so the pair visibly hangs out for a while.
	private static final double SOCIAL_RELIEF = 0.004;

	/// The employee stops socialising once its bar is this low (0 = full).
	private static final double SATISFIED = 0.1;

	/// Ticks before the first line, and before the partner answers it.
	private static final int GREETING_DELAY = 10;
	private static final int REPLY_DELAY = 40;

	/// Safety net so a partner walking away forever cannot pin the task.
	private static final int GIVE_UP_TICKS = 800;

	private final MobEmployee mob;

	private MobEmployee partner;
	private int ticks;
	private boolean greeted;
	private boolean replied;

	public Socialize(MobEmployee mob) {
		this.mob = mob;
	}

	@Override
	public void start() {
		partner = findPartner();
		ticks = 0;
		greeted = false;
		replied = false;
		Paperwork.LOGGER.info("[DEBUG-social] socialize start id={} partner={}",
			mob.id, partner == null ? -1 : partner.id);
	}

	@Override
	public TaskStatus tick() {
		ticks++;

		// The bar is full enough: the conversation is over.
		if (mob.stats().social <= SATISFIED) {
			mob.stopMoving();
			return TaskStatus.SUCCESS;
		}

		if (!isValid(partner)) {
			// The partner left or died: try to find another one before giving up.
			partner = findPartner();
			if (partner == null) {
				mob.stopMoving();
				return TaskStatus.FAILURE;
			}
			greeted = false;
			replied = false;
		}

		if (mob.distanceTo(partner) > NEAR_DISTANCE) {
			mob.navigateTo(partner.x, partner.y, partner.z);
			if (ticks >= GIVE_UP_TICKS) {
				mob.stopMoving();
				return TaskStatus.FAILURE;
			}
			return TaskStatus.RUNNING;
		}

		// Together: stay put, look at the other employee and recharge both bars.
		mob.stopMoving();
		mob.face(partner);
		mob.stats().chat(SOCIAL_RELIEF);
		partner.stats().chat(SOCIAL_RELIEF);
		saySomething();
		return TaskStatus.RUNNING;
	}

	/// Simple scripted chatter: the initiator opens and the partner replies.
	/// Replaced by the future dialogue system, not by the social task.
	private void saySomething() {
		if (!greeted && ticks >= GREETING_DELAY) {
			EmployeeChat.sayRandom(mob);
			greeted = true;
			return;
		}
		if (greeted && !replied && ticks >= GREETING_DELAY + REPLY_DELAY) {
			EmployeeChat.sayRandom(partner);
			replied = true;
		}
	}

	private MobEmployee findPartner() {
		return mob.nearestOtherEmployee(SEARCH_RADIUS).orElse(null);
	}

	private static boolean isValid(MobEmployee employee) {
		return employee != null
			&& employee.isAlive()
			&& !employee.isRemoved()
			&& employee.world != null
			&& !employee.world.isClientSide;
	}

	@Override
	public void stop(StopReason reason) {
		mob.stopMoving();
	}
}

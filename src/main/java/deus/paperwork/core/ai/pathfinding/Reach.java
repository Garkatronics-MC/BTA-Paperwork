package deus.paperwork.core.ai.pathfinding;

import deus.paperwork.entity.employee.MobEmployee;
import net.minecraft.core.world.pos.TilePosc;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/// Walks an employee up to a target and answers one question per tick:
/// arrived, moving or unreachable.
///
/// It owns the walking rules — the approach tile, the near and usable checks
/// (line of sight, doors), the navigation call and the timeout — so tasks do
/// not hand-roll "navigate until near" loops. The world access sits behind
/// {@link Walker}, so the walking step is tested with a controllable walker
/// instead of a mock world.
public final class Reach<T> {

	public enum Outcome {
		ARRIVED,
		MOVING,
		UNREACHABLE
	}

	/// The world-dependent half of reaching: where to stand, how to walk
	/// there, and whether the employee is already close enough and able to
	/// use the target.
	public interface Walker<T> {
		/// A tile to walk to in order to use the target, or null when there
		/// is no walkable spot next to it.
		@Nullable TilePosc approachTile(T target);

		/// Starts walking to the given tile.
		void navigateTo(TilePosc spot);

		/// Whether the employee is close enough to use the target.
		boolean isNear(T target);

		/// Whether the employee can actually use the target from here (for
		/// example, has a clear line of sight and is not through a wall).
		boolean canUse(T target);

		/// Whether the target moves, so its approach tile must be looked up
		/// again on every step (a chasing guard) instead of once per target
		/// (a fixed block).
		default boolean targetMoves() {
			return false;
		}
	}

	private final Walker<T> walker;
	private final int timeoutTicks;

	private T target;
	private TilePosc approach;
	private int ticks;

	/// A reach over any walker (a chasing guard, for instance).
	public static <T> Reach<T> of(Walker<T> walker, int timeoutTicks) {
		return new Reach<>(walker, timeoutTicks);
	}

	public Reach(Walker<T> walker, int timeoutTicks) {
		this.walker = walker;
		this.timeoutTicks = timeoutTicks;
	}

	/// A reach for a fixed block: the walk validator supplies the approach
	/// tile and the line of sight, the employee supplies its own reach.
	public static Reach<TilePosc> forEmployee(MobEmployee mob, double reach, int timeoutTicks) {
		return new Reach<>(new Walker<>() {
			@Override
			public @Nullable TilePosc approachTile(TilePosc target) {
				return EmployeeWalkValidator.approachTo(mob.world, target).orElse(null);
			}

			@Override
			public void navigateTo(TilePosc spot) {
				mob.navigateTo(spot.x(), spot.y(), spot.z());
			}

			@Override
			public boolean isNear(TilePosc target) {
				return mob.near(target, reach);
			}

			@Override
			public boolean canUse(TilePosc target) {
				return EmployeeWalkValidator.canUse(mob.world, mob.x, mob.y, mob.z, target);
			}
		}, timeoutTicks);
	}

	/// One tick of walking towards {@code target}. A new target starts a fresh
	/// walk; an unreachable target (no approach tile or timeout) stays
	/// unreachable until the target changes or {@link #reset()} is called.
	public Outcome stepTo(@Nullable T target) {
		if (target == null) {
			return Outcome.UNREACHABLE;
		}
		if (!Objects.equals(target, this.target)) {
			this.target = target;
			this.approach = walker.approachTile(target);
			this.ticks = 0;
		}
		if (walker.isNear(target) && walker.canUse(target)) {
			reset();
			return Outcome.ARRIVED;
		}
		if (ticks >= timeoutTicks) {
			return Outcome.UNREACHABLE;
		}
		if (walker.targetMoves() || approach == null) {
			approach = walker.approachTile(target);
		}
		if (approach == null) {
			return Outcome.UNREACHABLE;
		}
		ticks++;
		walker.navigateTo(approach);
		return Outcome.MOVING;
	}

	/// Forgets the current walk: the next target starts from zero.
	public void reset() {
		this.target = null;
		this.approach = null;
		this.ticks = 0;
	}
}

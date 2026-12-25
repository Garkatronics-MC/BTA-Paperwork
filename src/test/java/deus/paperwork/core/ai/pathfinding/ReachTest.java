package deus.paperwork.core.ai.pathfinding;

import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The walking step is tested through a controllable walker: no world, no
/// teleporting test employee hiding the walk.
class ReachTest {

	/// A walker that moves one step closer on every navigation call and can
	/// be told whether the target is usable from here.
	private static class FakeWalker implements Reach.Walker<TilePosc> {
		final TilePosc approach = new TilePos(9, 64, 0);
		final boolean hasApproach;
		boolean usable;
		int navigations;
		int stepsToArrive;
		int position;

		FakeWalker(boolean hasApproach, boolean usable, int stepsToArrive) {
			this.hasApproach = hasApproach;
			this.usable = usable;
			this.stepsToArrive = stepsToArrive;
		}

		@Override
		public TilePosc approachTile(TilePosc target) {
			return hasApproach ? approach : null;
		}

		@Override
		public void navigateTo(TilePosc spot) {
			navigations++;
			position++;
		}

		@Override
		public boolean isNear(TilePosc target) {
			return position >= stepsToArrive;
		}

		@Override
		public boolean canUse(TilePosc target) {
			return usable;
		}
	}

	private static final TilePosc TARGET = new TilePos(10, 64, 0);

	@Test
	void movingUntilNearThenArrived() {
		FakeWalker walker = new FakeWalker(true, true, 3);
		Reach<TilePosc> reach = new Reach<>(walker, 20);

		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.ARRIVED, reach.stepTo(TARGET));
		assertEquals(3, walker.navigations);
	}

	@Test
	void noApproachTileIsUnreachableWithoutWalking() {
		FakeWalker walker = new FakeWalker(false, true, 5);
		Reach<TilePosc> reach = new Reach<>(walker, 20);

		assertEquals(Reach.Outcome.UNREACHABLE, reach.stepTo(TARGET));
		assertEquals(0, walker.navigations);
	}

	@Test
	void nearButUnableToUseIsNotArrived() {
		FakeWalker walker = new FakeWalker(true, false, 0);
		Reach<TilePosc> reach = new Reach<>(walker, 3);

		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
	}

	@Test
	void aWalkThatTakesTooLongBecomesUnreachableAndStopsWalking() {
		FakeWalker walker = new FakeWalker(true, true, Integer.MAX_VALUE);
		Reach<TilePosc> reach = new Reach<>(walker, 3);

		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.UNREACHABLE, reach.stepTo(TARGET));
		int navigationsAtTimeout = walker.navigations;
		assertEquals(Reach.Outcome.UNREACHABLE, reach.stepTo(TARGET));
		assertEquals(navigationsAtTimeout, walker.navigations, "the give-up does not keep walking");
	}

	@Test
	void aNewTargetStartsAFreshWalk() {
		FakeWalker walker = new FakeWalker(true, true, 2);
		Reach<TilePosc> reach = new Reach<>(walker, 20);

		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(new TilePos(20, 64, 0)));
		assertEquals(Reach.Outcome.ARRIVED, reach.stepTo(new TilePos(20, 64, 0)));
	}

	@Test
	void resetForgetsTheWalk() {
		FakeWalker walker = new FakeWalker(true, true, 3);
		Reach<TilePosc> reach = new Reach<>(walker, 2);

		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
		reach.reset();
		// The timeout counter started again from zero.
		assertEquals(Reach.Outcome.MOVING, reach.stepTo(TARGET));
	}

	@Test
	void aMovingTargetIsAimedAtEveryStep() {
		final int[] lookups = {0};
		Reach.Walker<TilePosc> walker = new FakeWalker(true, true, Integer.MAX_VALUE) {
			@Override
			public TilePosc approachTile(TilePosc target) {
				lookups[0]++;
				return approach;
			}

			@Override
			public boolean targetMoves() {
				return true;
			}
		};
		Reach<TilePosc> reach = new Reach<>(walker, 20);

		reach.stepTo(TARGET);
		reach.stepTo(TARGET);
		reach.stepTo(TARGET);

		assertTrue(lookups[0] >= 3, "a moving target is re-aimed every step");
	}
}

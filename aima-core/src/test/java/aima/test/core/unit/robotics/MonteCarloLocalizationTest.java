package aima.test.core.unit.robotics;

import aima.core.robotics.IMclMap;
import aima.core.robotics.MonteCarloLocalization;
import aima.core.robotics.datatypes.IMclMove;
import aima.core.robotics.datatypes.IMclPose;
import aima.core.robotics.datatypes.IMclRangeReading;
import aima.core.robotics.datatypes.IMclVector;
import aima.core.util.JavaRandomizer;
import org.junit.Assert;
import org.junit.Test;

import java.util.Random;
import java.util.Set;

/**
 * Tests MONTE-CARLO-LOCALIZATION (Figure 26.6) in a corridor of squares 0..9,
 * where the robot measures the distance to the wall after square 9 and moves
 * one square to the right at a time, without noise.
 *
 * @author Donato Meoli
 */
public class MonteCarloLocalizationTest {

	private static final int LENGTH = 10;

	private static class Direction implements IMclVector {
	}

	private static final Direction AHEAD = new Direction();

	private static class Step implements IMclMove<Step> {
		@Override
		public Step generateNoise() {
			return this;
		}
	}

	private static class Range implements IMclRangeReading<Range, Direction> {
		final int distance;

		Range(int distance) {
			this.distance = distance;
		}

		@Override
		public Direction getAngle() {
			return AHEAD;
		}

		@Override
		public double calculateWeight(Range expected) {
			return distance == expected.distance ? 1 : 0;
		}
	}

	private static class Position implements IMclPose<Position, Direction, Step> {
		final int x;

		Position(int x) {
			this.x = x;
		}

		@Override
		public Position applyMovement(Step move) {
			return new Position(Math.min(x + 1, LENGTH - 1));
		}

		@Override
		public Position addAngle(Direction angle) {
			return this;
		}

		@Override
		public Position clone() {
			return new Position(x);
		}

		@Override
		public double distanceTo(Position pose) {
			return Math.abs(x - pose.x);
		}
	}

	private static class Corridor implements IMclMap<Position, Direction, Step, Range> {
		private final Random random = new Random(0);

		@Override
		public Position randomPose() {
			return new Position(random.nextInt(LENGTH));
		}

		@Override
		public Range rayCast(Position pose) {
			return new Range(LENGTH - 1 - pose.x);
		}

		@Override
		public boolean isPoseValid(Position pose) {
			return pose.x >= 0 && pose.x < LENGTH;
		}
	}

	@Test
	public void testLocalizesTheRobot() {
		MonteCarloLocalization<Position, Direction, Step, Range> mcl = new MonteCarloLocalization<>(new Corridor(),
				new JavaRandomizer(new Random(0)));
		Set<Position> samples = mcl.generateCloud(200);
		Assert.assertEquals(200, samples.size());
		// the robot moves to square 2 and is 7 squares from the wall: every
		// sample that survives the resampling is at square 2
		samples = mcl.localize(samples, new Step(), new Range[] { new Range(7) });
		Assert.assertEquals(200, samples.size());
		for (Position p : samples)
			Assert.assertEquals(2, p.x);
		// the samples follow the robot
		samples = mcl.localize(samples, new Step(), new Range[] { new Range(6) });
		for (Position p : samples)
			Assert.assertEquals(3, p.x);
	}

	@Test
	public void testGeneratesANewCloudWhenLost() {
		MonteCarloLocalization<Position, Direction, Step, Range> mcl = new MonteCarloLocalization<>(new Corridor(),
				new JavaRandomizer(new Random(0)));
		Set<Position> samples = mcl.generateCloud(50);
		// no square is 20 squares from the wall: every weight is 0
		Set<Position> lost = mcl.localize(samples, new Step(), new Range[] { new Range(20) });
		Assert.assertEquals(50, lost.size());
		Assert.assertTrue(lost.stream().anyMatch(p -> p.x < 9));
		Assert.assertNull(mcl.localize(null, new Step(), new Range[0]));
	}
	@Test
	public void testASingleSample() {
		// a cloud of one sample follows the robot as long as the readings
		// agree with it
		MonteCarloLocalization<Position, Direction, Step, Range> mcl = new MonteCarloLocalization<>(new Corridor(),
				new JavaRandomizer(new Random(1)));
		Set<Position> samples = mcl.generateCloud(1);
		Assert.assertEquals(1, samples.size());
		int x = samples.iterator().next().x;
		int next = Math.min(x + 1, LENGTH - 1);
		samples = mcl.localize(samples, new Step(), new Range[] { new Range(LENGTH - 1 - next) });
		Assert.assertEquals(1, samples.size());
		Assert.assertEquals(next, samples.iterator().next().x);
	}
}

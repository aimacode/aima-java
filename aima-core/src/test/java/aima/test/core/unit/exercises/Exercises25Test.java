package aima.test.core.unit.exercises;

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
 * Tests for the exercises of chapter 25 (Robotics).
 */
public class Exercises25Test {

	private static final int LENGTH = 30;
	private static final Random NOISE = new Random(25);

	private static class Direction implements IMclVector {
	}

	private static final Direction AHEAD = new Direction();

	/** A move of one square to the right that slips by one square with probability 0.2. */
	private static class Step implements IMclMove<Step> {
		final int delta;

		Step(int delta) {
			this.delta = delta;
		}

		@Override
		public Step generateNoise() {
			double r = NOISE.nextDouble();
			return new Step(r < 0.1 ? delta - 1 : r < 0.2 ? delta + 1 : delta);
		}
	}

	/** A range reading to the wall, with Gaussian measurement noise. */
	private static class Range implements IMclRangeReading<Range, Direction> {
		final double distance;

		Range(double distance) {
			this.distance = distance;
		}

		@Override
		public Direction getAngle() {
			return AHEAD;
		}

		@Override
		public double calculateWeight(Range expected) {
			double d = distance - expected.distance;
			return Math.exp(-d * d / 2);
		}
	}

	private static class Position implements IMclPose<Position, Direction, Step> {
		final int x;

		Position(int x) {
			this.x = x;
		}

		@Override
		public Position applyMovement(Step move) {
			return new Position(Math.max(0, Math.min(x + move.delta, LENGTH - 1)));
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
		private final Random random = new Random(1);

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

	// 25-Robotics/ex_2
	@Test
	public void testCh25Ex02() {
		MonteCarloLocalization<Position, Direction, Step, Range> mcl = new MonteCarloLocalization<>(new Corridor(),
				new JavaRandomizer(new Random(2)));
		Set<Position> samples = mcl.generateCloud(500);
		Random sensor = new Random(3);
		int truth = 4;
		for (int t = 0; t < 8; t++) {
			truth = Math.min(truth + 1, LENGTH - 1);
			double reading = LENGTH - 1 - truth + 0.5 * sensor.nextGaussian();
			samples = mcl.localize(samples, new Step(1), new Range[] { new Range(reading) });
		}
		int near = 0;
		for (Position p : samples)
			if (Math.abs(p.x - truth) <= 2)
				near++;
		Assert.assertTrue(near + " of " + samples.size(), near >= 0.8 * samples.size());
	}
}

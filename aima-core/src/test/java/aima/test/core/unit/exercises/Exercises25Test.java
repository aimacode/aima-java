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
import aima.core.agent.impl.DynamicAction;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.online.OnlineDFSAgent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import aima.core.robotics.SlidingManipulators;
import aima.core.search.local.HillClimbingSearch;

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

	// ---- parity with the other ports ----

	private static final double[] PZ = { 0.8, 0.4, 0.1, 0.1 };

	/** A corridor of 4 squares where the robot stays; the reading is true with probability PZ of its square. */
	private static class Square implements IMclPose<Square, Direction, Stay> {
		final int x;

		Square(int x) {
			this.x = x;
		}

		@Override
		public Square applyMovement(Stay move) {
			return this;
		}

		@Override
		public Square addAngle(Direction angle) {
			return this;
		}

		@Override
		public Square clone() {
			return new Square(x);
		}

		@Override
		public double distanceTo(Square pose) {
			return Math.abs(x - pose.x);
		}
	}

	private static class Stay implements IMclMove<Stay> {
		@Override
		public Stay generateNoise() {
			return this;
		}
	}

	/** The reading true, whose likelihood in the square that the map casts is PZ of that square. */
	private static class Reading implements IMclRangeReading<Reading, Direction> {
		final int square;

		Reading(int square) {
			this.square = square;
		}

		@Override
		public Direction getAngle() {
			return AHEAD;
		}

		@Override
		public double calculateWeight(Reading expected) {
			return PZ[expected.square];
		}
	}

	private static double kl(double[] p, double[] q) {
		double d = 0;
		for (int i = 0; i < p.length; i++)
			if (p[i] > 0)
				d += p[i] * Math.log(p[i] / q[i]);
		return d;
	}

	/** The exact distribution of one particle resampled from n uniform samples weighted by the reading. */
	private static double[] resampledOne(int n) {
		double[] p = new double[4];
		for (int code = 0; code < 1 << 2 * n; code++) {
			int[] s = new int[n];
			double total = 0;
			for (int i = 0; i < n; i++) {
				s[i] = code >> 2 * i & 3;
				total += PZ[s[i]];
			}
			for (int i = 0; i < n; i++)
				p[s[i]] += PZ[s[i]] / total / Math.pow(4, n);
		}
		return p;
	}

	// 25-Robotics/ex_1
	@Test
	public void testCh25Ex01() {
		double sum = java.util.Arrays.stream(PZ).sum();
		double[] posterior = new double[4];
		for (int i = 0; i < 4; i++)
			posterior[i] = PZ[i] / sum;
		double[][] dists = new double[7][];
		for (int n = 1; n <= 6; n++) {
			dists[n] = resampledOne(n);
			Assert.assertEquals(1, java.util.Arrays.stream(dists[n]).sum(), 1e-12);
			// biased for every finite N, closer to the posterior as N grows
			if (n > 1)
				Assert.assertTrue(kl(dists[n], posterior) < kl(dists[n - 1], posterior));
		}
		for (double p : dists[1])
			Assert.assertEquals(0.25, p, 1e-12);
		Assert.assertTrue(kl(dists[6], posterior) > 0);
		// MCL of the library with two particles: the first one resampled
		Random random = new Random(251);
		IMclMap<Square, Direction, Stay, Reading> corridor = new IMclMap<Square, Direction, Stay, Reading>() {
			@Override
			public Square randomPose() {
				return new Square(random.nextInt(4));
			}

			@Override
			public Reading rayCast(Square pose) {
				return new Reading(pose.x);
			}

			@Override
			public boolean isPoseValid(Square pose) {
				return true;
			}
		};
		MonteCarloLocalization<Square, Direction, Stay, Reading> mcl = new MonteCarloLocalization<>(corridor,
				new JavaRandomizer(random));
		int runs = 4000;
		int[] counts = new int[4];
		for (int k = 0; k < runs; k++)
			counts[mcl.localize(mcl.generateCloud(2), new Stay(), new Reading[] { new Reading(0) }).iterator().next().x]++;
		for (int x = 0; x < 4; x++)
			Assert.assertEquals(dists[2][x], (double) counts[x] / runs, 0.03);
	}

	private static final int[][] NEIGHBOURS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

	/** The 4-connected components of the obstacle cells, labelled from 1. */
	private static int[][] components(boolean[][] grid) {
		int n = grid.length, m = grid[0].length, k = 0;
		int[][] labels = new int[n][m];
		for (int r = 0; r < n; r++)
			for (int c = 0; c < m; c++) {
				if (!grid[r][c] || labels[r][c] > 0)
					continue;
				labels[r][c] = ++k;
				java.util.Deque<int[]> frontier = new java.util.ArrayDeque<>();
				frontier.push(new int[] { r, c });
				while (!frontier.isEmpty()) {
					int[] cell = frontier.pop();
					for (int[] d : NEIGHBOURS) {
						int nr = cell[0] + d[0], nc = cell[1] + d[1];
						if (nr >= 0 && nr < n && nc >= 0 && nc < m && grid[nr][nc] && labels[nr][nc] == 0) {
							labels[nr][nc] = k;
							frontier.push(new int[] { nr, nc });
						}
					}
				}
			}
		return labels;
	}

	/** The free cells as far (in grid steps) from two different obstacles as from the nearest, by a labelled wavefront. */
	private static boolean[][] voronoi(boolean[][] grid, int[][] labels) {
		int n = grid.length, m = grid[0].length;
		int[][] dist = new int[n][m];
		List<Set<Integer>> owner = new ArrayList<>();
		java.util.ArrayDeque<int[]> frontier = new java.util.ArrayDeque<>();
		for (int r = 0; r < n; r++)
			for (int c = 0; c < m; c++) {
				owner.add(new HashSet<>());
				dist[r][c] = -1;
			}
		for (int r = 0; r < n; r++)
			for (int c = 0; c < m; c++)
				if (labels[r][c] > 0) {
					dist[r][c] = 0;
					owner.get(r * m + c).add(labels[r][c]);
					frontier.add(new int[] { r, c });
				}
		while (!frontier.isEmpty()) {
			int[] cell = frontier.poll();
			for (int[] d : NEIGHBOURS) {
				int nr = cell[0] + d[0], nc = cell[1] + d[1];
				if (nr < 0 || nr >= n || nc < 0 || nc >= m)
					continue;
				if (dist[nr][nc] < 0) {
					dist[nr][nc] = dist[cell[0]][cell[1]] + 1;
					owner.get(nr * m + nc).addAll(owner.get(cell[0] * m + cell[1]));
					frontier.add(new int[] { nr, nc });
				} else if (dist[nr][nc] == dist[cell[0]][cell[1]] + 1)
					owner.get(nr * m + nc).addAll(owner.get(cell[0] * m + cell[1]));
			}
		}
		boolean[][] cells = new boolean[n][m];
		for (int r = 0; r < n; r++)
			for (int c = 0; c < m; c++)
				cells[r][c] = !grid[r][c] && owner.get(r * m + c).size() > 1;
		return cells;
	}

	// 25-Robotics/ex_7
	@Test
	public void testCh25Ex07() {
		Random random = new Random(7);
		int tested = 0;
		for (int t = 0; t < 10; t++) {
			boolean[][] grid = new boolean[9][9];
			for (boolean[] row : grid)
				for (int c = 0; c < 9; c++)
					row[c] = random.nextDouble() < 0.15;
			int[][] labels = components(grid);
			int k = java.util.Arrays.stream(labels).flatMapToInt(java.util.Arrays::stream).max().getAsInt();
			if (k < 2)
				continue;
			tested++;
			boolean[][] cells = voronoi(grid, labels);
			for (int r = 0; r < 9; r++)
				for (int c = 0; c < 9; c++) {
					if (grid[r][c])
						continue;
					// the Manhattan distance to the nearest cell of each obstacle
					int[] nearest = new int[k + 1];
					java.util.Arrays.fill(nearest, Integer.MAX_VALUE);
					for (int orow = 0; orow < 9; orow++)
						for (int ocol = 0; ocol < 9; ocol++)
							if (labels[orow][ocol] > 0)
								nearest[labels[orow][ocol]] = Math.min(nearest[labels[orow][ocol]],
										Math.abs(orow - r) + Math.abs(ocol - c));
					int[] best = java.util.Arrays.copyOfRange(nearest, 1, k + 1);
					java.util.Arrays.sort(best);
					Assert.assertEquals(best[0] == best[1], cells[r][c]);
				}
		}
		Assert.assertTrue(tested > 0);
	}

	private static Set<List<Integer>> reachable(boolean[][] grid, List<Integer> start) {
		Set<List<Integer>> seen = new HashSet<>(Collections.singleton(start));
		java.util.Deque<List<Integer>> frontier = new java.util.ArrayDeque<>(seen);
		while (!frontier.isEmpty()) {
			List<Integer> s = frontier.pop();
			for (int[] d : NEIGHBOURS) {
				List<Integer> n = Arrays.asList(s.get(0) + d[0], s.get(1) + d[1]);
				if (n.get(0) >= 0 && n.get(0) < grid.length && n.get(1) >= 0 && n.get(1) < grid[0].length
						&& !grid[n.get(0)][n.get(1)] && seen.add(n))
					frontier.push(n);
			}
		}
		return seen;
	}

	// 25-Robotics/ex_10
	@Test
	public void testCh25Ex10() {
		Random random = new Random(10);
		List<DynamicAction> moves = new ArrayList<>();
		for (int[] d : NEIGHBOURS)
			moves.add(new DynamicAction(d[0] + "," + d[1]));
		List<Integer> start = Arrays.asList(0, 0), goal = Arrays.asList(7, 7);
		for (int tested = 0; tested < 10;) {
			boolean[][] grid = new boolean[8][8];
			for (boolean[] row : grid)
				for (int c = 0; c < 8; c++)
					row[c] = random.nextDouble() < 0.3;
			grid[0][0] = grid[7][7] = false;
			Set<List<Integer>> free = reachable(grid, start);
			if (!free.contains(goal))
				continue;
			tested++;
			// an unknown maze: at each cell the robot senses which neighbours are free
			GeneralProblem<List<Integer>, DynamicAction> maze = new GeneralProblem<>(start, s -> {
				List<DynamicAction> acts = new ArrayList<>();
				for (int i = 0; i < 4; i++) {
					int r = s.get(0) + NEIGHBOURS[i][0], c = s.get(1) + NEIGHBOURS[i][1];
					if (r >= 0 && r < 8 && c >= 0 && c < 8 && !grid[r][c])
						acts.add(moves.get(i));
				}
				return acts;
			}, null, goal::equals);
			OnlineDFSAgent<List<Integer>, List<Integer>, DynamicAction> agent = new OnlineDFSAgent<>(maze, s -> s);
			// each directed link is tried once as an untried action, and each try leads to at most one backtrack
			int links = 0;
			for (List<Integer> s : free)
				links += maze.getActions(s).size();
			List<Integer> state = start;
			for (int steps = 0; steps <= 2 * links; steps++) {
				java.util.Optional<DynamicAction> a = agent.act(state);
				if (!a.isPresent())
					break;
				Assert.assertTrue(steps < 2 * links);
				int[] d = NEIGHBOURS[moves.indexOf(a.get())];
				state = Arrays.asList(state.get(0) + d[0], state.get(1) + d[1]);
			}
			Assert.assertEquals(goal, state);
		}
	}

	/** Hill climbing on the manipulators, with the ties broken by the order of the actions shuffled by the seed. */
	private static SlidingManipulators.Configuration climb(SlidingManipulators m, SlidingManipulators.Configuration start,
			long seed) {
		Random random = new Random(seed);
		SlidingManipulators.Configuration goal = new SlidingManipulators.Configuration(-0.5, -7);
		GeneralProblem<SlidingManipulators.Configuration, SlidingManipulators.Configuration> p = new GeneralProblem<>(start,
				c -> {
					List<SlidingManipulators.Configuration> actions = m.actions(c);
					Collections.shuffle(actions, random);
					return actions;
				}, SlidingManipulators.Configuration::plus, goal::equals);
		HillClimbingSearch<SlidingManipulators.Configuration, SlidingManipulators.Configuration> search = new HillClimbingSearch<>(
				n -> m.value(n.getState()));
		search.findState(p);
		return search.getLastState();
	}

	// 25-Robotics/ex_4
	@Test
	public void testCh25Ex04() {
		SlidingManipulators.Configuration start = new SlidingManipulators.Configuration(-0.5, 7),
				goal = new SlidingManipulators.Configuration(-0.5, -7);
		SlidingManipulators plain = new SlidingManipulators(goal);
		// rewards A for leaving B's path (|x| >= 2.5) while B has not gone past A
		SlidingManipulators helped = new SlidingManipulators(goal, 0.5, 10,
				c -> plain.defaultPotential(c) + (c.y() > -2 ? 10 * Math.max(0, 2.5 - Math.abs(c.x())) : 0));
		for (long seed = 0; seed < 20; seed++) {
			SlidingManipulators.Configuration stuck = climb(plain, start, seed);
			// B stops above A, in a local minimum of the potential
			Assert.assertNotEquals(goal, stuck);
			Assert.assertTrue(stuck.y() > 2);
			for (SlidingManipulators.Configuration a : plain.actions(stuck))
				Assert.assertTrue(plain.value(stuck.plus(a)) < plain.value(stuck));
			Assert.assertEquals(goal, climb(helped, start, seed));
		}
	}
}

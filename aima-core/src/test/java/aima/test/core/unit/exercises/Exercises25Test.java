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
		// as in the community answer: Q_N and KL(Q_N, P), KL(P, Q_N) for N = 2, 5, 10
		double[][] table = { { 2, 0.3681, 0.3042, 0.1639, 0.1639, 0.1293, 0.1149 },
				{ 5, 0.4886, 0.3115, 0.1000, 0.1000, 0.0176, 0.0168 },
				{ 10, 0.5328, 0.3006, 0.0833, 0.0833, 0.0036, 0.0035 } };
		for (double[] row : table) {
			double[] q = resampledOne((int) row[0]);
			Assert.assertArrayEquals(java.util.Arrays.copyOfRange(row, 1, 5), q, 5e-5);
			Assert.assertEquals(row[5], kl(q, posterior), 5e-5);
			Assert.assertEquals(row[6], kl(posterior, q), 5e-5);
		}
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

	/** Memoryless and deterministic: a free neighbour closer to the goal, else the first free one. */
	private static int[] greedyMove(boolean[][] grid, int[] state, int[] goal) {
		int[] first = null;
		for (int[] d : NEIGHBOURS) {
			int r = state[0] + d[0], c = state[1] + d[1];
			if (r < 0 || r >= grid.length || c < 0 || c >= grid[0].length || grid[r][c])
				continue;
			if (first == null)
				first = d;
			if (Math.abs(r - goal[0]) + Math.abs(c - goal[1]) < Math.abs(state[0] - goal[0]) + Math.abs(state[1] - goal[1]))
				return d;
		}
		return first;
	}

	/** The free neighbours of the cell. */
	private static List<int[]> freeMoves(boolean[][] grid, int[] state) {
		List<int[]> moves = new ArrayList<>();
		for (int[] d : NEIGHBOURS) {
			int r = state[0] + d[0], c = state[1] + d[1];
			if (r >= 0 && r < grid.length && c >= 0 && c < grid[0].length && !grid[r][c])
				moves.add(d);
		}
		return moves;
	}

	/** The number of steps to the goal, or -1 if it is not reached within limit steps. */
	private static int walk(int[] start, int[] goal, java.util.function.Function<int[], int[]> controller, int limit) {
		int[] state = start;
		for (int t = 0; t < limit; t++) {
			if (Arrays.equals(state, goal))
				return t;
			int[] d = controller.apply(state);
			state = new int[] { state[0] + d[0], state[1] + d[1] };
		}
		return Arrays.equals(state, goal) ? limit : -1;
	}

	/**
	 * The steps of the deliberate controller: plan by breadth-first search on the map, where the cells not yet
	 * sensed as occupied are taken as free, take one step, sense, replan (-1 if the goal is cut off).
	 */
	private static int freeSpaceSteps(boolean[][] grid, int[] start, int[] goal) {
		int rows = grid.length, cols = grid[0].length, steps = 0;
		boolean[][] occupied = new boolean[rows][cols];
		int[] state = start;
		while (!Arrays.equals(state, goal)) {
			for (int[] d : NEIGHBOURS) {
				int r = state[0] + d[0], c = state[1] + d[1];
				if (r >= 0 && r < rows && c >= 0 && c < cols && grid[r][c])
					occupied[r][c] = true;
			}
			int[][] parent = new int[rows * cols][];
			parent[state[0] * cols + state[1]] = state;
			java.util.ArrayDeque<int[]> frontier = new java.util.ArrayDeque<>();
			frontier.add(state);
			while (!frontier.isEmpty()) {
				int[] cell = frontier.poll();
				for (int[] d : NEIGHBOURS) {
					int r = cell[0] + d[0], c = cell[1] + d[1];
					if (r >= 0 && r < rows && c >= 0 && c < cols && !occupied[r][c] && parent[r * cols + c] == null) {
						parent[r * cols + c] = cell;
						frontier.add(new int[] { r, c });
					}
				}
			}
			if (parent[goal[0] * cols + goal[1]] == null)
				return -1;
			int[] cell = goal;
			while (!Arrays.equals(parent[cell[0] * cols + cell[1]], state))
				cell = parent[cell[0] * cols + cell[1]];
			state = cell;
			steps++;
		}
		return steps;
	}

	// 25-Robotics/ex_10
	@Test
	public void testCh25Ex10Controllers() {
		// as in the community answer: the greedy controller goes back and forth in the cup, the deliberate one
		// takes 10 steps
		boolean[][] cup = new boolean[5][5];
		for (int[] cell : new int[][] { { 1, 1 }, { 2, 1 }, { 2, 2 }, { 2, 3 }, { 1, 3 } })
			cup[cell[0]][cell[1]] = true;
		int[] top = { 0, 2 }, bottom = { 4, 2 };
		Assert.assertEquals(-1, walk(top, bottom, s -> greedyMove(cup, s, bottom), 1000));
		Assert.assertEquals(10, freeSpaceSteps(cup, top, bottom));
		// on random 8 x 8 mazes the greedy controller fails on 8 of 10 in the answer, the deliberate one takes
		// at least the 14 steps of the Manhattan distance, and the random walk takes on average fewer steps than
		// the bound 2 |E| (|V| - 1) of its cover time; the mazes come from java.util.Random, so the number of
		// greedy failures is asserted within 3
		Random random = new Random(10);
		int[] start = { 0, 0 }, goal = { 7, 7 };
		int greedyFailures = 0;
		for (int tested = 0; tested < 10;) {
			boolean[][] grid = new boolean[8][8];
			for (boolean[] row : grid)
				for (int c = 0; c < 8; c++)
					row[c] = random.nextDouble() < 0.3;
			grid[0][0] = grid[7][7] = false;
			Set<List<Integer>> free = reachable(grid, Arrays.asList(0, 0));
			if (!free.contains(Arrays.asList(7, 7)))
				continue;
			tested++;
			greedyFailures += walk(start, goal, s -> greedyMove(grid, s, goal), 1000) < 0 ? 1 : 0;
			int deliberate = freeSpaceSteps(grid, start, goal);
			Assert.assertTrue(deliberate >= 14);
			int edges = 0;
			for (List<Integer> cell : free)
				edges += freeMoves(grid, new int[] { cell.get(0), cell.get(1) }).size();
			edges /= 2;
			Random walker = new Random(tested);
			double total = 0;
			for (int run = 0; run < 200; run++) {
				int steps = walk(start, goal, s -> {
					List<int[]> moves = freeMoves(grid, s);
					return moves.get(walker.nextInt(moves.size()));
				}, 1000000);
				Assert.assertTrue(steps >= 0);
				total += steps;
			}
			Assert.assertTrue(total / 200 < 2 * edges * (free.size() - 1));
		}
		Assert.assertEquals(8, greedyFailures, 3);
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
			// as in the community answer: B stops just above A, at potential 94.25
			Assert.assertEquals(new SlidingManipulators.Configuration(-0.5, 2.5), stuck);
			Assert.assertEquals(94.25, plain.defaultPotential(stuck), 1e-9);
		}
		// as in the community answer
		Assert.assertEquals(196.04, plain.defaultPotential(start), 1e-9);
	}

	// 25-Robotics/ex_5
	@Test
	public void testCh25Ex05() {
		// a base of 60 cm, upper arm and forearm of 40 cm each
		java.util.function.BiFunction<Double, Double, double[]> forward = (s, e) -> new double[] {
				40 * Math.cos(s) + 40 * Math.cos(s + e), 60 + 40 * Math.sin(s) + 40 * Math.sin(s + e) };
		java.util.function.BiFunction<Double, Double, Set<List<Double>>> inverse = (x, z) -> {
			double rho = Math.hypot(x, z - 60), gamma = Math.atan2(z - 60, x);
			Set<List<Double>> solutions = new HashSet<>();
			if (rho > 80)
				return solutions;
			double elbow = 2 * Math.acos(Math.min(1, rho / 80));
			for (double e : new double[] { elbow, -elbow })
				solutions.add(Arrays.asList(Math.round((gamma - e / 2) * 1e12) / 1e12, Math.round(e * 1e12) / 1e12));
			return solutions;
		};
		Random random = new Random(5);
		for (int k = 0; k < 200; k++) {
			double s = (random.nextDouble() * 2 - 1) * Math.PI, e = random.nextDouble() * 6 - 3;
			double[] xz = forward.apply(s, e);
			Set<List<Double>> solutions = inverse.apply(xz[0], xz[1]);
			// as in the community answer: elbow up and elbow down
			Assert.assertEquals(2, solutions.size());
			for (List<Double> solution : solutions)
				Assert.assertArrayEquals(xz, forward.apply(solution.get(0), solution.get(1)), 1e-9);
		}
		// as in the community answer: one solution at the full reach rho = 80
		Assert.assertEquals(1, inverse.apply(80 * Math.cos(0.3), 60 + 80 * Math.sin(0.3)).size());
		Assert.assertTrue(inverse.apply(81.0, 60.0).isEmpty());
	}

	// 25-Robotics/ex_9
	@Test
	public void testCh25Ex09() {
		// the position after the two rotations, with the orientations in degrees
		java.util.function.BiFunction<Double, Double, double[]> last = (phi1, phi2) -> new double[] {
				Math.cos(Math.toRadians(phi1)) + 2 * Math.cos(Math.toRadians(phi2)),
				Math.sin(Math.toRadians(phi1)) + 2 * Math.sin(Math.toRadians(phi2)) };
		// as in the community answer
		Assert.assertArrayEquals(new double[] { 0.674, 2.858 }, last.apply(60.0, 85.0), 5e-4);
		double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY, minY = Double.POSITIVE_INFINITY,
				maxY = Double.NEGATIVE_INFINITY, minPhi = Double.POSITIVE_INFINITY, maxPhi = Double.NEGATIVE_INFINITY;
		for (int a = -100; a <= 100; a++)
			for (int b = -100; b <= 100; b++) {
				double phi = 85 + a / 10.0 + b / 10.0;
				double[] xy = last.apply(60 + a / 10.0, phi);
				minX = Math.min(minX, xy[0]);
				maxX = Math.max(maxX, xy[0]);
				minY = Math.min(minY, xy[1]);
				maxY = Math.max(maxY, xy[1]);
				minPhi = Math.min(minPhi, phi);
				maxPhi = Math.max(maxPhi, phi);
			}
		// as in the community answer
		Assert.assertArrayEquals(new double[] { -0.176, 1.488, 2.579, 2.940 }, new double[] { minX, maxX, minY, maxY },
				5e-4);
		Assert.assertArrayEquals(new double[] { 65, 105 }, new double[] { minPhi, maxPhi }, 1e-9);
		double[] corners = { last.apply(50.0, 65.0)[1], last.apply(50.0, 85.0)[1], last.apply(70.0, 85.0)[1],
				last.apply(70.0, 105.0)[1] };
		Assert.assertArrayEquals(new double[] { 2.579, 2.758, 2.932, 2.872 }, corners, 5e-4);
		// part (c): the mean of points of the unit circle lies inside it
		Random random = new Random(9);
		double sx = 0, sy = 0;
		for (int k = 0; k < 20000; k++) {
			double theta = Math.PI / 2 + Math.toRadians(10) * random.nextGaussian();
			sx += Math.cos(theta) / 20000;
			sy += Math.sin(theta) / 20000;
		}
		Assert.assertTrue(Math.hypot(sx, sy) < 0.99);
	}
}

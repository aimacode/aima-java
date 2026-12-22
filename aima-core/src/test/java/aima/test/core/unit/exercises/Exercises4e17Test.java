package aima.test.core.unit.exercises;

import aima.core.agent.impl.DynamicAction;
import aima.core.probability.mdp.POMDP;
import aima.core.probability.mdp.impl.MDP;
import aima.core.probability.mdp.search.DynamicDecisionNetwork;
import aima.core.probability.mdp.search.ValueIteration;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tests for the exercises new in the 4th edition, chapter 17 (Making Complex Decisions).
 */
public class Exercises4e17Test {

	private static boolean close(double x, double y, double tol) {
		return Math.abs(x - y) <= tol;
	}

	private static boolean close(double x, double y) {
		return close(x, y, 1e-9);
	}

	/** An outcome (p, s', r) of an action. */
	private static final class Outcome {
		final double p, r;
		final String s1;

		Outcome(double p, String s1, double r) {
			this.p = p;
			this.s1 = s1;
			this.r = r;
		}
	}

	/** transitions[s][a] = [(p, s', r), ...] */
	private static final class Transitions extends LinkedHashMap<String, Map<String, List<Outcome>>> {
		private static final long serialVersionUID = 1L;

		Transitions put(String s, String a, Outcome... outcomes) {
			computeIfAbsent(s, k -> new LinkedHashMap<>()).put(a, Arrays.asList(outcomes));
			return this;
		}
	}

	/**
	 * The value iteration sequence of the MDP of the transitions, with the reward
	 * R(s, a, s') on them; the terminals have no action.
	 */
	private static List<Map<String, Double>> valueIterationSequence(Transitions transitions, double gamma,
			List<String> terminals, int k) {
		Set<String> states = new LinkedHashSet<>(transitions.keySet());
		states.addAll(terminals);
		MDP<String, DynamicAction> mdp = new MDP<>(states, states.iterator().next(), s -> {
			Set<DynamicAction> actions = new LinkedHashSet<>();
			if (transitions.containsKey(s))
				for (String a : transitions.get(s).keySet())
					actions.add(new DynamicAction(a));
			return actions;
		}, (s1, s, a) -> {
			double p = 0;
			for (Outcome o : transitions.get(s).get(a.getName()))
				if (o.s1.equals(s1))
					p += o.p;
			return p;
		}, s -> 0.0);
		Map<List<String>, Double> rewards = new HashMap<>();
		transitions.forEach((s, acts) -> acts.forEach((a, out) -> {
			for (Outcome o : out)
				rewards.put(Arrays.asList(s, a, o.s1), o.r);
		}));
		return new ValueIteration<String, DynamicAction>(gamma).valueIterationSequence(mdp, k,
				(s, a, s1) -> rewards.get(Arrays.asList(s, a.getName(), s1)), null);
	}

	/** The first k from which V_k stays equal to the last V (in state s, or everywhere). */
	private static int convergedAt(List<Map<String, Double>> V, String s) {
		Map<String, Double> last = V.get(V.size() - 1);
		Set<String> keys = s != null ? Collections.singleton(s) : last.keySet();
		for (int k = 0; k < V.size(); k++) {
			boolean stays = true;
			for (int j = k; j < V.size() && stays; j++)
				for (String x : keys)
					stays &= close(V.get(j).get(x), last.get(x));
			if (stays)
				return k;
		}
		return -1;
	}

	private static Map<String, Double> last(List<Map<String, Double>> V) {
		return V.get(V.size() - 1);
	}

	// ex_1 ____________________________________________________________________

	private static final int WIDTH = 4, HEIGHT = 4;
	// a square and a horizontal domino, by their widths
	private static final int[] PIECES = { 1, 2 };

	/** A board after a drop, the lines it cleared, and whether the game is over. */
	private static final class Drop {
		final List<Integer> board;
		final int lines;
		final boolean over;

		Drop(List<Integer> board, int lines, boolean over) {
			this.board = board;
			this.lines = lines;
			this.over = over;
		}
	}

	/**
	 * The board (the sorted filled cells x * HEIGHT + y) after the piece falls at column,
	 * the lines cleared, and whether the game is over.
	 */
	private static Drop drop(List<Integer> board, int piece, int column) {
		Set<Integer> cells = new TreeSet<>(board);
		int base = 0;
		for (int c = column; c < column + piece; c++)
			for (int cell : cells)
				if (cell / HEIGHT == c)
					base = Math.max(base, cell % HEIGHT + 1);
		if (base >= HEIGHT)
			return new Drop(board, 0, true);
		for (int c = column; c < column + piece; c++)
			cells.add(c * HEIGHT + base);
		List<Integer> full = new ArrayList<>();
		for (int y = 0; y < HEIGHT; y++) {
			boolean all = true;
			for (int x = 0; x < WIDTH; x++)
				all &= cells.contains(x * HEIGHT + y);
			if (all)
				full.add(y);
		}
		Set<Integer> left = new TreeSet<>();
		for (int cell : cells) {
			int x = cell / HEIGHT, y = cell % HEIGHT;
			if (full.contains(y))
				continue;
			int below = 0;
			for (int f : full)
				if (f < y)
					below++;
			left.add(x * HEIGHT + y - below);
		}
		return new Drop(new ArrayList<>(left), full.size(), false);
	}

	private static List<Integer> placements(int piece) {
		List<Integer> result = new ArrayList<>();
		for (int c = 0; c <= WIDTH - piece; c++)
			result.add(c);
		return result;
	}

	private static <E> E choice(Random rng, List<E> items) {
		return items.get(rng.nextInt(items.size()));
	}

	private static int piece(Random rng) {
		return PIECES[rng.nextInt(PIECES.length)];
	}

	interface Chooser {
		int choose(List<Integer> board, int piece);
	}

	private static int play(Chooser choose, Random rng, int pieces) {
		List<Integer> board = new ArrayList<>();
		int total = 0;
		for (int i = 0; i < pieces; i++) {
			int piece = piece(rng);
			Drop d = drop(board, piece, choose.choose(board, piece));
			board = d.board;
			total += d.lines;
			if (d.over)
				break;
		}
		return total;
	}

	/**
	 * UCT for the Tetris MDP: decision nodes are (board, piece), the next piece is the
	 * chance outcome, and the rollouts are random.
	 */
	private static int uct(List<Integer> board, int piece, Random rng) {
		int simulations = 40, depth = 8;
		double C = Math.sqrt(2);
		Map<String, Integer> N = new HashMap<>();
		Map<String, double[]> Q = new HashMap<>();
		class Search {
			int rollout(List<Integer> board, int depth) {
				int total = 0;
				for (int i = 0; i < depth; i++) {
					int piece = piece(rng);
					Drop d = drop(board, piece, choice(rng, placements(piece)));
					board = d.board;
					total += d.lines;
					if (d.over)
						break;
				}
				return total;
			}

			int simulate(List<Integer> board, int piece, int depth) {
				if (depth == 0)
					return 0;
				String node = board + "|" + piece;
				if (!N.containsKey(node)) {
					N.put(node, 0);
					for (int a : placements(piece))
						Q.put(node + "|" + a, new double[2]);
					Drop d = drop(board, piece, choice(rng, placements(piece)));
					return d.lines + (d.over ? 0 : rollout(d.board, depth - 1));
				}
				int best = -1;
				double bestValue = Double.NEGATIVE_INFINITY;
				for (int a : placements(piece)) {
					double[] q = Q.get(node + "|" + a);
					double value = q[0] == 0 ? Double.POSITIVE_INFINITY
							: q[1] / q[0] + C * Math.sqrt(Math.log(N.get(node)) / q[0]);
					if (value > bestValue) {
						best = a;
						bestValue = value;
					}
				}
				Drop d = drop(board, piece, best);
				int value = d.lines + (d.over ? 0 : simulate(d.board, piece(rng), depth - 1));
				N.put(node, N.get(node) + 1);
				double[] q = Q.get(node + "|" + best);
				q[0] += 1;
				q[1] += value;
				return value;
			}
		}
		Search search = new Search();
		for (int i = 0; i < simulations; i++)
			search.simulate(board, piece, depth);
		int best = -1;
		double most = -1;
		for (int a : placements(piece)) {
			double n = Q.get(board + "|" + piece + "|" + a)[0];
			if (n > most) {
				best = a;
				most = n;
			}
		}
		return best;
	}

	// 4e17-Making-Complex-Decisions/ex_1
	@Test
	public void testCh4e17Ex01() {
		// 4e/17/UCTT
		// dropping and clearing lines
		Drop d = drop(new ArrayList<>(), 2, 0);
		d = drop(d.board, 2, 2);
		Assert.assertTrue(d.lines == 1 && d.board.isEmpty() && !d.over);
		// UCT clears more lines than the random policy, on the same sequences of pieces
		Random chooser = new Random(0), planner = new Random(1);
		int randomPolicy = 0, withUct = 0;
		for (int s = 0; s < 4; s++)
			randomPolicy += play((b, p) -> choice(chooser, placements(p)), new Random(s), 20);
		for (int s = 0; s < 4; s++)
			withUct += play((b, p) -> uct(b, p, planner), new Random(s), 20);
		Assert.assertTrue(withUct > randomPolicy);
	}

	// ex_4 ____________________________________________________________________

	private static String cell(int... xs) {
		StringBuilder b = new StringBuilder();
		for (int x : xs)
			b.append(b.length() == 0 ? "" : ",").append(x);
		return b.toString();
	}

	private static Transitions cube(int N, double p) {
		Transitions transitions = new Transitions();
		String goal = cell(N, N, N);
		int[][] steps = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 }, { 0, 0, -1 } };
		for (int x = 0; x <= N; x++)
			for (int y = 0; y <= N; y++)
				for (int z = 0; z <= N; z++) {
					String c = cell(x, y, z);
					if (c.equals(goal))
						continue;
					transitions.put(c, "stay", new Outcome(1, c, 0));
					for (int[] d : steps) {
						int x1 = x + d[0], y1 = y + d[1], z1 = z + d[2];
						if (x1 < 0 || x1 > N || y1 < 0 || y1 > N || z1 < 0 || z1 > N)
							continue;
						String c1 = cell(x1, y1, z1);
						transitions.put(c, Arrays.toString(d), new Outcome(p, c1, c1.equals(goal) ? 1 : 0),
								new Outcome(1 - p, c, 0));
					}
				}
		return transitions;
	}

	// 4e17-Making-Complex-Decisions/ex_4
	@Test
	public void testCh4e17Ex04() {
		// 4e/17/CUGD
		int N = 1;
		double p = 0.5, gamma = 0.9;
		List<Map<String, Double>> V = valueIterationSequence(cube(N, p), gamma, Arrays.asList(cell(N, N, N)), 400);
		String origin = cell(0, 0, 0);
		int k = 0;
		while (!(V.get(k).get(origin) > 0))
			k++;
		// as in the authors' answer: k = 3N, then (gamma p)^3N / gamma, and V*
		Assert.assertEquals(3 * N, k);
		Assert.assertTrue(close(V.get(k).get(origin), Math.pow(gamma * p, 3 * N) / gamma));
		Assert.assertTrue(close(last(V).get(origin), Math.pow(gamma * p / (1 - gamma + gamma * p), 3 * N) / gamma));
	}

	// 4e17-Making-Complex-Decisions/ex_5
	@Test
	public void testCh4e17Ex05() {
		// 4e/17/VALG
		Random rng = new Random(5);
		String[] actions = { "a", "b" };
		for (int trial = 0; trial < 20; trial++) {
			Transitions transitions = new Transitions();
			for (int s = 0; s < 4; s++)
				for (String a : actions) {
					double[] w = new double[4];
					double sum = 0;
					for (int s1 = 0; s1 < 4; s1++)
						sum += w[s1] = rng.nextDouble();
					Outcome[] out = new Outcome[4];
					for (int s1 = 0; s1 < 4; s1++)
						out[s1] = new Outcome(w[s1] / sum, "" + s1, 5 * rng.nextDouble());
					transitions.put("" + s, a, out);
				}
			List<Map<String, Double>> V = valueIterationSequence(transitions, 0.8, Collections.emptyList(), 150);
			for (int s = 0; s < 4; s++) {
				// V_1 is the best expected reward of one step
				double best = Double.NEGATIVE_INFINITY;
				for (String a : actions) {
					double r = 0;
					for (Outcome o : transitions.get("" + s).get(a))
						r += o.p * o.r;
					best = Math.max(best, r);
				}
				Assert.assertTrue(close(V.get(1).get("" + s), best));
				// with nonnegative rewards, V_k never decreases and never passes V*
				for (int i = 0; i + 1 < V.size(); i++) {
					Assert.assertTrue(V.get(i).get("" + s) <= V.get(i + 1).get("" + s) + 1e-12);
					Assert.assertTrue(V.get(i).get("" + s) <= last(V).get("" + s) + 1e-9);
				}
			}
		}
	}

	// ex_6 ____________________________________________________________________

	private static final String[] MOVES = { "up", "down", "left", "right" };
	private static final int[][] DELTAS = { { 0, 1 }, { 0, -1 }, { -1, 0 }, { 1, 0 } };

	/**
	 * A deterministic grid world: moves into a wall stay, the cells in exits have the
	 * action exit, with their reward, to the terminal T; every other reward is 0, and the
	 * rewards are changed to scale * R + shift.
	 */
	private static Transitions exitGrid(List<String> cells, Map<String, Double> exits, double shift, double scale) {
		Transitions transitions = new Transitions();
		for (String c : cells) {
			String[] xy = c.split(",");
			int x = Integer.parseInt(xy[0]), y = Integer.parseInt(xy[1]);
			for (int m = 0; m < MOVES.length; m++) {
				String c1 = cell(x + DELTAS[m][0], y + DELTAS[m][1]);
				transitions.put(c, MOVES[m], new Outcome(1, cells.contains(c1) ? c1 : c, shift));
			}
			if (exits.containsKey(c))
				transitions.put(c, "exit", new Outcome(1, "T", scale * exits.get(c) + shift));
		}
		return transitions;
	}

	private static Map<String, Set<String>> optimalActions(Transitions transitions, Map<String, Double> V,
			double gamma) {
		Map<String, Set<String>> result = new LinkedHashMap<>();
		transitions.forEach((s, acts) -> {
			Map<String, Double> q = new LinkedHashMap<>();
			acts.forEach((a, out) -> {
				double v = 0;
				for (Outcome o : out)
					v += o.p * (o.r + gamma * V.get(o.s1));
				q.put(a, v);
			});
			double max = Collections.max(q.values());
			Set<String> best = new TreeSet<>();
			q.forEach((a, v) -> {
				if (close(v, max))
					best.add(a);
			});
			result.put(s, best);
		});
		return result;
	}

	private static final List<String> GMDP = new ArrayList<>();
	static {
		for (int x = 0; x < 4; x++)
			for (int y = 0; y < 3; y++)
				if (x != 1 || y != 1)
					GMDP.add(cell(x, y));
	}

	private static final List<String> TERMINAL = Arrays.asList("T");

	// 4e17-Making-Complex-Decisions/ex_6
	@Test
	public void testCh4e17Ex06() {
		// 4e/17/GMDP
		// (a)(ii) a discount factor can change the optimal policy: two states with a reward of
		// 1 for each move between them, and an exit from B worth 100
		Object[][] discounts = { { 0.5, "exit" }, { 0.999, "move" } };
		for (Object[] g : discounts) {
			double gamma = (Double) g[0];
			Transitions transitions = new Transitions().put("A", "move", new Outcome(1, "B", 1))
					.put("B", "move", new Outcome(1, "A", 1)).put("B", "exit", new Outcome(1, "T", 100));
			List<Map<String, Double>> V = valueIterationSequence(transitions, gamma, TERMINAL, 20000);
			Assert.assertEquals(Collections.singleton(g[1]), optimalActions(transitions, last(V), gamma).get("B"));
		}
		// (b) the first grid, with A = (1, 0) and B = (0, 2)
		Map<String, Double> exits = new LinkedHashMap<>();
		exits.put(cell(3, 2), 1.0);
		exits.put(cell(3, 0), 100.0);
		Transitions transitions = exitGrid(GMDP, exits, 0, 1);
		List<Map<String, Double>> V = valueIterationSequence(transitions, 0.5, TERMINAL, 40);
		// as in the authors' answer
		Assert.assertTrue(close(last(V).get(cell(1, 0)), 25) && close(last(V).get(cell(0, 2)), 25 / 8.0));
		Assert.assertEquals(6, convergedAt(V, null));
		Map<String, Set<String>> policy = optimalActions(transitions, last(V), 0.5);
		Map<String, Double> squared = new LinkedHashMap<>();
		exits.forEach((c, r) -> squared.put(c, r * r));
		Object[][] changes = { { "I", exits, 0.0, 10.0 }, { "II", exits, 1.0, 1.0 }, { "III", squared, 0.0, 1.0 },
				{ "IV", exits, -1.0, 0.0 } };
		List<String> same = new ArrayList<>();
		for (Object[] change : changes) {
			@SuppressWarnings("unchecked")
			Transitions t = exitGrid(GMDP, (Map<String, Double>) change[1], (Double) change[2], (Double) change[3]);
			if (optimalActions(t, last(valueIterationSequence(t, 0.5, TERMINAL, 200)), 0.5).equals(policy))
				same.add((String) change[0]);
		}
		Assert.assertEquals(Arrays.asList("I", "II", "III"), same);
		// (c) the second grid, with an exit worth x at (0, 0); C = (1, 2)
		for (int x : new int[] { 40, 49, 50, 51, 100, 200, 201, 250 }) {
			Map<String, Double> more = new LinkedHashMap<>(exits);
			more.put(cell(0, 0), (double) x);
			Transitions t = exitGrid(GMDP, more, 0, 1);
			List<Map<String, Double>> Vx = valueIterationSequence(t, 0.5, TERMINAL, 60);
			boolean left = optimalActions(t, last(Vx), 0.5).get(cell(1, 2)).equals(Collections.singleton("left"));
			Assert.assertEquals(x > 50, left);
			Assert.assertEquals(50 <= x && x <= 200, convergedAt(Vx, null) == 4);
			Assert.assertTrue(convergedAt(Vx, null) >= 4);
		}
	}

	// ex_8 ____________________________________________________________________

	/**
	 * Pacman on the grid of the figure: S = (0, 1), A at the end of the top row,
	 * B = (1, 0), and extra cells added between C = (1, 2) and A; the value iteration
	 * sequence and where the optimal policy from S exits.
	 */
	private static Object[] run(int extra, int iterations, double RA, double gamma, double shift, double scale) {
		List<String> cells = new ArrayList<>();
		for (int x = 0; x < 3 + extra; x++)
			cells.add(cell(x, 2));
		String A = cells.get(cells.size() - 1);
		cells.addAll(Arrays.asList(cell(0, 1), cell(0, 0), cell(1, 0)));
		Map<String, Double> exits = new LinkedHashMap<>();
		exits.put(A, RA);
		exits.put(cell(1, 0), 16.0);
		Transitions transitions = exitGrid(cells, exits, shift, scale);
		List<Map<String, Double>> V = valueIterationSequence(transitions, gamma, TERMINAL, iterations);
		Map<String, Set<String>> policy = optimalActions(transitions, last(V), gamma);
		// follow the optimal policy from S, when it is unique
		String s = cell(0, 1);
		Set<String> seen = new LinkedHashSet<>();
		while (!seen.contains(s) && policy.get(s).size() == 1) {
			seen.add(s);
			String a = policy.get(s).iterator().next();
			if (a.equals("exit"))
				return new Object[] { V, s.equals(A) ? "A" : "B" };
			s = transitions.get(s).get(a).get(0).s1;
		}
		return new Object[] { V, policy.get(s).size() > 1 ? "tie" : "never" };
	}

	private static String exitOf(int extra, double RA, double gamma, double shift, double scale) {
		return (String) run(extra, 300, RA, gamma, shift, scale)[1];
	}

	// 4e17-Making-Complex-Decisions/ex_8
	@Test
	public void testCh4e17Ex08() {
		// 4e/17/DLR
		Object[] result = run(0, 300, 64, 0.5, 0, 1);
		@SuppressWarnings("unchecked")
		List<Map<String, Double>> V = (List<Map<String, Double>>) result[0];
		String S = cell(0, 1);
		// (a) as in the authors' answer: up, towards A, with V*(S) = 8 from k = 4, through 0, 4, 8
		Assert.assertEquals("A", result[1]);
		Assert.assertTrue(close(last(V).get(S), 8));
		Assert.assertEquals(4, convergedAt(V, S));
		Set<Double> values = new TreeSet<>();
		for (Map<String, Double> v : V)
			values.add(Math.round(v.get(S) * 1e9) / 1e9);
		Assert.assertEquals(Arrays.asList(0.0, 4.0, 8.0), new ArrayList<>(values));
		// (b)(i), (ii) exit from B for gamma < 1/4 and for R(A) < 32
		List<String> exits = new ArrayList<>();
		for (double g : new double[] { 0.2, 0.24, 0.26, 0.3 })
			exits.add(exitOf(0, 64, g, 0, 1));
		Assert.assertEquals(Arrays.asList("B", "B", "A", "A"), exits);
		exits.clear();
		for (double r : new double[] { 16, 31, 33, 64 })
			exits.add(exitOf(0, r, 0.5, 0, 1));
		Assert.assertEquals(Arrays.asList("B", "B", "A", "A"), exits);
		// (iii) the changes that stop the exit from A: (B), (D), (E)
		Object[][] changes = { { "A", 1.0, 1.0 }, { "B", 100.0, 1.0 }, { "C", -1.0, 1.0 }, { "D", -100.0, 1.0 },
				{ "E", 0.0, -1.0 }, { "F", 0.0, 2.0 } };
		List<String> stop = new ArrayList<>();
		for (Object[] c : changes)
			if (!exitOf(0, 64, 0.5, (Double) c[1], (Double) c[2]).equals("A"))
				stop.add((String) c[0]);
		Assert.assertEquals(Arrays.asList("B", "D", "E"), stop);
		// (iv) one cell more makes a tie, two make Pacman exit from B: x >= 2
		exits.clear();
		for (int x = 0; x < 4; x++)
			exits.add(exitOf(x, 64, 0.5, 0, 1));
		Assert.assertEquals(Arrays.asList("A", "tie", "B", "B"), exits);
		// (c) only (D), +1 with gamma = 1, never converges
		Object[][] limits = { { "A", 100.0, 0.9 }, { "B", -100.0, 0.9 }, { "C", -1.0, 1.0 }, { "D", 1.0, 1.0 } };
		for (Object[] c : limits) {
			@SuppressWarnings("unchecked")
			List<Map<String, Double>> Vc = (List<Map<String, Double>>) run(0, 400, 64, (Double) c[2], (Double) c[1],
					1)[0];
			double change = Math.abs(Vc.get(Vc.size() - 1).get(S) - Vc.get(Vc.size() - 2).get(S));
			Assert.assertEquals(c[0].equals("D"), change > 1e-6);
		}
	}

	// ex_11 ___________________________________________________________________

	private static final List<String> STATES = Arrays.asList("0", "1");
	private static final List<String> ACTIONS = Arrays.asList("0", "1", "2");
	// [Section 17.4] action 0 saves, 1 deletes and 2 asks
	private static final double[][][] T_PROB = { { { 0.65, 0.35 }, { 0.65, 0.35 } },
			{ { 0.65, 0.35 }, { 0.65, 0.35 } }, { { 1.0, 0.0 }, { 0.0, 1.0 } } };
	private static final double[][][] E_PROB = { { { 0.5, 0.5 }, { 0.5, 0.5 } }, { { 0.5, 0.5 }, { 0.5, 0.5 } },
			{ { 0.8, 0.2 }, { 0.3, 0.7 } } };
	private static final double[][] REWARDS = { { 5, -10 }, { -20, 5 }, { -1, -1 } };
	private static final double GAMMA = 0.95;

	/** The voicemail POMDP, whose reward and sensing depend on the action. */
	private static DynamicDecisionNetwork<String, String> voicemail() {
		POMDP<String, String> pomdp = new POMDP<String, String>() {
			@Override
			public Set<String> states() {
				return new LinkedHashSet<>(STATES);
			}

			@Override
			public String getInitialState() {
				return "0";
			}

			@Override
			public Set<String> actions(String s) {
				return getAllActions();
			}

			@Override
			public Set<String> getAllActions() {
				return new LinkedHashSet<>(ACTIONS);
			}

			@Override
			public double transitionProbability(String sDelta, String s, String a) {
				return T_PROB[Integer.parseInt(a)][Integer.parseInt(s)][Integer.parseInt(sDelta)];
			}

			@Override
			public double reward(String s) {
				return 0;
			}

			@Override
			public double sensorModel(String observedState, String actualState) {
				return 0.5;
			}

			@Override
			public double getDiscount() {
				return GAMMA;
			}
		};
		return new DynamicDecisionNetwork<String, String>(pomdp) {
			@Override
			protected double reward(String s, String a) {
				return REWARDS[Integer.parseInt(a)][Integer.parseInt(s)];
			}

			@Override
			protected double sensorModel(String observation, String s, String a) {
				return E_PROB[Integer.parseInt(a)][Integer.parseInt(s)][Integer.parseInt(observation)];
			}
		};
	}

	private static Map<String, Double> belief(double[] b) {
		Map<String, Double> result = new LinkedHashMap<>();
		result.put("0", b[0]);
		result.put("1", b[1]);
		return result;
	}

	/** The value of the depth-step look-ahead of DynamicDecisionNetwork. */
	private static double exactValue(DynamicDecisionNetwork<String, String> ddn, Map<String, Double> belief,
			int depth) {
		if (depth == 0)
			return 0;
		double best = Double.NEGATIVE_INFINITY;
		for (String a : ACTIONS) {
			int i = Integer.parseInt(a);
			double value = 0;
			double[] predicted = new double[2];
			for (int s = 0; s < 2; s++) {
				value += belief.get("" + s) * REWARDS[i][s];
				for (int s1 = 0; s1 < 2; s1++)
					predicted[s1] += belief.get("" + s) * T_PROB[i][s][s1];
			}
			for (int o = 0; o < 2; o++) {
				double p = 0;
				for (int s1 = 0; s1 < 2; s1++)
					p += predicted[s1] * E_PROB[i][s1][o];
				if (p > 0)
					value += GAMMA * p * exactValue(ddn, ddn.updateBelief(belief, a, "" + o), depth - 1);
			}
			best = Math.max(best, value);
		}
		return best;
	}

	private static int weighted(Random rng, double[] weights) {
		return rng.nextDouble() * (weights[0] + weights[1]) < weights[0] ? 0 : 1;
	}

	/**
	 * POMCP with the POMDP as a generative model: each simulation samples a state from the
	 * particles of the root, and UCT runs over the histories of actions and percepts; the
	 * best action and its estimated value.
	 */
	private static Object[] pomcp(List<Integer> particles, int depth, int simulations, Random rng) {
		double C = 30;
		Map<String, Integer> N = new HashMap<>();
		Map<String, double[]> Q = new HashMap<>();
		class Search {
			double simulate(int s, String h, int depth) {
				if (depth == 0)
					return 0;
				if (!N.containsKey(h)) {
					N.put(h, 0);
					for (String a : ACTIONS)
						Q.put(h + "|" + a, new double[2]);
				}
				String best = null;
				double bestValue = Double.NEGATIVE_INFINITY;
				for (String a : ACTIONS) {
					double[] q = Q.get(h + "|" + a);
					double value = q[0] == 0 ? Double.POSITIVE_INFINITY
							: q[1] / q[0] + C * Math.sqrt(Math.log(N.get(h)) / q[0]);
					if (value > bestValue) {
						best = a;
						bestValue = value;
					}
				}
				int i = Integer.parseInt(best);
				int s1 = weighted(rng, T_PROB[i][s]);
				int o = weighted(rng, E_PROB[i][s1]);
				double value = REWARDS[i][s] + GAMMA * simulate(s1, h + "(" + best + "," + o + ")", depth - 1);
				N.put(h, N.get(h) + 1);
				double[] q = Q.get(h + "|" + best);
				q[0] += 1;
				q[1] += value;
				return value;
			}
		}
		Search search = new Search();
		for (int k = 0; k < simulations; k++)
			search.simulate(choice(rng, particles), "", depth);
		String best = null;
		double most = -1;
		for (String a : ACTIONS) {
			double n = Q.get("|" + a)[0];
			if (n > most) {
				best = a;
				most = n;
			}
		}
		double[] q = Q.get("|" + best);
		return new Object[] { best, q[1] / q[0] };
	}

	// 4e17-Making-Complex-Decisions/ex_11
	@Test
	public void testCh4e17Ex11() {
		// 4e/17/POMC
		DynamicDecisionNetwork<String, String> ddn = voicemail();
		Random rng = new Random(11);
		for (double[] b : new double[][] { { 0.5, 0.5 }, { 0.9, 0.1 }, { 0.1, 0.9 } }) {
			List<Integer> particles = new ArrayList<>();
			for (int k = 0; k < 1000; k++)
				particles.add(weighted(rng, b));
			Object[] result = pomcp(particles, 3, 20000, rng);
			// POMCP chooses the action of the exact look-ahead, and estimates its value
			Assert.assertEquals(ddn.lookahead(belief(b), 3), result[0]);
			Assert.assertEquals(exactValue(ddn, belief(b), 3), (Double) result[1], 1.5);
		}
	}
}

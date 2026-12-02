package aima.test.core.unit.exercises;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.learning.reinforcement.agent.PassiveADPAgent;
import aima.core.learning.reinforcement.agent.PassiveDUEAgent;
import aima.core.learning.reinforcement.agent.PassiveTDAgent;
import aima.core.learning.reinforcement.agent.ReinforcementAgent;
import aima.core.learning.reinforcement.example.CellWorldEnvironment;
import aima.core.probability.example.MDPFactory;
import aima.core.probability.mdp.MarkovDecisionProcess;
import aima.core.probability.mdp.impl.ModifiedPolicyEvaluation;
import aima.core.util.JavaRandomizer;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import aima.core.environment.tictactoe.TicTacToeFeatures;
import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.learning.reinforcement.TDSelfPlay;
import aima.core.util.datastructure.XYLocation;

/**
 * Tests for the exercises of chapter 21 (Reinforcement Learning).
 */
public class Exercises21Test {

	private static Map<Cell<Double>, CellWorldAction> optimalPolicy(CellWorld<Double> cw) {
		Map<Cell<Double>, CellWorldAction> pi = new HashMap<>();
		pi.put(cw.getCellAt(1, 1), CellWorldAction.Up);
		pi.put(cw.getCellAt(1, 2), CellWorldAction.Up);
		pi.put(cw.getCellAt(1, 3), CellWorldAction.Right);
		pi.put(cw.getCellAt(2, 1), CellWorldAction.Left);
		pi.put(cw.getCellAt(2, 3), CellWorldAction.Right);
		pi.put(cw.getCellAt(3, 1), CellWorldAction.Left);
		pi.put(cw.getCellAt(3, 2), CellWorldAction.Up);
		pi.put(cw.getCellAt(3, 3), CellWorldAction.Right);
		pi.put(cw.getCellAt(4, 1), CellWorldAction.Left);
		return pi;
	}

	private static Map<Cell<Double>, Double> learn(CellWorld<Double> cw, ReinforcementAgent<Cell<Double>, CellWorldAction> agent,
			long seed, int trials) {
		CellWorldEnvironment env = new CellWorldEnvironment(cw.getCellAt(1, 1), cw.getCells(),
				MDPFactory.createTransitionProbabilityFunctionForFigure17_1(cw), new JavaRandomizer(new Random(seed)));
		env.addAgent(agent);
		env.executeTrials(trials);
		return agent.getUtility();
	}

	// 21-Reinforcement-Learning/ex_1
	@Test
	public void testCh21Ex01() {
		CellWorld<Double> cw = CellWorldFactory.createCellWorldForFig17_1();
		Map<Cell<Double>, CellWorldAction> pi = optimalPolicy(cw);
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = MDPFactory.createMDPForFigure17_3(cw);
		Map<Cell<Double>, Double> zero = new HashMap<>();
		for (Cell<Double> c : cw.getCells())
			zero.put(c, 0.0);
		Map<Cell<Double>, Double> truth = new ModifiedPolicyEvaluation<Cell<Double>, CellWorldAction>(1000, 1.0)
				.evaluate(pi, zero, mdp);
		Map<String, Map<Cell<Double>, Double>> learned = new HashMap<>();
		learned.put("ADP", learn(cw, new PassiveADPAgent<>(pi, cw.getCells(), cw.getCellAt(1, 1),
				MDPFactory.createActionsFunctionForFigure17_1(cw), new ModifiedPolicyEvaluation<>(20, 1.0)), 1, 800));
		learned.put("TD", learn(cw, new PassiveTDAgent<>(pi, 0.02, 1.0), 2, 3000));
		learned.put("DUE", learn(cw, new PassiveDUEAgent<>(pi, 1.0), 3, 3000));
		for (Map.Entry<String, Map<Cell<Double>, Double>> e : learned.entrySet()) {
			// (1,1) and the states on the way to the +1 are visited in every trial
			for (int[] xy : new int[][] { { 1, 1 }, { 1, 2 }, { 1, 3 }, { 2, 3 }, { 3, 3 } }) {
				Cell<Double> c = cw.getCellAt(xy[0], xy[1]);
				Assert.assertEquals(e.getKey() + " " + c, truth.get(c), e.getValue().get(c), 0.1);
			}
		}
	}

	// ---- parity with the other ports ----

	/** A finite model as arrays: P[s][a][s'], the reward of each state, the terminal states. */
	private static final class Tab {
		final double[][][] p;
		final double[] r;
		final boolean[] terminal;
		final int start;
		final List<Cell<Double>> cells;

		Tab(double[][][] p, double[] r, boolean[] terminal, int start, List<Cell<Double>> cells) {
			this.p = p;
			this.r = r;
			this.terminal = terminal;
			this.start = start;
			this.cells = cells;
		}

		int at(int x, int y) {
			for (int i = 0; i < cells.size(); i++)
				if (cells.get(i).getX() == x && cells.get(i).getY() == y)
					return i;
			throw new IllegalArgumentException(x + "," + y);
		}

		int sample(int s, int a, double u) {
			double c = 0;
			for (int n = 0; n < r.length; n++) {
				c += p[s][a][n];
				if (u < c)
					return n;
			}
			for (int n = r.length - 1;; n--)
				if (p[s][a][n] > 0)
					return n;
		}
	}

	private static final List<CellWorldAction> MOVES = Arrays.asList(CellWorldAction.Up, CellWorldAction.Down,
			CellWorldAction.Left, CellWorldAction.Right);

	private static Tab fourByThree() {
		CellWorld<Double> cw = CellWorldFactory.createCellWorldForFig17_1();
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = MDPFactory.createMDPForFigure17_3(cw);
		List<Cell<Double>> cells = new ArrayList<>(cw.getCells());
		int n = cells.size();
		double[][][] p = new double[n][4][n];
		double[] r = new double[n];
		boolean[] terminal = new boolean[n];
		for (int s = 0; s < n; s++) {
			r[s] = mdp.reward(cells.get(s));
			terminal[s] = mdp.actions(cells.get(s)).isEmpty();
			if (!terminal[s])
				for (int a = 0; a < 4; a++)
					for (int t = 0; t < n; t++)
						p[s][a][t] = mdp.transitionProbability(cells.get(t), cells.get(s), MOVES.get(a));
		}
		return new Tab(p, r, terminal, cells.indexOf(cw.getCellAt(1, 1)), cells);
	}

	/** Passive ADP with prioritized sweeping: at most k Bellman updates per percept, by priority. */
	private static final class PrioritizedSweeping {
		final int n, k;
		final double[] u, r;
		final boolean[] known, terminal;
		final int[] nsa;
		final int[][] nsas;
		int previous = -1, updates, steps;

		PrioritizedSweeping(int n, boolean[] terminal, int k) {
			this.n = n;
			this.k = k;
			this.terminal = terminal;
			u = new double[n];
			r = new double[n];
			known = new boolean[n];
			nsa = new int[n];
			nsas = new int[n][n];
		}

		double p(int s, int t) {
			return nsa[s] == 0 ? 0 : (double) nsas[s][t] / nsa[s];
		}

		double bellman(int s) {
			double v = r[s];
			if (!terminal[s])
				for (int t = 0; t < n; t++)
					v += p(s, t) * u[t];
			return v;
		}

		void perceive(int s, double reward) {
			if (!known[s]) {
				known[s] = true;
				r[s] = reward;
				u[s] = reward;
			}
			if (previous >= 0) {
				steps++;
				nsa[previous]++;
				nsas[previous][s]++;
			}
			double[] priority = new double[n];
			Arrays.fill(priority, -1);
			priority[previous >= 0 ? previous : s] = Double.POSITIVE_INFINITY;
			for (int budget = k; budget > 0; budget--) {
				int x = -1;
				for (int i = 0; i < n; i++)
					if (priority[i] >= 0 && (x < 0 || priority[i] > priority[x]))
						x = i;
				if (x < 0)
					break;
				priority[x] = -1;
				double updated = bellman(x), delta = Math.abs(updated - u[x]);
				u[x] = updated;
				updates++;
				for (int pred = 0; pred < n; pred++) {
					double q = delta * p(pred, x);
					if (pred != x && q > 1e-12 && q > priority[pred])
						priority[pred] = q;
				}
			}
			previous = terminal[s] ? -1 : s;
		}
	}

	// 21-Reinforcement-Learning/ex_3
	@Test
	public void testCh21Ex03() {
		Tab w = fourByThree();
		CellWorld<Double> cw = CellWorldFactory.createCellWorldForFig17_1();
		Map<Cell<Double>, CellWorldAction> pi = optimalPolicy(cw);
		int n = w.r.length;
		Random random = new Random(213);
		PrioritizedSweeping swept = new PrioritizedSweeping(n, w.terminal, 5);
		// full ADP on the same experience: the model from the counts, the utilities solved exactly
		int[][] counts = new int[n][n];
		boolean[] seen = new boolean[n];
		for (int trial = 0; trial < 40; trial++) {
			int s = w.start, prev = -1;
			while (true) {
				swept.perceive(s, w.r[s]);
				seen[s] = true;
				if (prev >= 0)
					counts[prev][s]++;
				if (w.terminal[s])
					break;
				prev = s;
				Cell<Double> c = w.cells.get(s);
				s = w.sample(s, MOVES.indexOf(pi.get(cw.getCellAt(c.getX(), c.getY()))), random.nextDouble());
			}
		}
		double[] full = new double[n];
		for (int it = 0; it < 20000; it++) {
			double[] next = new double[n];
			for (int s = 0; s < n; s++) {
				if (!seen[s])
					continue;
				int total = Arrays.stream(counts[s]).sum();
				next[s] = w.r[s];
				for (int t = 0; t < n && total > 0; t++)
					next[s] += (double) counts[s][t] / total * full[t];
			}
			full = next;
		}
		Assert.assertTrue(swept.updates <= 5 * (swept.steps + 40));
		// as in the community answer: 0.7013, 0.7579, 0.8064, 0.8627, 0.9136 for full ADP; the trials come from
		// java.util.Random, so the utilities agree within 0.1, the spread of 40 trials
		double[] answer = { 0.7013, 0.7579, 0.8064, 0.8627, 0.9136 };
		int k = 0;
		for (int[] xy : new int[][] { { 1, 1 }, { 1, 2 }, { 1, 3 }, { 2, 3 }, { 3, 3 } }) {
			int s = w.at(xy[0], xy[1]);
			Assert.assertEquals(full[s], swept.u[s], 0.05);
			Assert.assertEquals(answer[k++], full[s], 0.1);
		}
	}

	// 21-Reinforcement-Learning/ex_6
	@Test
	public void testCh21Ex06() {
		// the vacuum world with the location and the two dirt bits observable: state = loc * 4 + dirtA * 2 + dirtB
		java.util.function.BiFunction<Integer, Integer, Integer> move = (s, a) -> {
			int loc = s / 4, dirtA = s / 2 % 2, dirtB = s % 2;
			if (a == 0)
				loc = 0;
			else if (a == 1)
				loc = 1;
			else if (loc == 0)
				dirtA = 0;
			else
				dirtB = 0;
			return loc * 4 + dirtA * 2 + dirtB;
		};
		java.util.function.IntPredicate clean = s -> s % 4 == 0;
		double[][] q = new double[8][3];
		int[][] nsa = new int[8][3];
		double gamma = 0.9, optimistic = 2;
		int ne = 3;
		Random random = new Random(216);
		List<Integer> starts = new ArrayList<>();
		for (int s = 0; s < 8; s++)
			if (!clean.test(s))
				starts.add(s);
		for (int trial = 0; trial < 600; trial++) {
			int s = starts.get(trial % starts.size());
			for (int step = 0; step < 100 && !clean.test(s); step++) {
				// the exploration function: an action tried fewer than ne times looks worth the optimistic reward
				int a = 0;
				double best = Double.NEGATIVE_INFINITY;
				for (int b = 0; b < 3; b++) {
					double f = nsa[s][b] < ne ? optimistic : q[s][b];
					if (f > best || f == best && random.nextBoolean()) {
						best = f;
						a = b;
					}
				}
				int next = move.apply(s, a);
				double future = clean.test(next) ? 1.0 : Math.max(q[next][0], Math.max(q[next][1], q[next][2]));
				nsa[s][a]++;
				// each step costs 0.1 per dirty square and 0.05 more, and the clean state is worth 1
				double reward = -0.1 * (s / 2 % 2 + s % 2) - 0.05;
				q[s][a] += 60.0 / (59 + nsa[s][a]) * (reward + gamma * future - q[s][a]);
				s = next;
			}
		}
		for (int start : starts) {
			int s = start, steps = 0;
			while (!clean.test(s) && steps <= 3) {
				int a = 0;
				for (int b = 1; b < 3; b++)
					if (q[s][b] > q[s][a])
						a = b;
				s = move.apply(s, a);
				steps++;
			}
			Assert.assertTrue("from " + start, steps <= 3);
		}
		// as in the community answer: the greedy plans are optimal and max_a Q(s, a) is the true utility; the
		// actions are Left, Right, Suck and the state is loc * 4 + dirtA * 2 + dirtB
		String[] names = { "Left", "Right", "Suck" };
		java.util.function.IntFunction<String> plan = start -> {
			StringBuilder sb = new StringBuilder();
			for (int s = start; !clean.test(s);) {
				int a = 0;
				for (int b = 1; b < 3; b++)
					if (q[s][b] > q[s][a])
						a = b;
				sb.append(sb.length() > 0 ? " " : "").append(names[a]);
				s = move.apply(s, a);
			}
			return sb.toString();
		};
		Assert.assertEquals("Suck Right Suck", plan.apply(0b011));
		Assert.assertEquals("Right Suck", plan.apply(0b001));
		Assert.assertEquals("Left Suck", plan.apply(0b110));
		Assert.assertEquals("Suck", plan.apply(0b010));
		Assert.assertEquals("Suck", plan.apply(0b101));
		int[][] mirrors = { { 0b011, 0b111 }, { 0b010, 0b101 }, { 0b001, 0b110 } };
		double[] utilities = { 0.2225, 0.75, 0.525 };
		for (int i = 0; i < 3; i++)
			for (int s : mirrors[i])
				Assert.assertEquals(utilities[i], Math.max(q[s][0], Math.max(q[s][1], q[s][2])), 1e-3);
		// value iteration on the same model: the greedy policy also cleans both squares
		double[] u = new double[8];
		for (int it = 0; it < 1000; it++) {
			double[] next = new double[8];
			for (int s = 0; s < 8; s++) {
				if (clean.test(s)) {
					next[s] = 1;
					continue;
				}
				double best = Double.NEGATIVE_INFINITY;
				for (int a = 0; a < 3; a++)
					best = Math.max(best, u[move.apply(s, a)]);
				next[s] = -0.1 * (s / 2 % 2 + s % 2) - 0.05 + gamma * best;
			}
			u = next;
		}
		for (int start : starts) {
			int s = start;
			for (int step = 0; step < 4 && !clean.test(s); step++) {
				int a = 0;
				for (int b = 1; b < 3; b++)
					if (u[move.apply(s, b)] > u[move.apply(s, a)])
						a = b;
				s = move.apply(s, a);
			}
			Assert.assertTrue(clean.test(s));
		}
	}

	/** A 10x10 world of reward -0.04 per step with the goal of +1, with the moves of the 4x3 world or deterministic ones. */
	private static Tab grid10(int gx, int gy, boolean deterministic) {
		double[][][] p = new double[100][4][100];
		double[] r = new double[100];
		boolean[] terminal = new boolean[100];
		int[][] d = { { 0, 1 }, { 0, -1 }, { -1, 0 }, { 1, 0 } };
		int[][] sides = { { 2, 3 }, { 2, 3 }, { 0, 1 }, { 0, 1 } };
		for (int x = 0; x < 10; x++)
			for (int y = 0; y < 10; y++) {
				int s = x * 10 + y;
				terminal[s] = x == gx && y == gy;
				r[s] = terminal[s] ? 1 : -0.04;
				if (terminal[s])
					continue;
				for (int a = 0; a < 4; a++)
					for (int[] dir : deterministic ? new int[][] { { a, 10 } }
							: new int[][] { { a, 8 }, { sides[a][0], 1 }, { sides[a][1], 1 } }) {
						int nx = x + d[dir[0]][0], ny = y + d[dir[0]][1];
						int t = nx >= 0 && nx < 10 && ny >= 0 && ny < 10 ? nx * 10 + ny : s;
						p[s][a][t] += dir[1] / 10.0;
					}
			}
		return new Tab(p, r, terminal, 0, null);
	}

	/** Value iteration with the reward on entering a state, the goal worth 0 once entered. */
	private static double[] values(Tab w, double gamma, double eps) {
		int n = w.r.length;
		double[] u = new double[n];
		for (double delta = Double.POSITIVE_INFINITY; delta > eps;) {
			double[] next = new double[n];
			delta = 0;
			for (int s = 0; s < n; s++) {
				if (w.terminal[s])
					continue;
				next[s] = Double.NEGATIVE_INFINITY;
				for (int a = 0; a < 4; a++) {
					double v = 0;
					for (int t = 0; t < n; t++)
						if (w.p[s][a][t] > 0)
							v += w.p[s][a][t] * (-0.04 + (w.terminal[t] ? 1 : 0) + gamma * u[t]);
					next[s] = Math.max(next[s], v);
				}
				delta = Math.max(delta, Math.abs(next[s] - u[s]));
			}
			u = next;
		}
		return u;
	}

	/** The residual sum of squares of the least-squares fit, with a tiny ridge for features that depend on each other. */
	private static double leastSquaresResidual(List<double[]> rows, List<Double> ys) {
		int m = rows.get(0).length;
		double[][] a = new double[m][m + 1];
		for (int i = 0; i < m; i++) {
			for (int j = 0; j < m; j++)
				for (double[] row : rows)
					a[i][j] += row[i] * row[j];
			a[i][i] += 1e-9;
			for (int k = 0; k < rows.size(); k++)
				a[i][m] += rows.get(k)[i] * ys.get(k);
		}
		for (int c = 0; c < m; c++) {
			int pivot = c;
			for (int i = c + 1; i < m; i++)
				if (Math.abs(a[i][c]) > Math.abs(a[pivot][c]))
					pivot = i;
			double[] tmp = a[c];
			a[c] = a[pivot];
			a[pivot] = tmp;
			for (int i = 0; i < m; i++)
				if (i != c) {
					double f = a[i][c] / a[c][c];
					for (int j = c; j <= m; j++)
						a[i][j] -= f * a[c][j];
				}
		}
		double rss = 0;
		for (int k = 0; k < rows.size(); k++) {
			double y = 0;
			for (int i = 0; i < m; i++)
				y += rows.get(k)[i] * a[i][m] / a[i][i];
			rss += (y - ys.get(k)) * (y - ys.get(k));
		}
		return rss;
	}

	/** The greedy policy of value iteration in the 10x10 world. */
	private static int[] greedy(Tab w, double gamma) {
		double[] u = values(w, gamma, 1e-4);
		int[] policy = new int[100];
		for (int s = 0; s < 100; s++)
			for (int a = 1; a < 4; a++) {
				double va = 0, vb = 0;
				for (int t = 0; t < 100; t++) {
					double rt = -0.04 + (w.terminal[t] ? 1 : 0) + gamma * u[t];
					va += w.p[s][a][t] * rt;
					vb += w.p[s][policy[s]][t] * rt;
				}
				if (va > vb)
					policy[s] = a;
			}
		return policy;
	}

	/**
	 * Tabular and linear direct utility estimation, gamma = 1, on the same trials from random starts: the linear
	 * one moves theta by Widrow-Hoff on each reward-to-go. Returns the mean absolute errors of the tabular and of
	 * the linear estimates w.r.t. the utilities of the policy, and their mean gap, over the visited non-terminal
	 * states.
	 */
	private static double[] dueErrors(Tab w, int[] policy, double[][] features, int trials, Random random) {
		int n = w.r.length;
		double[] truth = new double[n];
		for (int k = 0; k < 2000; k++) {
			double[] next = new double[n];
			for (int s = 0; s < n; s++) {
				next[s] = w.r[s];
				if (!w.terminal[s])
					for (int t = 0; t < n; t++)
						next[s] += w.p[s][policy[s]][t] * truth[t];
			}
			truth = next;
		}
		List<Integer> starts = new ArrayList<>();
		for (int s = 0; s < n; s++)
			if (!w.terminal[s])
				starts.add(s);
		double[] sum = new double[n], theta = new double[features[0].length];
		int[] visits = new int[n];
		for (int trial = 0; trial < trials; trial++) {
			List<Integer> path = new ArrayList<>();
			for (int s = starts.get(random.nextInt(starts.size()));; s = w.sample(s, policy[s], random.nextDouble())) {
				path.add(s);
				if (w.terminal[s])
					break;
			}
			double[] togo = new double[path.size()];
			for (int i = path.size() - 1; i >= 0; i--)
				togo[i] = w.r[path.get(i)] + (i + 1 < path.size() ? togo[i + 1] : 0);
			for (int i = 0; i < path.size(); i++) {
				int s = path.get(i);
				sum[s] += togo[i];
				visits[s]++;
				double error = togo[i] - dot(theta, features[s]);
				for (int j = 0; j < theta.length; j++)
					theta[j] += 0.05 * error * features[s][j];
			}
		}
		double[] errors = new double[3];
		int seen = 0;
		for (int s : starts)
			if (visits[s] > 0) {
				double tabular = sum[s] / visits[s], linear = dot(theta, features[s]);
				errors[0] += Math.abs(tabular - truth[s]);
				errors[1] += Math.abs(linear - truth[s]);
				errors[2] += Math.abs(linear - tabular);
				seen++;
			}
		for (int i = 0; i < 3; i++)
			errors[i] /= seen;
		return errors;
	}

	private static double dot(double[] a, double[] b) {
		double d = 0;
		for (int i = 0; i < a.length; i++)
			d += a[i] * b[i];
		return d;
	}

	// 21-Reinforcement-Learning/ex_7
	@Test
	public void testCh21Ex07() {
		double[] residuals = new double[2];
		int[][] goals = { { 9, 9 }, { 4, 4 } };
		for (int g = 0; g < 2; g++) {
			Tab w = grid10(goals[g][0], goals[g][1], false);
			int[] policy = greedy(w, 0.9);
			// direct utility estimation: the average discounted reward-to-go of each visit, R(s) in the states
			double[] sum = new double[100];
			int[] visits = new int[100];
			Random random = new Random(217);
			for (int trial = 0; trial < 150; trial++) {
				int s;
				do
					s = random.nextInt(100);
				while (w.terminal[s]);
				List<Integer> path = new ArrayList<>();
				while (true) {
					path.add(s);
					if (w.terminal[s])
						break;
					s = w.sample(s, policy[s], random.nextDouble());
				}
				double togo = 0;
				for (int i = path.size() - 1; i >= 0; i--) {
					togo = w.r[path.get(i)] + 0.9 * togo;
					sum[path.get(i)] += togo;
					visits[path.get(i)]++;
				}
			}
			List<double[]> rows = new ArrayList<>();
			List<Double> ys = new ArrayList<>();
			for (int s = 0; s < 100; s++)
				if (visits[s] > 0) {
					rows.add(new double[] { 1, s / 10, s % 10 });
					ys.add(sum[s] / visits[s]);
				}
			residuals[g] = leastSquaresResidual(rows, ys) / rows.size();
		}
		Assert.assertTrue(residuals[0] < residuals[1] / 4);
		// the residuals that java.util.Random gives with this seed; the book fixes no outcome
		Assert.assertArrayEquals(new double[] { 0.0067634213, 0.0471755584 }, residuals, 1e-10);
		// as in the community answer: the mean absolute errors (tabular, linear) w.r.t. the true utilities after 300
		// trials, with the features (1, x, y) scaled to [0, 1]
		Random random = new Random(7);
		double[][] errors = new double[3][];
		for (int g = 0; g < 2; g++) {
			Tab w = grid10(goals[g][0], goals[g][1], false);
			double[][] features = new double[100][];
			for (int s = 0; s < 100; s++)
				features[s] = new double[] { 1, s / 10 / 9.0, s % 10 / 9.0 };
			errors[g] = dueErrors(w, greedy(w, 0.999), features, 300, random);
		}
		Tab w = fourByThree();
		CellWorld<Double> cw = CellWorldFactory.createCellWorldForFig17_1();
		Map<Cell<Double>, CellWorldAction> pi = optimalPolicy(cw);
		int[] policy = new int[w.r.length];
		double[][] features = new double[w.r.length][];
		for (int s = 0; s < w.r.length; s++) {
			Cell<Double> c = w.cells.get(s);
			if (!w.terminal[s])
				policy[s] = MOVES.indexOf(pi.get(cw.getCellAt(c.getX(), c.getY())));
			features[s] = new double[] { 1, (c.getX() - 1) / 3.0, (c.getY() - 1) / 2.0 };
		}
		errors[2] = dueErrors(w, policy, features, 300, random);
		// U is about linear in x and y with the goal in the corner, not in the middle: there the linear estimates are
		// close to the tabular ones and to the true utilities, elsewhere worse than the tabular ones; unlike the
		// community answer, the linear ones are not better than the tabular ones in the corner, since this DUE keeps
		// the running average of the rewards-to-go, while that of aima-python halves the old estimate at each trial
		Assert.assertTrue(errors[0][1] < errors[1][1] / 2);
		Assert.assertTrue(errors[1][1] > errors[1][0]);
		Assert.assertTrue(errors[2][1] > errors[2][0]);
		Assert.assertTrue(errors[0][2] < errors[1][2] / 2);
		// the errors that java.util.Random gives with this seed; they cannot equal those of aima-python, (0.044,
		// 0.020), (0.030, 0.145) and (0.076, 0.117)
		Assert.assertArrayEquals(new double[] { 0.0190533192, 0.0208230868 }, Arrays.copyOf(errors[0], 2), 1e-10);
		Assert.assertArrayEquals(new double[] { 0.0208514293, 0.1384152882 }, Arrays.copyOf(errors[1], 2), 1e-10);
		Assert.assertArrayEquals(new double[] { 0.0233248130, 0.0956447493 }, Arrays.copyOf(errors[2], 2), 1e-10);
	}

	// 21-Reinforcement-Learning/ex_10
	@Test
	public void testCh21Ex10() {
		int[][] goals = { { 9, 9 }, { 4, 4 } };
		double[] xyFits = new double[2];
		for (int g = 0; g < 2; g++) {
			Tab w = grid10(goals[g][0], goals[g][1], true);
			double[] u = values(w, 0.9, 1e-10);
			List<double[]> xy = new ArrayList<>(), withDistance = new ArrayList<>();
			List<Double> ys = new ArrayList<>();
			for (int s = 0; s < 100; s++) {
				if (w.terminal[s])
					continue;
				int x = s / 10, y = s % 10, d = Math.abs(x - goals[g][0]) + Math.abs(y - goals[g][1]);
				// d steps of -0.04, the last of which also enters the goal
				double geometric = Math.pow(0.9, d - 1);
				for (int t = 0; t < d; t++)
					geometric -= 0.04 * Math.pow(0.9, t);
				Assert.assertEquals(geometric, u[s], 1e-6);
				xy.add(new double[] { 1, x, y });
				withDistance.add(new double[] { 1, x, y, d, Math.pow(0.9, d) });
				ys.add(u[s]);
			}
			xyFits[g] = leastSquaresResidual(xy, ys);
			Assert.assertTrue(leastSquaresResidual(withDistance, ys) < xyFits[g] / 10);
		}
		Assert.assertTrue(xyFits[0] < xyFits[1]);
		// as in the community answer: the least-squares plane in the coordinates of the book and its sum of
		// squared residuals, for (a) the +1 at (10,10), (b) with the -1 at (10,1), (c) with obstacles, (d)
		// with the wall from (5,2) to (5,9), and (e) the +1 at (5,5); deterministic moves, no discount
		int[][] none = {};
		int[][] obstacles = { { 1, 2 }, { 1, 5 }, { 3, 7 }, { 4, 6 }, { 6, 5 }, { 6, 10 }, { 7, 2 }, { 7, 3 }, { 8, 4 },
				{ 9, 4 } };
		int[][] wall = new int[8][];
		for (int y = 2; y <= 9; y++)
			wall[y - 2] = new int[] { 5, y };
		Object[][] cases = { { new int[] { 10, 10 }, null, none, new double[] { 0.2, 0.04, 0.04, 0.0 } },
				{ new int[] { 10, 10 }, new int[] { 10, 1 }, none, new double[] { 0.1836, 0.0311, 0.0489, 2.5307 } },
				{ new int[] { 10, 10 }, new int[] { 10, 1 }, obstacles, new double[] { 0.1798, 0.0319, 0.0475, 2.5857 } },
				{ new int[] { 10, 10 }, new int[] { 10, 1 }, wall, new double[] { 0.1796, 0.0311, 0.0494, 2.5259 } },
				{ new int[] { 5, 5 }, null, none, new double[] { 0.8667, -0.0061, -0.0061, 0.6594 } } };
		for (Object[] c : cases) {
			int[] goal = (int[]) c[0], bad = (int[]) c[1];
			CellWorld<Double> cw = new CellWorld<>(10, 10, -0.04);
			cw.getCellAt(goal[0], goal[1]).setContent(1.0);
			if (bad != null)
				cw.getCellAt(bad[0], bad[1]).setContent(-1.0);
			for (int[] xy : (int[][]) c[2])
				cw.removeCell(xy[0], xy[1]);
			java.util.Set<Cell<Double>> terminals = new java.util.HashSet<>();
			terminals.add(cw.getCellAt(goal[0], goal[1]));
			if (bad != null)
				terminals.add(cw.getCellAt(bad[0], bad[1]));
			MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = new aima.core.probability.mdp.impl.MDP<>(
					cw.getCells(), cw.getCellAt(1, 1),
					s -> terminals.contains(s) ? java.util.Collections.emptySet() : CellWorldAction.actions(),
					(t, s, a) -> t.equals(cw.result(s, a)) ? 1.0 : 0.0, Cell::getContent);
			Map<Cell<Double>, Double> u = new aima.core.probability.mdp.search.ValueIteration<Cell<Double>, CellWorldAction>(
					1.0).valueIteration(mdp, 1e-9);
			// the plane theta0 + theta1 x + theta2 y by the normal equations
			double[][] a = new double[3][4];
			for (Cell<Double> s : cw.getCells()) {
				double[] f = { 1, s.getX(), s.getY() };
				for (int i = 0; i < 3; i++) {
					for (int j = 0; j < 3; j++)
						a[i][j] += f[i] * f[j];
					a[i][3] += f[i] * u.get(s);
				}
			}
			double[] theta = solve3(a);
			double sse = 0;
			for (Cell<Double> s : cw.getCells())
				sse += Math.pow(theta[0] + theta[1] * s.getX() + theta[2] * s.getY() - u.get(s), 2);
			double[] expected = (double[]) c[3];
			Assert.assertArrayEquals(Arrays.copyOf(expected, 3), theta, 1e-4);
			Assert.assertEquals(expected[3], sse, 1e-4);
		}
	}

	/** The solution of the 3 x 3 system with the augmented matrix a, by Gauss-Jordan elimination. */
	private static double[] solve3(double[][] a) {
		for (int c = 0; c < 3; c++) {
			int pivot = c;
			for (int i = c + 1; i < 3; i++)
				if (Math.abs(a[i][c]) > Math.abs(a[pivot][c]))
					pivot = i;
			double[] t = a[c];
			a[c] = a[pivot];
			a[pivot] = t;
			for (int i = 0; i < 3; i++)
				if (i != c) {
					double f = a[i][c] / a[c][c];
					for (int j = c; j < 4; j++)
						a[i][j] -= f * a[c][j];
				}
		}
		return new double[] { a[0][3] / a[0][0], a[1][3] / a[1][1], a[2][3] / a[2][2] };
	}

	/**
	 * The discounted return from (1,1) of the softmax policy theta[s][a] in the 4x3 world (gamma 0.9, reward
	 * on entering a state), drawing actions and outcomes from the fixed numbers rs as in PEGASUS; the visited
	 * states, the chosen actions, their probabilities and the rewards go to the lists when not null.
	 */
	private static double rollout(Tab w, double[][] theta, double[] rs, List<int[]> steps, List<double[]> probs,
			List<Double> rewards) {
		double g = 0, discount = 1;
		int s = w.start, i = 0;
		for (int t = 0; t < 60 && !w.terminal[s]; t++, i += 2) {
			double top = Arrays.stream(theta[s]).max().getAsDouble(), total = 0;
			double[] pr = new double[4];
			for (int a = 0; a < 4; a++)
				total += pr[a] = Math.exp(theta[s][a] - top);
			int k = 3;
			double c = 0, pick = rs[i % rs.length];
			for (int a = 0; a < 4; a++) {
				pr[a] /= total;
				c += pr[a];
				if (pick < c && k == 3 && a < 3)
					k = a;
			}
			int next = w.sample(s, k, rs[(i + 1) % rs.length]);
			double reward = w.r[next];
			if (steps != null) {
				steps.add(new int[] { s, k });
				probs.add(pr);
				rewards.add(reward);
			}
			g += discount * reward;
			discount *= 0.9;
			s = next;
		}
		return g;
	}

	// 21-Reinforcement-Learning/ex_11
	@Test
	public void testCh21Ex11() {
		Tab w = fourByThree();
		int n = w.r.length;
		Random random = new Random(2111);
		double[][] scenarios = new double[20][200];
		for (double[] sc : scenarios)
			for (int i = 0; i < 200; i++)
				sc[i] = random.nextDouble();
		java.util.function.ToDoubleFunction<double[][]> value = theta -> {
			double v = 0;
			for (double[] sc : scenarios)
				v += rollout(w, theta, sc, null, null, null);
			return v / scenarios.length;
		};
		double initial = value.applyAsDouble(new double[n][4]);
		// REINFORCE: theta += alpha G_t grad log pi(a_t | s_t), on fresh episodes
		double[][] reinforce = new double[n][4];
		for (int episode = 0; episode < 200; episode++) {
			double[] rs = new double[200];
			for (int i = 0; i < 200; i++)
				rs[i] = random.nextDouble();
			List<int[]> steps = new ArrayList<>();
			List<double[]> probs = new ArrayList<>();
			List<Double> rewards = new ArrayList<>();
			rollout(w, reinforce, rs, steps, probs, rewards);
			double[] togo = new double[steps.size() + 1];
			for (int t = steps.size() - 1; t >= 0; t--)
				togo[t] = rewards.get(t) + 0.9 * togo[t + 1];
			for (int t = 0; t < steps.size(); t++)
				for (int a = 0; a < 4; a++)
					reinforce[steps.get(t)[0]][a] += 0.1 * togo[t] * ((a == steps.get(t)[1] ? 1 : 0) - probs.get(t)[a]);
		}
		// PEGASUS: hill climbing on the value of the fixed scenarios
		double[][] pegasus = new double[n][4];
		double best = initial;
		for (int it = 0; it < 80; it++) {
			int s = random.nextInt(n), a = random.nextInt(4);
			double[][] candidate = new double[n][];
			for (int i = 0; i < n; i++)
				candidate[i] = pegasus[i].clone();
			candidate[s][a] += random.nextDouble() < 0.5 ? 1 : -1;
			double v = value.applyAsDouble(candidate);
			if (v > best) {
				best = v;
				pegasus = candidate;
			}
		}
		Assert.assertTrue(value.applyAsDouble(reinforce) > initial + 0.1);
		Assert.assertTrue(best > initial + 0.1);
		// the scenarios are fixed, so the value of the policy found is exactly the one it was chosen for
		Assert.assertEquals(best, value.applyAsDouble(pegasus), 1e-12);
	}

	/** The utility for X of a game between the two players. */
	private static double playTicTacToe(TicTacToeGame game,
			java.util.function.Function<TicTacToeState, XYLocation> x,
			java.util.function.Function<TicTacToeState, XYLocation> o) {
		TicTacToeState state = game.getInitialState();
		while (!game.isTerminal(state))
			state = game.getResult(state, (TicTacToeState.X.equals(state.getPlayerToMove()) ? x : o).apply(state));
		return game.getUtility(state, TicTacToeState.X);
	}

	// 21-Reinforcement-Learning/ex_9
	@Test
	public void testCh21Ex09() {
		TicTacToeGame game = new TicTacToeGame();
		TDSelfPlay<TicTacToeState, XYLocation, String> td = new TDSelfPlay<>(game, TicTacToeFeatures::features);
		// the untrained evaluation calls every state a draw (the utility of a draw is 0.5)
		double[] untrained = new double[9];
		untrained[8] = 0.5;
		double[] weights = td.train(untrained, 3000, 0.02, 0.1, new Random(9));
		// a pair of the player to move wins, and the centre is worth more to X than to O
		Assert.assertTrue(weights[4] > 0 && weights[7] < 0);
		Assert.assertTrue(weights[2] > weights[3]);
		// the weights and the games below are those that java.util.Random gives with this seed; the book fixes
		// no outcome
		Assert.assertArrayEquals(new double[] { -0.1569866057, -0.0223159801, 0.0025902439, -0.0723811458,
				0.2691241149, -0.0836255105, -0.0634565847, -0.3329931074, 0.4861153821 }, weights, 1e-10);
		// won, drawn and lost as X and as O, for the trained and the untrained evaluation, looking 0 and 2 moves
		// ahead
		int[][][][] expected = { { { { 287, 8, 5 }, { 273, 14, 13 } }, { { 262, 4, 34 }, { 164, 5, 131 } } },
				{ { { 299, 1, 0 }, { 208, 62, 30 } }, { { 288, 8, 4 }, { 202, 58, 40 } } } };
		Random random = new Random(9);
		java.util.function.Function<TicTacToeState, XYLocation> randomPlayer = s -> {
			List<XYLocation> moves = game.getActions(s);
			return moves.get(random.nextInt(moves.size()));
		};
		// the games lost against a random player, as X and as O, looking 0 and 2 moves ahead
		for (int depth : new int[] { 0, 2 }) {
			int[] losses = new int[2];
			double[][] players = { weights, untrained };
			for (int k = 0; k < 2; k++) {
				double[] w = players[k];
				int d = depth;
				java.util.function.Function<TicTacToeState, XYLocation> player = s -> td.chooseMove(w, s, d);
				int[][] wdl = new int[2][3];
				for (int g = 0; g < 300; g++) {
					double asX = playTicTacToe(game, player, randomPlayer);
					double asO = 1 - playTicTacToe(game, randomPlayer, player);
					wdl[0][asX == 1 ? 0 : asX == 0 ? 2 : 1]++;
					wdl[1][asO == 1 ? 0 : asO == 0 ? 2 : 1]++;
				}
				losses[k] = wdl[0][2] + wdl[1][2];
				Assert.assertArrayEquals(expected[depth / 2][k], wdl);
			}
			// on 220 seeds the ratio is at most 1/3 looking one move ahead and 3/4 with the search
			Assert.assertTrue(losses[0] < (depth == 0 ? 0.5 : 1) * losses[1]);
		}
	}
}

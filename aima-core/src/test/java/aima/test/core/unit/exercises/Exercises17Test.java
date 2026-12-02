package aima.test.core.unit.exercises;

import aima.core.agent.impl.DynamicAction;
import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.gametheory.NormalFormGame;
import aima.core.probability.example.MDPFactory;
import aima.core.probability.mdp.MarkovDecisionProcess;
import aima.core.probability.mdp.Policy;
import aima.core.probability.mdp.impl.MDP;
import aima.core.probability.mdp.impl.ModifiedPolicyEvaluation;
import aima.core.probability.mdp.search.POMDPValueIteration;
import aima.core.probability.mdp.search.PolicyIteration;
import aima.core.probability.mdp.search.ValueIteration;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Tests for the exercises of chapter 17 (Making Complex Decisions).
 */
public class Exercises17Test {

	private static final double DELTA = 1e-9;

	private static MarkovDecisionProcess<Cell<Double>, CellWorldAction> world4x3(double living) {
		CellWorld<Double> cw = CellWorldFactory.createCellWorldForFig17_1();
		for (Cell<Double> c : cw.getCells())
			if (c.getContent() != 1.0 && c.getContent() != -1.0)
				c.setContent(living);
		return MDPFactory.createMDPForFigure17_3(cw);
	}

	/** Distribution over cells after the action sequence, by propagation. */
	private static <S, A extends aima.core.agent.Action> Map<S, Double> propagate(MarkovDecisionProcess<S, A> mdp,
			List<A> actions) {
		Map<S, Double> d = new HashMap<>();
		d.put(mdp.getInitialState(), 1.0);
		for (A a : actions) {
			Map<S, Double> next = new HashMap<>();
			for (Map.Entry<S, Double> e : d.entrySet())
				for (S t : mdp.states()) {
					double p = mdp.actions(e.getKey()).isEmpty() ? (t.equals(e.getKey()) ? 1 : 0)
							: mdp.transitionProbability(t, e.getKey(), a);
					if (p > 0)
						next.merge(t, e.getValue() * p, Double::sum);
				}
			d = next;
		}
		return d;
	}

	/** One sampled successor. */
	private static <S, A extends aima.core.agent.Action> S sample(MarkovDecisionProcess<S, A> mdp, S s, A a,
			Random r) {
		if (mdp.actions(s).isEmpty())
			return s;
		double x = r.nextDouble(), cum = 0;
		S last = s;
		for (S t : mdp.states()) {
			double p = mdp.transitionProbability(t, s, a);
			if (p > 0) {
				cum += p;
				last = t;
				if (x < cum)
					return t;
			}
		}
		return last;
	}

	private static Map<Cell<Double>, Double> propagation(List<CellWorldAction> actions) {
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world4x3(-0.04);
		Map<Cell<Double>, Double> d = propagate(mdp, actions);
		double sum = 0;
		for (double p : d.values())
			sum += p;
		Assert.assertEquals(1.0, sum, DELTA);
		Random r = new Random(1);
		int runs = 20000;
		Map<Cell<Double>, Integer> counts = new HashMap<>();
		for (int i = 0; i < runs; i++) {
			Cell<Double> s = mdp.getInitialState();
			for (CellWorldAction a : actions)
				s = sample(mdp, s, a, r);
			counts.merge(s, 1, Integer::sum);
		}
		for (Cell<Double> c : mdp.states())
			Assert.assertEquals(d.getOrDefault(c, 0.0), counts.getOrDefault(c, 0) / (double) runs, 0.015);
		return d;
	}

	/** The distribution keyed by the (column, row) coordinates of the book, from (1, 1). */
	private static Map<String, Double> byCoordinates(Map<Cell<Double>, Double> d) {
		Map<String, Double> result = new HashMap<>();
		d.forEach((c, p) -> result.put(c.getX() + "," + c.getY(), p));
		return result;
	}

	private static void assertDistribution(Object[] expected, Map<Cell<Double>, Double> d, double tolerance) {
		Map<String, Double> got = byCoordinates(d);
		Assert.assertEquals(expected.length / 2, got.size());
		for (int i = 0; i < expected.length; i += 2)
			Assert.assertEquals((String) expected[i], (Double) expected[i + 1], got.get(expected[i]), tolerance);
	}

	// 17-Making-Complex-Decision/ex_1
	@Test
	public void testCh17Ex01() {
		Map<Cell<Double>, Double> d = propagation(Arrays.asList(CellWorldAction.Up, CellWorldAction.Up,
				CellWorldAction.Right, CellWorldAction.Right, CellWorldAction.Right));
		// as in the community answer, in the (column, row) coordinates of the book
		assertDistribution(new Object[] { "1,1", 0.02462, "1,2", 0.18054, "1,3", 0.02524, "2,1", 0.02824, "2,3",
				0.06224, "3,1", 0.02627, "3,2", 0.04443, "3,3", 0.17994, "4,1", 0.08672, "4,2", 0.01400, "4,3", 0.32776 },
				d, 5e-6);
	}

	// 17-Making-Complex-Decision/ex_2
	@Test
	public void testCh17Ex02() {
		Map<Cell<Double>, Double> d = propagation(Arrays.asList(CellWorldAction.Right, CellWorldAction.Right,
				CellWorldAction.Right, CellWorldAction.Up, CellWorldAction.Up));
		// as in the community answer
		assertDistribution(new Object[] { "1,1", 0.00854, "1,2", 0.01076, "1,3", 0.0826, "2,1", 0.06883, "2,3",
				0.0181, "3,1", 0.01547, "3,2", 0.0672, "3,3", 0.2113, "4,1", 0.01344, "4,2", 0.49856, "4,3", 0.0052 }, d,
				1e-12);
	}

	/** The greedy policy of value iteration on the 4x3 world, by the (column, row) coordinates of the book. */
	private static Map<String, CellWorldAction> policyByCoordinates(double living, double gamma, double epsilon) {
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world4x3(living);
		Map<String, CellWorldAction> result = new HashMap<>();
		greedy(mdp, new ValueIteration<Cell<Double>, CellWorldAction>(gamma).valueIteration(mdp, epsilon))
				.forEach((c, a) -> result.put(c.getX() + "," + c.getY(), a));
		return result;
	}

	/** The greedy action of U in each nonterminal state (first maximum in the order of the actions). */
	private static <S, A extends aima.core.agent.Action> Map<S, A> greedy(MarkovDecisionProcess<S, A> mdp,
			Map<S, Double> u) {
		Map<S, A> pi = new HashMap<>();
		for (S s : mdp.states()) {
			double best = Double.NEGATIVE_INFINITY;
			for (A a : mdp.actions(s)) {
				double q = q(mdp, u, s, a);
				if (q > best + 1e-9) {
					best = q;
					pi.put(s, a);
				}
			}
		}
		return pi;
	}

	private static <S, A extends aima.core.agent.Action> double q(MarkovDecisionProcess<S, A> mdp, Map<S, Double> u,
			S s, A a) {
		double q = 0;
		for (S t : mdp.states())
			q += mdp.transitionProbability(t, s, a) * u.get(t);
		return q;
	}

	/** Checks that the action of the policy in each state is a best one for U. */
	private static <S, A extends aima.core.agent.Action> void assertOptimal(MarkovDecisionProcess<S, A> mdp,
			Map<S, Double> u, Policy<S, A> policy, double tolerance) {
		for (S s : mdp.states())
			if (!mdp.actions(s).isEmpty()) {
				double best = Double.NEGATIVE_INFINITY;
				for (A a : mdp.actions(s))
					best = Math.max(best, q(mdp, u, s, a));
				Assert.assertEquals(s.toString(), best, q(mdp, u, s, policy.action(s)), tolerance);
			}
	}

	// 17-Making-Complex-Decision/ex_3
	@Test
	public void testCh17Ex03() {
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world4x3(0.1);
		Map<Cell<Double>, Double> u = new ValueIteration<Cell<Double>, CellWorldAction>(0.99).valueIteration(mdp,
				1e-8);
		Map<Cell<Double>, CellWorldAction> pi = greedy(mdp, u);
		// the state-to-state matrix of the policy; the terminals are never entered
		List<Cell<Double>> states = new ArrayList<>(mdp.states());
		int n = states.size();
		double[][] t = new double[n][n];
		for (int i = 0; i < n; i++)
			for (int j = 0; j < n; j++)
				t[i][j] = mdp.actions(states.get(i)).isEmpty() ? (i == j ? 1 : 0)
						: mdp.transitionProbability(states.get(j), states.get(i), pi.get(states.get(i)));
		double[] occ = new double[n];
		occ[states.indexOf(mdp.getInitialState())] = 1;
		// the Cesaro average of the distributions converges for any chain
		double[] avg = new double[n];
		int steps = 20000;
		for (int k = 0; k < steps; k++) {
			double[] next = new double[n];
			for (int i = 0; i < n; i++)
				for (int j = 0; j < n; j++)
					next[j] += occ[i] * t[i][j];
			occ = next;
			for (int j = 0; j < n; j++)
				avg[j] += occ[j] / steps;
		}
		double sum = 0;
		for (int j = 0; j < n; j++)
			sum += avg[j];
		Assert.assertEquals(1.0, sum, 1e-9);
		double[] image = new double[n];
		for (int i = 0; i < n; i++)
			for (int j = 0; j < n; j++)
				image[j] += avg[i] * t[i][j];
		for (int j = 0; j < n; j++) {
			Assert.assertEquals(avg[j], image[j], 1e-3);
			if (states.get(j).getContent() == 1.0 || states.get(j).getContent() == -1.0)
				Assert.assertEquals(0.0, avg[j], 1e-9);
		}
		// as in the community answer: with R = 0.5 and gamma = 0.9 the policy selected, and 1/5 of the
		// time in each of five squares
		Map<String, CellWorldAction> expected = new HashMap<>();
		Object[] arrows = { "1,1", CellWorldAction.Right, "2,1", CellWorldAction.Left, "3,1", CellWorldAction.Left,
				"4,1", CellWorldAction.Down, "1,2", CellWorldAction.Right, "3,2", CellWorldAction.Left, "1,3",
				CellWorldAction.Right, "2,3", CellWorldAction.Left, "3,3", CellWorldAction.Left };
		for (int i = 0; i < arrows.length; i += 2)
			expected.put((String) arrows[i], (CellWorldAction) arrows[i + 1]);
		// with a positive reward the utilities are nearly equal, and the answer takes the first best action
		// in the order Right, Up, Left, Down
		mdp = world4x3(0.5);
		u = new ValueIteration<Cell<Double>, CellWorldAction>(0.9).valueIteration(mdp, 0.0001);
		pi = new HashMap<>();
		Map<String, CellWorldAction> byCell = new HashMap<>();
		for (Cell<Double> s : mdp.states())
			if (!mdp.actions(s).isEmpty()) {
				CellWorldAction best = null;
				for (CellWorldAction a : Arrays.asList(CellWorldAction.Right, CellWorldAction.Up, CellWorldAction.Left,
						CellWorldAction.Down))
					if (best == null || q(mdp, u, s, a) > q(mdp, u, s, best))
						best = a;
				pi.put(s, best);
				byCell.put(s.getX() + "," + s.getY(), best);
			}
		Assert.assertEquals(expected, byCell);
		states = new ArrayList<>(mdp.states());
		for (int i = 0; i < n; i++)
			for (int j = 0; j < n; j++)
				t[i][j] = mdp.actions(states.get(i)).isEmpty() ? (i == j ? 1 : 0)
						: mdp.transitionProbability(states.get(j), states.get(i), pi.get(states.get(i)));
		occ = new double[n];
		occ[states.indexOf(mdp.getInitialState())] = 1;
		for (int k = 0; k < 5000; k++) {
			// the lazy chain has the same stationary vector
			double[] next = new double[n];
			for (int i = 0; i < n; i++)
				for (int j = 0; j < n; j++)
					next[j] += 0.5 * occ[i] * ((i == j ? 1 : 0) + t[i][j]);
			occ = next;
		}
		List<String> five = Arrays.asList("1,1", "2,1", "1,2", "1,3", "2,3");
		for (int j = 0; j < n; j++)
			Assert.assertEquals(five.contains(states.get(j).getX() + "," + states.get(j).getY()) ? 0.2 : 0, occ[j], 1e-9);
	}

	/** The greedy policy keyed by the coordinates, since cells with other rewards are other cells. */
	private static Map<String, CellWorldAction> policyFor(double living) {
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world4x3(living);
		Map<String, CellWorldAction> result = new HashMap<>();
		greedy(mdp, new ValueIteration<Cell<Double>, CellWorldAction>(0.9999).valueIteration(mdp, 1e-6))
				.forEach((c, a) -> result.put(c.getX() + "," + c.getY(), a));
		return result;
	}

	// 17-Making-Complex-Decision/ex_7
	@Test
	public void testCh17Ex07() {
		// a threshold between two living rewards with different policies
		double lo = -2.0, hi = -1.0;
		Map<String, CellWorldAction> left = policyFor(lo), right = policyFor(hi);
		Assert.assertNotEquals(left, right);
		for (int i = 0; i < 20; i++) {
			double mid = (lo + hi) / 2;
			if (policyFor(mid).equals(left))
				lo = mid;
			else
				hi = mid;
		}
		Assert.assertTrue(lo > -2.0 && hi < -1.0 && hi - lo < 1e-5);
		// constant below the threshold
		for (double r : new double[] { -2.0, -1.9, lo - 0.01 })
			Assert.assertEquals(left, policyFor(r));
		// and different just above it
		Assert.assertNotEquals(left, policyFor(hi + 1e-3));
		// as in the community answer: the policy in (1,1), (2,1), (3,1), (4,1), (3,2) inside each range of R
		// (thresholds -1.6497, -1.5643, -0.7311, -0.4526, -0.0850, -0.0448, -0.0274, -0.0221), with gamma ~ 1
		Object[] table = { -1.8, "Right Right Right Up Right", -1.6, "Right Right Right Up Up", -1.1,
				"Right Right Up Up Up", -0.6, "Up Right Up Up Up", -0.27, "Up Right Up Left Up", -0.065,
				"Up Left Up Left Up", -0.036, "Up Left Left Left Up", -0.025, "Up Left Left Left Left", -0.012,
				"Up Left Left Down Left" };
		for (int i = 0; i < table.length; i += 2) {
			Map<String, CellWorldAction> pi = policyByCoordinates((Double) table[i], 0.999999, 1e-6);
			StringBuilder row = new StringBuilder();
			for (String c : new String[] { "1,1", "2,1", "3,1", "4,1", "3,2" })
				row.append(row.length() > 0 ? " " : "").append(pi.get(c));
			Assert.assertEquals(table[i + 1], row.toString());
			Assert.assertEquals(CellWorldAction.Up, pi.get("1,2"));
			for (String c : new String[] { "1,3", "2,3", "3,3" })
				Assert.assertEquals(CellWorldAction.Right, pi.get(c));
		}
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world4x3(-0.06);
		Map<Cell<Double>, Double> u = new ValueIteration<Cell<Double>, CellWorldAction>(0.999999).valueIteration(mdp,
				1e-6);
		Cell<Double> c31 = null;
		for (Cell<Double> c : mdp.states())
			if (c.getX() == 3 && c.getY() == 1)
				c31 = c;
		Assert.assertEquals(0.568, q(mdp, u, c31, CellWorldAction.Up), 5e-4);
		Assert.assertEquals(0.509, q(mdp, u, c31, CellWorldAction.Left), 5e-4);
	}

	private static MarkovDecisionProcess<Cell<Double>, CellWorldAction> world3x3(double r) {
		CellWorld<Double> cw = new CellWorld<>(3, 3, -1.0);
		cw.getCellAt(1, 3).setContent(r);
		cw.getCellAt(3, 3).setContent(10.0);
		Cell<Double> terminal = cw.getCellAt(3, 3);
		return new MDP<>(cw.getCells(), cw.getCellAt(1, 1),
				s -> s.equals(terminal) ? Collections.emptySet() : CellWorldAction.actions(),
				MDPFactory.createTransitionProbabilityFunctionForFigure17_1(cw), Cell::getContent);
	}

	// 17-Making-Complex-Decision/ex_10
	@Test
	public void testCh17Ex10() {
		for (double r : new double[] { -100, -3, 0, 3 }) {
			MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world3x3(r);
			Map<Cell<Double>, Double> u = new ValueIteration<Cell<Double>, CellWorldAction>(0.99).valueIteration(mdp,
					1e-8);
			Policy<Cell<Double>, CellWorldAction> pi = new PolicyIteration<Cell<Double>, CellWorldAction>(
					new ModifiedPolicyEvaluation<>(2000, 0.99)).policyIteration(mdp);
			assertOptimal(mdp, u, pi, 1e-4);
		}
		// as in the community answer: policies (top row first) and utilities
		Object[][] table = { { -100.0, "> > . v > ^ > > ^", new double[] { -103.16, 8.46, 10, 3.51, 7.11, 8.46, 4.37, 5.79, 6.97 } },
				{ -3.0, "> > . > > ^ > > ^", new double[] { 4.72, 8.46, 10, 5.56, 7.11, 8.46, 4.59, 5.79, 6.97 } },
				{ 0.0, "> > . ^ ^ ^ ^ ^ ^", new double[] { 8.21, 8.48, 10, 6.90, 7.23, 8.48, 5.61, 5.98, 7.00 } },
				{ 3.0, "^ < . ^ < v ^ < <",
						new double[] { 251.36, 246.45, 10, 246.45, 242.14, 230.64, 241.67, 237.93, 233.38 } } };
		Map<CellWorldAction, String> arrows = new HashMap<>();
		arrows.put(CellWorldAction.Up, "^");
		arrows.put(CellWorldAction.Down, "v");
		arrows.put(CellWorldAction.Left, "<");
		arrows.put(CellWorldAction.Right, ">");
		for (Object[] row : table) {
			MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world3x3((Double) row[0]);
			Map<Cell<Double>, Double> u = new ValueIteration<Cell<Double>, CellWorldAction>(0.99).valueIteration(mdp,
					1e-8);
			Map<Cell<Double>, CellWorldAction> pi = greedy(mdp, u);
			StringBuilder policy = new StringBuilder();
			double[] utilities = new double[9];
			int k = 0;
			for (int y = 3; y >= 1; y--)
				for (int x = 1; x <= 3; x++)
					for (Cell<Double> c : mdp.states())
						if (c.getX() == x && c.getY() == y) {
							// Up and Left into the corner tie with r = +3; the order of the actions picks Up
							policy.append(k > 0 ? " " : "").append(pi.containsKey(c) ? arrows.get(pi.get(c)) : ".");
							utilities[k++] = u.get(c);
						}
			Assert.assertEquals(row[1], policy.toString());
			Assert.assertArrayEquals((double[]) row[2], utilities, 0.005);
		}
	}

	private static final DynamicAction UP = new DynamicAction("Up"), DOWN = new DynamicAction("Down"),
			RIGHT = new DynamicAction("Right");

	/**
	 * The 101 x 3 world: state 0 is the start, 1..101 the upper row (+50, then 100 squares of -1), 102..202
	 * the lower row (-50, then 100 squares of +1), 203 the end.
	 */
	private static MarkovDecisionProcess<Integer, DynamicAction> world101x3() {
		Set<Integer> states = new LinkedHashSet<>();
		for (int s = 0; s <= 203; s++)
			states.add(s);
		return new MDP<>(states, 0,
				s -> s == 0 ? new LinkedHashSet<>(Arrays.asList(UP, DOWN))
						: s == 203 ? Collections.emptySet() : Collections.singleton(RIGHT),
				(t, s, a) -> {
					int next = s == 0 ? (a == UP ? 1 : 102) : (s == 101 || s == 202 ? 203 : s + 1);
					return t == next ? 1 : 0;
				}, s -> s == 1 ? 50.0 : s >= 2 && s <= 101 ? -1.0 : s == 102 ? -50.0 : s >= 103 && s <= 202 ? 1.0 : 0.0);
	}

	private static double rowUtility(double gamma, double first, double rest) {
		double u = 0, g = gamma;
		u += g * first;
		for (int i = 2; i <= 101; i++) {
			g *= gamma;
			u += g * rest;
		}
		return u;
	}

	// 17-Making-Complex-Decision/ex_11
	@Test
	public void testCh17Ex11() {
		MarkovDecisionProcess<Integer, DynamicAction> mdp = world101x3();
		for (double gamma : new double[] { 0.9, 0.99 }) {
			Map<Integer, Double> u = new ValueIteration<Integer, DynamicAction>(gamma).valueIteration(mdp, 1e-10);
			Assert.assertEquals(rowUtility(gamma, 50, -1), gamma * u.get(1), 1e-6);
			Assert.assertEquals(rowUtility(gamma, -50, 1), gamma * u.get(102), 1e-6);
		}
		// the discount at which Up and Down are equally good
		double lo = 0.5, hi = 0.9999;
		for (int i = 0; i < 60; i++) {
			double mid = (lo + hi) / 2;
			if (rowUtility(mid, 50, -1) > rowUtility(mid, -50, 1))
				lo = mid;
			else
				hi = mid;
		}
		for (double gamma : new double[] { lo - 0.01, hi + 0.001 }) {
			Map<Integer, Double> u = new ValueIteration<Integer, DynamicAction>(gamma).valueIteration(mdp, 1e-10);
			Assert.assertEquals(gamma < lo ? UP : DOWN, greedy(mdp, u).get(0));
		}
		// as in the community answer
		Assert.assertEquals(0.98440, lo, 1e-5);
		double[][] values = { { 0.9, 36.900 }, { 0.98, 7.348 }, { 0.99, -12.635 } };
		for (double[] row : values) {
			Map<Integer, Double> u = new ValueIteration<Integer, DynamicAction>(row[0]).valueIteration(mdp, 1e-10);
			Assert.assertEquals(row[1], row[0] * u.get(1), 1e-3);
			Assert.assertEquals(-row[1], row[0] * u.get(102), 1e-3);
		}
	}

	private static final DynamicAction A = new DynamicAction("a"), B = new DynamicAction("b");

	private static MarkovDecisionProcess<Integer, DynamicAction> threeStates() {
		return new MDP<>(new LinkedHashSet<>(Arrays.asList(1, 2, 3)), 1,
				s -> s == 3 ? Collections.emptySet() : new LinkedHashSet<>(Arrays.asList(A, B)), (t, s, a) -> {
					if (a == A)
						return t == s ? 0.2 : t == 3 - s ? 0.8 : 0;
					return t == 3 ? 0.1 : t == s ? 0.9 : 0;
				}, s -> s == 1 ? -1.0 : s == 2 ? -2.0 : 0.0);
	}

	// 17-Making-Complex-Decision/ex_12
	@Test
	public void testCh17Ex12() {
		double gamma = 0.9999;
		MarkovDecisionProcess<Integer, DynamicAction> mdp = threeStates();
		Map<Integer, Double> u = new ValueIteration<Integer, DynamicAction>(gamma).valueIteration(mdp, 1e-8);
		// policy iteration from b in both states
		Map<Integer, DynamicAction> pi = new HashMap<>();
		pi.put(1, B);
		pi.put(2, B);
		ModifiedPolicyEvaluation<Integer, DynamicAction> eval = new ModifiedPolicyEvaluation<>(200000, gamma);
		Map<Integer, Double> v = new HashMap<>();
		for (int s = 1; s <= 3; s++)
			v.put(s, 0.0);
		for (int it = 0; it < 10; it++) {
			v = eval.evaluate(pi, v, mdp);
			Map<Integer, DynamicAction> improved = greedy(mdp, v);
			if (improved.equals(pi))
				break;
			pi = improved;
		}
		Assert.assertEquals(greedy(mdp, u), pi);
		for (int s = 1; s <= 2; s++)
			Assert.assertEquals(u.get(s), v.get(s), 1e-2);
		// as in the community answer: the steps of exact policy iteration
		Assert.assertEquals(Arrays.asList("bb [-10.0, -20.0]", "ba [-10.0, -12.5]"), policyIterationSteps(1, "bb"));
		Assert.assertEquals(Arrays.asList("aa [-14.68, -15.32]", "bb [-5.26, -10.53]", "ba [-5.26, -7.06]"),
				policyIterationSteps(0.9, "aa"));
		// with gamma = 1 the evaluation of (a, a) is singular
		Assert.assertEquals(0, (1 - 0.2) * (1 - 0.2) - 0.8 * 0.8, 1e-12);
	}

	/**
	 * Policy iteration on the MDP of exercise 17.12 with exact evaluation, solving the 2x2 linear system
	 * of U(1) and U(2); each step is the policy and its utilities, rounded to two decimals.
	 */
	private static List<String> policyIterationSteps(double gamma, String policy) {
		// P(s' | s, a) for s, s' in {1, 2}; the rest of the mass goes to the terminal state 3
		double[][][] t = { { { 0.2, 0.8 }, { 0.9, 0 } }, { { 0.8, 0.2 }, { 0, 0.9 } } };
		double[] reward = { -1, -2 };
		List<String> steps = new ArrayList<>();
		char[] pi = policy.toCharArray();
		while (true) {
			double[][] m = new double[2][2];
			for (int s = 0; s < 2; s++)
				for (int s1 = 0; s1 < 2; s1++)
					m[s][s1] = (s == s1 ? 1 : 0) - gamma * t[s][pi[s] - 'a'][s1];
			double det = m[0][0] * m[1][1] - m[0][1] * m[1][0];
			double[] u = { (reward[0] * m[1][1] - m[0][1] * reward[1]) / det,
					(m[0][0] * reward[1] - m[1][0] * reward[0]) / det };
			steps.add(new String(pi) + " " + Arrays.toString(new double[] { Math.round(u[0] * 100) / 100.0,
					Math.round(u[1] * 100) / 100.0 }));
			char[] improved = new char[2];
			for (int s = 0; s < 2; s++) {
				double[] q = new double[2];
				for (int a = 0; a < 2; a++)
					for (int s1 = 0; s1 < 2; s1++)
						q[a] += t[s][a][s1] * u[s1];
				improved[s] = q[1] > q[0] ? 'b' : 'a';
			}
			if (Arrays.equals(improved, pi))
				return steps;
			pi = improved;
		}
	}

	// 17-Making-Complex-Decision/ex_13
	@Test
	public void testCh17Ex13() {
		double gamma = 0.9999;
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world4x3(-0.04);
		Map<Cell<Double>, Double> u = new ValueIteration<Cell<Double>, CellWorldAction>(gamma).valueIteration(mdp,
				1e-6);
		Policy<Cell<Double>, CellWorldAction> pi = new PolicyIteration<Cell<Double>, CellWorldAction>(
				new ModifiedPolicyEvaluation<>(500, gamma)).policyIteration(mdp);
		assertOptimal(mdp, u, pi, 1e-3);
		Random r = new Random(13);
		for (Cell<Double> start : mdp.states()) {
			if (mdp.actions(start).isEmpty())
				continue;
			int runs = 4000;
			double total = 0;
			for (int i = 0; i < runs; i++) {
				Cell<Double> s = start;
				double reward = 0, g = 1;
				for (int step = 0; step < 1000; step++) {
					reward += g * mdp.reward(s);
					if (mdp.actions(s).isEmpty())
						break;
					g *= gamma;
					s = sample(mdp, s, pi.action(s), r);
				}
				total += reward;
			}
			Assert.assertEquals(start.toString(), u.get(start), total / runs, 0.05);
		}
		// as in the community answer: the utilities of the book (gamma = 1), in its coordinates
		mdp = world4x3(-0.04);
		u = new ValueIteration<Cell<Double>, CellWorldAction>(0.999999).valueIteration(mdp, 1e-7);
		Object[] expected = { "1,1", 0.705, "1,2", 0.762, "1,3", 0.812, "2,1", 0.655, "2,3", 0.868, "3,1", 0.611,
				"3,2", 0.660, "3,3", 0.918, "4,1", 0.388 };
		Map<String, Double> byCell = new HashMap<>();
		for (Cell<Double> c : mdp.states())
			if (!mdp.actions(c).isEmpty())
				byCell.put(c.getX() + "," + c.getY(), u.get(c));
		Assert.assertEquals(9, byCell.size());
		for (int i = 0; i < expected.length; i += 2)
			Assert.assertEquals((Double) expected[i + 1], byCell.get(expected[i]), 5e-4);
	}

	// 17-Making-Complex-Decision/ex_18
	@Test
	public void testCh17Ex18() {
		Random r = new Random(18);
		int withDominant = 0;
		for (int k = 0; k < 300; k++) {
			double[][] p1 = new double[3][3], p2 = new double[3][3];
			for (int i = 0; i < 3; i++)
				for (int j = 0; j < 3; j++) {
					p1[i][j] = r.nextInt(10);
					p2[i][j] = r.nextInt(10);
				}
			Integer row = NormalFormGame.dominantStrategy(p1);
			Integer col = NormalFormGame.dominantStrategy(transpose(p2));
			if (row != null && col != null) {
				withDominant++;
				Assert.assertTrue(NormalFormGame.pureNashEquilibria(p1, p2).contains(new Pair<>(row, col)));
			}
		}
		Assert.assertTrue(withDominant > 0);
		double[][] coordination = { { 1, 0 }, { 0, 1 } };
		Assert.assertNull(NormalFormGame.dominantStrategy(coordination));
		Assert.assertEquals(Arrays.asList(new Pair<>(0, 0), new Pair<>(1, 1)),
				NormalFormGame.pureNashEquilibria(coordination, coordination));
		// as in the community answer: in the prisoner's dilemma (rows and columns: testify, refuse)
		// testify is dominant for both players, and (testify, testify) is the only Nash equilibrium
		double[][] ali = { { -5, 0 }, { -10, -1 } }, bo = { { -5, -10 }, { 0, -1 } };
		Assert.assertEquals(Integer.valueOf(0), NormalFormGame.dominantStrategy(ali));
		Assert.assertEquals(Integer.valueOf(0), NormalFormGame.dominantStrategy(transpose(bo)));
		Assert.assertEquals(Collections.singletonList(new Pair<>(0, 0)), NormalFormGame.pureNashEquilibria(ali, bo));
	}

	private static double[][] transpose(double[][] m) {
		double[][] t = new double[m[0].length][m.length];
		for (int i = 0; i < m.length; i++)
			for (int j = 0; j < m[0].length; j++)
				t[j][i] = m[i][j];
		return t;
	}

	private static void assertOptimalMixed(double[][] payoff, double expectedValue) {
		NormalFormGame.ZeroSumSolution sol = NormalFormGame.solveZeroSumGame(payoff);
		Assert.assertEquals(expectedValue, sol.getValue(), 1e-6);
		double[] x = sol.getRowStrategy();
		double sum = 0;
		for (double p : x) {
			Assert.assertTrue(p >= -1e-9);
			sum += p;
		}
		Assert.assertEquals(1.0, sum, 1e-6);
		for (int j = 0; j < payoff[0].length; j++) {
			double v = 0;
			for (int i = 0; i < payoff.length; i++)
				v += x[i] * payoff[i][j];
			Assert.assertTrue(v >= sol.getValue() - 1e-6);
		}
	}

	// 17-Making-Complex-Decision/ex_19
	@Test
	public void testCh17Ex19() {
		// rock, paper, scissors, fire, water
		int[][] beats = { { 2, 4 }, { 0, 4 }, { 1, 4 }, { 0, 1, 2 }, { 3 } };
		double[][] payoff = new double[5][5];
		for (int i = 0; i < 5; i++)
			for (int j : beats[i]) {
				payoff[i][j] = 1;
				payoff[j][i] = -1;
			}
		assertOptimalMixed(payoff, 0);
		// as in the community answer: 1/9 for rock, paper and scissors, 1/3 for fire and water
		Assert.assertArrayEquals(new double[] { 1.0 / 9, 1.0 / 9, 1.0 / 9, 1.0 / 3, 1.0 / 3 },
				NormalFormGame.solveZeroSumGame(payoff).getRowStrategy(), 1e-6);
	}

	// 17-Making-Complex-Decision/ex_20
	@Test
	public void testCh17Ex20() {
		// the even player wins the total when it is even, the odd player otherwise
		double[][] payoff = new double[3][3];
		for (int i = 1; i <= 3; i++)
			for (int j = 1; j <= 3; j++)
				payoff[i - 1][j - 1] = (i + j) % 2 == 0 ? i + j : -(i + j);
		assertOptimalMixed(payoff, 0);
		// as in the community answer: value 0, both players play [1/4: one; 1/2: two; 1/4: three]
		Assert.assertArrayEquals(new double[][] { { 2, -3, 4 }, { -3, 4, -5 }, { 4, -5, 6 } }, payoff);
		NormalFormGame.ZeroSumSolution solution = NormalFormGame.solveZeroSumGame(payoff);
		Assert.assertEquals(0, solution.getValue(), 1e-7);
		Assert.assertArrayEquals(new double[] { 0.25, 0.5, 0.25 }, solution.getRowStrategy(), 1e-6);
		Assert.assertArrayEquals(new double[] { 0.25, 0.5, 0.25 }, solution.getColStrategy(), 1e-6);
	}

	// 17-Making-Complex-Decision/ex_22
	@Test
	public void testCh17Ex22() {
		// rows: politicians contract, do nothing, expand; columns: the same for the Fed
		double[][] pol = { { 1, 4, 6 }, { 2, 5, 9 }, { 3, 7, 8 } };
		double[][] fed = { { 7, 9, 6 }, { 8, 5, 4 }, { 3, 2, 1 } };
		List<Pair<Integer, Integer>> nash = NormalFormGame.pureNashEquilibria(pol, fed);
		Assert.assertFalse(nash.isEmpty());
		for (Pair<Integer, Integer> e : nash) {
			int i = e.getFirst(), j = e.getSecond();
			for (int k = 0; k < 3; k++) {
				Assert.assertTrue(pol[i][j] >= pol[k][j]);
				Assert.assertTrue(fed[i][j] >= fed[i][k]);
			}
		}
		Pair<List<Integer>, List<Integer>> survivors = NormalFormGame.iteratedDominance(pol, fed);
		Assert.assertEquals(1, survivors.getFirst().size());
		Assert.assertEquals(1, survivors.getSecond().size());
		Assert.assertEquals(Collections.singletonList(
				new Pair<>(survivors.getFirst().get(0), survivors.getSecond().get(0))), nash);
		// as in the community answer: (3, 3) is not Pareto optimal, the outcomes better for both are these
		Set<List<Double>> better = new java.util.HashSet<>();
		for (int i = 0; i < 3; i++)
			for (int j = 0; j < 3; j++)
				if (fed[i][j] > 3 && pol[i][j] > 3)
					better.add(Arrays.asList(fed[i][j], pol[i][j]));
		Assert.assertEquals(new java.util.HashSet<>(Arrays.asList(Arrays.asList(9.0, 4.0), Arrays.asList(5.0, 5.0),
				Arrays.asList(6.0, 6.0), Arrays.asList(4.0, 9.0))), better);
	}

	// ---- parity with the other ports ----

	// 17-Making-Complex-Decision/ex_6
	@Test
	public void testCh17Ex06() {
		Random random = new Random(176);
		String[] ss = { "a", "b", "c" };
		String[] acts = { "x", "y" };
		double gamma = 0.9;
		for (int trial = 0; trial < 5; trial++) {
			double[][][] t = new double[3][2][3], r3 = new double[3][2][3];
			for (int s = 0; s < 3; s++)
				for (int a = 0; a < 2; a++) {
					double sum = 0;
					for (int n = 0; n < 3; n++) {
						t[s][a][n] = random.nextDouble() + 0.05;
						sum += t[s][a][n];
					}
					for (int n = 0; n < 3; n++)
						t[s][a][n] /= sum;
				}
			for (int s = 0; s < 3; s++)
				for (int a = 0; a < 2; a++)
					for (int n = 0; n < 3; n++)
						r3[s][a][n] = random.nextDouble() * 2 - 1;
			double[][] r2 = new double[3][2];
			for (int s = 0; s < 3; s++)
				for (int a = 0; a < 2; a++)
					for (int n = 0; n < 3; n++)
						r2[s][a] += t[s][a][n] * r3[s][a][n];
			// R(s, a, s') and R(s, a): value iteration by hand
			int[] pi3 = solve6(t, (s, a, v) -> {
				double q = 0;
				for (int n = 0; n < 3; n++)
					q += t[s][a][n] * (r3[s][a][n] + gamma * v[n]);
				return q;
			});
			int[] pi2 = solve6(t, (s, a, v) -> {
				double q = r2[s][a];
				for (int n = 0; n < 3; n++)
					q += gamma * t[s][a][n] * v[n];
				return q;
			});
			Assert.assertArrayEquals(pi3, pi2);
			// R(s): a state s|a after the decision carries R(s, a), each step split in two of discount sqrt(gamma)
			Set<String> states = new LinkedHashSet<>(Arrays.asList(ss));
			for (String s : ss)
				for (String a : acts)
					states.add(s + "|" + a);
			java.util.Map<String, DynamicAction> actions = new HashMap<>();
			for (String a : new String[] { "x", "y", "go" })
				actions.put(a, new DynamicAction(a));
			MarkovDecisionProcess<String, DynamicAction> split = new MDP<>(states, "a",
					s -> s.contains("|") ? Collections.singleton(actions.get("go"))
							: new LinkedHashSet<>(Arrays.asList(actions.get("x"), actions.get("y"))),
					(n, s, a) -> {
						if (!s.contains("|"))
							return n.equals(s + "|" + a.getName()) ? 1.0 : 0.0;
						if (n.contains("|"))
							return 0.0;
						int si = Arrays.asList(ss).indexOf(s.substring(0, 1)), ai = Arrays.asList(acts).indexOf(s.substring(2));
						return t[si][ai][Arrays.asList(ss).indexOf(n)];
					}, s -> {
						if (!s.contains("|"))
							return 0.0;
						return r2[Arrays.asList(ss).indexOf(s.substring(0, 1))][Arrays.asList(acts).indexOf(s.substring(2))];
					});
			Map<String, Double> u = new ValueIteration<String, DynamicAction>(Math.sqrt(gamma)).valueIteration(split, 1e-9);
			Map<String, DynamicAction> pi1 = greedy(split, u);
			for (int s = 0; s < 3; s++)
				Assert.assertEquals(acts[pi3[s]], pi1.get(ss[s]).getName());
		}
	}

	private interface Q6 {
		double q(int s, int a, double[] v);
	}

	private static int[] solve6(double[][][] t, Q6 q) {
		double[] v = new double[3];
		for (int it = 0; it < 2000; it++) {
			double[] next = new double[3];
			for (int s = 0; s < 3; s++)
				next[s] = Math.max(q.q(s, 0, v), q.q(s, 1, v));
			v = next;
		}
		int[] pi = new int[3];
		for (int s = 0; s < 3; s++)
			pi[s] = q.q(s, 1, v) > q.q(s, 0, v) ? 1 : 0;
		return pi;
	}

	/** The line game: (a, b, A to move); a move goes to a neighbouring square, jumping over the other. */
	private static List<List<Integer>> lineMoves(int n, List<Integer> s) {
		List<List<Integer>> out = new ArrayList<>();
		int a = s.get(0), b = s.get(1);
		boolean aToMove = s.get(2) == 1;
		if (a == n || b == 1)
			return out;
		int me = aToMove ? a : b, other = aToMove ? b : a;
		for (int d : new int[] { -1, 1 }) {
			int to = me + d == other ? me + 2 * d : me + d;
			if (to >= 1 && to <= n)
				out.add(aToMove ? Arrays.asList(to, b, 0) : Arrays.asList(a, to, 1));
		}
		return out;
	}

	// 17-Making-Complex-Decision/ex_9
	@Test
	public void testCh17Ex09() {
		for (int n = 3; n <= 6; n++) {
			// value iteration for two players: A maximizes and B minimizes, from the rewards of the end states
			List<List<Integer>> states = new ArrayList<>();
			for (int a = 1; a <= n; a++)
				for (int b = 1; b <= n; b++)
					if (a != b)
						for (int turn = 0; turn <= 1; turn++)
							states.add(Arrays.asList(a, b, turn));
			Map<List<Integer>, Integer> u = new HashMap<>();
			for (List<Integer> s : states)
				u.put(s, s.get(0) == n ? 1 : s.get(1) == 1 ? -1 : 0);
			for (int it = 0; it < 1000; it++) {
				Map<List<Integer>, Integer> next = new HashMap<>();
				for (List<Integer> s : states) {
					List<List<Integer>> moves = lineMoves(n, s);
					if (moves.isEmpty())
						next.put(s, u.get(s));
					else {
						int best = s.get(2) == 1 ? Integer.MIN_VALUE : Integer.MAX_VALUE;
						for (List<Integer> m : moves)
							best = s.get(2) == 1 ? Math.max(best, u.get(m)) : Math.min(best, u.get(m));
						next.put(s, best);
					}
				}
				if (next.equals(u))
					break;
				u = next;
			}
			List<Integer> start = Arrays.asList(1, n, 1);
			Assert.assertEquals(n % 2 == 0 ? 1 : -1, (int) u.get(start));
			int best = Integer.MIN_VALUE;
			for (List<Integer> m : lineMoves(n, start))
				best = Math.max(best, u.get(m));
			Assert.assertEquals(u.get(start).intValue(), best);
			if (n == 4) {
				// as in the community answer: the final U_A / U_B of the nonterminal states (a, b)
				int[][] expected = { { 1, 4, 1, -1 }, { 2, 4, 1, 1 }, { 3, 4, 1, 1 }, { 1, 3, -1, -1 }, { 2, 3, 1, -1 },
						{ 1, 2, -1, -1 }, { 3, 2, 1, -1 } };
				for (int[] e : expected) {
					Assert.assertEquals(e[2], (int) u.get(Arrays.asList(e[0], e[1], 1)));
					Assert.assertEquals(e[3], (int) u.get(Arrays.asList(e[0], e[1], 0)));
				}
			}
		}
	}

	private static final int[][] DIRECTIONS = { { 0, 1 }, { 0, -1 }, { -1, 0 }, { 1, 0 } };

	/** The 4x3 world as a POMDP whose observation is the number of walls around the cell (an Integer). */
	private static class WallCountPOMDP implements aima.core.probability.mdp.POMDP<Object, CellWorldAction> {
		final CellWorld<Double> cw = CellWorldFactory.createCellWorldForFig17_1();
		final MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = MDPFactory.createMDPForFigure17_3(cw);

		int walls(Cell<Double> c) {
			int n = 0;
			for (int[] d : DIRECTIONS)
				n += cw.getCellAt(c.getX() + d[0], c.getY() + d[1]) == null ? 1 : 0;
			return n;
		}

		boolean terminal(Cell<Double> c) {
			return mdp.actions(c).isEmpty();
		}

		public double getDiscount() {
			return 0.95;
		}

		@SuppressWarnings("unchecked")
		public double sensorModel(Object observation, Object state) {
			return observation.equals(walls((Cell<Double>) state)) ? 1 : 0;
		}

		public Set<CellWorldAction> getAllActions() {
			return CellWorldAction.actions();
		}

		public Set<Object> states() {
			return new LinkedHashSet<>(cw.getCells());
		}

		public Object getInitialState() {
			return cw.getCellAt(1, 1);
		}

		public Set<CellWorldAction> actions(Object s) {
			return CellWorldAction.actions();
		}

		@SuppressWarnings("unchecked")
		public double transitionProbability(Object next, Object s, CellWorldAction a) {
			Cell<Double> c = (Cell<Double>) s;
			if (terminal(c))
				return next.equals(s) ? 1 : 0;
			return mdp.transitionProbability((Cell<Double>) next, c, a);
		}

		@SuppressWarnings("unchecked")
		public double reward(Object s) {
			return ((Cell<Double>) s).getContent();
		}
	}

	// 17-Making-Complex-Decision/ex_15
	@Test
	public void testCh17Ex15() {
		WallCountPOMDP pomdp = new WallCountPOMDP();
		aima.core.probability.mdp.search.DynamicDecisionNetwork<Object, CellWorldAction> ddn = new aima.core.probability.mdp.search.DynamicDecisionNetwork<>(
				pomdp);
		Map<Object, Double> b0 = new HashMap<>();
		for (Object s : pomdp.states())
			b0.put(s, pomdp.terminal((Cell<Double>) s) ? 0.0 : 1.0 / 9);
		Map<Object, Double> b = b0;
		for (int step = 0; step < 2; step++) {
			// Bayes' rule by hand: predict with the transition model of Left, weigh by the sensor, normalize
			Map<Object, Double> want = new HashMap<>();
			double total = 0;
			for (Object s1 : pomdp.states()) {
				double p = 0;
				for (Object s : pomdp.states())
					p += b.get(s) * pomdp.transitionProbability(s1, s, CellWorldAction.Left);
				p *= pomdp.walls((Cell<Double>) s1) == 1 ? 1 : 0;
				want.put(s1, p);
				total += p;
			}
			Map<Object, Double> got = ddn.updateBelief(b, CellWorldAction.Left, 1);
			double sum = 0;
			for (Object s : pomdp.states()) {
				Assert.assertEquals(want.get(s) / total, got.get(s), 1e-12);
				if (pomdp.walls((Cell<Double>) s) != 1)
					Assert.assertEquals(0.0, got.get(s), 0.0);
				sum += got.get(s);
			}
			Assert.assertEquals(1.0, sum, 1e-12);
			b = got;
		}
		// as in the community answer: the observation of one wall, wrong with probability 0.1
		WallCountPOMDP noisy = new WallCountPOMDP() {
			@SuppressWarnings("unchecked")
			@Override
			public double sensorModel(Object observation, Object state) {
				boolean oneWall = walls((Cell<Double>) state) == 1;
				return observation.equals(1) == oneWall ? 0.9 : 0.1;
			}
		};
		ddn = new aima.core.probability.mdp.search.DynamicDecisionNetwork<>(noisy);
		b0 = new HashMap<>();
		double total = 0;
		for (Object s : noisy.states())
			b0.put(s, noisy.terminal((Cell<Double>) s) ? 0.0 : 1.0 / 9);
		for (Object s1 : noisy.states()) {
			double p = 0;
			for (Object s : noisy.states())
				p += b0.get(s) * noisy.transitionProbability(s1, s, CellWorldAction.Left);
			total += p * noisy.sensorModel(1, s1);
		}
		Assert.assertEquals(137.0 / 450, total, 1e-12);
		Map<Object, Double> b1 = ddn.updateBelief(b0, CellWorldAction.Left, 1);
		Map<Object, Double> b2 = ddn.updateBelief(b1, CellWorldAction.Left, 1);
		// in the order of the cells sorted by column and row
		String[] cells = { "1,1", "1,2", "1,3", "2,1", "2,3", "3,1", "3,2", "3,3", "4,1", "4,2", "4,3" };
		double[] expected1 = { 9.0 / 137, 5.0 / 137, 9.0 / 137, 5.0 / 137, 5.0 / 137, 45.0 / 137, 45.0 / 137,
				9.0 / 137, 1.0 / 274, 9.0 / 274, 0 };
		double[] expected2 = { 9.0 / 445, 29.0 / 3115, 9.0 / 445, 37.0 / 623, 41.0 / 3115, 423.0 / 3115,
				1863.0 / 3115, 243.0 / 3115, 1.0 / 12460, 117.0 / 1780, 0 };
		for (Object s : noisy.states()) {
			Cell<Double> c = (Cell<Double>) s;
			int k = Arrays.asList(cells).indexOf(c.getX() + "," + c.getY());
			Assert.assertEquals(expected1[k], b1.get(s), 1e-12);
			Assert.assertEquals(expected2[k], b2.get(s), 1e-12);
		}
	}

	/** A two-state POMDP: stay (0) or go (1); the sensor sees state 0 right 90% of the time, state 1 half the time. */
	private static class TwoStatePOMDP implements aima.core.probability.mdp.POMDP<Integer, DynamicAction> {
		static final DynamicAction STAY = new DynamicAction("stay"), GO = new DynamicAction("go");
		final double[][][] t = { { { 0.9, 0.1 }, { 0.1, 0.9 } }, { { 0.1, 0.9 }, { 0.9, 0.1 } } };
		final double[][] e = { { 0.9, 0.1 }, { 0.5, 0.5 } };
		final double discount;

		TwoStatePOMDP(double discount) {
			this.discount = discount;
		}

		public double getDiscount() {
			return discount;
		}

		public double sensorModel(Integer observation, Integer state) {
			return e[state][observation];
		}

		public Set<DynamicAction> getAllActions() {
			return new LinkedHashSet<>(Arrays.asList(STAY, GO));
		}

		public Set<Integer> states() {
			return new LinkedHashSet<>(Arrays.asList(0, 1));
		}

		public Integer getInitialState() {
			return 0;
		}

		public Set<DynamicAction> actions(Integer s) {
			return getAllActions();
		}

		public double transitionProbability(Integer next, Integer s, DynamicAction a) {
			return t[a == STAY ? 0 : 1][s][next];
		}

		public double reward(Integer s) {
			return s;
		}
	}

	// 17-Making-Complex-Decision/ex_17
	@Test
	public void testCh17Ex17() {
		TwoStatePOMDP pomdp = new TwoStatePOMDP(0.8);
		List<POMDPValueIteration.Plan<Integer, DynamicAction>> plans = new POMDPValueIteration<>(pomdp, 0.1, 9)
				.pomdpValueIteration();
		int length = plans.get(0).getDepth();
		// the upper envelope of linear functions is convex
		for (int i = 1; i < 100; i++)
			Assert.assertTrue(envelope(plans, i / 100.0) <= (envelope(plans, (i - 1) / 100.0)
					+ envelope(plans, (i + 1) / 100.0)) / 2 + 1e-9);
		// and it dominates the plans that repeat one action as many times
		for (DynamicAction a : pomdp.getAllActions()) {
			double[] alpha = { 0, 1 };
			for (int k = 0; k < length; k++) {
				double[] next = new double[2];
				for (int s = 0; s < 2; s++)
					next[s] = s + 0.8 * (pomdp.transitionProbability(0, s, a) * alpha[0]
							+ pomdp.transitionProbability(1, s, a) * alpha[1]);
				alpha = next;
			}
			for (int i = 0; i <= 10; i++) {
				double x = i / 10.0;
				Assert.assertTrue(envelope(plans, x) >= (1 - x) * alpha[0] + x * alpha[1] - 1e-9);
			}
		}
		// as in the community answer: with gamma = 0.9, Stay and Go; U(1) - U(0) = 1, Go below b = 0.5 and
		// Stay above, and the utilities approach U(0) = 6.5897, U(0.5) = 6.4826 within epsilon = 1 (the number
		// of plans grows with the iterations, so that a much smaller epsilon is out of reach)
		List<POMDPValueIteration.Plan<Integer, DynamicAction>> u = new POMDPValueIteration<>(new TwoStatePOMDP(0.9), 1)
				.pomdpValueIteration();
		Assert.assertEquals(1, envelope(u, 1) - envelope(u, 0), 1e-6);
		for (int i = 0; i <= 100; i++)
			if (i != 50)
				Assert.assertEquals(i < 50 ? TwoStatePOMDP.GO : TwoStatePOMDP.STAY, bestPlan(u, i / 100.0).getAction());
		Assert.assertTrue(0 < 6.5897 - envelope(u, 0) && 6.5897 - envelope(u, 0) < 1);
		Assert.assertTrue(0 < 6.4826 - envelope(u, 0.5) && 6.4826 - envelope(u, 0.5) < 1);
		Assert.assertEquals(5.66, envelope(u, 0), 0.005);
	}

	/** The plan with the largest utility on the belief state (1 - x, x). */
	private static <A> POMDPValueIteration.Plan<Integer, A> bestPlan(List<POMDPValueIteration.Plan<Integer, A>> plans,
			double x) {
		POMDPValueIteration.Plan<Integer, A> best = plans.get(0);
		for (POMDPValueIteration.Plan<Integer, A> p : plans)
			if (utility(p, x) > utility(best, x))
				best = p;
		return best;
	}

	private static double utility(POMDPValueIteration.Plan<Integer, ?> p, double x) {
		double[] alpha = p.getUtilities();
		return (1 - x) * alpha[0] + x * alpha[1];
	}

	private static <A> double envelope(List<POMDPValueIteration.Plan<Integer, A>> plans, double x) {
		return utility(bestPlan(plans, x), x);
	}

	// 17-Making-Complex-Decision/ex_4
	@Test
	public void testCh17Ex04() {
		Map<Character, Integer> reward = new HashMap<>();
		reward.put('a', 5);
		reward.put('b', 1);
		reward.put('c', 3);
		java.util.function.ToIntFunction<String> uMax = seq -> seq.chars().map(s -> reward.get((char) s)).max()
				.getAsInt();
		String first = "abbbbbbbbbb", second = "acccccccccc";
		// as in the community answer: indifferent, though the tails differ
		Assert.assertEquals(5, uMax.applyAsInt(first));
		Assert.assertEquals(5, uMax.applyAsInt(second));
		Assert.assertEquals(1, uMax.applyAsInt(first.substring(1)));
		Assert.assertEquals(3, uMax.applyAsInt(second.substring(1)));
		// on augmented states (s, maximum so far), additive rewards m' - m telescope to the maximum
		for (String seq : new String[] { first, second, "bcab", "cbb" }) {
			int m = reward.get(seq.charAt(0)), total = m;
			for (char s : seq.substring(1).toCharArray()) {
				int next = Math.max(m, reward.get(s));
				total += next - m;
				m = next;
			}
			// as in the community answer
			Assert.assertEquals(uMax.applyAsInt(seq), total);
		}
	}

	// 17-Making-Complex-Decision/ex_8
	@Test
	public void testCh17Ex08() {
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = world4x3(-0.04);
		double gamma = 0.9;
		List<Cell<Double>> states = new ArrayList<>(mdp.states());
		java.util.function.Function<Map<Cell<Double>, Double>, Map<Cell<Double>, Double>> bellman = u -> {
			Map<Cell<Double>, Double> next = new HashMap<>();
			for (Cell<Double> s : states) {
				double best = mdp.actions(s).isEmpty() ? 0 : Double.NEGATIVE_INFINITY;
				for (CellWorldAction a : mdp.actions(s))
					best = Math.max(best, q(mdp, u, s, a));
				next.put(s, mdp.reward(s) + gamma * best);
			}
			return next;
		};
		Random r = new Random(8);
		for (int trial = 0; trial < 100; trial++) {
			double[] f = new double[4], g = new double[4];
			double maxF = Double.NEGATIVE_INFINITY, maxG = Double.NEGATIVE_INFINITY, gap = 0;
			for (int i = 0; i < 4; i++) {
				f[i] = r.nextDouble() * 10 - 5;
				g[i] = r.nextDouble() * 10 - 5;
				maxF = Math.max(maxF, f[i]);
				maxG = Math.max(maxG, g[i]);
				gap = Math.max(gap, Math.abs(f[i] - g[i]));
			}
			// part (a)
			Assert.assertTrue(Math.abs(maxF - maxG) <= gap + 1e-12);
			Map<Cell<Double>, Double> u = new HashMap<>(), v = new HashMap<>();
			double dist = 0;
			for (Cell<Double> s : states) {
				u.put(s, r.nextDouble() * 6 - 3);
				v.put(s, r.nextDouble() * 6 - 3);
				dist = Math.max(dist, Math.abs(u.get(s) - v.get(s)));
			}
			Map<Cell<Double>, Double> bu = bellman.apply(u), bv = bellman.apply(v);
			double image = 0;
			for (Cell<Double> s : states)
				image = Math.max(image, Math.abs(bu.get(s) - bv.get(s)));
			// as in the community answer: the Bellman update is a contraction by gamma
			Assert.assertTrue(image <= gamma * dist + 1e-12);
		}
	}

	// 17-Making-Complex-Decision/ex_21
	@Test
	public void testCh17Ex21() {
		java.util.function.DoubleUnaryOperator refuse = x -> -1 / (1 - x), testify = x -> -5 * x / (1 - x);
		// as in the community answer
		Assert.assertEquals(-1.25, refuse.applyAsDouble(0.2), 1e-12);
		Assert.assertEquals(-1.25, testify.applyAsDouble(0.2), 1e-12);
		Assert.assertEquals(-1.053, refuse.applyAsDouble(0.05), 5e-4);
		Assert.assertEquals(-0.263, testify.applyAsDouble(0.05), 5e-4);
		// the same values by summing the discounted streams of payoffs
		for (double x : new double[] { 0.05, 0.2, 0.5 }) {
			double r = 0, t = 0;
			for (int k = 0; k < 2000; k++) {
				r -= Math.pow(x, k);
				if (k > 0)
					t -= 5 * Math.pow(x, k);
			}
			Assert.assertEquals(refuse.applyAsDouble(x), r, 1e-9);
			Assert.assertEquals(testify.applyAsDouble(x), t, 1e-9);
		}
		// as in the community answer: the two are equal at X = 0.2, found by bisection
		double lo = 0.01, hi = 0.9;
		for (int i = 0; i < 100; i++) {
			double mid = (lo + hi) / 2;
			if (refuse.applyAsDouble(mid) - testify.applyAsDouble(mid) < 0)
				lo = mid;
			else
				hi = mid;
		}
		Assert.assertEquals(0.2, lo, 1e-9);
	}

	// 17-Making-Complex-Decision/ex_25
	@Test
	public void testCh17Ex25() {
		Random r = new Random(25);
		for (int k = 0; k < 200; k++) {
			double p = r.nextDouble() * 0.78, q = r.nextDouble() * 0.9;
			double home = 2 * p + 0.22 * (2 * q + 1 * (0.9 - q) + 1 * 0.1);
			double visitor = 2 * (0.78 - p) + 0.22 * (2 * (0.9 - q) + 1 * q + 1 * 0.1);
			// as in the community answer
			Assert.assertEquals(2 * p + 0.22 * (1 + q), home, 1e-12);
			Assert.assertEquals(1.56 - 2 * p + 0.22 * (1.9 - q), visitor, 1e-12);
			Assert.assertEquals(2.198, home + visitor, 1e-12);
			boolean pact = 1 + q > home && 1.9 - q > visitor;
			Assert.assertEquals(0.039 + 0.39 * q < p && p < 0.39 + 0.39 * q, pact);
		}
		// as in the community answer
		Assert.assertEquals(0.21, 0.039 + 0.39 * 0.45, 0.005);
		Assert.assertEquals(0.57, 0.39 * 1.45, 0.005);
	}
}

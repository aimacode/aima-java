package aima.test.core.unit.exercises;

import aima.core.gametheory.CooperativeGame;
import aima.core.gametheory.ExtensiveFormGame;
import aima.core.gametheory.NormalFormGame;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.DoubleBinaryOperator;
import java.util.function.Function;
import java.util.function.IntToDoubleFunction;

/**
 * Tests for the exercises new in the 4th edition, chapter 18 (Multiagent Decision Making).
 */
public class Exercises4e18Test {

	private static boolean close(double x, double y, double tol) {
		return Math.abs(x - y) <= tol;
	}

	private static boolean close(double x, double y) {
		return close(x, y, 1e-9);
	}

	private static double[][] transpose(double[][] m) {
		double[][] t = new double[m[0].length][m.length];
		for (int i = 0; i < m.length; i++)
			for (int j = 0; j < m[0].length; j++)
				t[j][i] = m[i][j];
		return t;
	}

	private static List<int[]> outcomes(double[][] A) {
		List<int[]> result = new ArrayList<>();
		for (int i = 0; i < A.length; i++)
			for (int j = 0; j < A[0].length; j++)
				result.add(new int[] { i, j });
		return result;
	}

	private static boolean paretoEfficient(double[][] A, double[][] B, int[] o) {
		double a = A[o[0]][o[1]], b = B[o[0]][o[1]];
		for (int[] x : outcomes(A)) {
			double ax = A[x[0]][x[1]], bx = B[x[0]][x[1]];
			if (ax >= a && bx >= b && (ax != a || bx != b))
				return false;
		}
		return true;
	}

	/** The outcomes that maximize the welfare, as the strings "i,j". */
	private static List<String> maximizers(double[][] A, double[][] B, DoubleBinaryOperator welfare) {
		double best = Double.NEGATIVE_INFINITY;
		for (int[] o : outcomes(A))
			best = Math.max(best, welfare.applyAsDouble(A[o[0]][o[1]], B[o[0]][o[1]]));
		List<String> result = new ArrayList<>();
		for (int[] o : outcomes(A))
			if (close(welfare.applyAsDouble(A[o[0]][o[1]], B[o[0]][o[1]]), best))
				result.add(o[0] + "," + o[1]);
		return result;
	}

	private static List<String> pureNash(double[][] A, double[][] B) {
		List<String> result = new ArrayList<>();
		for (Pair<Integer, Integer> p : NormalFormGame.pureNashEquilibria(A, B))
			result.add(p.getFirst() + "," + p.getSecond());
		Collections.sort(result);
		return result;
	}

	private static double value(double[] x, double[][] M, double[] y) {
		double v = 0;
		for (int i = 0; i < x.length; i++)
			for (int j = 0; j < y.length; j++)
				v += x[i] * M[i][j] * y[j];
		return v;
	}

	// 4e18-Multiagent-Decision-Making/ex_3
	@Test
	public void testCh4e18Ex03() {
		// 4e/18/GLDB
		double[][] A = { { 50, 0 }, { 100, 0 } }; // rows and columns: split, steal
		double[][] B = { { 50, 100 }, { 0, 0 } };
		// as in the authors' answer: steal is (weakly) dominant, and every outcome but
		// (split, split) is a Nash equilibrium
		Assert.assertEquals(Integer.valueOf(1), NormalFormGame.dominantStrategy(A, false));
		Assert.assertEquals(Integer.valueOf(1), NormalFormGame.dominantStrategy(transpose(B), false));
		Assert.assertNull(NormalFormGame.dominantStrategy(A));
		Assert.assertEquals(Arrays.asList("0,1", "1,0", "1,1"), pureNash(A, B));
		// every outcome but (steal, steal) maximizes the utilitarian social welfare
		Assert.assertEquals(Arrays.asList("0,0", "0,1", "1,0"), maximizers(A, B, (a, b) -> a + b));
		// the egalitarian social welfare, the utility of the worse off, is maximized only by
		// (split, split): the authors' answer adds (steal, steal), where both get 0
		Assert.assertEquals(Arrays.asList("0,0"), maximizers(A, B, Math::min));
	}

	/** The truth of the seven statements on the 2 x 2 game (A, B). */
	private static boolean[] statements(double[][] A, double[][] B) {
		List<String> ne = pureNash(A, B);
		Integer d1 = NormalFormGame.dominantStrategy(A), d2 = NormalFormGame.dominantStrategy(transpose(B));
		List<String> pe = new ArrayList<>();
		for (int[] o : outcomes(A))
			if (paretoEfficient(A, B, o))
				pe.add(o[0] + "," + o[1]);
		List<String> usw = maximizers(A, B, (a, b) -> a + b), prod = maximizers(A, B, (a, b) -> a * b);
		boolean positive = true;
		for (double[][] M : new double[][][] { A, B })
			for (double[] row : M)
				for (double x : row)
					positive &= x > 0;
		boolean s1 = true, s3 = true;
		for (String o : ne) {
			int i = Integer.parseInt(o.split(",")[0]);
			if (d1 != null)
				s1 &= i == d1;
			s3 &= o.equals(d1 + "," + d2);
		}
		return new boolean[] { s1, d1 == null || d2 == null || ne.contains(d1 + "," + d2), s3, pe.containsAll(usw),
				usw.containsAll(pe), !positive || pe.containsAll(prod), !positive || prod.containsAll(pe) };
	}

	// 4e18-Multiagent-Decision-Making/ex_4
	@Test
	public void testCh4e18Ex04() {
		// 4e/18/SWGT
		boolean[] small = new boolean[7];
		Arrays.fill(small, true);
		for (int code = 0; code < 6561; code++) {
			int[] v = new int[8];
			for (int k = 7, c = code; k >= 0; k--, c /= 3)
				v[k] = 1 + c % 3;
			boolean[] s = statements(new double[][] { { v[0], v[1] }, { v[2], v[3] } },
					new double[][] { { v[4], v[5] }, { v[6], v[7] } });
			for (int k = 0; k < 7; k++)
				small[k] &= s[k];
		}
		// the statements that hold on every game with payoffs 1..3 are those that hold on
		// random games with real payoffs, and some statements fail
		Random rng = new Random(4);
		boolean[] real = new boolean[7];
		Arrays.fill(real, true);
		for (int g = 0; g < 3000; g++) {
			double[][] A = new double[2][2], B = new double[2][2];
			for (double[][] M : new double[][][] { A, B })
				for (int i = 0; i < 2; i++)
					for (int j = 0; j < 2; j++)
						M[i][j] = 0.1 + 4.9 * rng.nextDouble();
			boolean[] s = statements(A, B);
			for (int k = 0; k < 7; k++)
				real[k] &= s[k];
		}
		Assert.assertTrue(Arrays.equals(small, real));
		boolean all = true;
		for (boolean b : small)
			all &= b;
		Assert.assertFalse(all);
	}

	/**
	 * The proposal of the fiercest of n pirates, by backward induction: a pirate votes for
	 * it only if it gives him more gold than the next proposal (if he is indifferent he
	 * votes against, for the pleasure of throwing the proposer overboard).
	 */
	private static List<Integer> pirates(int n, int gold) {
		if (n == 1)
			return Arrays.asList(gold);
		List<Integer> following = pirates(n - 1, gold);
		int votes = (n + 1) / 2 - 1;
		List<Integer> others = new ArrayList<>();
		for (int i = 1; i < n; i++)
			others.add(i);
		// a stable sort, as Python's sorted
		others.sort((a, b) -> Integer.compare(following.get(a - 1), following.get(b - 1)));
		Integer[] proposal = new Integer[n];
		Arrays.fill(proposal, 0);
		int sum = 0;
		for (int i : others.subList(0, votes)) {
			proposal[i] = following.get(i - 1) + 1;
			sum += proposal[i];
		}
		proposal[0] = gold - sum;
		return Arrays.asList(proposal);
	}

	// 4e18-Multiagent-Decision-Making/ex_5
	@Test
	public void testCh4e18Ex05() {
		// 4e/18/PIRT
		// as in the authors' answer, for 5, 4, 3, 2 and 1 pirates
		Assert.assertEquals(Arrays.asList(98, 0, 1, 0, 1), pirates(5, 100));
		Assert.assertEquals(Arrays.asList(99, 0, 1, 0), pirates(4, 100));
		Assert.assertEquals(Arrays.asList(99, 0, 1), pirates(3, 100));
		Assert.assertEquals(Arrays.asList(100, 0), pirates(2, 100));
	}

	// 4e18-Multiagent-Decision-Making/ex_6
	@Test
	public void testCh4e18Ex06() {
		// 4e/18/FBPK
		double[][] first = { { 65, 80, 85 }, { 50, 55, 90 }, { 90, 55, 50 }, { 85, 80, 65 } };
		NormalFormGame.ZeroSumSolution s = NormalFormGame.solveZeroSumGame(first);
		// as in the authors' answer: [0.5 LC, 0.5 RC] against [0.5 L, 0.5 R], outcome 75
		Assert.assertEquals(75, s.getValue(), 1e-6);
		Assert.assertArrayEquals(new double[] { 0.5, 0, 0, 0.5 }, s.getRowStrategy(), 1e-6);
		Assert.assertArrayEquals(new double[] { 0.5, 0, 0.5 }, s.getColStrategy(), 1e-6);
		double[][] second = { { 67, 80, 85 }, { 60, 60, 94 }, { 94, 60, 60 }, { 85, 80, 67 } };
		s = NormalFormGame.solveZeroSumGame(second);
		Assert.assertEquals(76.19, Math.round(s.getValue() * 100) / 100.0, 0);
		// both players use three actions, and the strategies of the authors' answer, rounded
		// to 2 digits, guarantee the value within the rounding
		int rows = 0, cols = 0;
		for (double x : s.getRowStrategy())
			rows += x > 1e-6 ? 1 : 0;
		for (double y : s.getColStrategy())
			cols += y > 1e-6 ? 1 : 0;
		Assert.assertTrue(rows >= 3 && cols == 3);
		double[] S = { 0.58, 0, 0.19, 0.23 }, G = { 0.48, 0.04, 0.48 };
		for (int j = 0; j < 3; j++) {
			double v = 0;
			for (int i = 0; i < 4; i++)
				v += S[i] * second[i][j];
			Assert.assertTrue(v > s.getValue() - 0.5);
		}
		for (int i = 0; i < 4; i++) {
			double v = 0;
			for (int j = 0; j < 3; j++)
				v += second[i][j] * G[j];
			Assert.assertTrue(v < s.getValue() + 0.5);
		}
	}

	/** A game tree that the test can walk, and its ExtensiveFormGame. */
	private static class Tree {
		final int player;
		final double[] payoffs;
		final Map<String, Tree> moves = new LinkedHashMap<>();

		private Tree(int player, double[] payoffs) {
			this.player = player;
			this.payoffs = payoffs;
		}

		static Tree leaf(double... payoffs) {
			return new Tree(-1, payoffs);
		}

		static Tree node(int player, Object... pairs) {
			Tree t = new Tree(player, null);
			for (int i = 0; i < pairs.length; i += 2)
				t.moves.put((String) pairs[i], (Tree) pairs[i + 1]);
			return t;
		}

		ExtensiveFormGame<String> game() {
			if (payoffs != null)
				return ExtensiveFormGame.leaf(payoffs);
			Map<String, ExtensiveFormGame<String>> m = new LinkedHashMap<>();
			for (Map.Entry<String, Tree> e : moves.entrySet())
				m.put(e.getKey(), e.getValue().game());
			return ExtensiveFormGame.decision(player, m);
		}
	}

	/** The payoffs of playing strategy from node, reached by history. */
	private static double[] follow(Tree node, Map<List<String>, String> strategy, List<String> history) {
		List<String> h = new ArrayList<>(history);
		while (node.payoffs == null) {
			String action = strategy.get(h);
			node = node.moves.get(action);
			h.add(action);
		}
		return node.payoffs;
	}

	/** At each decision node, the action of strategy is a best one for its player. */
	private static void assertSubgamePerfect(Tree node, Map<List<String>, String> strategy, List<String> history) {
		if (node.payoffs != null)
			return;
		Assert.assertTrue(node.moves.containsKey(strategy.get(history)));
		double value = follow(node, strategy, history)[node.player];
		for (Map.Entry<String, Tree> e : node.moves.entrySet()) {
			List<String> h = new ArrayList<>(history);
			h.add(e.getKey());
			Assert.assertTrue(follow(e.getValue(), strategy, h)[node.player] <= value);
			assertSubgamePerfect(e.getValue(), strategy, h);
		}
	}

	/** The equilibria found are exactly the profiles where each player plays a best response. */
	private static void assertPureEquilibria(double[][] A, double[][] B, List<Pair<Integer, Integer>> equilibria) {
		Set<String> best = new HashSet<>();
		for (int[] o : outcomes(A)) {
			boolean bestRow = true, bestColumn = true;
			for (int k = 0; k < A.length; k++)
				bestRow &= A[o[0]][o[1]] >= A[k][o[1]];
			for (int l = 0; l < A[0].length; l++)
				bestColumn &= B[o[0]][o[1]] >= B[o[0]][l];
			if (bestRow && bestColumn)
				best.add(o[0] + "," + o[1]);
		}
		Set<String> found = new HashSet<>();
		for (Pair<Integer, Integer> p : equilibria)
			found.add(p.getFirst() + "," + p.getSecond());
		Assert.assertEquals(equilibria.size(), found.size());
		Assert.assertEquals(best, found);
	}

	// 4e18-Multiagent-Decision-Making/ex_7
	@Test
	public void testCh4e18Ex07() {
		// 4e/18/XFPS
		Tree tree = Tree.node(0, "A", Tree.leaf(2, 0), "B",
				Tree.node(1, "C", Tree.leaf(3, 1), "D", Tree.node(0, "E", Tree.leaf(0, 0), "F", Tree.leaf(1, 2))));
		// the normal form: rows AE, AF, BE, BF, columns C, D, from the leaves of the tree
		String[] rows = { "AE", "AF", "BE", "BF" }, columns = { "C", "D" };
		double[][] A = new double[4][2], B = new double[4][2];
		for (int i = 0; i < 4; i++)
			for (int j = 0; j < 2; j++) {
				Tree node = tree;
				int first = 0;
				while (node.payoffs == null)
					node = node.moves.get(node.player == 0 ? String.valueOf(rows[i].charAt(first++)) : columns[j]);
				A[i][j] = node.payoffs[0];
				B[i][j] = node.payoffs[1];
			}
		// the equilibria found are exactly the profiles of mutual best responses
		List<Pair<Integer, Integer>> equilibria = NormalFormGame.pureNashEquilibria(A, B);
		assertPureEquilibria(A, B, equilibria);
		// the plan of backward induction is subgame perfect, and gives the payoffs it returns
		ExtensiveFormGame.Solution<String> solution = tree.game().backwardInduction();
		Map<List<String>, String> strategy = solution.getStrategy();
		assertSubgamePerfect(tree, strategy, Collections.emptyList());
		Assert.assertArrayEquals(follow(tree, strategy, Collections.emptyList()), solution.getPayoffs(), 0);
		// and, in the normal form, it is a Nash equilibrium
		String row = strategy.get(Collections.emptyList()) + strategy.get(Arrays.asList("B", "D"));
		String column = strategy.get(Arrays.asList("B"));
		boolean found = false;
		for (Pair<Integer, Integer> p : equilibria)
			found |= rows[p.getFirst()].equals(row) && columns[p.getSecond()].equals(column);
		Assert.assertTrue(found);
	}

	// 4e18-Multiagent-Decision-Making/ex_8
	@Test
	public void testCh4e18Ex08() {
		// 4e/18/XFTP
		Map<String, double[]> u = new HashMap<>();
		u.put("a", new double[] { 3, 1 });
		u.put("b", new double[] { 2, 2 });
		u.put("c", new double[] { 1, 3 });
		Map<String, ExtensiveFormGame<String>> vetoes = new LinkedHashMap<>();
		for (String veto : new String[] { "a", "b", "c" }) {
			Map<String, ExtensiveFormGame<String>> left = new LinkedHashMap<>();
			for (String o : new String[] { "a", "b", "c" })
				if (!o.equals(veto))
					left.put(o, ExtensiveFormGame.leaf(u.get(o)));
			vetoes.put(veto, ExtensiveFormGame.decision(1, left));
		}
		ExtensiveFormGame.Solution<String> solution = ExtensiveFormGame.decision(0, vetoes).backwardInduction();
		// as in the authors' answer: veto c, then b, with payoffs (2, 2)
		Assert.assertEquals("c", solution.getStrategy().get(Collections.emptyList()));
		Assert.assertEquals("b", solution.getStrategy().get(Arrays.asList("c")));
		Assert.assertArrayEquals(new double[] { 2, 2 }, solution.getPayoffs(), 0);
	}

	// 4e18-Multiagent-Decision-Making/ex_9
	@Test
	public void testCh4e18Ex09() {
		// 4e/18/PIRI
		double[][] A = { { 0, 4, 5 }, { 5, 0, 4 }, { 4, 5, 0 } };
		double[][] B = { { 0, 5, 4 }, { 4, 0, 5 }, { 5, 4, 0 } };
		assertPureEquilibria(A, B, NormalFormGame.pureNashEquilibria(A, B));
		List<Pair<double[], double[]>> equilibria = NormalFormGame.mixedNashEquilibria(A, B);
		Assert.assertFalse(equilibria.isEmpty());
		for (Pair<double[], double[]> e : equilibria) {
			double[] x = e.getFirst(), y = e.getSecond();
			// x and y are distributions, each a best response to the other, so that each
			// player is indifferent among the actions it plays
			double[] row = new double[3], column = new double[3];
			double sx = 0, sy = 0, bestRow = Double.NEGATIVE_INFINITY, bestColumn = Double.NEGATIVE_INFINITY;
			for (int i = 0; i < 3; i++) {
				Assert.assertTrue(x[i] >= -1e-9 && y[i] >= -1e-9);
				sx += x[i];
				sy += y[i];
				for (int j = 0; j < 3; j++) {
					row[i] += A[i][j] * y[j];
					column[i] += x[j] * B[j][i];
				}
			}
			Assert.assertTrue(close(sx, 1) && close(sy, 1));
			for (int i = 0; i < 3; i++) {
				bestRow = Math.max(bestRow, row[i]);
				bestColumn = Math.max(bestColumn, column[i]);
			}
			for (int i = 0; i < 3; i++) {
				if (x[i] > 1e-9)
					Assert.assertTrue(close(row[i], bestRow));
				if (y[i] > 1e-9)
					Assert.assertTrue(close(column[i], bestColumn));
			}
			// the value of each player is the expected payoff of the two strategies
			Assert.assertTrue(close(value(x, A, y), bestRow) && close(value(x, B, y), bestColumn));
		}
	}

	// 4e18-Multiagent-Decision-Making/ex_10
	@Test
	public void testCh4e18Ex10() {
		// 4e/18/TURO
		double[][] A = { { 1, 0 }, { 0, 2 } }; // Avi, rows and columns: Turf, Rose
		double[][] B = { { 5, 0 }, { 0, 1 } }; // Bailey
		Assert.assertEquals(Arrays.asList("0,0", "1,1"), pureNash(A, B));
		List<Pair<double[], double[]>> mixed = new ArrayList<>();
		for (Pair<double[], double[]> e : NormalFormGame.mixedNashEquilibria(A, B))
			if (0 < e.getFirst()[0] && e.getFirst()[0] < 1)
				mixed.add(e);
		Assert.assertEquals(1, mixed.size());
		double[] x = mixed.get(0).getFirst(), y = mixed.get(0).getSecond();
		// as in the authors' answer: Avi T with 1/6, Bailey T with 2/3, payoffs 2/3 and 5/6
		Assert.assertTrue(close(x[0], 1 / 6.0) && close(y[0], 2 / 3.0));
		Assert.assertTrue(close(value(x, A, y), 2 / 3.0) && close(value(x, B, y), 5 / 6.0));
	}

	/** Every subset of the players, by size and then in the order of the players. */
	private static <P> List<Set<P>> coalitions(List<P> players) {
		List<Set<P>> result = new ArrayList<>();
		for (int k = 0; k <= players.size(); k++)
			for (int mask = 0; mask < 1 << players.size(); mask++)
				if (Integer.bitCount(mask) == k) {
					Set<P> c = new HashSet<>();
					for (int i = 0; i < players.size(); i++)
						if ((mask >> i & 1) == 1)
							c.add(players.get(i));
					result.add(c);
				}
		return result;
	}

	/** Every monotone game on n players with values 0 and 1 and v(N) = 1. */
	private static List<Map<Set<Integer>, Double>> simpleGames(List<Integer> players) {
		List<Set<Integer>> coalitions = coalitions(players);
		List<Map<Set<Integer>, Double>> result = new ArrayList<>();
		for (int bits = 0; bits < 1 << coalitions.size(); bits++) {
			Map<Set<Integer>, Double> v = new HashMap<>();
			for (int i = 0; i < coalitions.size(); i++)
				v.put(coalitions.get(i), (double) (bits >> i & 1));
			boolean ok = v.get(new HashSet<>(players)) == 1 && v.get(new HashSet<Integer>()) == 0;
			for (Set<Integer> c : coalitions)
				for (Set<Integer> d : coalitions)
					if (d.containsAll(c) && v.get(c) > v.get(d))
						ok = false;
			if (ok)
				result.add(v);
		}
		return result;
	}

	// 4e18-Multiagent-Decision-Making/ex_11
	@Test
	public void testCh4e18Ex11() {
		// 4e/18/CGNE
		List<Integer> players = Arrays.asList(0, 1, 2);
		List<double[]> grid = new ArrayList<>();
		for (int a = 0; a <= 6; a++)
			for (int b = 0; b <= 6 - a; b++)
				grid.add(new double[] { a / 6.0, b / 6.0, (6 - a - b) / 6.0 });
		int empty = 0;
		for (Map<Set<Integer>, Double> v : simpleGames(players)) {
			CooperativeGame<Integer> game = new CooperativeGame<>(players, v::get);
			// isCoreEmpty agrees with a search of the payoff vectors on a grid
			boolean found = false;
			for (double[] p : grid) {
				Map<Integer, Double> payoff = new HashMap<>();
				for (int i = 0; i < 3; i++)
					payoff.put(i, p[i]);
				found |= game.isInCore(payoff);
			}
			Assert.assertEquals(!found, game.isCoreEmpty());
			if (!found)
				empty++;
		}
		Assert.assertTrue(empty > 0);
	}

	private static Function<Set<Integer>, Double> weightedVoting(int q, int[] weights) {
		return C -> {
			int sum = 0;
			for (int i : C)
				sum += weights[i];
			return sum >= q ? 1.0 : 0.0;
		};
	}

	// 4e18-Multiagent-Decision-Making/ex_12
	@Test
	public void testCh4e18Ex12() {
		// 4e/18/WVCG
		Object[][] cases = { { 13, new int[] { 7, 7, 3, 3 }, new double[] { 1 / 3.0, 1 / 3.0, 1 / 6.0, 1 / 6.0 } },
				{ 10, new int[] { 3, 3, 3, 3, 1, 1 },
						new double[] { 13 / 60.0, 13 / 60.0, 13 / 60.0, 13 / 60.0, 1 / 15.0, 1 / 15.0 } } };
		for (Object[] c : cases) {
			int[] weights = (int[]) c[1];
			double[] values = (double[]) c[2];
			List<Integer> players = new ArrayList<>();
			for (int i = 0; i < weights.length; i++)
				players.add(i);
			Function<Set<Integer>, Double> v = weightedVoting((Integer) c[0], weights);
			CooperativeGame<Integer> game = new CooperativeGame<>(players, v);
			Map<Integer, Double> phi = game.shapleyValue();
			// as in the authors' answer
			for (int i : players)
				Assert.assertTrue(close(phi.get(i), values[i]));
			// the authors' answer does not describe the cores: both are empty, since no
			// player is in every winning coalition
			Assert.assertTrue(game.isCoreEmpty());
			for (int i : players) {
				Set<Integer> rest = new HashSet<>(players);
				rest.remove(i);
				Assert.assertEquals(1.0, v.apply(rest), 0);
			}
		}
	}

	// 4e18-Multiagent-Decision-Making/ex_13
	@Test
	public void testCh4e18Ex13() {
		// 4e/18/CGOT
		List<Set<Integer>> coalitions = coalitions(Arrays.asList(0, 1));
		// no quota and weights in -5..5 give the singleton game
		for (int q = -5; q <= 5; q++)
			for (int w1 = -5; w1 <= 5; w1++)
				for (int w2 = -5; w2 <= 5; w2++) {
					Function<Set<Integer>, Double> v = weightedVoting(q, new int[] { w1, w2 });
					boolean differs = false;
					for (Set<Integer> C : coalitions)
						differs |= v.apply(C) != (C.size() == 1 ? 1.0 : 0.0);
					Assert.assertTrue(differs);
				}
	}

	// 4e18-Multiagent-Decision-Making/ex_14
	@Test
	public void testCh4e18Ex14() {
		// 4e/18/LOWG
		Object[][] cases = { { 3, (IntToDoubleFunction) k -> k * k }, { 4, (IntToDoubleFunction) k -> 2 * k },
				{ 3, (IntToDoubleFunction) Math::sqrt } };
		for (Object[] c : cases) {
			int n = (Integer) c[0];
			IntToDoubleFunction f = (IntToDoubleFunction) c[1];
			List<String> players = new ArrayList<>(Arrays.asList("L"));
			for (int i = 0; i < n; i++)
				players.add("w" + i);
			Map<String, Double> phi = new CooperativeGame<>(players,
					C -> C.contains("L") ? f.applyAsDouble(C.size() - 1) : 0.0).shapleyValue();
			double landowner = 0;
			for (int k = 0; k <= n; k++)
				landowner += f.applyAsDouble(k);
			landowner /= n + 1;
			// as in the authors' answer
			Assert.assertTrue(close(phi.get("L"), landowner));
			for (int i = 0; i < n; i++)
				Assert.assertTrue(close(phi.get("w" + i), (f.applyAsDouble(n) - landowner) / n));
		}
		Map<String, Double> phi = new CooperativeGame<>(Arrays.asList("L", "w0", "w1", "w2"),
				C -> C.contains("L") ? Math.pow(C.size() - 1, 2) : 0.0).shapleyValue();
		Assert.assertTrue(close(phi.get("L"), 3.5));
		Assert.assertEquals(1.8333, Math.round(phi.get("w0") * 1e4) / 1e4, 0);
	}
}

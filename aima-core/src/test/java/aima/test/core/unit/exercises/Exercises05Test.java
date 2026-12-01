package aima.test.core.unit.exercises;

import aima.core.environment.map.MoveToAction;
import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.environment.twoply.TwoPlyGame;
import aima.core.environment.twoply.TwoPlyGameState;
import aima.core.search.adversarial.AdversarialSearch;
import aima.core.search.adversarial.AlphaBetaCutoffSearch;
import aima.core.search.adversarial.AlphaBetaSearch;
import aima.core.search.adversarial.ExpectiminimaxSearch;
import aima.core.search.adversarial.Game;
import aima.core.search.adversarial.MinimaxSearch;
import aima.core.search.adversarial.RandomPlayer;
import aima.core.search.adversarial.StochasticGame;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;

/**
 * Tests for the exercises of chapter 5 (Adversarial Search).
 */
public class Exercises05Test {

	/** Plays MAX (the player to move first) with search against a MIN policy. */
	private static <S, A, P> double play(Game<S, A, P> game, AdversarialSearch<S, A> max,
			AdversarialSearch<S, A> min) {
		S s = game.getInitialState();
		P maxPlayer = game.getPlayer(s);
		while (!game.isTerminal(s))
			s = game.getResult(s, (game.getPlayer(s).equals(maxPlayer) ? max : min).makeDecision(s));
		return game.getUtility(s, maxPlayer);
	}

	// 5-Adversarial-Search/ex_7
	@Test
	public void testCh05Ex07() {
		TwoPlyGame fig52 = new TwoPlyGame();
		TwoPlyGameState root = fig52.getInitialState();
		MinimaxSearch<TwoPlyGameState, MoveToAction, String> minimax = MinimaxSearch.createFor(fig52);
		double rootValue = minimax.maxValue(root, fig52.getPlayer(root));
		Assert.assertEquals(3.0, rootValue, 0.0);
		for (long seed = 0; seed < 20; seed++)
			Assert.assertTrue(play(fig52, minimax, new RandomPlayer<>(fig52, new Random(seed))) >= rootValue);

		TicTacToeGame ttt = new TicTacToeGame();
		TicTacToeState start = ttt.getInitialState();
		AlphaBetaSearch<TicTacToeState, XYLocation, String> optimal = AlphaBetaSearch.createFor(ttt);
		double tttValue = optimal.maxValue(start, ttt.getPlayer(start), Double.NEGATIVE_INFINITY,
				Double.POSITIVE_INFINITY);
		Assert.assertEquals(0.5, tttValue, 0.0); // a draw
		for (long seed = 0; seed < 5; seed++)
			Assert.assertTrue(play(ttt, optimal, new RandomPlayer<>(ttt, new Random(seed))) >= tttValue);
	}

	/** X_n minus O_n weighted as 3 X_2 + X_1 - (3 O_2 + O_1), from the view of player. */
	private static double linearEval(TicTacToeState s, String player) {
		int[][] lines = { { 0, 0, 1, 0, 2, 0 }, { 0, 1, 1, 1, 2, 1 }, { 0, 2, 1, 2, 2, 2 }, { 0, 0, 0, 1, 0, 2 },
				{ 1, 0, 1, 1, 1, 2 }, { 2, 0, 2, 1, 2, 2 }, { 0, 0, 1, 1, 2, 2 }, { 2, 0, 1, 1, 0, 2 } };
		double e = 0;
		for (int[] l : lines) {
			int x = 0, o = 0;
			for (int i = 0; i < 6; i += 2) {
				String v = s.getValue(l[i], l[i + 1]);
				if (v.equals(TicTacToeState.X))
					x++;
				else if (v.equals(TicTacToeState.O))
					o++;
			}
			if (o == 0)
				e += x == 2 ? 3 : x == 1 ? 1 : 0;
			if (x == 0)
				e -= o == 2 ? 3 : o == 1 ? 1 : 0;
		}
		return player.equals(TicTacToeState.X) ? e : -e;
	}

	private static double minimaxValue(TicTacToeGame g, TicTacToeState s, String player, int depth, int limit) {
		if (g.isTerminal(s))
			return g.getUtility(s, player);
		if (depth >= limit)
			return linearEval(s, player);
		boolean max = g.getPlayer(s).equals(player);
		double v = max ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
		for (XYLocation a : g.getActions(s)) {
			double c = minimaxValue(g, g.getResult(s, a), player, depth + 1, limit);
			v = max ? Math.max(v, c) : Math.min(v, c);
		}
		return v;
	}

	private static long countGames(TicTacToeGame g, TicTacToeState s) {
		if (g.isTerminal(s))
			return 1;
		long n = 0;
		for (XYLocation a : g.getActions(s))
			n += countGames(g, g.getResult(s, a));
		return n;
	}

	// 5-Adversarial-Search/ex_9
	@Test
	public void testCh05Ex09() {
		TicTacToeGame g = new TicTacToeGame();
		TicTacToeState s = g.getInitialState();
		Assert.assertEquals(0.0, linearEval(s, TicTacToeState.X), 0.0);
		// depth-2 minimax with the linear evaluation
		XYLocation best = null;
		double bestValue = Double.NEGATIVE_INFINITY;
		for (XYLocation a : g.getActions(s)) {
			double v = minimaxValue(g, g.getResult(s, a), TicTacToeState.X, 1, 2);
			if (v > bestValue) {
				bestValue = v;
				best = a;
			}
		}
		AlphaBetaCutoffSearch<TicTacToeState, XYLocation, String> ab = new AlphaBetaCutoffSearch<>(g,
				(state, d) -> d >= 2 || g.isTerminal(state), Exercises05Test::linearEval);
		Assert.assertEquals(best, ab.makeDecision(s));
		Assert.assertEquals(new XYLocation(1, 1), best); // the centre
		// the number of distinct games of tic-tac-toe
		Assert.assertEquals(255168, countGames(g, s));
	}

	/**
	 * An explicit game tree: MAX node, then a chance node with two outcomes,
	 * then a MIN node, then leaves. Node ids index the arrays.
	 */
	private static class TreeGame implements StochasticGame<Integer, Integer, String, Integer> {
		final List<List<Integer>> children = new ArrayList<>();
		final List<Character> kind = new ArrayList<>(); // 'X' max, 'N' min, 'C' chance, 'L' leaf
		final List<Double> value = new ArrayList<>();
		final List<List<Double>> probs = new ArrayList<>();

		int add(char k, double v) {
			children.add(new ArrayList<>());
			kind.add(k);
			value.add(v);
			probs.add(new ArrayList<>());
			return kind.size() - 1;
		}

		static TreeGame random(long seed, DoubleUnaryOperator leaf) {
			Random r = new Random(seed);
			TreeGame t = new TreeGame();
			int root = t.add('X', 0);
			for (int i = 0; i < 3; i++) {
				int c = t.add('C', 0);
				t.children.get(root).add(c);
				double p = 0.1 + 0.8 * r.nextDouble();
				for (double q : new double[] { p, 1 - p }) {
					int m = t.add('N', 0);
					t.children.get(c).add(m);
					t.probs.get(c).add(q);
					for (int j = 0; j < 2; j++) {
						int l = t.add('L', leaf.applyAsDouble(r.nextInt(21) - 10));
						t.children.get(m).add(l);
					}
				}
			}
			return t;
		}

		double value(int n) {
			switch (kind.get(n)) {
			case 'L':
				return value.get(n);
			case 'C':
				double sum = 0;
				for (int i = 0; i < children.get(n).size(); i++)
					sum += probs.get(n).get(i) * value(children.get(n).get(i));
				return sum;
			default:
				double v = kind.get(n) == 'X' ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
				for (int c : children.get(n))
					v = kind.get(n) == 'X' ? Math.max(v, value(c)) : Math.min(v, value(c));
				return v;
			}
		}

		@Override
		public Integer getInitialState() {
			return 0;
		}

		@Override
		public String[] getPlayers() {
			return new String[] { "MAX", "MIN" };
		}

		@Override
		public String getPlayer(Integer s) {
			return kind.get(s) == 'N' ? "MIN" : "MAX";
		}

		@Override
		public List<Integer> getActions(Integer s) {
			return kind.get(s) == 'C' || kind.get(s) == 'L' ? Collections.emptyList() : children.get(s);
		}

		@Override
		public Integer getResult(Integer s, Integer a) {
			return a;
		}

		@Override
		public boolean isTerminal(Integer s) {
			return kind.get(s) == 'L';
		}

		@Override
		public double getUtility(Integer s, String player) {
			return player.equals("MAX") ? value.get(s) : -value.get(s);
		}

		@Override
		public boolean isChanceNode(Integer s) {
			return kind.get(s) == 'C';
		}

		@Override
		public List<Integer> getChances(Integer s) {
			return children.get(s);
		}

		@Override
		public Integer getOutcome(Integer s, Integer chance) {
			return chance;
		}

		@Override
		public double getProbability(Integer s, Integer chance) {
			return probs.get(s).get(children.get(s).indexOf(chance));
		}
	}

	// 5-Adversarial-Search/ex_20
	@Test
	public void testCh05Ex20() {
		for (long seed = 0; seed < 30; seed++) {
			TreeGame t = TreeGame.random(seed, x -> x);
			Integer move = new ExpectiminimaxSearch<>(t).makeDecision(0);
			for (double[] ab : new double[][] { { 2, 5 }, { 0.5, -3 }, { 10, 100 } }) {
				TreeGame u = TreeGame.random(seed, x -> ab[0] * x + ab[1]);
				// positions in the tree are the same, so the chosen child index must be too
				Assert.assertEquals(t.children.get(0).indexOf(move),
						u.children.get(0).indexOf(new ExpectiminimaxSearch<>(u).makeDecision(0)));
			}
		}
	}

	// ---- partial exercises ----

	// 5-Adversarial-Search/ex_18
	@Test
	public void testCh05Ex18() {
		for (long seed = 0; seed < 10; seed++) {
			TreeGame t = TreeGame.random(seed, x -> x);
			ExpectiminimaxSearch<Integer, Integer, String, Integer> search = new ExpectiminimaxSearch<>(t);
			Assert.assertEquals(t.value(0), search.expectiminimax(0, "MAX"), 1e-9);
			int move = search.makeDecision(0);
			Assert.assertEquals(t.value(0), t.value(move), 1e-9);
		}
	}
}

package aima.test.core.unit.exercises;

import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.search.adversarial.AlphaBetaSearch;
import aima.core.search.adversarial.Game;
import aima.core.search.adversarial.GamePlay;
import aima.core.search.adversarial.MinimaxSearch;
import aima.core.search.adversarial.MonteCarloTreeSearch;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.IntBinaryOperator;

/**
 * Tests for the exercises new in the 4th edition, chapter 5 (Adversarial Search and
 * Games).
 */
public class Exercises4e05Test {

	/**
	 * A tree of branching factor B and depth D whose leaves, left to right, carry the
	 * given values; MAX moves first and every utility call is counted.
	 */
	private static class UniformTree implements Game<List<Integer>, Integer, String> {
		final int B, D;
		final int[] leaves;
		int count;

		UniformTree(int B, int D, int[] leaves) {
			this.B = B;
			this.D = D;
			this.leaves = leaves;
		}

		@Override
		public List<Integer> getInitialState() {
			return new ArrayList<>();
		}

		@Override
		public String[] getPlayers() {
			return new String[] { "MAX", "MIN" };
		}

		@Override
		public String getPlayer(List<Integer> state) {
			return state.size() % 2 == 0 ? "MAX" : "MIN";
		}

		@Override
		public List<Integer> getActions(List<Integer> state) {
			List<Integer> moves = new ArrayList<>();
			if (state.size() < D)
				for (int i = 0; i < B; i++)
					moves.add(i);
			return moves;
		}

		@Override
		public List<Integer> getResult(List<Integer> state, Integer move) {
			List<Integer> next = new ArrayList<>(state);
			next.add(move);
			return next;
		}

		@Override
		public boolean isTerminal(List<Integer> state) {
			return state.size() == D;
		}

		@Override
		public double getUtility(List<Integer> state, String player) {
			count++;
			int index = 0;
			for (int a : state)
				index = index * B + a;
			return leaves[index];
		}
	}

	private static int evaluatedLeaves(int B, int D, int[] leaves) {
		UniformTree game = new UniformTree(B, D, leaves);
		new AlphaBetaSearch<>(game).makeDecision(game.getInitialState());
		return game.count;
	}

	private static final Map<Integer, List<Integer>> COUNTS = new HashMap<>();

	/** Leaves evaluated by alpha-beta for every ordering of the leaf values 0..B^D-1. */
	private static List<Integer> allCounts(int B, int D) {
		return COUNTS.computeIfAbsent(B * 100 + D, key -> {
			int n = (int) Math.pow(B, D);
			int[] p = new int[n];
			for (int i = 0; i < n; i++)
				p[i] = i;
			List<Integer> counts = new ArrayList<>();
			permute(p, 0, q -> counts.add(evaluatedLeaves(B, D, q)));
			return counts;
		});
	}

	private static void permute(int[] p, int k, java.util.function.Consumer<int[]> visit) {
		if (k == p.length) {
			visit.accept(p.clone());
			return;
		}
		for (int i = k; i < p.length; i++) {
			int t = p[k];
			p[k] = p[i];
			p[i] = t;
			permute(p, k + 1, visit);
			p[i] = p[k];
			p[k] = t;
		}
	}

	/**
	 * The same tree with the children of every node sorted best first for the player
	 * to move (MAX descending, MIN ascending), as leaf values left to right.
	 */
	private static int[] bestFirst(int B, int D, int[] leaves) {
		List<Integer> order = subtree(B, D, leaves, 0, 0).leaves;
		int[] result = new int[order.size()];
		for (int i = 0; i < result.length; i++)
			result[i] = order.get(i);
		return result;
	}

	private static class Subtree {
		int value;
		List<Integer> leaves = new ArrayList<>();
	}

	private static Subtree subtree(int B, int D, int[] leaves, int depth, int offset) {
		Subtree s = new Subtree();
		if (depth == D) {
			s.value = leaves[offset];
			s.leaves.add(leaves[offset]);
			return s;
		}
		int size = (int) Math.pow(B, D - depth - 1);
		List<Subtree> children = new ArrayList<>();
		for (int i = 0; i < B; i++)
			children.add(subtree(B, D, leaves, depth + 1, offset + i * size));
		children.sort((a, b) -> depth % 2 == 0 ? Integer.compare(b.value, a.value)
				: Integer.compare(a.value, b.value));
		s.value = children.get(0).value;
		for (Subtree c : children)
			s.leaves.addAll(c.leaves);
		return s;
	}

	private static int[] sample(Random rng, int range, int k) {
		List<Integer> all = new ArrayList<>();
		for (int i = 0; i < range; i++)
			all.add(i);
		Collections.shuffle(all, rng);
		int[] result = new int[k];
		for (int i = 0; i < k; i++)
			result[i] = all.get(i);
		return result;
	}

	// 4e5-Adversarial-Search-and-Games/ex_2
	@Test
	public void testCh4e05Ex02() {
		// 4e/5/MMBD
		// the minimum over all orderings is reached by the best-first ordering, and it prunes
		for (int[] bd : new int[][] { { 3, 2 }, { 2, 3 } }) {
			int B = bd[0], D = bd[1], n = (int) Math.pow(B, D);
			int min = Collections.min(allCounts(B, D));
			Assert.assertTrue(min < n);
			Random rng = new Random(2);
			for (int i = 0; i < 200; i++)
				Assert.assertEquals(min, evaluatedLeaves(B, D, bestFirst(B, D, sample(rng, n, n))));
		}
	}

	// 4e5-Adversarial-Search-and-Games/ex_3
	@Test
	public void testCh4e05Ex03() {
		// 4e/5/MMTD
		List<Integer> counts = allCounts(3, 2);
		Assert.assertEquals(4, 9 - Collections.min(counts)); // as in the authors' answer
		Assert.assertEquals(0, 9 - Collections.max(counts));
	}

	// 4e5-Adversarial-Search-and-Games/ex_4
	@Test
	public void testCh4e05Ex04() {
		// 4e/5/ABTF
		Random rng = new Random(4);
		for (int i = 0; i < 30; i++) {
			int[] leaves = sample(rng, 100, 9);
			UniformTree a = new UniformTree(3, 2, leaves), m = new UniformTree(3, 2, leaves);
			Assert.assertEquals(new MinimaxSearch<>(m).makeDecision(m.getInitialState()),
					new AlphaBetaSearch<>(a).makeDecision(a.getInitialState()));
		}
		// the number of evaluated leaves depends on the order of the children
		Set<Integer> counts = new HashSet<>(allCounts(3, 2));
		Assert.assertTrue(counts.size() > 1);
		// and alpha-beta never evaluates more leaves than minimax
		Assert.assertTrue(Collections.max(counts) <= 9);
	}

	// 4e5-Adversarial-Search-and-Games/ex_6
	@Test
	public void testCh4e05Ex06() {
		// 4e/5/MCTG
		TicTacToeGame ttt = new TicTacToeGame();
		Random rng = new Random(6);
		AlphaBetaSearch<TicTacToeState, XYLocation, String> optimal = AlphaBetaSearch.createFor(ttt);
		for (int i = 0; i < 2; i++) {
			// 3000 playouts a move, with which the search does not lose on any seed tried
			MonteCarloTreeSearch<TicTacToeState, XYLocation, String> mcts = new MonteCarloTreeSearch<>(ttt, 3000,
					rng);
			// the utility for X is 1 for a win, 0.5 for a draw and 0 for a loss
			Assert.assertTrue(GamePlay.playGame(ttt, mcts, optimal) >= 0.5);
			Assert.assertTrue(GamePlay.playGame(ttt, optimal, mcts) <= 0.5);
		}
	}

	// the symmetries of the board, on the coordinates 0..2
	private static final List<IntBinaryOperator[]> SYMMETRIES = new ArrayList<>();
	static {
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> x, (x, y) -> y });
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> 2 - x, (x, y) -> y });
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> x, (x, y) -> 2 - y });
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> 2 - x, (x, y) -> 2 - y });
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> y, (x, y) -> x });
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> 2 - y, (x, y) -> x });
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> y, (x, y) -> 2 - x });
		SYMMETRIES.add(new IntBinaryOperator[] { (x, y) -> 2 - y, (x, y) -> 2 - x });
	}

	private static XYLocation apply(IntBinaryOperator[] s, XYLocation c) {
		return new XYLocation(s[0].applyAsInt(c.getX(), c.getY()), s[1].applyAsInt(c.getX(), c.getY()));
	}

	/**
	 * Tic-tac-toe that counts the expanded states and, if symmetric is set, offers one
	 * move for each class of moves that the symmetries of the board make equivalent.
	 */
	private static class CountingTicTacToe extends TicTacToeGame {
		final boolean symmetric;
		int expanded;

		CountingTicTacToe(boolean symmetric) {
			this.symmetric = symmetric;
		}

		@Override
		public List<XYLocation> getActions(TicTacToeState state) {
			expanded++;
			List<XYLocation> all = super.getActions(state);
			if (!symmetric)
				return all;
			List<IntBinaryOperator[]> fixing = new ArrayList<>();
			for (IntBinaryOperator[] s : SYMMETRIES) {
				boolean fixes = true;
				for (int x = 0; x < 3; x++)
					for (int y = 0; y < 3; y++) {
						XYLocation c = apply(s, new XYLocation(x, y));
						if (!state.getValue(x, y).equals(state.getValue(c.getX(), c.getY())))
							fixes = false;
					}
				if (fixes)
					fixing.add(s);
			}
			List<XYLocation> moves = new ArrayList<>();
			Set<XYLocation> seen = new HashSet<>();
			for (XYLocation m : all)
				if (!seen.contains(m)) {
					moves.add(m);
					for (IntBinaryOperator[] s : fixing)
						seen.add(apply(s, m));
				}
			return moves;
		}
	}

	private static final Map<TicTacToeState, Double> TTT_VALUES = new HashMap<>();

	/** Minimax value of a tic-tac-toe state for X, memoized on the state. */
	private static double tttValue(TicTacToeGame game, TicTacToeState state) {
		Double v = TTT_VALUES.get(state);
		if (v == null) {
			if (game.isTerminal(state))
				v = game.getUtility(state, TicTacToeState.X);
			else {
				v = state.getPlayerToMove().equals(TicTacToeState.X) ? Double.NEGATIVE_INFINITY
						: Double.POSITIVE_INFINITY;
				for (XYLocation m : state.getUnMarkedPositions()) {
					double w = tttValue(game, game.getResult(state, m));
					v = state.getPlayerToMove().equals(TicTacToeState.X) ? Math.max(v, w) : Math.min(v, w);
				}
			}
			TTT_VALUES.put(state, v);
		}
		return v;
	}

	// 4e5-Adversarial-Search-and-Games/ex_13
	@Test
	public void testCh4e05Ex13() {
		// 4e/5/LIMG
		CountingTicTacToe full = new CountingTicTacToe(false), reduced = new CountingTicTacToe(true);
		TicTacToeState state = full.getResult(full.getInitialState(), new XYLocation(1, 1));
		XYLocation move = new AlphaBetaSearch<>(full).makeDecision(state);
		XYLocation reducedMove = new AlphaBetaSearch<>(reduced).makeDecision(state);

		// the same value with fewer expanded states, as in the authors' answer
		Assert.assertEquals(tttValue(full, full.getResult(state, move)),
				tttValue(full, full.getResult(state, reducedMove)), 0.0);
		Assert.assertTrue(reduced.expanded < full.expanded);
	}

	// 4e5-Adversarial-Search-and-Games/ex_14
	@Test
	public void testCh4e05Ex14() {
		// 4e/5/MENA
		TicTacToeGame game = new TicTacToeGame();
		Random rng = new Random(14);
		Map<TicTacToeState, Map<XYLocation, Integer>> boxes = new HashMap<>();
		List<Double> results = new ArrayList<>();
		for (int g = 0; g < 2000; g++) {
			TicTacToeState state = game.getInitialState();
			List<Object[]> history = new ArrayList<>();
			while (!game.isTerminal(state)) {
				XYLocation m;
				if (state.getPlayerToMove().equals(TicTacToeState.X)) {
					Map<XYLocation, Integer> beads = boxes.computeIfAbsent(state, s -> {
						Map<XYLocation, Integer> b = new LinkedHashMap<>();
						for (XYLocation a : s.getUnMarkedPositions())
							b.put(a, 4);
						return b;
					});
					if (beads.values().stream().allMatch(b -> b == 0)) // an empty box is restocked
						beads.replaceAll((a, b) -> 1);
					m = weightedChoice(beads, rng);
					history.add(new Object[] { state, m });
				} else {
					m = optimalMove(game, state);
				}
				state = game.getResult(state, m);
			}
			double outcome = game.getUtility(state, TicTacToeState.X);
			int change = outcome == 1 ? 3 : outcome == 0.5 ? 1 : -1;
			for (Object[] h : history) {
				Map<XYLocation, Integer> beads = boxes.get(h[0]);
				beads.put((XYLocation) h[1], Math.max(0, beads.get(h[1]) + change));
			}
			results.add(outcome);
		}
		// MENACE can never beat the optimal opponent, and it learns to stop losing: from
		// most of the first 50 games to a few of the last 200
		Assert.assertTrue(Collections.max(results) <= 0.5);
		Assert.assertTrue(Collections.frequency(results.subList(0, 50), 0.0) > 25);
		Assert.assertTrue(Collections.frequency(results.subList(results.size() - 200, results.size()), 0.0) <= 5);
	}

	private static XYLocation weightedChoice(Map<XYLocation, Integer> beads, Random rng) {
		int total = 0;
		for (int b : beads.values())
			total += b;
		int r = rng.nextInt(total);
		for (Map.Entry<XYLocation, Integer> e : beads.entrySet()) {
			r -= e.getValue();
			if (r < 0)
				return e.getKey();
		}
		throw new IllegalStateException();
	}

	private static XYLocation optimalMove(TicTacToeGame game, TicTacToeState state) {
		XYLocation best = null;
		double bestValue = Double.POSITIVE_INFINITY;
		for (XYLocation m : state.getUnMarkedPositions()) {
			double v = tttValue(game, game.getResult(state, m));
			if (v < bestValue) {
				best = m;
				bestValue = v;
			}
		}
		return best;
	}
}

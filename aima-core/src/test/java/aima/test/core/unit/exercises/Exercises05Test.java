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
import java.util.Arrays;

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
		// the tree of the community answer: minimax takes a1 and gets 5 against any MIN, while against a
		// MIN that always plays its right-hand move a2 would get 10
		java.util.Map<String, Double> leaves = new java.util.HashMap<>();
		leaves.put("a1 l", 5.0);
		leaves.put("a1 r", 5.0);
		leaves.put("a2 l", 0.0);
		leaves.put("a2 r", 10.0);
		Game<String, String, String> twoMoves = new Game<String, String, String>() {
			public String getInitialState() {
				return "";
			}

			public String[] getPlayers() {
				return new String[] { "MAX", "MIN" };
			}

			public String getPlayer(String state) {
				return state.isEmpty() ? "MAX" : "MIN";
			}

			public List<String> getActions(String state) {
				return isTerminal(state) ? Collections.emptyList()
						: state.isEmpty() ? Arrays.asList("a1", "a2") : Arrays.asList("l", "r");
			}

			public String getResult(String state, String move) {
				return state.isEmpty() ? move : state + " " + move;
			}

			public boolean isTerminal(String state) {
				return leaves.containsKey(state);
			}

			public double getUtility(String state, String player) {
				return player.equals("MAX") ? leaves.get(state) : -leaves.get(state);
			}
		};
		Assert.assertEquals("a1", MinimaxSearch.createFor(twoMoves).makeDecision(""));
		Assert.assertEquals(5.0, minimaxValue(twoMoves, "", "MAX"), 0.0);
		Assert.assertEquals(Arrays.asList(5.0, 10.0), Arrays.asList(leaves.get("a1 r"), leaves.get("a2 r")));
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
		java.util.Map<XYLocation, Double> values = new java.util.HashMap<>();
		for (XYLocation a : g.getActions(s)) {
			double v = minimaxValue(g, g.getResult(s, a), TicTacToeState.X, 1, 2);
			values.put(a, v);
			if (v > bestValue) {
				bestValue = v;
				best = a;
			}
		}
		AlphaBetaCutoffSearch<TicTacToeState, XYLocation, String> ab = new AlphaBetaCutoffSearch<>(g,
				(state, d) -> d >= 2 || g.isTerminal(state), Exercises05Test::linearEval);
		Assert.assertEquals(best, ab.makeDecision(s));
		Assert.assertEquals(new XYLocation(1, 1), best); // the centre
		Assert.assertEquals(1.0, values.get(best), 0.0);
		// the twelve positions at depth 2, as in the community answer: X's move, O's reply (squares
		// numbered from 1 by row and column, as in the answer) and the evaluation
		int[][] depth2 = { { 2, 2, 1, 1, 1 }, { 2, 2, 1, 2, 2 }, { 1, 1, 1, 2, 1 }, { 1, 1, 1, 3, 0 },
				{ 1, 1, 2, 2, -1 }, { 1, 1, 2, 3, 1 }, { 1, 1, 3, 3, 0 }, { 1, 2, 1, 1, -1 }, { 1, 2, 2, 2, -2 },
				{ 1, 2, 2, 1, 0 }, { 1, 2, 3, 1, -1 }, { 1, 2, 3, 2, 0 } };
		for (int[] d : depth2) {
			TicTacToeState position = g.getResult(g.getResult(s, new XYLocation(d[0] - 1, d[1] - 1)),
					new XYLocation(d[2] - 1, d[3] - 1));
			Assert.assertEquals(d[4], linearEval(position, TicTacToeState.X), 0.0);
		}
		Assert.assertEquals(-1.0, values.get(new XYLocation(0, 0)), 0.0);
		Assert.assertEquals(-2.0, values.get(new XYLocation(0, 1)), 0.0);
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
		// the tree of the community answer: MAX, a chance node of two even outcomes for each move, MIN,
		// and leaves bounded in [-2, 2]; *-alpha-beta with the window of section 5.5 for each child
		ChanceTree trivial = new ChanceTree('X', 0, Arrays.asList(
				evenChance(minOf(2, 2), minOf(1, 2)), evenChance(minOf(0, 2), minOf(-1, 0))), null);
		int[] evaluated = { 0 };
		Assert.assertEquals(1.5, trivial.expected(), 0.0);
		Assert.assertEquals(1.5, star1(trivial, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, -2, 2, evaluated), 0.0);
		// as in the community answer: the internal values, and the leaves 6, 7 and 8 pruned (the leaves are
		// searched from left to right, so the 5 evaluated are the first 5)
		List<Double> minValues = new ArrayList<>(), chanceValues = new ArrayList<>();
		for (ChanceTree chance : trivial.children) {
			chanceValues.add(chance.expected());
			for (ChanceTree min : chance.children)
				minValues.add(min.expected());
		}
		Assert.assertEquals(Arrays.asList(2.0, 1.0, 0.0, -1.0), minValues);
		Assert.assertEquals(Arrays.asList(1.5, -0.5), chanceValues);
		Assert.assertEquals(5, evaluated[0]);
	}

	private static ChanceTree minOf(double left, double right) {
		return new ChanceTree('N', 0, Arrays.asList(new ChanceTree('L', left, null, null),
				new ChanceTree('L', right, null, null)), null);
	}

	private static ChanceTree evenChance(ChanceTree first, ChanceTree second) {
		return new ChanceTree('C', 0, Arrays.asList(first, second), Arrays.asList(0.5, 0.5));
	}

	// ---- parity with the other ports ----

	/**
	 * Pursuit-evasion on an undirected map of unit roads: P moves first; the game ends when P reaches E, with
	 * payoff to P minus the number of moves, or after maxDepth moves, with payoff -(maxDepth + 1). A state is
	 * (P's node, E's node, P to move, moves made).
	 */
	private static class PursuitEvasion implements Game<List<Object>, String, String> {
		final java.util.Map<String, List<String>> neighbours = new java.util.HashMap<>();
		final String p, e;
		final int maxDepth;

		PursuitEvasion(String[][] edges, String p, String e, int maxDepth) {
			for (String[] edge : edges) {
				neighbours.computeIfAbsent(edge[0], k -> new ArrayList<>()).add(edge[1]);
				neighbours.computeIfAbsent(edge[1], k -> new ArrayList<>()).add(edge[0]);
			}
			this.p = p;
			this.e = e;
			this.maxDepth = maxDepth;
		}

		public List<Object> getInitialState() {
			return java.util.Arrays.asList(p, e, true, 0);
		}

		public String[] getPlayers() {
			return new String[] { "P", "E" };
		}

		public String getPlayer(List<Object> s) {
			return (Boolean) s.get(2) ? "P" : "E";
		}

		public List<String> getActions(List<Object> s) {
			return isTerminal(s) ? Collections.emptyList() : neighbours.get((Boolean) s.get(2) ? s.get(0) : s.get(1));
		}

		public List<Object> getResult(List<Object> s, String a) {
			int depth = (Integer) s.get(3) + 1;
			return (Boolean) s.get(2) ? java.util.Arrays.asList(a, s.get(1), false, depth)
					: java.util.Arrays.asList(s.get(0), a, true, depth);
		}

		public boolean isTerminal(List<Object> s) {
			return s.get(0).equals(s.get(1)) || (Integer) s.get(3) >= maxDepth;
		}

		public double getUtility(List<Object> s, String player) {
			double u = s.get(0).equals(s.get(1)) ? -(Integer) s.get(3) : -(maxDepth + 1);
			return player.equals("P") ? u : -u;
		}
	}

	private static <S, A, P> double minimaxValue(Game<S, A, P> g, S s, P max) {
		if (g.isTerminal(s))
			return g.getUtility(s, max);
		boolean isMax = g.getPlayer(s).equals(max);
		double v = isMax ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
		for (A a : g.getActions(s)) {
			double c = minimaxValue(g, g.getResult(s, a), max);
			v = isMax ? Math.max(v, c) : Math.min(v, c);
		}
		return v;
	}

	// 5-Adversarial-Search/ex_3
	@Test
	public void testCh05Ex03() {
		PursuitEvasion cyclic = new PursuitEvasion(
				new String[][] { { "a", "b" }, { "b", "c" }, { "c", "d" }, { "d", "a" }, { "b", "e" }, { "e", "d" } }, "b",
				"d", 7);
		PursuitEvasion path = new PursuitEvasion(new String[][] { { "a", "b" }, { "b", "c" }, { "c", "d" }, { "c", "e" } },
				"a", "d", 9);
		for (PursuitEvasion g : Arrays.asList(cyclic, path)) {
			List<Object> s = g.getInitialState();
			double root = minimaxValue(g, s, "P");
			Assert.assertEquals(root, minimaxValue(g, g.getResult(s, MinimaxSearch.createFor(g).makeDecision(s)), "P"),
					0.0);
			Assert.assertEquals(root,
					minimaxValue(g, g.getResult(s, AlphaBetaSearch.createFor(g).makeDecision(s)), "P"), 0.0);
		}
		// on a tree the pursuer catches the evader
		Assert.assertTrue(minimaxValue(path, path.getInitialState(), "P") > -10);
		// the map of the figure, a-b-c-d with e and f attached to d: P on b, E on d, the
		// root is worth -4 and P moves to c, as in the community answer
		PursuitEvasion figure = new PursuitEvasion(
				new String[][] { { "a", "b" }, { "b", "c" }, { "c", "d" }, { "d", "e" }, { "d", "f" } }, "b", "d", 10);
		List<Object> start = figure.getInitialState();
		Assert.assertEquals(-4.0, minimaxValue(figure, start, "P"), 0.0);
		Assert.assertEquals("c", MinimaxSearch.createFor(figure).makeDecision(start));
		Assert.assertEquals("c", AlphaBetaSearch.createFor(figure).makeDecision(start));
		// cc is -2, de and df are -4, as in the community answer
		Assert.assertEquals(-4.0, minimaxValue(figure, Arrays.asList("c", "d", false, 1), "P"), 0.0);
		Assert.assertEquals(-2.0, figure.getUtility(Arrays.asList("c", "c", true, 2), "P"), 0.0);
		Assert.assertEquals(-4.0, minimaxValue(figure, Arrays.asList("d", "e", false, 3), "P"), 0.0);
		Assert.assertEquals(-4.0, minimaxValue(figure, Arrays.asList("d", "f", false, 3), "P"), 0.0);
	}

	/**
	 * The line of n squares: A starts on 1 and B on n, each moves to a neighbouring square, jumping over the other
	 * if it is there; A wins on reaching n and B on reaching 1. The values are found backwards from the end states;
	 * the states never resolved are draws by endless play.
	 */
	private static int loopAwareValue(int n) {
		return loopAwareValues(n).getOrDefault(Arrays.asList(1, n, 1), 0);
	}

	/** The values for A of the states (square of A, square of B, 1 if A is to move) reached from the start. */
	private static java.util.Map<List<Integer>, Integer> loopAwareValues(int n) {
		java.util.function.Function<List<Integer>, Boolean> terminal = s -> s.get(0) == n || s.get(1) == 1;
		java.util.function.Function<List<Integer>, List<List<Integer>>> moves = s -> {
			List<List<Integer>> out = new ArrayList<>();
			if (terminal.apply(s))
				return out;
			boolean aToMove = s.get(2) == 1;
			int me = aToMove ? s.get(0) : s.get(1), other = aToMove ? s.get(1) : s.get(0);
			for (int d : new int[] { -1, 1 }) {
				int to = me + d == other ? me + 2 * d : me + d;
				if (to >= 1 && to <= n)
					out.add(aToMove ? Arrays.asList(to, s.get(1), 0) : Arrays.asList(s.get(0), to, 1));
			}
			return out;
		};
		List<Integer> start = Arrays.asList(1, n, 1);
		java.util.Set<List<Integer>> states = new java.util.HashSet<>();
		java.util.ArrayDeque<List<Integer>> stack = new java.util.ArrayDeque<>(Collections.singleton(start));
		while (!stack.isEmpty()) {
			List<Integer> s = stack.pop();
			if (states.add(s))
				moves.apply(s).forEach(stack::push);
		}
		java.util.Map<List<Integer>, Integer> value = new java.util.HashMap<>();
		for (List<Integer> s : states)
			if (terminal.apply(s))
				value.put(s, s.get(0) == n ? 1 : -1);
		boolean grown = true;
		while (grown) {
			java.util.Map<List<Integer>, Integer> resolved = new java.util.HashMap<>();
			for (List<Integer> s : states) {
				if (value.containsKey(s))
					continue;
				int good = s.get(2) == 1 ? 1 : -1;
				List<List<Integer>> next = moves.apply(s);
				if (next.stream().anyMatch(t -> Integer.valueOf(good).equals(value.get(t))))
					resolved.put(s, good);
				else if (next.stream().allMatch(t -> Integer.valueOf(-good).equals(value.get(t))))
					resolved.put(s, -good);
			}
			value.putAll(resolved);
			grown = !resolved.isEmpty();
		}
		return value;
	}

	// 5-Adversarial-Search/ex_8
	@Test
	public void testCh05Ex08() {
		for (int n = 3; n <= 8; n++)
			Assert.assertEquals("n = " + n, n % 2 == 0 ? 1 : -1, loopAwareValue(n));
		// the backed-up values of the tree for n = 4, as in the community answer
		java.util.Map<List<Integer>, Integer> values = loopAwareValues(4);
		for (List<Integer> won : Arrays.asList(Arrays.asList(1, 4, 1), Arrays.asList(2, 4, 0), Arrays.asList(2, 3, 1)))
			Assert.assertEquals(won.toString(), Integer.valueOf(1), values.get(won));
		for (List<Integer> lost : Arrays.asList(Arrays.asList(1, 3, 0), Arrays.asList(1, 2, 1), Arrays.asList(3, 2, 0)))
			Assert.assertEquals(lost.toString(), Integer.valueOf(-1), values.get(lost));
	}

	private static long nodes(int n, int marked) {
		// with no winning line, every square is filled in turn
		long count = 1;
		if (marked < n)
			count += (n - marked) * nodes(n, marked + 1);
		return count;
	}

	/** k-in-a-row on a w x h board; the state is the board (X, O or -), the player to move and the winner. */
	private static class KInARow implements Game<String, Integer, Character> {
		final int w, h, k;
		final boolean reversed;

		KInARow(int w, int h, int k, boolean reversed) {
			this.w = w;
			this.h = h;
			this.k = k;
			this.reversed = reversed;
		}

		String state(char toMove, int[][] xs, int[][] os) {
			char[] b = new char[w * h];
			Arrays.fill(b, '-');
			for (int[] c : xs)
				b[(c[1] - 1) * w + c[0] - 1] = 'X';
			for (int[] c : os)
				b[(c[1] - 1) * w + c[0] - 1] = 'O';
			return new String(b) + toMove + '-';
		}

		public String getInitialState() {
			return state('X', new int[0][], new int[0][]);
		}

		public Character[] getPlayers() {
			return new Character[] { 'X', 'O' };
		}

		public Character getPlayer(String s) {
			return s.charAt(w * h);
		}

		public List<Integer> getActions(String s) {
			List<Integer> acts = new ArrayList<>();
			if (isTerminal(s))
				return acts;
			for (int i = 0; i < w * h; i++)
				if (s.charAt(i) == '-')
					acts.add(i);
			if (reversed)
				Collections.reverse(acts);
			return acts;
		}

		public String getResult(String s, Integer i) {
			char p = s.charAt(w * h);
			char[] b = s.substring(0, w * h).toCharArray();
			b[i] = p;
			char winner = wins(b, i, p) ? p : '-';
			return new String(b) + (p == 'X' ? 'O' : 'X') + winner;
		}

		boolean wins(char[] b, int i, char p) {
			int x = i % w, y = i / w;
			for (int[] d : new int[][] { { 1, 0 }, { 0, 1 }, { 1, 1 }, { 1, -1 } }) {
				int run = 1;
				for (int sgn : new int[] { 1, -1 })
					for (int t = 1;; t++) {
						int xx = x + sgn * t * d[0], yy = y + sgn * t * d[1];
						if (xx < 0 || yy < 0 || xx >= w || yy >= h || b[yy * w + xx] != p)
							break;
						run++;
					}
				if (run >= k)
					return true;
			}
			return false;
		}

		public boolean isTerminal(String s) {
			return s.charAt(w * h + 1) != '-' || s.indexOf('-') >= w * h;
		}

		public double getUtility(String s, Character player) {
			char winner = s.charAt(w * h + 1);
			// a win outweighs any evaluation of the marks
			return winner == '-' ? 0 : winner == player ? 100 : -100;
		}

		/** The marks weighed by their square, positive for the player's marks. */
		double evaluation(String s, char player) {
			if (s.charAt(w * h + 1) != '-')
				return getUtility(s, player);
			double v = 0;
			for (int i = 0; i < w * h; i++)
				if (s.charAt(i) != '-')
					v += ((i % w + 1) * 7 + (i / w + 1) * 3) % 5 * (s.charAt(i) == player ? 1 : -1);
			return v;
		}
	}

	// 5-Adversarial-Search/ex_10
	@Test
	public void testCh05Ex10() {
		for (int n = 1; n <= 6; n++) {
			// a board of N squares in one row where a line needs N + 1 marks: nobody ever wins
			KInARow game = new KInARow(n, 1, n + 1, false);
			long expected = 0;
			for (int k = 0; k <= n; k++) {
				long f = 1;
				for (int i = n - k + 1; i <= n; i++)
					f *= i;
				expected += f;
			}
			Assert.assertEquals(expected, countNodes(game, game.getInitialState()));
			Assert.assertEquals(expected, nodes(n, 0));
		}
		// as in the community answer: the nodes of the trees without winning sets, and of the tree on 5
		// squares with the winning sets {0, 1} and {2, 3}
		List<Long> sizes = new ArrayList<>();
		for (int n = 1; n <= 6; n++)
			sizes.add(nodes(n, 0));
		Assert.assertEquals(Arrays.asList(2L, 5L, 16L, 65L, 326L, 1957L), sizes);
		Assert.assertEquals(262, winningSetNodes(new char[5], 'X', new int[][] { { 0, 1 }, { 2, 3 } }));
		// the largest n searched in 1 second, 1 minute and 1 hour at 2e9 instructions a second and 100n
		// instructions a node, visiting every node and, with perfect ordering, about their square root
		List<Integer> all = new ArrayList<>(), root = new ArrayList<>();
		for (int seconds : new int[] { 1, 60, 3600 }) {
			int largestAll = 0, largestRoot = 0;
			for (int n = 1; n < 40; n++) {
				double size = 0, permutations = 1;
				for (int k = 0; k <= n; k++) {
					size += permutations;
					permutations *= n - k;
				}
				if (size * 100 * n <= 2e9 * seconds)
					largestAll = n;
				if (Math.sqrt(size) * 100 * n <= 2e9 * seconds)
					largestRoot = n;
			}
			all.add(largestAll);
			root.add(largestRoot);
		}
		Assert.assertEquals(Arrays.asList(9, 11, 12), all);
		Assert.assertEquals(Arrays.asList(14, 17, 20), root);
	}

	/**
	 * The nodes of the tree of the generalized tic-tac-toe whose squares are those of the board, where a
	 * player wins by holding all the squares of one of the winning sets.
	 */
	private static long winningSetNodes(char[] board, char toMove, int[][] winning) {
		for (int[] set : winning) {
			char first = board[set[0]];
			boolean won = first != 0;
			for (int square : set)
				won &= board[square] == first;
			if (won)
				return 1;
		}
		long count = 1;
		for (int i = 0; i < board.length; i++)
			if (board[i] == 0) {
				board[i] = toMove;
				count += winningSetNodes(board, toMove == 'X' ? 'O' : 'X', winning);
				board[i] = 0;
			}
		return count;
	}

	private static long countNodes(KInARow g, String s) {
		long n = 1;
		for (int a : g.getActions(s))
			n += countNodes(g, g.getResult(s, a));
		return n;
	}

	private static double cutoffValue(KInARow g, String s, int depth, char player) {
		if (depth > 2 || g.isTerminal(s))
			return g.evaluation(s, player);
		boolean max = g.getPlayer(s) == player;
		double v = max ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
		for (int a : g.getActions(s)) {
			double c = cutoffValue(g, g.getResult(s, a), depth + 1, player);
			v = max ? Math.max(v, c) : Math.min(v, c);
		}
		return v;
	}

	// 5-Adversarial-Search/ex_11
	@Test
	public void testCh05Ex11() {
		Object[][] cases = { { 4, 4, 3, 'X', new int[][] { { 2, 2 }, { 1, 1 } }, new int[][] { { 2, 3 }, { 4, 4 } } },
				{ 5, 5, 4, 'O', new int[][] { { 3, 3 }, { 3, 4 }, { 2, 2 } }, new int[][] { { 1, 1 }, { 4, 4 } } } };
		for (Object[] c : cases) {
			for (boolean reversed : new boolean[] { false, true }) {
				KInARow g = new KInARow((Integer) c[0], (Integer) c[1], (Integer) c[2], reversed);
				char player = (Character) c[3];
				String s = g.state(player, (int[][]) c[4], (int[][]) c[5]);
				double root = Double.NEGATIVE_INFINITY;
				for (int a : g.getActions(s))
					root = Math.max(root, cutoffValue(g, g.getResult(s, a), 1, player));
				AlphaBetaCutoffSearch<String, Integer, Character> search = new AlphaBetaCutoffSearch<>(g, 2,
						(state, p) -> g.evaluation(state, p));
				Assert.assertEquals(root, cutoffValue(g, g.getResult(s, search.makeDecision(s)), 1, player), 0.0);
			}
		}
	}

	/** An explicit tree: kind 'L' leaf, 'C' chance, 'X' max, 'N' min. */
	private static class ChanceTree {
		final char kind;
		final double value;
		final List<ChanceTree> children;
		final List<Double> probabilities;

		ChanceTree(char kind, double value, List<ChanceTree> children, List<Double> probabilities) {
			this.kind = kind;
			this.value = value;
			this.children = children;
			this.probabilities = probabilities;
		}

		double expected() {
			switch (kind) {
			case 'L':
				return value;
			case 'C':
				double s = 0;
				for (int i = 0; i < children.size(); i++)
					s += probabilities.get(i) * children.get(i).expected();
				return s;
			default:
				double v = kind == 'X' ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
				for (ChanceTree c : children)
					v = kind == 'X' ? Math.max(v, c.expected()) : Math.min(v, c.expected());
				return v;
			}
		}
	}

	/** *-alpha-beta (Ballard's Star1), with the leaves bounded in [low, high]; leaves[0] counts the leaves seen. */
	private static double star1(ChanceTree node, double alpha, double beta, double low, double high, int[] leaves) {
		if (node.kind == 'L') {
			leaves[0]++;
			return node.value;
		}
		if (node.kind == 'X' || node.kind == 'N') {
			boolean max = node.kind == 'X';
			double v = max ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
			for (ChanceTree c : node.children) {
				v = max ? Math.max(v, star1(c, Math.max(alpha, v), beta, low, high, leaves))
						: Math.min(v, star1(c, alpha, Math.min(beta, v), low, high, leaves));
				if (max ? v >= beta : v <= alpha)
					break;
			}
			return v;
		}
		double a = 0;
		for (int i = 0; i < node.children.size(); i++) {
			double p = node.probabilities.get(i), r = 0;
			for (int j = i + 1; j < node.children.size(); j++)
				r += node.probabilities.get(j);
			double restHigh = r == 0 ? 0 : r * high, restLow = r == 0 ? 0 : r * low;
			double lo = (alpha - a - restHigh) / p, hi = (beta - a - restLow) / p;
			a += p * star1(node.children.get(i), Math.max(lo, low), Math.min(hi, high), low, high, leaves);
			if (a + restHigh <= alpha)
				return a + restHigh;
			if (a + restLow >= beta)
				return a + restLow;
		}
		return a;
	}

	private static ChanceTree chance(Random r, java.util.function.Supplier<ChanceTree> make) {
		double w1 = r.nextDouble() + 0.1, w2 = r.nextDouble() + 0.1;
		return new ChanceTree('C', 0, Arrays.asList(make.get(), make.get()), Arrays.asList(w1 / (w1 + w2), w2 / (w1 + w2)));
	}

	// 5-Adversarial-Search/ex_19
	@Test
	public void testCh05Ex19() {
		Random r = new Random(19);
		for (int t = 0; t < 20; t++) {
			List<ChanceTree> maxChildren = new ArrayList<>();
			for (int i = 0; i < 3; i++)
				maxChildren.add(chance(r, () -> {
					List<ChanceTree> minChildren = new ArrayList<>();
					for (int j = 0; j < 3; j++)
						minChildren.add(chance(r,
								() -> new ChanceTree('L', Math.round((r.nextDouble() * 2 - 1) * 100) / 100.0, null, null)));
					return new ChanceTree('N', 0, minChildren, null);
				}));
			ChanceTree tree = new ChanceTree('X', 0, maxChildren, null);
			int[] full = { 0 }, pruned = { 0 };
			double exact = star1(tree, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
					Double.POSITIVE_INFINITY, full);
			double bounded = star1(tree, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, -1, 1, pruned);
			Assert.assertEquals(tree.expected(), exact, 1e-12);
			Assert.assertEquals(exact, bounded, 1e-12);
			Assert.assertTrue(pruned[0] <= full[0]);
		}
		// the random trees of the community answer (MAX, chance, MIN, chance, MAX, with 2 or 3 moves at the
		// decision nodes, two even outcomes and integer leaves in [-2, 2]): the answer has 188 leaves pruned,
		// from a version that searched the children of a chance node with the full window, and with the
		// window of each child aima-python prunes 617 of the 1970 leaves of its 30 trees; with this
		// generator the trees differ, so only the pruning is asserted
		int pruned = 0;
		for (int t = 0; t < 30; t++) {
			ChanceTree tree = randomTree(r, "XCNCX");
			int[] all = { 0 }, seen = { 0 };
			star1(tree, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
					Double.POSITIVE_INFINITY, all);
			Assert.assertEquals(tree.expected(),
					star1(tree, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, -2, 2, seen), 1e-12);
			pruned += all[0] - seen[0];
		}
		Assert.assertTrue(pruned > 0);
	}

	/** A random tree whose levels have the given kinds, with integer leaves in [-2, 2]. */
	private static ChanceTree randomTree(Random r, String levels) {
		if (levels.isEmpty())
			return new ChanceTree('L', r.nextInt(5) - 2, null, null);
		String rest = levels.substring(1);
		if (levels.charAt(0) == 'C')
			return evenChance(randomTree(r, rest), randomTree(r, rest));
		List<ChanceTree> children = new ArrayList<>();
		for (int i = 2 + r.nextInt(2); i > 0; i--)
			children.add(randomTree(r, rest));
		return new ChanceTree(levels.charAt(0), 0, children, null);
	}
	// 5-Adversarial-Search/ex_2
	@Test
	public void testCh05Ex02() {
		// the 8-puzzle as a two-player game: the states reachable from the goal, at their
		// breadth-first distances
		java.util.Map<String, Integer> distance = new java.util.HashMap<>();
		java.util.ArrayDeque<String> frontier = new java.util.ArrayDeque<>();
		distance.put("123456780", 0);
		frontier.add("123456780");
		while (!frontier.isEmpty()) {
			String s = frontier.poll();
			for (String n : puzzleNeighbours(s))
				if (!distance.containsKey(n)) {
					distance.put(n, distance.get(s) + 1);
					frontier.add(n);
				}
		}
		Assert.assertEquals(181440, distance.size()); // as in the community answer
		Assert.assertEquals(32920473600L, (long) distance.size() * distance.size()); // as in the community answer
		boolean bipartite = true, twoReachesThree = true;
		for (java.util.Map.Entry<String, Integer> e : distance.entrySet()) {
			boolean three = false;
			for (String n : puzzleNeighbours(e.getKey())) {
				bipartite &= Math.abs(distance.get(n) - e.getValue()) == 1;
				three |= distance.get(n) == 3;
			}
			twoReachesThree &= e.getValue() != 2 || three;
		}
		Assert.assertTrue(bipartite); // as in the community answer
		Assert.assertTrue(twoReachesThree); // as in the community answer
	}

	/** The states of the 8-puzzle one move away, the blank written 0. */
	private static List<String> puzzleNeighbours(String s) {
		List<String> out = new ArrayList<>();
		int gap = s.indexOf('0');
		for (int n : new int[] { gap - 3, gap + 3, gap % 3 > 0 ? gap - 1 : -1, gap % 3 < 2 ? gap + 1 : -1 })
			if (n >= 0 && n < 9) {
				char[] c = s.toCharArray();
				c[gap] = c[n];
				c[n] = '0';
				out.add(new String(c));
			}
		return out;
	}

	/**
	 * A uniform game tree of branching b and depth m, with random leaf values, whose
	 * moves are listed best first for the player to move; the leaves evaluated are counted.
	 */
	private static class OrderedTree implements Game<List<Integer>, Integer, String> {
		final int b, m;
		int leaves = 0;
		final java.util.Map<List<Integer>, Double> value = new java.util.HashMap<>();
		final java.util.Map<List<Integer>, List<Integer>> order = new java.util.HashMap<>();

		OrderedTree(int b, int m, Random random) {
			this.b = b;
			this.m = m;
			build(new ArrayList<>(), random);
		}

		private double build(List<Integer> path, Random random) {
			if (path.size() == m) {
				value.put(path, random.nextDouble());
				return value.get(path);
			}
			double[] values = new double[b];
			List<Integer> moves = new ArrayList<>();
			for (int i = 0; i < b; i++) {
				List<Integer> child = new ArrayList<>(path);
				child.add(i);
				values[i] = build(child, random);
				moves.add(i);
			}
			boolean max = path.size() % 2 == 0;
			moves.sort((i, j) -> max ? Double.compare(values[j], values[i]) : Double.compare(values[i], values[j]));
			value.put(path, values[moves.get(0)]);
			order.put(path, moves);
			return values[moves.get(0)];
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
			return state.size() < m ? order.get(state) : Collections.emptyList();
		}

		@Override
		public List<Integer> getResult(List<Integer> state, Integer move) {
			List<Integer> child = new ArrayList<>(state);
			child.add(move);
			return child;
		}

		@Override
		public boolean isTerminal(List<Integer> state) {
			return state.size() == m;
		}

		@Override
		public double getUtility(List<Integer> state, String player) {
			leaves++;
			return player.equals("MAX") ? value.get(state) : -value.get(state);
		}
	}

	// 5-Adversarial-Search/ex_15
	@Test
	public void testCh05Ex15() {
		// as in the community answer: with perfect move ordering alpha-beta examines
		// b^ceil(m/2) + b^floor(m/2) - 1 leaves of a uniform tree of branching b and depth m
		int[][] sizes = { { 2, 3 }, { 3, 4 }, { 3, 5 }, { 4, 4 }, { 2, 8 } };
		for (int[] bm : sizes) {
			OrderedTree tree = new OrderedTree(bm[0], bm[1], new Random(bm[0] * 10 + bm[1]));
			Integer move = AlphaBetaSearch.createFor(tree).makeDecision(tree.getInitialState());
			Assert.assertEquals(tree.value.get(tree.getInitialState()), tree.value.get(Collections.singletonList(move)));
			Assert.assertEquals((int) (Math.pow(bm[0], (bm[1] + 1) / 2) + Math.pow(bm[0], bm[1] / 2) - 1), tree.leaves);
		}
	}

	// 5-Adversarial-Search/ex_16
	@Test
	public void testCh05Ex16() {
		// as in the community answer: 16-byte entries in 1 GB, the nodes searched in three
		// minutes, and the evaluations made in the time of a disk seek
		long entries = (1L << 30) / 16;
		Assert.assertEquals(1L << 26, entries);
		Assert.assertEquals(6.7, Math.round(entries / 1e7 * 10) / 10.0, 0.0);
		long nodes = 5_000_000L * 180;
		Assert.assertEquals(900_000_000L, nodes);
		Assert.assertEquals(13, Math.round((double) nodes / entries));
		Assert.assertEquals(5e4, 10e-3 * 5_000_000, 1e-6);
		Assert.assertEquals(500, Math.round(0.1e-3 * 5_000_000));
	}

	// 5-Adversarial-Search/ex_17
	@Test
	public void testCh05Ex17() {
		// as in the community answer: 16-byte entries in 2 GB, the nodes searched in three
		// minutes, and the evaluations made in the time of a disk seek
		long entries = (1L << 31) / 16;
		Assert.assertEquals(1L << 27, entries);
		Assert.assertEquals(1.34, Math.round(entries / 1e8 * 100) / 100.0, 0.0);
		long nodes = 10_000_000L * 180;
		Assert.assertEquals(1_800_000_000L, nodes);
		Assert.assertEquals(13, Math.round((double) nodes / entries));
		Assert.assertEquals(1e5, 10e-3 * 10_000_000, 1e-6);
		Assert.assertEquals(1000, Math.round(0.1e-3 * 10_000_000));
	}
}

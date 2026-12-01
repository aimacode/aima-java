package aima.test.core.unit.exercises;

import aima.core.agent.Action;
import aima.core.environment.eightpuzzle.EightPuzzleBoard;
import aima.core.environment.eightpuzzle.EightPuzzleFunctions;
import aima.core.environment.grid.GridDirection;
import aima.core.environment.grid.GridProblem;
import aima.core.environment.map.Map;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import aima.core.environment.map.SimplifiedRoadMapOfRomania;
import aima.core.environment.pour.PourAction;
import aima.core.environment.pour.PourProblem;
import aima.core.search.framework.Node;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.framework.qsearch.TreeSearch;
import aima.core.search.informed.AStarSearch;
import aima.core.search.informed.BestFirstSearch;
import aima.core.search.informed.EvaluationFunction;
import aima.core.search.informed.GreedyBestFirstSearch;
import aima.core.search.informed.RecursiveBestFirstSearch;
import aima.core.search.uninformed.BreadthFirstSearch;
import aima.core.search.uninformed.DepthFirstSearch;
import aima.core.search.uninformed.DepthLimitedSearch;
import aima.core.search.uninformed.IterativeDeepeningSearch;
import aima.core.search.uninformed.UniformCostSearch;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Tests for the exercises of chapter 3 (Solving Problems by Searching).
 */
public class Exercises03Test {

	private static final double EPS = 1e-9;

	// ---- helpers ----

	private static <S, A> double cost(Problem<S, A> p, List<A> actions) {
		S s = p.getInitialState();
		double c = 0;
		for (A a : actions) {
			S next = p.getResult(s, a);
			c += p.getStepCosts(s, a, next);
			s = next;
		}
		Assert.assertTrue("plan must reach a goal", p.testGoal(s));
		return c;
	}

	private static <S, A> double solve(Problem<S, A> p, SearchForActions<S, A> search) {
		Optional<List<A>> actions = search.findActions(p);
		Assert.assertTrue(actions.isPresent());
		return cost(p, actions.get());
	}

	private static Problem<String, MoveToAction> romania(String from, String to) {
		Map map = new SimplifiedRoadMapOfRomania();
		return new GeneralProblem<>(from, MapFunctions.createActionsFunction(map),
				MapFunctions.createResultFunction(), Predicate.isEqual(to),
				MapFunctions.createDistanceStepCostFunction(map));
	}

	private static Problem<EightPuzzleBoard, Action> eightPuzzle(EightPuzzleBoard board) {
		return new GeneralProblem<>(board, EightPuzzleFunctions::getActions, EightPuzzleFunctions::getResult,
				Predicate.isEqual(EightPuzzleFunctions.GOAL_STATE));
	}

	/** A board reached from the goal by a seeded random walk, hence solvable. */
	private static EightPuzzleBoard scrambled(long seed, int moves) {
		Random r = new Random(seed);
		EightPuzzleBoard b = EightPuzzleFunctions.GOAL_STATE;
		for (int i = 0; i < moves; i++) {
			List<Action> acts = EightPuzzleFunctions.getActions(b);
			b = EightPuzzleFunctions.getResult(b, acts.get(r.nextInt(acts.size())));
		}
		return b;
	}

	private static String key(int[] tiles) {
		StringBuilder sb = new StringBuilder();
		for (int t : tiles)
			sb.append(t);
		return sb.toString();
	}

	private static java.util.Map<String, Integer> goalDistances;

	/** Breadth-first distances from the goal over all reachable 8-puzzle states. */
	private static synchronized java.util.Map<String, Integer> goalDistances() {
		if (goalDistances == null) {
			java.util.Map<String, Integer> dist = new HashMap<>();
			ArrayDeque<String> queue = new ArrayDeque<>();
			String goal = key(EightPuzzleFunctions.GOAL_STATE.getState());
			dist.put(goal, 0);
			queue.add(goal);
			int[][] nbrs = new int[9][];
			for (int i = 0; i < 9; i++) {
				List<Integer> l = new ArrayList<>();
				if (i % 3 > 0) l.add(i - 1);
				if (i % 3 < 2) l.add(i + 1);
				if (i >= 3) l.add(i - 3);
				if (i < 6) l.add(i + 3);
				nbrs[i] = l.stream().mapToInt(Integer::intValue).toArray();
			}
			while (!queue.isEmpty()) {
				String s = queue.poll();
				int gap = s.indexOf('0');
				for (int n : nbrs[gap]) {
					char[] c = s.toCharArray();
					c[gap] = c[n];
					c[n] = '0';
					String t = new String(c);
					if (!dist.containsKey(t)) {
						dist.put(t, dist.get(s) + 1);
						queue.add(t);
					}
				}
			}
			goalDistances = dist;
		}
		return goalDistances;
	}

	private static double manhattan(EightPuzzleBoard b) {
		return EightPuzzleFunctions.getManhattanDistance(new Node<>(b));
	}

	// ---- exercises ----

	// 3-Solving-Problems-By-Searching/ex_6
	@Test
	public void testCh03Ex06() {
		java.util.Map<String, Integer> dist = goalDistances();
		Assert.assertEquals(362880 / 2, dist.size());
		// the parity test agrees with reachability on every permutation
		int[] perm = { 0, 1, 2, 3, 4, 5, 6, 7, 8 };
		int checked = 0;
		do {
			boolean reachable = dist.containsKey(key(perm));
			Assert.assertEquals(reachable, EightPuzzleFunctions.isSolvable(new EightPuzzleBoard(perm.clone())));
			checked++;
		} while (nextPermutation(perm));
		Assert.assertEquals(362880, checked);
	}

	private static boolean nextPermutation(int[] a) {
		int i = a.length - 2;
		while (i >= 0 && a[i] >= a[i + 1])
			i--;
		if (i < 0)
			return false;
		int j = a.length - 1;
		while (a[j] <= a[i])
			j--;
		int t = a[i]; a[i] = a[j]; a[j] = t;
		for (int l = i + 1, r = a.length - 1; l < r; l++, r--) {
			t = a[l]; a[l] = a[r]; a[r] = t;
		}
		return true;
	}

	/** States are integers, state k has successors 2k (Left) and 2k+1 (Right). */
	private static Problem<Integer, String> binaryProblem(int goal) {
		return new GeneralProblem<>(1, s -> Arrays.asList("Left", "Right"),
				(s, a) -> a.equals("Left") ? 2 * s : 2 * s + 1, Predicate.isEqual(goal));
	}

	// 3-Solving-Problems-By-Searching/ex_18
	@Test
	public void testCh03Ex18() {
		List<String> expected = Arrays.asList("Left", "Right", "Right"); // 1-2-5-11
		BreadthFirstSearch<Integer, String> bfs = new BreadthFirstSearch<>(new TreeSearch<>());
		List<Integer> visited = new ArrayList<>();
		bfs.addNodeListener(n -> visited.add(n.getState()));
		Assert.assertEquals(Optional.of(expected), bfs.findActions(binaryProblem(11)));
		// breadth-first expands the states in level order 1, 2, 3, ...
		for (int i = 0; i < visited.size(); i++)
			Assert.assertEquals(Integer.valueOf(i + 1), visited.get(i));
		Assert.assertEquals(Optional.of(expected),
				new DepthLimitedSearch<Integer, String>(3).findActions(binaryProblem(11)));
		Assert.assertEquals(Optional.of(expected),
				new IterativeDeepeningSearch<Integer, String>().findActions(binaryProblem(11)));
		// with limit 2 the goal at depth 3 is cut off
		DepthLimitedSearch<Integer, String> dls2 = new DepthLimitedSearch<>(2);
		Assert.assertTrue(dls2.isCutoffResult(dls2.findNode(binaryProblem(11))));
		// the path is read off the binary digits of the goal: no search needed
		StringBuilder bits = new StringBuilder(Integer.toBinaryString(11).substring(1));
		List<String> fromBits = new ArrayList<>();
		for (char c : bits.toString().toCharArray())
			fromBits.add(c == '0' ? "Left" : "Right");
		Assert.assertEquals(expected, fromBits);
	}

	// 3-Solving-Problems-By-Searching/ex_26
	@Test
	public void testCh03Ex26() {
		for (long seed = 1; seed <= 6; seed++) {
			EightPuzzleBoard board = scrambled(seed, 30);
			double astar = solve(eightPuzzle(board),
					new AStarSearch<>(new GraphSearch<>(), EightPuzzleFunctions::getManhattanDistance));
			double rbfs = solve(eightPuzzle(board), new RecursiveBestFirstSearch<>(
					AStarSearch.createEvalFn(EightPuzzleFunctions::getManhattanDistance), true));
			Assert.assertEquals(astar, rbfs, EPS);
			Assert.assertEquals(goalDistances().get(key(board.getState())).doubleValue(), astar, EPS);
		}
	}

	// 3-Solving-Problems-By-Searching/ex_27
	@Test
	public void testCh03Ex27() {
		Map map = new SimplifiedRoadMapOfRomania();
		ToDoubleFunction<Node<String, MoveToAction>> h = MapFunctions
				.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, map);
		AStarSearch<String, MoveToAction> astar = new AStarSearch<>(new GraphSearch<>(), h);
		List<Double> fs = new ArrayList<>();
		astar.addNodeListener(n -> fs.add(n.getPathCost() + h.applyAsDouble(n)));
		Problem<String, MoveToAction> p = romania(SimplifiedRoadMapOfRomania.LUGOJ,
				SimplifiedRoadMapOfRomania.BUCHAREST);
		double c = solve(p, astar);
		Assert.assertEquals(solve(p, new UniformCostSearch<>()), c, EPS);
		Assert.assertEquals(504.0, c, EPS); // Lugoj-Mehadia-Dobreta-Craiova-Pitesti-Bucharest
		for (int i = 1; i < fs.size(); i++)
			Assert.assertTrue(fs.get(i) >= fs.get(i - 1) - EPS);
	}

	// 3-Solving-Problems-By-Searching/ex_29
	@Test
	public void testCh03Ex29() {
		// S->A (1), A->B (1), S->B (3), B->G (3); h(A) = 4 is admissible but h(A) > c(A,B) + h(B)
		java.util.Map<String, java.util.Map<String, Double>> g = new HashMap<>();
		g.put("S", new HashMap<>());
		g.put("A", new HashMap<>());
		g.put("B", new HashMap<>());
		g.put("G", new HashMap<>());
		g.get("S").put("A", 1.0);
		g.get("A").put("B", 1.0);
		g.get("S").put("B", 3.0);
		g.get("B").put("G", 3.0);
		java.util.Map<String, Double> h = new HashMap<>();
		h.put("S", 0.0);
		h.put("A", 4.0);
		h.put("B", 0.0);
		h.put("G", 0.0);
		Problem<String, String> p = new GeneralProblem<>("S", s -> new ArrayList<>(g.get(s).keySet()), (s, a) -> a,
				Predicate.isEqual("G"), (s, a, t) -> g.get(s).get(a));
		double ucs = solve(p, new UniformCostSearch<>());
		Assert.assertEquals(5.0, ucs, EPS);
		// h is admissible: it never exceeds the true cost to G
		Assert.assertTrue(h.get("A") <= 4.0 && h.get("B") <= 3.0 && h.get("S") <= 5.0);
		// ... but inconsistent on the edge A->B
		Assert.assertTrue(h.get("A") > g.get("A").get("B") + h.get("B"));
		double astarGraph = solve(p, new AStarSearch<>(new GraphSearch<>(), n -> h.get(n.getState())));
		Assert.assertTrue(astarGraph > ucs);
		// tree search stays optimal with an admissible heuristic
		Assert.assertEquals(ucs, solve(p, new AStarSearch<>(new TreeSearch<>(), n -> h.get(n.getState()))), EPS);
	}

	// 3-Solving-Problems-By-Searching/ex_32
	@Test
	public void testCh03Ex32() {
		XYLocation start = new XYLocation(20, 20);
		XYLocation goal = new XYLocation(26, 15);
		GridProblem p = new GridProblem(start, goal, 41, 41, Collections.emptyList());
		AStarSearch<XYLocation, GridDirection> astar = new AStarSearch<>(new GraphSearch<>(), p::h);
		List<XYLocation> expanded = new ArrayList<>();
		astar.addNodeListener(n -> expanded.add(n.getState()));
		double c = solve(p, astar);
		Assert.assertEquals(11.0, c, EPS);
		Assert.assertEquals(c, solve(p, new BreadthFirstSearch<>()), EPS);
		for (XYLocation l : expanded) {
			Assert.assertTrue(l.getX() >= 20 && l.getX() <= 26);
			Assert.assertTrue(l.getY() >= 15 && l.getY() <= 20);
		}
	}

	// 3-Solving-Problems-By-Searching/ex_35
	@Test
	public void testCh03Ex35() {
		Map map = new SimplifiedRoadMapOfRomania();
		String iasi = SimplifiedRoadMapOfRomania.IASI, fagaras = SimplifiedRoadMapOfRomania.FAGARAS;
		for (String[] dir : new String[][] { { iasi, fagaras }, { fagaras, iasi } }) {
			Problem<String, MoveToAction> p = romania(dir[0], dir[1]);
			double greedy = solve(p, new GreedyBestFirstSearch<>(new GraphSearch<>(),
					MapFunctions.createSLDHeuristicFunction(dir[1], map)));
			double ucs = solve(p, new UniformCostSearch<>());
			Assert.assertTrue(greedy >= ucs - EPS);
		}
		// from Fagaras the greedy tree search reaches Iasi
		Assert.assertTrue(new GreedyBestFirstSearch<>(new TreeSearch<>(),
				MapFunctions.createSLDHeuristicFunction(iasi, map)).findActions(romania(fagaras, iasi)).isPresent());
		// greedy tree search from Iasi to Fagaras is trapped between Iasi and Neamt
		GreedyBestFirstSearch<String, MoveToAction> tree = new GreedyBestFirstSearch<>(new TreeSearch<>(),
				MapFunctions.createSLDHeuristicFunction(fagaras, map));
		List<String> expanded = new ArrayList<>();
		tree.addNodeListener(n -> {
			expanded.add(n.getState());
			if (expanded.size() > 20)
				throw new IllegalStateException("loop");
		});
		try {
			tree.findActions(romania(iasi, fagaras));
			Assert.fail("greedy tree search should loop");
		} catch (IllegalStateException e) {
			Assert.assertEquals(new HashSet<>(Arrays.asList(iasi, SimplifiedRoadMapOfRomania.NEAMT)),
					new HashSet<>(expanded));
		}
	}

	// 3-Solving-Problems-By-Searching/ex_36
	@Test
	public void testCh03Ex36() {
		java.util.Map<String, Integer> dist = goalDistances();
		// the largest overestimate of 2*Manhattan over the true cost, over all states
		double maxOver = 0;
		for (java.util.Map.Entry<String, Integer> e : dist.entrySet()) {
			int[] tiles = new int[9];
			for (int i = 0; i < 9; i++)
				tiles[i] = e.getKey().charAt(i) - '0';
			maxOver = Math.max(maxOver, 2 * manhattan(new EightPuzzleBoard(tiles)) - e.getValue());
		}
		boolean suboptimal = false;
		for (long seed = 1; seed <= 40; seed++) {
			EightPuzzleBoard board = scrambled(seed, 40);
			double opt = dist.get(key(board.getState()));
			double c = solve(eightPuzzle(board),
					new AStarSearch<>(new GraphSearch<>(), n -> 2 * EightPuzzleFunctions.getManhattanDistance(n)));
			Assert.assertTrue(c >= opt);
			Assert.assertTrue(c <= opt + maxOver);
			suboptimal |= c > opt;
		}
		Assert.assertTrue(suboptimal);
	}

	// 3-Solving-Problems-By-Searching/ex_37
	@Test
	public void testCh03Ex37() {
		Map map = new SimplifiedRoadMapOfRomania();
		String goal = SimplifiedRoadMapOfRomania.BUCHAREST;
		for (String city : map.getLocations()) {
			double hc = MapFunctions.getSLD(city, goal, map);
			// consistency on every edge
			for (String next : map.getPossibleNextLocations(city))
				Assert.assertTrue(hc <= map.getDistance(city, next) + MapFunctions.getSLD(next, goal, map) + EPS);
			// admissibility against the true distance
			Assert.assertTrue(hc <= solve(romania(city, goal), new UniformCostSearch<>()) + EPS);
		}
		// an admissible but inconsistent h: zero everywhere except Pitesti, set to its true distance (101)
		String pitesti = SimplifiedRoadMapOfRomania.PITESTI, rv = SimplifiedRoadMapOfRomania.RIMNICU_VILCEA;
		ToDoubleFunction<String> h2 = c -> c.equals(pitesti) ? 101.0 : 0.0;
		for (String city : map.getLocations())
			Assert.assertTrue(h2.applyAsDouble(city) <= solve(romania(city, goal), new UniformCostSearch<>()) + EPS);
		Assert.assertTrue(h2.applyAsDouble(pitesti) > map.getDistance(pitesti, rv) + h2.applyAsDouble(rv));
	}

	// ---- partial exercises ----

	// 3-Solving-Problems-By-Searching/ex_8
	@Test
	public void testCh03Ex08() {
		PourProblem p = new PourProblem(new int[] { 0, 0, 0 }, new int[] { 12, 8, 3 }, Collections.singleton(1));
		Optional<List<PourAction>> actions = new BreadthFirstSearch<List<Integer>, PourAction>().findActions(p);
		Assert.assertTrue(actions.isPresent());
		List<Integer> s = p.getInitialState();
		for (PourAction a : actions.get())
			s = p.getResult(s, a);
		Assert.assertTrue(s.contains(1));
	}

	/** Missionaries and cannibals: state (m, c, boat) on the starting bank. */
	private static Problem<List<Integer>, List<Integer>> missionaries() {
		List<List<Integer>> loads = Arrays.asList(Arrays.asList(1, 0), Arrays.asList(2, 0), Arrays.asList(0, 1),
				Arrays.asList(0, 2), Arrays.asList(1, 1));
		return new GeneralProblem<>(Arrays.asList(3, 3, 1), s -> {
			List<List<Integer>> acts = new ArrayList<>();
			for (List<Integer> l : loads)
				if (isSafe(apply(s, l)))
					acts.add(l);
			return acts;
		}, Exercises03Test::apply, Predicate.isEqual(Arrays.asList(0, 0, 0)));
	}

	private static List<Integer> apply(List<Integer> s, List<Integer> load) {
		int sign = s.get(2) == 1 ? -1 : 1;
		return Arrays.asList(s.get(0) + sign * load.get(0), s.get(1) + sign * load.get(1), 1 - s.get(2));
	}

	private static boolean isSafe(List<Integer> s) {
		int m = s.get(0), c = s.get(1);
		if (m < 0 || c < 0 || m > 3 || c > 3)
			return false;
		return (m == 0 || m >= c) && (3 - m == 0 || 3 - m >= 3 - c);
	}

	// 3-Solving-Problems-By-Searching/ex_11
	@Test
	public void testCh03Ex11() {
		Problem<List<Integer>, List<Integer>> p = missionaries();
		Optional<List<List<Integer>>> actions = new BreadthFirstSearch<List<Integer>, List<Integer>>()
				.findActions(p);
		Assert.assertTrue(actions.isPresent());
		Assert.assertEquals(11, actions.get().size());
		List<Integer> s = p.getInitialState();
		for (List<Integer> a : actions.get()) {
			s = p.getResult(s, a);
			Assert.assertTrue(isSafe(s));
		}
		Assert.assertEquals(11.0, solve(p, new UniformCostSearch<>()), EPS);
	}

	// 3-Solving-Problems-By-Searching/ex_17
	@Test
	public void testCh03Ex17() {
		for (long seed = 1; seed <= 4; seed++) {
			EightPuzzleBoard board = scrambled(seed, 16);
			double withH = solve(eightPuzzle(board),
					new AStarSearch<>(new GraphSearch<>(), EightPuzzleFunctions::getManhattanDistance));
			double withZero = solve(eightPuzzle(board), new AStarSearch<>(new GraphSearch<>(), n -> 0.0));
			Assert.assertEquals(withZero, withH, EPS);
		}
		// depth-first (which tries Right first) reaches 15 = 1-3-7-15 expanding fewer nodes than A*
		Problem<Integer, String> p = binaryProblem(15);
		DepthFirstSearch<Integer, String> dfs = new DepthFirstSearch<>(new TreeSearch<>());
		int[] dfsCount = { 0 };
		dfs.addNodeListener(n -> dfsCount[0]++);
		Assert.assertTrue(dfs.findActions(p).isPresent());
		AStarSearch<Integer, String> astar = new AStarSearch<>(new TreeSearch<>(), n -> 0.0);
		int[] astarCount = { 0 };
		astar.addNodeListener(n -> astarCount[0]++);
		Assert.assertTrue(astar.findActions(p).isPresent());
		Assert.assertTrue(dfsCount[0] < astarCount[0]);
	}

	// 3-Solving-Problems-By-Searching/ex_21
	@Test
	public void testCh03Ex21() {
		Problem<String, MoveToAction> p = romania(SimplifiedRoadMapOfRomania.ARAD,
				SimplifiedRoadMapOfRomania.BUCHAREST);
		Assert.assertEquals(solve(p, new UniformCostSearch<>()), iterativeLengthening(p), EPS);
		EightPuzzleBoard board = scrambled(3, 10);
		Assert.assertEquals(goalDistances().get(key(board.getState())).doubleValue(),
				iterativeLengthening(eightPuzzle(board)), EPS);
	}

	/**
	 * Iterative lengthening: depth-first search bounded by path cost, where the
	 * next bound is the smallest cost that exceeded the current one.
	 */
	private static <S, A> double iterativeLengthening(Problem<S, A> p) {
		double limit = 0;
		while (true) {
			double[] next = { Double.POSITIVE_INFINITY };
			Double found = costLimited(p, p.getInitialState(), 0, limit, next, new HashSet<>());
			if (found != null)
				return found;
			Assert.assertTrue(next[0] < Double.POSITIVE_INFINITY);
			limit = next[0];
		}
	}

	private static <S, A> Double costLimited(Problem<S, A> p, S s, double g, double limit, double[] next,
			Set<S> path) {
		if (g > limit + EPS) {
			next[0] = Math.min(next[0], g);
			return null;
		}
		if (p.testGoal(s))
			return g;
		path.add(s);
		Double best = null;
		for (A a : p.getActions(s)) {
			S t = p.getResult(s, a);
			if (path.contains(t))
				continue;
			Double r = costLimited(p, t, g + p.getStepCosts(s, a, t), limit, next, path);
			if (r != null && (best == null || r < best))
				best = r;
		}
		path.remove(s);
		return best;
	}

	// 3-Solving-Problems-By-Searching/ex_22
	@Test
	public void testCh03Ex22() {
		int n = 30;
		Problem<Integer, String> chain = new GeneralProblem<>(0,
				s -> s < n ? Collections.singletonList("next") : Collections.emptyList(), (s, a) -> s + 1,
				Predicate.isEqual(n));
		IterativeDeepeningSearch<Integer, String> ids = new IterativeDeepeningSearch<>();
		int[] idsCount = { 0 };
		ids.addNodeListener(x -> idsCount[0]++);
		Assert.assertEquals(n, ids.findActions(chain).get().size());
		DepthFirstSearch<Integer, String> dfs = new DepthFirstSearch<>(new TreeSearch<>());
		int[] dfsCount = { 0 };
		dfs.addNodeListener(x -> dfsCount[0]++);
		Assert.assertEquals(n, dfs.findActions(chain).get().size());
		Assert.assertEquals(n, dfsCount[0]); // linear
		Assert.assertTrue(idsCount[0] >= n * (n + 1) / 2 - n); // quadratic
	}

	// 3-Solving-Problems-By-Searching/ex_31
	@Test
	public void testCh03Ex31() {
		Map map = new SimplifiedRoadMapOfRomania();
		String goal = SimplifiedRoadMapOfRomania.BUCHAREST;
		Problem<String, MoveToAction> p = romania(SimplifiedRoadMapOfRomania.ARAD, goal);
		ToDoubleFunction<Node<String, MoveToAction>> h = MapFunctions.createSLDHeuristicFunction(goal, map);
		double ucs = solve(p, new UniformCostSearch<>());
		double astar = solve(p, new AStarSearch<>(new GraphSearch<>(), h));
		Assert.assertEquals(ucs, solve(p, new BestFirstSearch<>(new GraphSearch<>(), weighted(0, h))), EPS);
		Assert.assertEquals(astar, solve(p, new BestFirstSearch<>(new GraphSearch<>(), weighted(1, h))), EPS);
		// w = 2 is greedy best-first search
		Assert.assertEquals(
				solve(p, new GreedyBestFirstSearch<>(new GraphSearch<>(), h)),
				solve(p, new BestFirstSearch<>(new GraphSearch<>(), weighted(2, h))), EPS);
	}

	private static <S, A> EvaluationFunction<S, A> weighted(double w, ToDoubleFunction<Node<S, A>> h) {
		return new EvaluationFunction<S, A>(h) {
			@Override
			public double applyAsDouble(Node<S, A> n) {
				return (2 - w) * n.getPathCost() + w * h.applyAsDouble(n);
			}
		};
	}

	private static final int[][] KNIGHT = { { 1, 2 }, { 2, 1 }, { -1, 2 }, { -2, 1 }, { 1, -2 }, { 2, -1 },
			{ -1, -2 }, { -2, -1 } };

	// 3-Solving-Problems-By-Searching/ex_34
	@Test
	public void testCh03Ex34() {
		int size = 6;
		// state: positions of two knights (x1, y1, x2, y2); one knight moves per step
		List<Integer> start = Arrays.asList(0, 0, 5, 5);
		List<Integer> goal = Arrays.asList(5, 0, 0, 5);
		Problem<List<Integer>, List<Integer>> p = new GeneralProblem<>(start, s -> {
			List<List<Integer>> acts = new ArrayList<>();
			for (int k = 0; k < 2; k++)
				for (int[] m : KNIGHT) {
					int x = s.get(2 * k) + m[0], y = s.get(2 * k + 1) + m[1];
					boolean other = x == s.get(2 - 2 * k) && y == s.get(3 - 2 * k);
					if (x >= 0 && y >= 0 && x < size && y < size && !other)
						acts.add(Arrays.asList(k, m[0], m[1]));
				}
			return acts;
		}, (s, a) -> {
			List<Integer> t = new ArrayList<>(s);
			t.set(2 * a.get(0), s.get(2 * a.get(0)) + a.get(1));
			t.set(2 * a.get(0) + 1, s.get(2 * a.get(0) + 1) + a.get(2));
			return t;
		}, Predicate.isEqual(goal));
		java.util.Map<List<Integer>, Integer> single = knightDistances(size);
		ToDoubleFunction<Node<List<Integer>, List<Integer>>> hMax = n -> Math.max(
				single.get(Arrays.asList(n.getState().get(0), n.getState().get(1), goal.get(0), goal.get(1))),
				single.get(Arrays.asList(n.getState().get(2), n.getState().get(3), goal.get(2), goal.get(3))));
		double bfs = solve(p, new BreadthFirstSearch<>());
		Assert.assertEquals(bfs, solve(p, new AStarSearch<>(new GraphSearch<>(), hMax)), EPS);
	}

	/** Single-knight distances on the board, keyed by (x, y, gx, gy). */
	private static java.util.Map<List<Integer>, Integer> knightDistances(int size) {
		java.util.Map<List<Integer>, Integer> d = new HashMap<>();
		for (int gx = 0; gx < size; gx++)
			for (int gy = 0; gy < size; gy++) {
				ArrayDeque<int[]> q = new ArrayDeque<>();
				d.put(Arrays.asList(gx, gy, gx, gy), 0);
				q.add(new int[] { gx, gy });
				while (!q.isEmpty()) {
					int[] c = q.poll();
					for (int[] m : KNIGHT) {
						int x = c[0] + m[0], y = c[1] + m[1];
						List<Integer> k = Arrays.asList(x, y, gx, gy);
						if (x >= 0 && y >= 0 && x < size && y < size && !d.containsKey(k)) {
							d.put(k, d.get(Arrays.asList(c[0], c[1], gx, gy)) + 1);
							q.add(new int[] { x, y });
						}
					}
				}
			}
		return d;
	}

	/** Gaschnig's heuristic: moves to sort the tiles when any tile may swap with the blank. */
	private static int gaschnig(int[] tiles) {
		int[] t = tiles.clone();
		int[] goal = EightPuzzleFunctions.GOAL_STATE.getState();
		int moves = 0;
		while (true) {
			int blank = indexOf(t, 0);
			if (goal[blank] != 0) {
				// move the tile that belongs at the blank's position
				int wanted = goal[blank];
				int at = indexOf(t, wanted);
				t[blank] = wanted;
				t[at] = 0;
				moves++;
			} else {
				int misplaced = -1;
				for (int i = 0; i < 9; i++)
					if (t[i] != goal[i]) {
						misplaced = i;
						break;
					}
				if (misplaced < 0)
					return moves;
				t[blank] = t[misplaced];
				t[misplaced] = 0;
				moves++;
			}
		}
	}

	private static int indexOf(int[] a, int v) {
		for (int i = 0; i < a.length; i++)
			if (a[i] == v)
				return i;
		return -1;
	}

	// 3-Solving-Problems-By-Searching/ex_39
	@Test
	public void testCh03Ex39() {
		java.util.Map<String, Integer> dist = goalDistances();
		for (long seed = 1; seed <= 50; seed++) {
			EightPuzzleBoard b = scrambled(seed, 25);
			int misplaced = EightPuzzleFunctions.getNumberOfMisplacedTiles(new Node<>(b));
			int g = gaschnig(b.getState());
			Assert.assertTrue(misplaced <= g);
			Assert.assertTrue(g <= dist.get(key(b.getState())));
		}
	}

	// 3-Solving-Problems-By-Searching/ex_40
	@Test
	public void testCh03Ex40() {
		for (long seed = 1; seed <= 5; seed++) {
			EightPuzzleBoard board = scrambled(seed, 30);
			AStarSearch<EightPuzzleBoard, Action> manhattan = new AStarSearch<>(new GraphSearch<>(),
					EightPuzzleFunctions::getManhattanDistance);
			AStarSearch<EightPuzzleBoard, Action> misplaced = new AStarSearch<>(new GraphSearch<>(),
					EightPuzzleFunctions::getNumberOfMisplacedTiles);
			AStarSearch<EightPuzzleBoard, Action> gasch = new AStarSearch<>(new GraphSearch<>(),
					n -> gaschnig(n.getState().getState()));
			double opt = goalDistances().get(key(board.getState()));
			Assert.assertEquals(opt, solve(eightPuzzle(board), manhattan), EPS);
			Assert.assertEquals(opt, solve(eightPuzzle(board), misplaced), EPS);
			Assert.assertEquals(opt, solve(eightPuzzle(board), gasch), EPS);
			// the dominating heuristic never expands more nodes
			Assert.assertTrue(manhattan.getMetrics().getInt("nodesExpanded")
					<= misplaced.getMetrics().getInt("nodesExpanded"));
		}
	}
}

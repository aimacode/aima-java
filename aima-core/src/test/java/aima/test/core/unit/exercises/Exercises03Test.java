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
import aima.core.environment.tsp.TravelingSalesmanProblem;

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
		if (goalDistances == null)
			goalDistances = distancesFrom(key(EightPuzzleFunctions.GOAL_STATE.getState()));
		return goalDistances;
	}

	/** Breadth-first distances from the given state over all the states it reaches. */
	private static java.util.Map<String, Integer> distancesFrom(String goal) {
		{
			java.util.Map<String, Integer> dist = new HashMap<>();
			ArrayDeque<String> queue = new ArrayDeque<>();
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
			return dist;
		}
	}

	/**
	 * A state of aima-python, whose goal is 1 2 3 4 5 6 7 8 with the blank last, as a
	 * state of this library, whose goal has the blank first: the board turned by 180
	 * degrees, with each tile t renamed 9 - t, which keeps the moves and the distances.
	 */
	private static EightPuzzleBoard fromPython(int... python) {
		int[] tiles = new int[9];
		for (int i = 0; i < 9; i++)
			tiles[i] = python[8 - i] == 0 ? 0 : 9 - python[8 - i];
		return new EightPuzzleBoard(tiles);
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
		// as in the community answer: the order of expansion, where the goal
		// Bucharest is the next node taken from the frontier
		List<String> expanded = new ArrayList<>();
		AStarSearch<String, MoveToAction> recording = new AStarSearch<>(new GraphSearch<>(), h);
		recording.addNodeListener(n -> expanded.add(n.getState()));
		solve(p, recording);
		Assert.assertEquals(Arrays.asList(SimplifiedRoadMapOfRomania.LUGOJ, SimplifiedRoadMapOfRomania.MEHADIA,
				SimplifiedRoadMapOfRomania.DOBRETA, SimplifiedRoadMapOfRomania.CRAIOVA,
				SimplifiedRoadMapOfRomania.TIMISOARA, SimplifiedRoadMapOfRomania.PITESTI), expanded);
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
		// the graph of the community answer: S->A (1), S->B (1), A->C (1), B->C (3), C->G
		// (10), with h(A) = 11 admissible but inconsistent on A->C
		java.util.Map<String, java.util.Map<String, Double>> g2 = new HashMap<>();
		for (String v : new String[] { "S", "A", "B", "C", "G" })
			g2.put(v, new java.util.LinkedHashMap<>());
		g2.get("S").put("A", 1.0);
		g2.get("S").put("B", 1.0);
		g2.get("A").put("C", 1.0);
		g2.get("B").put("C", 3.0);
		g2.get("C").put("G", 10.0);
		Problem<String, String> p2 = new GeneralProblem<>("S", st -> new ArrayList<>(g2.get(st).keySet()),
				(st, a) -> a, Predicate.isEqual("G"), (st, a, t) -> g2.get(st).get(a));
		AStarSearch<String, String> astar2 = new AStarSearch<>(new GraphSearch<>(),
				n -> n.getState().equals("A") ? 11.0 : 0.0);
		List<String> plan2 = astar2.findActions(p2).get();
		// as in the community answer
		Assert.assertEquals(12.0, solve(p2, new UniformCostSearch<>()), EPS);
		Assert.assertEquals(14.0, cost(p2, plan2), EPS);
		Assert.assertEquals(Arrays.asList("S", "B", "C", "G"), pathStates(p2, plan2));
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
			// as in the community answer: graph search still finds the optimal 530
			Assert.assertEquals(530.0, greedy, EPS);
			Assert.assertEquals(530.0, ucs, EPS);
		}
		// and between Arad and Bucharest greedy search is misled in both directions
		String arad = SimplifiedRoadMapOfRomania.ARAD, bucharest = SimplifiedRoadMapOfRomania.BUCHAREST;
		for (String[] dir : new String[][] { { arad, bucharest }, { bucharest, arad } }) {
			Assert.assertEquals(450.0, solve(romania(dir[0], dir[1]), new GreedyBestFirstSearch<>(new GraphSearch<>(),
					MapFunctions.createSLDHeuristicFunction(dir[1], map))), EPS);
			Assert.assertEquals(418.0, solve(romania(dir[0], dir[1]), new UniformCostSearch<>()), EPS);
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
		// as in the community answer: Manhattan 12, optimal 16, and 18 with twice the Manhattan distance
		EightPuzzleBoard board = fromPython(4, 3, 0, 5, 2, 8, 7, 6, 1);
		Assert.assertEquals(12.0, manhattan(board), EPS);
		Assert.assertEquals(16, (int) dist.get(key(board.getState())));
		Assert.assertEquals(18.0, solve(eightPuzzle(board),
				new AStarSearch<>(new GraphSearch<>(), n -> 2 * EightPuzzleFunctions.getManhattanDistance(n))), EPS);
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
		// 468 states and a 3-action solution, as in the community answer
		Assert.assertTrue(reachable(p).size() <= 13 * 9 * 4);
		Assert.assertEquals(468, 13 * 9 * 4);
		Assert.assertEquals(Arrays.asList(Arrays.asList(0, 0, 0), Arrays.asList(12, 0, 0), Arrays.asList(4, 8, 0),
				Arrays.asList(1, 8, 3)), pathStates(p, actions.get()));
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
		// as in the community answer: 20 safe states, 16 reachable, and this optimal path
		int safe = 0;
		for (int m = 0; m < 4; m++)
			for (int c = 0; c < 4; c++)
				if (isSafe(Arrays.asList(m, c, 0)))
					safe += 2;
		Assert.assertEquals(20, safe);
		Assert.assertEquals(16, reachable(p).size());
		Assert.assertEquals(Arrays.asList(Arrays.asList(3, 3, 1), Arrays.asList(3, 1, 0), Arrays.asList(3, 2, 1),
				Arrays.asList(3, 0, 0), Arrays.asList(3, 1, 1), Arrays.asList(1, 1, 0), Arrays.asList(2, 2, 1),
				Arrays.asList(0, 2, 0), Arrays.asList(0, 3, 1), Arrays.asList(0, 1, 0), Arrays.asList(1, 1, 1),
				Arrays.asList(0, 0, 0)), pathStates(p, actions.get()));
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
		// as in the community answer: misplaced 5, Manhattan 5, Gaschnig 7, optimal 13
		EightPuzzleBoard b = fromPython(1, 5, 6, 4, 2, 3, 7, 0, 8);
		Assert.assertEquals(5, EightPuzzleFunctions.getNumberOfMisplacedTiles(new Node<>(b)));
		Assert.assertEquals(5.0, manhattan(b), EPS);
		Assert.assertEquals(7, gaschnig(b.getState()));
		Assert.assertEquals(13, (int) dist.get(key(b.getState())));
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
		// with the goal of Nilsson's sequence score (blank in the centre), 181440 states are
		// reachable and the farthest are 30 moves away, as in the community answer
		java.util.Map<String, Integer> fromCentre = distancesFrom("123804765");
		Assert.assertEquals(181440, fromCentre.size());
		Assert.assertEquals(30, (int) java.util.Collections.max(fromCentre.values()));
	}

	// ---- parity with the other ports ----

	/** The rewriting puzzle: AC -> E, AB -> BC, BB -> E, BC -> AB, and E x -> x. */
	private static Problem<String, List<Object>> rewriting(String start) {
		return rewriting(start, false);
	}

	/**
	 * The rewriting problem of exercise 3.2; with leftToRight, AB = BC is used only
	 * as AB -> BC, as in the community answer.
	 */
	private static Problem<String, List<Object>> rewriting(String start, boolean leftToRight) {
		String[][] rules = leftToRight ? new String[][] { { "AC", "E" }, { "AB", "BC" }, { "BB", "E" } }
				: new String[][] { { "AC", "E" }, { "AB", "BC" }, { "BB", "E" }, { "BC", "AB" } };
		return new GeneralProblem<>(start, s -> {
			List<List<Object>> acts = new ArrayList<>();
			for (String[] r : rules)
				for (int i = s.indexOf(r[0]); i >= 0; i = s.indexOf(r[0], i + 1))
					acts.add(Arrays.asList(i, r[0], r[1]));
			for (int i = 0; i + 1 < s.length(); i++)
				if (s.charAt(i) == 'E')
					acts.add(Arrays.asList(i, s.substring(i, i + 2), s.substring(i + 1, i + 2)));
			return acts;
		}, (s, a) -> s.substring(0, (Integer) a.get(0)) + a.get(2)
				+ s.substring((Integer) a.get(0) + ((String) a.get(1)).length()), Predicate.isEqual("E"));
	}

	/** The states reachable from the initial state. */
	private static <S, A> Set<S> reachable(Problem<S, A> p) {
		Set<S> seen = new HashSet<>(Collections.singleton(p.getInitialState()));
		ArrayDeque<S> frontier = new ArrayDeque<>(seen);
		while (!frontier.isEmpty()) {
			S s = frontier.pop();
			for (A a : p.getActions(s))
				if (seen.add(p.getResult(s, a)))
					frontier.push(p.getResult(s, a));
		}
		return seen;
	}

	/** The states along the plan, from the initial one. */
	private static <S, A> List<S> pathStates(Problem<S, A> p, List<A> plan) {
		List<S> states = new ArrayList<>(Collections.singletonList(p.getInitialState()));
		for (A a : plan)
			states.add(p.getResult(states.get(states.size() - 1), a));
		return states;
	}

	// 3-Solving-Problems-By-Searching/ex_2
	@Test
	public void testCh03Ex02() {
		Problem<String, List<Object>> p = rewriting("ABBC");
		List<List<Object>> plan = new BreadthFirstSearch<String, List<Object>>().findActions(p).get();
		Assert.assertEquals(3, plan.size());
		String s = p.getInitialState();
		for (List<Object> a : plan) {
			Assert.assertTrue(p.getActions(s).contains(a));
			s = p.getResult(s, a);
		}
		Assert.assertEquals("E", s);
		// no rule removes the leading A of ABABAECCEC: E is never reached
		Assert.assertFalse(new BreadthFirstSearch<String, List<Object>>().findActions(rewriting("ABABAECCEC")).isPresent());
		// as in the community answer: 58 strings are reachable with the rules
		// used from left to right, and ABBC -> AEC -> AC -> E
		Assert.assertEquals(58, reachable(rewriting("ABABAECCEC", true)).size());
		Assert.assertEquals(Arrays.asList("ABBC", "AEC", "AC", "E"), pathStates(p, plan));
	}

	private static final int[][] COMPASS = { { 0, -1 }, { 1, 0 }, { 0, 1 }, { -1, 0 } };
	private static final String[] MAZE = { "#########", "#.......#", "#.#####.#", "#.#...#.#", "#.#.#.#..",
			"#...#...#", "#########" };

	private static boolean open(int x, int y) {
		return y >= 0 && y < MAZE.length && x >= 0 && x < MAZE[y].length() && MAZE[y].charAt(x) == '.';
	}

	private static List<Integer> openDirections(List<Integer> c) {
		List<Integer> ds = new ArrayList<>();
		for (int d = 0; d < 4; d++)
			if (open(c.get(0) + COMPASS[d][0], c.get(1) + COMPASS[d][1]))
				ds.add(d);
		return ds;
	}

	private static boolean isTurningPoint(List<Integer> c, List<Integer> start, List<Integer> exit) {
		List<Integer> ds = openDirections(c);
		return c.equals(start) || c.equals(exit) || !(ds.equals(Arrays.asList(0, 2)) || ds.equals(Arrays.asList(1, 3)));
	}

	/** The cell at the end of the corridor from c in direction d, and its length. */
	private static List<Integer> corridor(List<Integer> c, int d, List<Integer> start, List<Integer> exit) {
		int x = c.get(0), y = c.get(1), len = 0;
		do {
			x += COMPASS[d][0];
			y += COMPASS[d][1];
			len++;
		} while (!isTurningPoint(Arrays.asList(x, y), start, exit));
		return Arrays.asList(x, y, len);
	}

	// 3-Solving-Problems-By-Searching/ex_3
	@Test
	public void testCh03Ex03() {
		List<Integer> start = Arrays.asList(3, 3), exit = Arrays.asList(8, 4);
		Problem<List<Integer>, Integer> cells = new GeneralProblem<>(start, Exercises03Test::openDirections,
				(c, d) -> Arrays.asList(c.get(0) + COMPASS[d][0], c.get(1) + COMPASS[d][1]), Predicate.isEqual(exit));
		Problem<List<Integer>, List<Integer>> points = new GeneralProblem<>(start, c -> {
			List<List<Integer>> acts = new ArrayList<>();
			for (int d : openDirections(c))
				acts.add(corridor(c, d, start, exit));
			return acts;
		}, (c, a) -> a.subList(0, 2), Predicate.isEqual(exit), (c, a, t) -> a.get(2));
		double full = solve(cells, new UniformCostSearch<>());
		Assert.assertEquals(8.0, full, EPS);
		Assert.assertEquals(full, solve(points, new UniformCostSearch<>()), EPS);
		int free = 0, turning = 0;
		for (int y = 0; y < MAZE.length; y++)
			for (int x = 0; x < MAZE[y].length(); x++)
				if (open(x, y)) {
					free++;
					if (isTurningPoint(Arrays.asList(x, y), start, exit))
						turning++;
				}
		Assert.assertTrue(turning < free);
	}

	private static int[] neighbours(int i) {
		return Arrays.stream(new int[] { i - 3, i + 3, i % 3 > 0 ? i - 1 : -1, i % 3 < 2 ? i + 1 : -1 })
				.filter(j -> j >= 0 && j < 9).toArray();
	}

	// 3-Solving-Problems-By-Searching/ex_4
	@Test
	public void testCh03Ex04() {
		// color the nine sub-squares one at a time, R or B: the states are the partial colorings
		ArrayDeque<String> frontier = new ArrayDeque<>(Collections.singleton(""));
		int states = 0;
		List<String> solutions = new ArrayList<>();
		while (!frontier.isEmpty()) {
			String s = frontier.pop();
			states++;
			if (s.length() == 9) {
				boolean ok = true;
				for (int i = 0; i < 9; i++)
					for (int j : neighbours(i))
						ok &= s.charAt(i) != s.charAt(j);
				if (ok)
					solutions.add(s);
			} else {
				frontier.push(s + "B");
				frontier.push(s + "R");
			}
		}
		Assert.assertEquals(1023, states);
		Collections.sort(solutions);
		Assert.assertEquals(Arrays.asList("BRBRBRBRB", "RBRBRBRBR"), solutions);
		// the two checkerboards, with 4 and 5 red sub-squares (36 and 45 recolourings
		// of the all-blue grid), as in the community answer
		Assert.assertEquals(36, 9 * solutions.get(0).replace("B", "").length());
		Assert.assertEquals(45, 9 * solutions.get(1).replace("B", "").length());
	}

	/** Two friends move at the same time to neighbouring cities until they meet; a step costs the longer road. */
	private static Problem<List<String>, List<String>> meeting(Map map, String i, String j) {
		return new GeneralProblem<>(Arrays.asList(i, j), s -> {
			List<List<String>> acts = new ArrayList<>();
			for (String a : map.getPossibleNextLocations(s.get(0)))
				for (String b : map.getPossibleNextLocations(s.get(1)))
					acts.add(Arrays.asList(a, b));
			return acts;
		}, (s, a) -> a, s -> s.get(0).equals(s.get(1)),
				(s, a, t) -> Math.max(map.getDistance(s.get(0), t.get(0)), map.getDistance(s.get(1), t.get(1))));
	}

	// 3-Solving-Problems-By-Searching/ex_5
	@Test
	public void testCh03Ex05() {
		Map map = new SimplifiedRoadMapOfRomania();
		String[][] pairs = { { SimplifiedRoadMapOfRomania.ARAD, SimplifiedRoadMapOfRomania.BUCHAREST },
				{ SimplifiedRoadMapOfRomania.ORADEA, SimplifiedRoadMapOfRomania.EFORIE },
				{ SimplifiedRoadMapOfRomania.TIMISOARA, SimplifiedRoadMapOfRomania.NEAMT } };
		for (String[] ij : pairs) {
			Problem<List<String>, List<String>> p = meeting(map, ij[0], ij[1]);
			double astar = solve(p, new AStarSearch<>(new GraphSearch<>(),
					n -> MapFunctions.getSLD(n.getState().get(0), n.getState().get(1), map) / 2));
			Assert.assertEquals(solve(p, new UniformCostSearch<>()), astar, EPS);
		}
		// twice the distance overestimates the cost of meeting from some start
		String[][] close = { { SimplifiedRoadMapOfRomania.ARAD, SimplifiedRoadMapOfRomania.ORADEA },
				{ SimplifiedRoadMapOfRomania.ARAD, SimplifiedRoadMapOfRomania.ZERIND },
				{ SimplifiedRoadMapOfRomania.PITESTI, SimplifiedRoadMapOfRomania.BUCHAREST },
				{ SimplifiedRoadMapOfRomania.SIBIU, SimplifiedRoadMapOfRomania.RIMNICU_VILCEA },
				{ SimplifiedRoadMapOfRomania.URZICENI, SimplifiedRoadMapOfRomania.HIRSOVA } };
		boolean overestimates = false;
		for (String[] ij : close)
			overestimates |= 2 * MapFunctions.getSLD(ij[0], ij[1], map) > solve(meeting(map, ij[0], ij[1]),
					new UniformCostSearch<>());
		Assert.assertTrue(overestimates);
	}

	private static double cross(double[] o, double[] a, double[] b) {
		return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
	}

	private static double[] pt(List<Integer> p) {
		return new double[] { p.get(0), p.get(1) };
	}

	private static boolean insidePolygon(double[] point, int[][] polygon) {
		for (int i = 0; i < polygon.length; i++) {
			int[] a = polygon[i], b = polygon[(i + 1) % polygon.length];
			if (cross(new double[] { a[0], a[1] }, new double[] { b[0], b[1] }, point) <= 0)
				return false;
		}
		return true;
	}

	private static boolean properCross(double[] p, double[] q, double[] r, double[] s) {
		return cross(p, q, r) * cross(p, q, s) < 0 && cross(r, s, p) * cross(r, s, q) < 0;
	}

	private static boolean visible(List<Integer> a, List<Integer> b, int[][][] polygons) {
		double[] middle = { (a.get(0) + b.get(0)) / 2.0, (a.get(1) + b.get(1)) / 2.0 };
		for (int[][] polygon : polygons) {
			if (insidePolygon(middle, polygon))
				return false;
			for (int i = 0; i < polygon.length; i++) {
				int[] r = polygon[i], s = polygon[(i + 1) % polygon.length];
				if (properCross(pt(a), pt(b), new double[] { r[0], r[1] }, new double[] { s[0], s[1] }))
					return false;
			}
		}
		return true;
	}

	// 3-Solving-Problems-By-Searching/ex_9
	@Test
	public void testCh03Ex09() {
		// convex polygons, counterclockwise
		int[][][] polygons = { { { 2, 1 }, { 5, 1 }, { 5, 4 }, { 2, 4 } }, { { 6, 3 }, { 9, 2 }, { 8, 6 } },
				{ { 3, 6 }, { 6, 7 }, { 4, 9 } } };
		List<Integer> start = Arrays.asList(0, 0), goal = Arrays.asList(10, 8);
		List<List<Integer>> vertices = new ArrayList<>(Arrays.asList(start, goal));
		for (int[][] polygon : polygons)
			for (int[] v : polygon)
				vertices.add(Arrays.asList(v[0], v[1]));
		Assert.assertTrue(insidePolygon(new double[] { 3, 2 }, polygons[0]));
		Problem<List<Integer>, List<Integer>> p = new GeneralProblem<>(start, v -> {
			List<List<Integer>> acts = new ArrayList<>();
			for (List<Integer> w : vertices)
				if (!w.equals(v) && visible(v, w, polygons))
					acts.add(w);
			return acts;
		}, (v, w) -> w, Predicate.isEqual(goal), (v, a, w) -> Math.hypot(v.get(0) - w.get(0), v.get(1) - w.get(1)));
		AStarSearch<List<Integer>, List<Integer>> astar = new AStarSearch<>(new GraphSearch<>(),
				n -> Math.hypot(n.getState().get(0) - 10, n.getState().get(1) - 8));
		List<List<Integer>> plan = astar.findActions(p).get();
		double cost = cost(p, plan);
		Assert.assertEquals(solve(p, new UniformCostSearch<>()), cost, EPS);
		// the straight line is blocked, so the path bends
		Assert.assertTrue(cost > Math.hypot(10, 8) + EPS);
		List<Integer> v = start;
		for (List<Integer> w : plan) {
			Assert.assertTrue(visible(v, w, polygons));
			v = w;
		}
	}

	/** Iterative deepening on one array, moving the blank and back: the length of the solution. */
	private static int inPlaceIterativeDeepening(int[] tiles) {
		int[] s = tiles.clone();
		for (int limit = 0;; limit++) {
			int r = inPlaceDls(s, limit);
			if (r >= 0)
				return r;
		}
	}

	private static int inPlaceDls(int[] s, int limit) {
		if (Arrays.equals(s, EightPuzzleFunctions.GOAL_STATE.getState()))
			return 0;
		if (limit == 0)
			return -1;
		int b = indexOf(s, 0);
		for (int m : new int[] { -3, 3, -1, 1 }) {
			boolean legal = (m == -3 && b >= 3) || (m == 3 && b < 6) || (m == -1 && b % 3 != 0)
					|| (m == 1 && b % 3 != 2);
			if (!legal)
				continue;
			s[b] = s[b + m];
			s[b + m] = 0;
			int r = inPlaceDls(s, limit - 1);
			s[b + m] = s[b];
			s[b] = 0;
			if (r >= 0)
				return r + 1;
		}
		return -1;
	}

	// 3-Solving-Problems-By-Searching/ex_20
	@Test
	public void testCh03Ex20() {
		for (long seed = 20; seed < 24; seed++) {
			EightPuzzleBoard board = scrambled(seed, 8);
			int copies = new IterativeDeepeningSearch<EightPuzzleBoard, Action>().findActions(eightPuzzle(board)).get()
					.size();
			Assert.assertEquals(copies, inPlaceIterativeDeepening(board.getState()));
			Assert.assertEquals(goalDistances().get(key(board.getState())).intValue(), copies);
		}
	}

	/** The 3 x 3 vacuum world: the agent's square (x, y) and the dirty squares; y = 0 is the top row. */
	private static Problem<List<Object>, String> vacuumGrid(int x0, int y0, Set<List<Integer>> dirt) {
		String[] moves = { "Up", "Down", "Left", "Right" };
		int[][] delta = { { 0, -1 }, { 0, 1 }, { -1, 0 }, { 1, 0 } };
		return new GeneralProblem<>(Arrays.asList(x0, y0, dirt), s -> {
			List<String> acts = new ArrayList<>();
			int x = (Integer) s.get(0), y = (Integer) s.get(1);
			if (((Set<?>) s.get(2)).contains(Arrays.asList(x, y)))
				acts.add("Suck");
			for (int k = 0; k < 4; k++)
				if (x + delta[k][0] >= 0 && x + delta[k][0] < 3 && y + delta[k][1] >= 0 && y + delta[k][1] < 3)
					acts.add(moves[k]);
			return acts;
		}, (s, a) -> {
			int x = (Integer) s.get(0), y = (Integer) s.get(1);
			@SuppressWarnings("unchecked")
			Set<List<Integer>> d = new HashSet<>((Set<List<Integer>>) s.get(2));
			if (a.equals("Suck")) {
				d.remove(Arrays.asList(x, y));
				return Arrays.asList(x, y, d);
			}
			int k = Arrays.asList(moves).indexOf(a);
			return Arrays.asList(x + delta[k][0], y + delta[k][1], d);
		}, s -> ((Set<?>) s.get(2)).isEmpty());
	}

	// 3-Solving-Problems-By-Searching/ex_24
	@Test
	public void testCh03Ex24() {
		Set<List<Integer>> topRow = new HashSet<>(Arrays.asList(Arrays.asList(0, 0), Arrays.asList(1, 0), Arrays.asList(2, 0)));
		Problem<List<Object>, String> p = vacuumGrid(1, 1, topRow);
		Assert.assertEquals(7.0, solve(p, new UniformCostSearch<>()), EPS);
		// one Suck per dirty square plus the distance to the farthest one
		AStarSearch<List<Object>, String> astar = new AStarSearch<>(new GraphSearch<>(), n -> {
			int x = (Integer) n.getState().get(0), y = (Integer) n.getState().get(1), far = 0;
			for (Object d : (Set<?>) n.getState().get(2))
				far = Math.max(far, Math.abs(x - (Integer) ((List<?>) d).get(0)) + Math.abs(y - (Integer) ((List<?>) d).get(1)));
			return ((Set<?>) n.getState().get(2)).size() + far;
		});
		List<String> plan = astar.findActions(p).get();
		Assert.assertEquals(7.0, cost(p, plan), EPS);
		List<Object> s = p.getInitialState();
		for (String a : plan)
			s = p.getResult(s, a);
		Assert.assertTrue(((Set<?>) s.get(2)).isEmpty());
		// the plan of the community answer, or its mirror image: the two cost the
		// same, and the queue of A* breaks the tie between them
		List<String> answer = Arrays.asList("Up", "Suck", "Left", "Suck", "Right", "Right", "Suck");
		List<String> mirror = Arrays.asList("Up", "Suck", "Right", "Suck", "Left", "Left", "Suck");
		Assert.assertTrue(plan.equals(answer) || plan.equals(mirror));
		Assert.assertEquals(7.0, cost(p, answer), EPS);
	}

	/**
	 * n vehicles on an n x n grid, vehicle i from (i, 0) to (n - 1 - i, n - 1): each stays or moves one square, or
	 * hops over an adjacent vehicle that stays; no two share a square or swap squares. An action is the list of the
	 * next positions.
	 */
	private static Problem<List<List<Integer>>, List<List<Integer>>> vehicles(int n) {
		List<List<Integer>> start = new ArrayList<>(), goal = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			start.add(Arrays.asList(i, 0));
			goal.add(Arrays.asList(n - 1 - i, n - 1));
		}
		int[][] steps = { { 0, 0 }, { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
		return new GeneralProblem<>(start, s -> {
			List<List<int[]>> options = new ArrayList<>(); // {x, y, jumped vehicle or -1}
			for (List<Integer> v : s) {
				List<int[]> opts = new ArrayList<>();
				for (int[] d : steps) {
					int x = v.get(0) + d[0], y = v.get(1) + d[1];
					if (x >= 0 && x < n && y >= 0 && y < n)
						opts.add(new int[] { x, y, -1 });
				}
				for (int k = 1; k < steps.length; k++) {
					int j = s.indexOf(Arrays.asList(v.get(0) + steps[k][0], v.get(1) + steps[k][1]));
					int x = v.get(0) + 2 * steps[k][0], y = v.get(1) + 2 * steps[k][1];
					if (j >= 0 && x >= 0 && x < n && y >= 0 && y < n)
						opts.add(new int[] { x, y, j });
				}
				options.add(opts);
			}
			List<List<List<Integer>>> acts = new ArrayList<>();
			combine(s, options, 0, new ArrayList<>(), acts);
			return acts;
		}, (s, a) -> a, Predicate.isEqual(goal));
	}

	private static void combine(List<List<Integer>> s, List<List<int[]>> options, int i, List<int[]> chosen,
			List<List<List<Integer>>> out) {
		if (i == options.size()) {
			List<List<Integer>> pos = new ArrayList<>();
			Set<Integer> jumped = new HashSet<>();
			for (int[] c : chosen) {
				pos.add(Arrays.asList(c[0], c[1]));
				if (c[2] >= 0 && !jumped.add(c[2]))
					return;
			}
			if (new HashSet<>(pos).size() != pos.size())
				return;
			for (int j : jumped)
				if (!pos.get(j).equals(s.get(j)))
					return;
			for (int a = 0; a < s.size(); a++)
				for (int b = 0; b < s.size(); b++)
					if (a != b && pos.get(a).equals(s.get(b)) && pos.get(b).equals(s.get(a)))
						return;
			out.add(pos);
			return;
		}
		for (int[] o : options.get(i)) {
			chosen.add(o);
			combine(s, options, i + 1, chosen, out);
			chosen.remove(chosen.size() - 1);
		}
	}

	/** The largest Manhattan distance of a vehicle from its goal square, halved and rounded up when halve. */
	private static double vehicleDistance(List<List<Integer>> state, int n, boolean halve) {
		double max = 0;
		for (int i = 0; i < n; i++) {
			int d = Math.abs(state.get(i).get(0) - (n - 1 - i)) + Math.abs(state.get(i).get(1) - (n - 1));
			max = Math.max(max, halve ? Math.ceil(d / 2.0) : d);
		}
		return max;
	}

	// 3-Solving-Problems-By-Searching/ex_33
	@Test
	public void testCh03Ex33() {
		for (int n = 2; n <= 3; n++) {
			Problem<List<List<Integer>>, List<List<Integer>>> p = vehicles(n);
			int size = n;
			// a hop covers two squares, so only half the Manhattan distance is admissible
			Assert.assertEquals(solve(p, new BreadthFirstSearch<>()),
					solve(p, new AStarSearch<>(new GraphSearch<>(), node -> vehicleDistance(node.getState(), size, true))),
					EPS);
		}
		// the plain Manhattan distance overestimates some state for n = 3: the moves can be undone, so the
		// breadth-first distances from the goal are the costs to the goal
		Problem<List<List<Integer>>, List<List<Integer>>> p = vehicles(3);
		List<List<Integer>> goal = Arrays.asList(Arrays.asList(2, 2), Arrays.asList(1, 2), Arrays.asList(0, 2));
		java.util.Map<List<List<Integer>>, Integer> dist = new HashMap<>();
		dist.put(goal, 0);
		ArrayDeque<List<List<Integer>>> frontier = new ArrayDeque<>(Collections.singleton(goal));
		boolean overestimates = false;
		while (!frontier.isEmpty() && !overestimates) {
			List<List<Integer>> s = frontier.poll();
			overestimates = vehicleDistance(s, 3, false) > dist.get(s);
			for (List<List<Integer>> a : p.getActions(s))
				if (!dist.containsKey(a)) {
					dist.put(a, dist.get(s) + 1);
					frontier.add(a);
				}
		}
		Assert.assertTrue(overestimates);
	}

	/** The cost of the best completion of a tour, by brute force. */
	private static double bestCompletion(TravelingSalesmanProblem tsp, List<Integer> tour) {
		if (tsp.testGoal(tour))
			return 0;
		double best = Double.POSITIVE_INFINITY;
		for (int c : tsp.getActions(tour)) {
			List<Integer> next = tsp.getResult(tour, c);
			best = Math.min(best, tsp.getStepCosts(tour, c, next) + bestCompletion(tsp, next));
		}
		return best;
	}

	// 3-Solving-Problems-By-Searching/ex_38
	@Test
	public void testCh03Ex38() {
		Random r = new Random(38);
		for (int k = 0; k < 3; k++) {
			double[][] points = new double[6][];
			for (int i = 0; i < 6; i++)
				points[i] = new double[] { r.nextInt(1000), r.nextInt(1000) };
			TravelingSalesmanProblem tsp = new TravelingSalesmanProblem(points);
			double best = bestCompletion(tsp, tsp.getInitialState());
			double astar = solve(tsp, new AStarSearch<>(new GraphSearch<List<Integer>, Integer>(), tsp::h));
			Assert.assertEquals(best, astar, 1e-6);
			// the MST heuristic never exceeds the cost of the rest of the tour
			List<Integer> partial = tsp.getInitialState();
			for (int c = 1; c < 6; c++) {
				Assert.assertTrue(tsp.h(partial) <= bestCompletion(tsp, partial) + 1e-9);
				partial = tsp.getResult(partial, c);
			}
		}
	}
	// 3-Solving-Problems-By-Searching/ex_7
	@Test
	public void testCh03Ex07() {
		// the states of the incremental n-queens formulation: a queen in each of the
		// leftmost columns, none attacked
		Assert.assertEquals(2057, queenStates(8, new ArrayList<>())); // as in the community answer
		Assert.assertEquals(35539, queenStates(10, new ArrayList<>())); // as in the community answer
		// a lower bound on the states of the complete-state formulation: (n!)^(1/3)
		Assert.assertEquals(34, Math.round(Math.cbrt(factorial(8)))); // as in the community answer
		Assert.assertEquals(154, Math.round(Math.cbrt(factorial(10)))); // as in the community answer
		Assert.assertEquals("6.7e+09", String.format(java.util.Locale.ROOT, "%.1e", Math.cbrt(factorial(28)))); // as in the community answer
		Assert.assertEquals("6.4e+10", String.format(java.util.Locale.ROOT, "%.1e", Math.cbrt(factorial(30)))); // as in the community answer
		Assert.assertEquals("6.4e+11", String.format(java.util.Locale.ROOT, "%.1e", Math.cbrt(factorial(32)))); // as in the community answer
	}

	private static int queenStates(int n, List<Integer> rows) {
		int count = 1;
		if (rows.size() == n)
			return count;
		for (int r = 0; r < n; r++) {
			boolean safe = true;
			for (int c = 0; c < rows.size(); c++)
				safe &= rows.get(c) != r && Math.abs(rows.get(c) - r) != rows.size() - c;
			if (safe) {
				rows.add(r);
				count += queenStates(n, rows);
				rows.remove(rows.size() - 1);
			}
		}
		return count;
	}

	private static double factorial(int n) {
		double f = 1;
		for (int i = 2; i <= n; i++)
			f *= i;
		return f;
	}

	// 3-Solving-Problems-By-Searching/ex_19
	@Test
	public void testCh03Ex19() {
		// (number, pegs, holes) of the straight and curved pieces and of the two forks
		int[][] pieces = { { 12, 1, 1 }, { 16, 1, 1 }, { 2, 2, 1 }, { 2, 1, 2 } };
		int pegs = 0, holes = 0;
		for (int[] p : pieces) {
			pegs += p[0] * p[1];
			holes += p[0] * p[2];
		}
		Assert.assertEquals(34, pegs); // as in the community answer
		Assert.assertEquals(34, holes); // as in the community answer
		Assert.assertEquals(32, pegs - 2); // as in the community answer
		Assert.assertEquals(33, holes - 1); // as in the community answer
		int open = 2 + pieces[2][0] + pieces[3][0];
		Assert.assertEquals(6, open); // as in the community answer
		// at most 6 open connectors, 4 kinds of piece and 32 - k pieces left at step k
		java.math.BigInteger bound = java.math.BigInteger.ONE;
		for (int k = 1; k < 32; k++)
			bound = bound.multiply(java.math.BigInteger.valueOf(open * 4 * (32 - k)));
		Assert.assertEquals("5e+76", String.format(java.util.Locale.ROOT, "%.0e", new java.math.BigDecimal(bound))); // as in the community answer
		double identical = factorial(12) * factorial(16) * 2 * 2;
		Assert.assertEquals("4e+22", String.format(java.util.Locale.ROOT, "%.0e", identical)); // as in the community answer
		Assert.assertEquals("1e+54", String.format(java.util.Locale.ROOT, "%.0e", bound.doubleValue() / identical)); // as in the community answer
	}

	// 3-Solving-Problems-By-Searching/ex_30
	@Test
	public void testCh03Ex30() {
		// as in the community answer: a binary tree of depth d with steps of cost 2 and
		// every leaf a goal; with h = h* - 1 off the goals, A* expands all the 2^d - 1
		// nodes above them
		for (int depth = 1; depth < 8; depth++) {
			final int d = depth;
			Problem<String, String> tree = new GeneralProblem<>("",
					st -> st.length() < d ? Arrays.asList("0", "1") : Collections.emptyList(), (st, a) -> st + a,
					st -> st.length() == d, (st, a, t) -> 2.0);
			AStarSearch<String, String> astar = new AStarSearch<>(new TreeSearch<>(),
					n -> Math.max(2 * (d - n.getState().length()) - 1, 0));
			Assert.assertEquals(2.0 * d, solve(tree, astar), EPS);
			Assert.assertEquals((1 << d) - 1, astar.getMetrics().getInt("nodesExpanded"));
		}
	}
}

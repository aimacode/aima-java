package aima.test.core.unit.exercises;

import aima.core.environment.grid.GridDirection;
import aima.core.environment.grid.PeakFindingProblem;
import aima.core.environment.nqueens.NQueensBoard;
import aima.core.environment.nqueens.NQueensFunctions;
import aima.core.environment.nqueens.QueenAction;
import aima.core.search.framework.Node;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.local.HillClimbingSearch;
import aima.core.search.local.LocalBeamSearch;
import aima.core.search.local.RandomRestartHillClimbingSearch;
import aima.core.search.local.Scheduler;
import aima.core.search.local.SimulatedAnnealingSearch;
import aima.core.search.uninformed.BreadthFirstSearch;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Collections;
import java.util.function.ToDoubleFunction;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.AStarSearch;
import aima.core.search.nondeterministic.AndOrSearch;
import aima.core.search.nondeterministic.NondeterministicProblem;
import aima.core.search.online.LRTAStarAgent;
import aima.core.search.online.OnlineDFSAgent;
import aima.core.agent.impl.DynamicAction;
import aima.core.environment.polygonworld.ConvexPolygon;
import aima.core.environment.polygonworld.Point;
import aima.core.environment.polygonworld.PolygonNavigationAgent;
import aima.core.environment.polygonworld.PolygonWorld;

/**
 * Tests for the exercises of chapter 4 (Beyond Classical Search).
 */
public class Exercises04Test {

	private static double[][] randomGrid(long seed, int n) {
		Random r = new Random(seed);
		double[][] g = new double[n][n];
		for (int i = 0; i < n; i++)
			for (int j = 0; j < n; j++)
				g[i][j] = r.nextInt(1000) + r.nextDouble(); // ties are unlikely
		return g;
	}

	// 4-Beyond-Classical-Search/ex_1
	@Test
	public void testCh04Ex01() {
		for (long seed = 1; seed <= 10; seed++) {
			PeakFindingProblem p = new PeakFindingProblem(new XYLocation(3, 4), randomGrid(seed, 10));
			HillClimbingSearch<XYLocation, GridDirection> hc = new HillClimbingSearch<>(p::value);
			hc.findState(p);
			LocalBeamSearch<XYLocation, GridDirection> beam = new LocalBeamSearch<>(p::value, 1);
			beam.findState(p);
			Assert.assertEquals(hc.getLastState(), beam.getLastState());
		}
		// simulated annealing with a temperature that is (almost) zero never moves downhill
		PeakFindingProblem p = new PeakFindingProblem(new XYLocation(0, 0), randomGrid(3, 10));
		Scheduler frozen = new Scheduler(0, 0, 200) {
			@Override
			public double getTemp(int t) {
				return t < 200 ? Double.MIN_VALUE : 0.0;
			}
		};
		SimulatedAnnealingSearch<XYLocation, GridDirection> sa = new SimulatedAnnealingSearch<>(
				n -> -p.value(n), frozen);
		List<Double> values = new ArrayList<>();
		sa.addNodeListener(n -> values.add(p.value(n)));
		sa.findState(p);
		Assert.assertFalse(values.isEmpty());
		for (int i = 1; i < values.size(); i++)
			Assert.assertTrue(values.get(i) >= values.get(i - 1));
	}

	private static NQueensBoard randomBoard(Random r, int n) {
		NQueensBoard b = new NQueensBoard(n);
		for (int x = 0; x < n; x++)
			b.addQueenAt(new XYLocation(x, r.nextInt(n)));
		return b;
	}

	private static Problem<NQueensBoard, QueenAction> queens(NQueensBoard initial) {
		return new GeneralProblem<>(initial, NQueensFunctions::getCSFActions, NQueensFunctions::getResult,
				NQueensFunctions::testGoal);
	}

	// 4-Beyond-Classical-Search/ex_4
	@Test
	public void testCh04Ex04() {
		Random r = new Random(7);
		for (int i = 0; i < 10; i++) {
			Problem<NQueensBoard, QueenAction> p = queens(randomBoard(r, 8));
			HillClimbingSearch<NQueensBoard, QueenAction> hc = new HillClimbingSearch<>(
					n -> -NQueensFunctions.getNumberOfAttackingPairs(n));
			hc.findState(p);
			NQueensBoard local = hc.getLastState();
			int pairs = local.getNumberOfAttackingPairs();
			// a local optimum: no neighbour has strictly fewer attacking pairs
			for (QueenAction a : NQueensFunctions.getCSFActions(local))
				Assert.assertTrue(NQueensFunctions.getResult(local, a).getNumberOfAttackingPairs() >= pairs);
		}
		RandomRestartHillClimbingSearch<NQueensBoard, QueenAction> rr = new RandomRestartHillClimbingSearch<>(
				n -> -NQueensFunctions.getNumberOfAttackingPairs(n), () -> randomBoard(r, 8), 1000);
		Optional<NQueensBoard> solution = rr.findState(queens(randomBoard(r, 8)));
		Assert.assertTrue(solution.isPresent());
		Assert.assertEquals(0, solution.get().getNumberOfAttackingPairs());
		// every state has 56 neighbours, as in the community answer
		Assert.assertEquals(56, NQueensFunctions.getCSFActions(randomBoard(r, 8)).size());
	}

	// ---- partial exercises ----

	/**
	 * The erratic vacuum world: physical state (location, dirt in A, dirt in B)
	 * encoded as a bit mask; Suck may also clean the other square on a dirty
	 * square, and may deposit dirt on a clean one.
	 */
	private static Set<Integer> erratic(int s, String action) {
		boolean atB = (s & 1) != 0;
		boolean dirtA = (s & 2) != 0, dirtB = (s & 4) != 0;
		Set<Integer> out = new TreeSet<>();
		switch (action) {
		case "Left":
			out.add(s & ~1);
			break;
		case "Right":
			out.add(s | 1);
			break;
		default:
			boolean here = atB ? dirtB : dirtA;
			int cleanHere = s & ~(atB ? 4 : 2);
			if (here) {
				out.add(cleanHere);
				out.add(cleanHere & ~(atB ? 2 : 4));
			} else {
				out.add(s);
				out.add(s | (atB ? 4 : 2));
			}
		}
		return out;
	}

	/** Breadth-first search over sensorless belief states of the erratic vacuum world. */
	private static Optional<List<String>> sensorless(Set<Integer> start) {
		Problem<Set<Integer>, String> p = new GeneralProblem<>(start, b -> Arrays.asList("Left", "Right", "Suck"),
				(b, a) -> {
					Set<Integer> next = new TreeSet<>();
					for (int s : b)
						next.addAll(erratic(s, a));
					return next;
				}, b -> b.stream().allMatch(s -> (s & 6) == 0));
		return new BreadthFirstSearch<Set<Integer>, String>().findActions(p);
	}

	/** The belief state after the action. */
	private static Set<Integer> predict(Set<Integer> belief, String action) {
		Set<Integer> next = new TreeSet<>();
		for (int s : belief)
			next.addAll(erratic(s, action));
		return next;
	}

	/** The belief states reachable from the given one. */
	private static Set<Set<Integer>> reachableBeliefs(Set<Integer> start) {
		Set<Set<Integer>> seen = new HashSet<>(Collections.singleton(start));
		ArrayDeque<Set<Integer>> frontier = new ArrayDeque<>(seen);
		while (!frontier.isEmpty()) {
			Set<Integer> b = frontier.pop();
			for (String a : Arrays.asList("Left", "Right", "Suck"))
				if (seen.add(predict(b, a)))
					frontier.push(predict(b, a));
		}
		return seen;
	}

	// 4-Beyond-Classical-Search/ex_10
	@Test
	public void testCh04Ex10() {
		Set<Integer> all = new TreeSet<>();
		for (int s = 0; s < 8; s++)
			all.add(s);
		Assert.assertFalse(sensorless(all).isPresent());
		// as in the community answer: only three belief states are reachable, and
		// Suck leaves each of them unchanged
		Set<Integer> left = new TreeSet<>(Arrays.asList(0, 2, 4, 6)), right = new TreeSet<>(Arrays.asList(1, 3, 5, 7));
		Assert.assertEquals(new HashSet<>(Arrays.asList(all, left, right)), reachableBeliefs(all));
		Assert.assertEquals(all, predict(all, "Suck"));
		Assert.assertEquals(left, predict(left, "Suck"));
		Assert.assertEquals(right, predict(right, "Suck"));
	}

	// 4-Beyond-Classical-Search/ex_11
	@Test
	public void testCh04Ex11() {
		// the states in which the agent is in the left square
		Set<Integer> left = new TreeSet<>(Arrays.asList(0, 2, 4, 6)), right = new TreeSet<>(Arrays.asList(1, 3, 5, 7));
		Assert.assertFalse(sensorless(left).isPresent());
		// two belief states, Suck leaves each unchanged, as in the community answer
		Assert.assertEquals(new HashSet<>(Arrays.asList(left, right)), reachableBeliefs(left));
		Assert.assertEquals(left, predict(left, "Suck"));
		Assert.assertEquals(right, predict(right, "Suck"));
		Assert.assertEquals(right, predict(left, "Right"));
		Assert.assertEquals(left, predict(right, "Left"));
	}

	// ---- parity with the other ports ----

	private static double tourLength(double[][] d, List<Integer> tour) {
		double len = 0;
		for (int i = 0; i < tour.size(); i++)
			len += d[tour.get(i)][tour.get((i + 1) % tour.size())];
		return len;
	}

	private static double bestTour(double[][] d, List<Integer> prefix, Set<Integer> left) {
		if (left.isEmpty())
			return tourLength(d, prefix);
		double best = Double.POSITIVE_INFINITY;
		for (int c : new ArrayList<>(left)) {
			prefix.add(c);
			left.remove(c);
			best = Math.min(best, bestTour(d, prefix, left));
			left.add(c);
			prefix.remove(prefix.size() - 1);
		}
		return best;
	}

	// 4-Beyond-Classical-Search/ex_3
	@Test
	public void testCh04Ex03() {
		Random r = new Random(3);
		for (int k = 0; k < 4; k++) {
			double[][] p = new double[6][];
			for (int i = 0; i < 6; i++)
				p[i] = new double[] { r.nextInt(100), r.nextInt(100) };
			double[][] d = new double[6][6];
			for (int i = 0; i < 6; i++)
				for (int j = 0; j < 6; j++)
					d[i][j] = Math.hypot(p[i][0] - p[j][0], p[i][1] - p[j][1]);
			List<Integer> start = new ArrayList<>(Arrays.asList(0, 1, 2, 3, 4, 5));
			Collections.shuffle(start, r);
			// tours as permutations, an action swaps two positions
			Problem<List<Integer>, List<Integer>> swaps = new GeneralProblem<>(start, s -> {
				List<List<Integer>> acts = new ArrayList<>();
				for (int i = 0; i < 6; i++)
					for (int j = i + 1; j < 6; j++)
						acts.add(Arrays.asList(i, j));
				return acts;
			}, (s, a) -> {
				List<Integer> t = new ArrayList<>(s);
				Collections.swap(t, a.get(0), a.get(1));
				return t;
			}, s -> false);
			HillClimbingSearch<List<Integer>, List<Integer>> hc = new HillClimbingSearch<>(
					n -> -tourLength(d, n.getState()));
			hc.findState(swaps);
			List<Integer> climbed = hc.getLastState();
			Assert.assertEquals(new TreeSet<>(Arrays.asList(0, 1, 2, 3, 4, 5)), new TreeSet<>(climbed));
			double optimum = bestTour(d, new ArrayList<>(Collections.singletonList(0)),
					new HashSet<>(Arrays.asList(1, 2, 3, 4, 5)));
			Assert.assertTrue(tourLength(d, climbed) >= optimum - 1e-9);
		}
		// the three instances of 7 cities of the community answer, drawn by aima-python with seed 3: hill
		// climbing over 2-opt moves from the tour 0, 1, ..., 6 finds the optimal tour, whose lengths are
		// 2.7012, 2.6456 and 2.7664, as in the community answer (the genetic algorithm of the answer is
		// left out, since what it finds depends on the generator)
		double[][][] instances = {
				{ { 0.23796462709189137, 0.5442292252959519 }, { 0.36995516654807925, 0.6039200385961945 },
						{ 0.625720304108054, 0.06552885923981311 }, { 0.013167991554874137, 0.83746908209646 },
						{ 0.25935401432800764, 0.23433096104669637 }, { 0.9956448355104628, 0.47026350752244794 },
						{ 0.8364614512743888, 0.47635320869933495 } },
				{ { 0.7953777363901549, 0.7710533444242457 }, { 0.2936375589891831, 0.3999248364301772 },
						{ 0.7572331227919857, 0.373923000357958 }, { 0.35061715748682687, 0.536956842403011 },
						{ 0.07617061945251735, 0.2614725429393774 }, { 0.9867893552508322, 0.2487353446641133 },
						{ 0.806722542500113, 0.005807666171849912 } },
				{ { 0.05889783655064684, 0.20075055214988602 }, { 0.44029332129081866, 0.5713271788858642 },
						{ 0.41979170818884726, 0.6723452075327679 }, { 0.9906606717844875, 0.1260285590323753 },
						{ 0.1624145537526681, 0.4821152789124664 }, { 0.644515434616931, 0.7563054392595282 },
						{ 0.4996130806972451, 0.8830574894234556 } } };
		List<String> optima = new ArrayList<>();
		for (double[][] cities : instances) {
			double[][] d = new double[7][7];
			for (int i = 0; i < 7; i++)
				for (int j = 0; j < 7; j++)
					d[i][j] = Math.hypot(cities[i][0] - cities[j][0], cities[i][1] - cities[j][1]);
			Problem<List<Integer>, List<Integer>> twoOpt = new GeneralProblem<>(Arrays.asList(0, 1, 2, 3, 4, 5, 6),
					t -> {
						List<List<Integer>> acts = new ArrayList<>();
						for (int i = 1; i < 7; i++)
							for (int j = i + 1; j < 7; j++)
								acts.add(Arrays.asList(i, j));
						return acts;
					}, (t, a) -> {
						List<Integer> next = new ArrayList<>(t);
						Collections.reverse(next.subList(a.get(0), a.get(1) + 1));
						return next;
					}, t -> false);
			HillClimbingSearch<List<Integer>, List<Integer>> hc = new HillClimbingSearch<>(
					n -> -tourLength(d, n.getState()));
			hc.findState(twoOpt);
			double optimum = bestTour(d, new ArrayList<>(Collections.singletonList(0)),
					new HashSet<>(Arrays.asList(1, 2, 3, 4, 5, 6)));
			Assert.assertEquals(new TreeSet<>(twoOpt.getInitialState()), new TreeSet<>(hc.getLastState()));
			Assert.assertEquals(optimum, tourLength(d, hc.getLastState()), 1e-9);
			optima.add(String.format(java.util.Locale.ROOT, "%.4f", optimum));
		}
		Assert.assertEquals(Arrays.asList("2.7012", "2.6456", "2.7664"), optima);
	}

	private static boolean vacuumGoal(int s) {
		return (s & 6) == 0;
	}

	private static final List<String> VACUUM_ACTIONS = Arrays.asList("Suck", "Left", "Right");

	/** A conditional plan: null when done, else an action and a plan for each outcome. */
	private static class CondPlan {
		final String action;
		final java.util.Map<Integer, CondPlan> next;

		CondPlan(String action, java.util.Map<Integer, CondPlan> next) {
			this.action = action;
			this.next = next;
		}
	}

	private static final CondPlan DONE = new CondPlan(null, null);

	private static boolean planWorks(int s, CondPlan plan) {
		if (plan == DONE)
			return vacuumGoal(s);
		for (int o : erratic(s, plan.action))
			if (!plan.next.containsKey(o) || !planWorks(o, plan.next.get(o)))
				return false;
		return true;
	}

	/** AND-OR search that remembers the plan of every state it solves and reuses it. */
	private static CondPlan orSearch(int s, List<Integer> path, java.util.Map<Integer, CondPlan> solved) {
		if (vacuumGoal(s))
			return DONE;
		if (solved.containsKey(s))
			return solved.get(s);
		if (path.contains(s))
			return null;
		for (String a : VACUUM_ACTIONS) {
			java.util.Map<Integer, CondPlan> next = new HashMap<>();
			List<Integer> p = new ArrayList<>(path);
			p.add(s);
			boolean ok = true;
			for (int o : erratic(s, a)) {
				CondPlan sub = orSearch(o, p, solved);
				if (sub == null) {
					ok = false;
					break;
				}
				next.put(o, sub);
			}
			if (ok) {
				CondPlan plan = new CondPlan(a, next);
				solved.put(s, plan);
				return plan;
			}
		}
		return null;
	}

	// 4-Beyond-Classical-Search/ex_5
	@Test
	public void testCh04Ex05() {
		for (int start = 0; start < 8; start++) {
			java.util.Map<Integer, CondPlan> solved = new HashMap<>();
			CondPlan plan = orSearch(start, new ArrayList<>(), solved);
			Assert.assertNotNull(plan);
			Assert.assertTrue(planWorks(start, plan));
			for (java.util.Map.Entry<Integer, CondPlan> e : solved.entrySet())
				Assert.assertTrue(planWorks(e.getKey(), e.getValue()));
			// the original AND-OR search of the library also finds a plan
			NondeterministicProblem<Integer, String> problem = new NondeterministicProblem<>(start,
					s -> VACUUM_ACTIONS, (s, a) -> new ArrayList<>(erratic(s, a)), Exercises04Test::vacuumGoal);
			Assert.assertTrue(new AndOrSearch<Integer, String>().search(problem).isPresent());
		}
	}

	/** The slippery vacuum world: (location A = 0 or B = 1, dirt in A, dirt in B); a move may fail. */
	private static List<List<Object>> slippery(List<Object> s, String action) {
		int loc = (Integer) s.get(0);
		boolean a = (Boolean) s.get(1), b = (Boolean) s.get(2);
		if (action.equals("Suck"))
			return Collections.singletonList(loc == 0 ? Arrays.asList(loc, false, b) : Arrays.asList(loc, a, false));
		int to = action.equals("Left") ? 0 : 1;
		if (to == loc)
			return Collections.singletonList(s);
		return Arrays.asList(Arrays.asList(to, a, b), s);
	}

	private static boolean slipperyGoal(List<Object> s) {
		return !(Boolean) s.get(1) && !(Boolean) s.get(2);
	}

	private static boolean acyclic(List<Object> s, List<List<Object>> path) {
		if (slipperyGoal(s))
			return true;
		if (path.contains(s))
			return false;
		List<List<Object>> p = new ArrayList<>(path);
		p.add(s);
		for (String a : VACUUM_ACTIONS) {
			boolean all = true;
			for (List<Object> o : slippery(s, a))
				all &= acyclic(o, p);
			if (all)
				return true;
		}
		return false;
	}

	// 4-Beyond-Classical-Search/ex_6
	@Test
	public void testCh04Ex06() {
		List<Object> start = Arrays.asList(0, true, true);
		Assert.assertFalse(acyclic(start, new ArrayList<>()));
		// nor does the AND-OR search of the library find one
		Assert.assertFalse(new AndOrSearch<List<Object>, String>().search(new NondeterministicProblem<>(start,
				st -> VACUUM_ACTIONS, Exercises04Test::slippery, Exercises04Test::slipperyGoal)).isPresent());
		// strong cyclic planning: label a state with an action whose outcomes are itself or labeled states
		List<List<Object>> states = new ArrayList<>();
		for (int l = 0; l < 2; l++)
			for (boolean a : new boolean[] { false, true })
				for (boolean b : new boolean[] { false, true })
					states.add(Arrays.asList(l, a, b));
		java.util.Map<List<Object>, String> policy = new HashMap<>();
		java.util.Map<List<Object>, Integer> distance = new HashMap<>();
		for (List<Object> s : states)
			if (slipperyGoal(s))
				distance.put(s, 0);
		boolean grown = true;
		while (grown) {
			grown = false;
			java.util.Map<List<Object>, Integer> labels = new HashMap<>();
			for (List<Object> s : states) {
				if (distance.containsKey(s))
					continue;
				for (String a : VACUUM_ACTIONS) {
					List<List<Object>> outs = slippery(s, a);
					boolean some = outs.stream().anyMatch(distance::containsKey);
					boolean all = outs.stream().allMatch(o -> o.equals(s) || distance.containsKey(o));
					if (some && all) {
						policy.put(s, a);
						labels.put(s, 1 + outs.stream().filter(distance::containsKey).mapToInt(distance::get).min()
								.getAsInt());
						break;
					}
				}
			}
			distance.putAll(labels);
			grown = !labels.isEmpty();
		}
		Assert.assertEquals(8, distance.size());
		// [Suck, L: Right, if State = 5 then L else Suck], as in the community answer
		Assert.assertEquals("Suck", policy.get(start));
		Assert.assertEquals("Right", policy.get(Arrays.asList(0, false, true)));
		Assert.assertEquals("Suck", policy.get(Arrays.asList(1, false, true)));
		Random r = new Random(6);
		List<Object> s = start;
		int steps = 0;
		while (!slipperyGoal(s)) {
			List<List<Object>> outs = slippery(s, policy.get(s));
			s = outs.get(r.nextInt(outs.size()));
			steps++;
		}
		Assert.assertTrue(steps >= 3);
	}

	/** The deterministic two-square vacuum world, a state like "L10": the location, then the dirt of A and B. */
	private static String vacuumResult(String s, String action) {
		if (action.equals("Left"))
			return "L" + s.substring(1);
		if (action.equals("Right"))
			return "R" + s.substring(1);
		return s.charAt(0) == 'L' ? "L0" + s.charAt(2) : s.substring(0, 2) + "0";
	}

	// 4-Beyond-Classical-Search/ex_7
	@Test
	public void testCh04Ex07() {
		List<String> all = new ArrayList<>();
		for (String l : new String[] { "L", "R" })
			for (String a : new String[] { "0", "1" })
				for (String b : new String[] { "0", "1" })
					all.add(l + a + b);
		java.util.Map<String, Integer> hStar = new HashMap<>();
		for (String s : all)
			hStar.put(s, new BreadthFirstSearch<String, String>()
					.findActions(new GeneralProblem<>(s, x -> VACUUM_ACTIONS, Exercises04Test::vacuumResult,
							x -> x.endsWith("00"))).get().size());
		ToDoubleFunction<Node<List<String>, String>> h = n -> n.getState().stream().mapToInt(hStar::get).max()
				.getAsInt();
		for (List<String> initial : Arrays.asList(all, Arrays.asList("L11", "R11"), Arrays.asList("L00", "L10", "R01"))) {
			Problem<List<String>, String> p = sensorlessVacuum(initial);
			int cost = new BreadthFirstSearch<List<String>, String>().findActions(p).get().size();
			Assert.assertTrue(h.applyAsDouble(new Node<>(p.getInitialState())) <= cost);
			Assert.assertEquals(cost, new AStarSearch<>(new GraphSearch<>(), h).findActions(p).get().size());
			if (initial == all)
				Assert.assertEquals(4, cost);
		}
		// as in the community answer: A* expands 10 belief states with h and with h = 0, both breaking the
		// ties first in first out as aima-python
		List<Integer> expanded = new ArrayList<>();
		List<ToDoubleFunction<Node<List<String>, String>>> heuristics = Arrays.asList(h, n -> 0);
		for (ToDoubleFunction<Node<List<String>, String>> heuristic : heuristics) {
			Exercises03Test.Counted<List<String>, String> counted = new Exercises03Test.Counted<>(
					sensorlessVacuum(all));
			Exercises03Test.bestFirst(counted, n -> n.getPathCost() + heuristic.applyAsDouble(n));
			expanded.add(counted.expanded);
		}
		Assert.assertEquals(Arrays.asList(10, 10), expanded);
		// as in the community answer: the costs of the physical states, h = 3 and the
		// cost 4 of the belief state of all of them, and h exact on 95 of the 255
		// nonempty belief states
		List<Integer> costs = new ArrayList<>(hStar.values());
		Collections.sort(costs);
		Assert.assertEquals(Arrays.asList(0, 0, 1, 1, 2, 2, 3, 3), costs);
		Assert.assertEquals(3.0, h.applyAsDouble(new Node<>(sensorlessVacuum(all).getInitialState())), 0.0);
		int exact = 0;
		for (int mask = 1; mask < 256; mask++) {
			List<String> belief = new ArrayList<>();
			for (int i = 0; i < 8; i++)
				if ((mask >> i & 1) != 0)
					belief.add(all.get(i));
			Problem<List<String>, String> p = sensorlessVacuum(belief);
			if (h.applyAsDouble(new Node<>(p.getInitialState())) == new BreadthFirstSearch<List<String>, String>()
					.findActions(p).get().size())
				exact++;
		}
		Assert.assertEquals(95, exact);
	}

	/** The belief-state problem of a sensorless agent in the deterministic vacuum world. */
	private static Problem<List<String>, String> sensorlessVacuum(List<String> initial) {
		return new GeneralProblem<>(new ArrayList<>(new TreeSet<>(initial)), b -> VACUUM_ACTIONS, (b, a) -> {
			TreeSet<String> next = new TreeSet<>();
			for (String s : b)
				next.add(vacuumResult(s, a));
			return new ArrayList<>(next);
		}, b -> b.stream().allMatch(s -> s.endsWith("00")));
	}

	// 4-Beyond-Classical-Search/ex_15
	@Test
	public void testCh04Ex15() {
		// a U-shaped obstacle opening towards S: P is the bottom of the pocket, the way to G goes around by A, B
		java.util.Map<String, int[]> at = new HashMap<>();
		at.put("S", new int[] { 0, 0 });
		at.put("P", new int[] { 5, 0 });
		at.put("A", new int[] { 2, 5 });
		at.put("B", new int[] { 8, 5 });
		at.put("G", new int[] { 10, 0 });
		java.util.Map<String, List<String>> edges = new HashMap<>();
		edges.put("S", Arrays.asList("P", "A"));
		edges.put("P", Arrays.asList("S"));
		edges.put("A", Arrays.asList("S", "B"));
		edges.put("B", Arrays.asList("A", "G"));
		edges.put("G", Arrays.asList("B"));
		java.util.function.BiFunction<String, String, Double> dist = (v, w) -> Math.hypot(at.get(v)[0] - at.get(w)[0],
				at.get(v)[1] - at.get(w)[1]);
		GeneralProblem<String, String> scene = new GeneralProblem<>("S", v -> new ArrayList<>(edges.get(v)), (v, w) -> w,
				Predicate.isEqual("G"), (v, a, w) -> dist.apply(v, w));
		HillClimbingSearch<String, String> hc = new HillClimbingSearch<>(n -> -dist.apply(n.getState(), "G"));
		hc.findState(scene);
		Assert.assertEquals("P", hc.getLastState());
		LRTAStarAgent<String, String, String> agent = new LRTAStarAgent<>(scene, s -> s,
				v -> Math.round(dist.apply(v, "G")));
		String state = "S";
		int steps = 0;
		for (; steps < 50; steps++) {
			java.util.Optional<String> a = agent.act(state);
			if (!a.isPresent())
				break;
			state = a.get();
		}
		Assert.assertEquals("G", state);
		Assert.assertTrue(steps < 50);
	}

	private static final String[] PLANE = { "right", "up", "left", "down" };
	private static final int[][] PLANE_MOVES = { { 1, 0 }, { 0, 1 }, { -1, 0 }, { 0, -1 } };

	private static List<Integer> planeMove(List<Integer> p, String a) {
		int k = Arrays.asList(PLANE).indexOf(a);
		return Arrays.asList(p.get(0) + PLANE_MOVES[k][0], p.get(1) + PLANE_MOVES[k][1]);
	}

	/** Online iterative deepening: depth-bounded DFS from the start, walking back after each branch. */
	private static boolean onlineDls(List<Integer> p, int depth, Set<List<Integer>> onPath, List<String> out, int limit) {
		if (p.equals(Arrays.asList(1, -1)))
			return true;
		if (depth == 0 || out.size() > limit)
			return false;
		for (int k = 0; k < 4; k++) {
			List<Integer> next = planeMove(p, PLANE[k]);
			if (onPath.contains(next))
				continue;
			out.add(PLANE[k]);
			onPath.add(next);
			if (onlineDls(next, depth - 1, onPath, out, limit))
				return true;
			onPath.remove(next);
			out.add(PLANE[(k + 2) % 4]);
		}
		return false;
	}

	// 4-Beyond-Classical-Search/ex_16
	@Test
	public void testCh04Ex16() {
		int n = 200;
		java.util.Map<String, DynamicAction> actions = new HashMap<>();
		for (String a : PLANE)
			actions.put(a, new DynamicAction(a));
		GeneralProblem<List<Integer>, DynamicAction> plane = new GeneralProblem<>(null, s -> {
			List<DynamicAction> acts = new ArrayList<>();
			for (String a : PLANE)
				acts.add(actions.get(a));
			return acts;
		}, null, Predicate.isEqual(Arrays.asList(1, -1)));
		OnlineDFSAgent<List<Integer>, List<Integer>, DynamicAction> agent = new OnlineDFSAgent<>(plane, s -> s);
		List<Integer> state = Arrays.asList(0, 0);
		for (int t = 0; t < n; t++) {
			java.util.Optional<DynamicAction> a = agent.act(state);
			if (!a.isPresent())
				break;
			state = planeMove(state, a.get().getName());
		}
		// online DFS tries right first, and keeps going right
		Assert.assertEquals(Arrays.asList(n, 0), state);
		List<String> out = new ArrayList<>();
		for (int d = 0; out.size() <= n; d++) {
			Set<List<Integer>> onPath = new HashSet<>(Collections.singleton(Arrays.asList(0, 0)));
			if (onlineDls(Arrays.asList(0, 0), d, onPath, out, n))
				break;
		}
		Assert.assertTrue(out.size() <= n);
		List<Integer> p = Arrays.asList(0, 0);
		for (String a : out)
			p = planeMove(p, a);
		Assert.assertEquals(Arrays.asList(1, -1), p);
	}

	// The world of exercise 3.9, with the goal in the top right corner.
	private static final double[][][] POLYGONS = { { { 2, 1 }, { 4, 1 }, { 4, 4 }, { 2, 4 } },
			{ { 5, 2 }, { 7, 3 }, { 6, 6 } }, { { 1, 5 }, { 3, 5 }, { 3, 7 }, { 1, 7 } } };
	private static final Point GOAL412 = new Point(8, 7);

	private static List<ConvexPolygon> polygons() {
		List<ConvexPolygon> obstacles = new ArrayList<>();
		for (double[][] polygon : POLYGONS) {
			List<Point> vertices = new ArrayList<>();
			for (double[] v : polygon)
				vertices.add(new Point(v[0], v[1]));
			obstacles.add(new ConvexPolygon(vertices));
		}
		return obstacles;
	}

	/**
	 * Runs the agent until it has reached the goal 20 times: the world, the agent
	 * and, per episode, the start and the distance travelled.
	 */
	private static Object[] navigate(double error, PolygonNavigationAgent.Recovery recovery, long seed) {
		PolygonWorld world = new PolygonWorld(polygons(), GOAL412, 10, 10, error, new Random(seed));
		PolygonNavigationAgent agent = new PolygonNavigationAgent(world.getObstacles(), GOAL412, recovery);
		world.addAgent(agent);
		List<Object[]> runs = new ArrayList<>();
		Point start = world.getLocation(agent);
		double travelled = 0;
		for (int step = 0; step < 1000 && world.getGoalsReached() < 20; step++) {
			int goals = world.getGoalsReached();
			world.step();
			if (world.getGoalsReached() > goals) {
				runs.add(new Object[] { start, world.getDistance() - travelled });
				start = world.getLocation(agent);
				travelled = world.getDistance();
			}
		}
		return new Object[] { world, agent, runs };
	}

	// 4-Beyond-Classical-Search/ex_12
	@SuppressWarnings("unchecked")
	@Test
	public void testCh04Ex12() {
		Object[] r = navigate(0, PolygonNavigationAgent.Recovery.REPLAN, 12);
		PolygonWorld world = (PolygonWorld) r[0];
		PolygonNavigationAgent agent = (PolygonNavigationAgent) r[1];
		List<Object[]> runs = (List<Object[]>) r[2];
		Assert.assertEquals(20, world.getGoalsReached());
		Assert.assertEquals(20, runs.size());
		Assert.assertEquals(1000 * 20 - world.getDistance(), world.getPerformanceMeasure(agent), 1e-6);
		// each run is a shortest path from where the agent landed
		for (Object[] run : runs) {
			Point start = (Point) run[0];
			double best = 0;
			Point p = start;
			for (Point q : PolygonNavigationAgent.shortestPath(start, GOAL412, world.getObstacles())) {
				best += p.distance(q);
				p = q;
			}
			Assert.assertEquals(best, (Double) run[1], 1e-6);
			Assert.assertTrue((Double) run[1] >= start.distance(GOAL412) - 1e-9);
		}
		// with motion errors every recovery scheme still reaches the goal every time
		java.util.Map<PolygonNavigationAgent.Recovery, Double> totals = new java.util.EnumMap<>(
				PolygonNavigationAgent.Recovery.class);
		for (PolygonNavigationAgent.Recovery recovery : PolygonNavigationAgent.Recovery.values()) {
			double total = 0;
			int runsWithTwoErrors = 0;
			for (long seed = 0; seed < 10; seed++) {
				r = navigate(0.3, recovery, seed);
				world = (PolygonWorld) r[0];
				agent = (PolygonNavigationAgent) r[1];
				Assert.assertEquals(20, world.getGoalsReached());
				Assert.assertEquals(1000 * 20 - world.getDistance(), world.getPerformanceMeasure(agent), 1e-6);
				total += world.getDistance();
				for (String episode : String.join(" ", agent.getLog()).split("at the goal"))
					if (episode.split("motion error", -1).length - 1 >= 2)
						runsWithTwoErrors++;
			}
			// the agent overcomes two motion errors in a run
			Assert.assertTrue(runsWithTwoErrors > 0);
			totals.put(recovery, total);
		}
		// going back to where the error happened costs more than replanning from where one is
		Assert.assertTrue(totals.toString(),
				totals.get(PolygonNavigationAgent.Recovery.REPLAN) < totals.get(PolygonNavigationAgent.Recovery.BACK));
	}
	// 4-Beyond-Classical-Search/ex_13
	@Test
	public void testCh04Ex13() {
		// the internal walls of the 3 x 3 maze lie on the 12 edges between adjacent squares
		int edges = 0;
		for (int a = 0; a < 9; a++)
			for (int b = a + 1; b < 9; b++)
				if (Math.abs(a / 3 - b / 3) + Math.abs(a % 3 - b % 3) == 1)
					edges++;
		Assert.assertEquals(12, edges); // as in the community answer
		Assert.assertEquals(4096, 1 << edges); // as in the community answer
		Assert.assertEquals(36864, 9 * (1 << edges)); // as in the community answer
		Assert.assertEquals(4782969, 9 * (int) Math.pow(3, edges)); // as in the community answer
		// the two moves out of the corner (1,1) that a wall may block
		Assert.assertEquals(4, 1 << 2); // as in the community answer
	}

	// 4-Beyond-Classical-Search/ex_14
	@Test
	public void testCh04Ex14() {
		// as in the community answer: the depth-first contingency plan from (3,3) to (1,1)
		// in the 3 x 3 maze with unknown internal walls, trying Left, Down, Right, Up, over
		// all 2^12 wall configurations; a plan is the sequence of percepts, the legal moves
		List<int[]> edges = new ArrayList<>();
		for (int x = 1; x <= 3; x++)
			for (int y = 1; y <= 3; y++) {
				if (x < 3)
					edges.add(new int[] { x, y, x + 1, y });
				if (y < 3)
					edges.add(new int[] { x, y, x, y + 1 });
			}
		Assert.assertEquals(12, edges.size());
		Set<List<String>> leaves = new HashSet<>();
		int longest = 0;
		for (int bits = 0; bits < 1 << 12; bits++) {
			Set<String> walls = new HashSet<>();
			for (int e = 0; e < 12; e++)
				if ((bits >> e & 1) != 0) {
					int[] w = edges.get(e);
					walls.add(w[0] + "" + w[1] + w[2] + w[3]);
					walls.add(w[2] + "" + w[3] + w[0] + w[1]);
				}
			List<String> percepts = new ArrayList<>();
			int moves = 0;
			int[] c = { 3, 3 };
			Set<String> visited = new HashSet<>(Collections.singleton("33"));
			ArrayDeque<int[]> path = new ArrayDeque<>(Collections.singleton(c));
			percepts.add(legalMoves(c, walls).toString());
			while (!(c[0] == 1 && c[1] == 1)) {
				int[] next = null;
				for (List<Integer> m : legalMoves(c, walls))
					if (next == null && !visited.contains((c[0] + m.get(0)) + "" + (c[1] + m.get(1))))
						next = new int[] { c[0] + m.get(0), c[1] + m.get(1) };
				if (next != null) {
					c = next;
					visited.add(c[0] + "" + c[1]);
					path.push(c);
				} else {
					path.pop();
					if (path.isEmpty())
						break;
					c = path.peek();
				}
				moves++;
				percepts.add(legalMoves(c, walls).toString());
			}
			leaves.add(percepts);
			longest = Math.max(longest, moves);
		}
		Set<List<String>> nodes = new HashSet<>();
		Set<String> roots = new HashSet<>();
		for (List<String> leaf : leaves) {
			roots.add(leaf.get(0));
			for (int i = 0; i <= leaf.size(); i++)
				nodes.add(new ArrayList<>(leaf.subList(0, i)));
		}
		Assert.assertEquals(4, roots.size());
		Assert.assertEquals(706, leaves.size());
		Assert.assertEquals(2989, nodes.size());
		Assert.assertEquals(14, longest);
	}

	/** The moves Left, Down, Right, Up that leave the square c of the maze without crossing a wall. */
	private static List<List<Integer>> legalMoves(int[] c, Set<String> walls) {
		int[][] moves = { { -1, 0 }, { 0, -1 }, { 1, 0 }, { 0, 1 } };
		List<List<Integer>> legal = new ArrayList<>();
		for (int[] m : moves) {
			int x = c[0] + m[0], y = c[1] + m[1];
			if (x >= 1 && x <= 3 && y >= 1 && y <= 3 && !walls.contains(c[0] + "" + c[1] + x + y))
				legal.add(Arrays.asList(m[0], m[1]));
		}
		return legal;
	}
}

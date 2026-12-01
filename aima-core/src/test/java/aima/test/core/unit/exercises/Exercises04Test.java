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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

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

	// 4-Beyond-Classical-Search/ex_10
	@Test
	public void testCh04Ex10() {
		Set<Integer> all = new TreeSet<>();
		for (int s = 0; s < 8; s++)
			all.add(s);
		Assert.assertFalse(sensorless(all).isPresent());
	}

	// 4-Beyond-Classical-Search/ex_11
	@Test
	public void testCh04Ex11() {
		// the states in which the agent is in the left square
		Assert.assertFalse(sensorless(new TreeSet<>(Arrays.asList(0, 2, 4, 6))).isPresent());
	}
}

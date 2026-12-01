package aima.test.core.unit.search.local;

import aima.core.environment.grid.GridDirection;
import aima.core.environment.grid.GridProblem;
import aima.core.environment.grid.PeakFindingProblem;
import aima.core.search.framework.Node;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.local.FirstChoiceHillClimbingSearch;
import aima.core.search.local.HillClimbingSearch;
import aima.core.search.local.LocalBeamSearch;
import aima.core.search.local.RandomRestartHillClimbingSearch;
import aima.core.search.local.StochasticHillClimbingSearch;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.ToDoubleFunction;

/**
 * Tests of the local search variants of aima-python on its PeakFindingProblem
 * and GridProblem.
 *
 * @author Donato Meoli
 */
public class LocalSearchVariantsTest {

	private static final double[][] TWO_ROWS = { { 0, 5, 10, 20 }, { -3, 7, 11, 5 } };
	private static final double[][] THREE_ROWS = { { 0, 5, 10, 8 }, { -3, 7, 9, 999 }, { 1, 2, 5, 11 } };
	private static final double[][] UNIMODAL = { { 1, 2, 3 }, { 2, 3, 4 }, { 3, 4, 5 } };

	private static XYLocation at(int x, int y) {
		return new XYLocation(x, y);
	}

	private static XYLocation climb(XYLocation initial, double[][] grid) {
		PeakFindingProblem problem = new PeakFindingProblem(initial, grid);
		HillClimbingSearch<XYLocation, GridDirection> search = new HillClimbingSearch<>(problem::value);
		Assert.assertFalse(search.findActions(problem).isPresent());
		return search.getLastState();
	}

	@Test
	public void testHillClimbingOnPeakFindingProblems() {
		Assert.assertEquals(at(0, 3), climb(at(0, 0), TWO_ROWS));
		Assert.assertEquals(at(0, 2), climb(at(0, 0), THREE_ROWS));
		Assert.assertEquals(at(1, 3), climb(at(2, 0), THREE_ROWS));
	}

	@Test
	public void testPeakFindingProblemStaysWithinTheGrid() {
		PeakFindingProblem problem = new PeakFindingProblem(at(0, 0), TWO_ROWS);
		List<GridDirection> corner = problem.getActions(at(0, 0));
		Assert.assertEquals(2, corner.size());
		Assert.assertTrue(corner.contains(GridDirection.N));
		Assert.assertTrue(corner.contains(GridDirection.E));
		Assert.assertEquals(8,
				new PeakFindingProblem(at(1, 1), THREE_ROWS, GridDirection.EIGHT).getActions(at(1, 1)).size());
		Assert.assertEquals(5.0, problem.value(at(1, 3)), 0);
	}

	@Test
	public void testVariantsClimbTheSinglePeak() {
		Random random = new Random(0);
		PeakFindingProblem problem = new PeakFindingProblem(at(0, 0), UNIMODAL);
		ToDoubleFunction<Node<XYLocation, GridDirection>> value = problem::value;

		StochasticHillClimbingSearch<XYLocation, GridDirection> stochastic = new StochasticHillClimbingSearch<>(
				value, random);
		stochastic.findActions(problem);
		Assert.assertEquals(at(2, 2), stochastic.getLastState());

		FirstChoiceHillClimbingSearch<XYLocation, GridDirection> firstChoice = new FirstChoiceHillClimbingSearch<>(
				value, random);
		firstChoice.findActions(problem);
		Assert.assertEquals(at(2, 2), firstChoice.getLastState());

		LocalBeamSearch<XYLocation, GridDirection> beam = new LocalBeamSearch<>(value, 3);
		beam.findActions(problem);
		Assert.assertEquals(at(2, 2), beam.getLastState());

		RandomRestartHillClimbingSearch<XYLocation, GridDirection> restarts = new RandomRestartHillClimbingSearch<>(
				value, () -> at(random.nextInt(3), random.nextInt(3)), 5);
		restarts.findActions(problem);
		Assert.assertEquals(at(2, 2), restarts.getLastState());
		Assert.assertEquals(5, restarts.getMetrics().getInt(RandomRestartHillClimbingSearch.METRIC_RESTARTS));
	}

	@Test
	public void testRandomRestartHillClimbingStopsAtTheFirstGoal() {
		// on an open grid every hill-climbing search reaches the goal
		GridProblem problem = new GridProblem(at(0, 0), at(4, 4), 5, 5, Collections.emptyList());
		Random random = new Random(3);
		RandomRestartHillClimbingSearch<XYLocation, GridDirection> search = new RandomRestartHillClimbingSearch<>(
				n -> -problem.h(n), () -> at(random.nextInt(5), random.nextInt(5)), 10);
		Optional<List<GridDirection>> actions = search.findActions(problem);
		Assert.assertTrue(actions.isPresent());
		Assert.assertEquals(1, search.getMetrics().getInt(RandomRestartHillClimbingSearch.METRIC_RESTARTS));
		Assert.assertEquals(at(4, 4), search.getLastState());
		XYLocation state = search.getLastInitialState();
		for (GridDirection d : actions.get())
			state = problem.getResult(state, d);
		Assert.assertEquals(at(4, 4), state);
	}

	@Test
	public void testLocalBeamSearchHaltsOnAGoal() {
		GridProblem problem = new GridProblem(at(0, 0), at(3, 2), 4, 4, Collections.emptyList());
		LocalBeamSearch<XYLocation, GridDirection> search = new LocalBeamSearch<>(n -> -problem.h(n), 2);
		List<GridDirection> actions = search.findActions(problem).get();
		Assert.assertEquals(5, actions.size());
		XYLocation state = problem.getInitialState();
		for (GridDirection d : actions)
			state = problem.getResult(state, d);
		Assert.assertEquals(at(3, 2), state);
		Assert.assertEquals(at(3, 2), search.getLastState());
	}

	@Test
	public void testStochasticVariantsAreReproducibleWithASeed() {
		PeakFindingProblem problem = new PeakFindingProblem(at(2, 0), THREE_ROWS, GridDirection.EIGHT);
		for (long seed = 0; seed < 5; seed++) {
			StochasticHillClimbingSearch<XYLocation, GridDirection> first = new StochasticHillClimbingSearch<>(
					problem::value, new Random(seed));
			StochasticHillClimbingSearch<XYLocation, GridDirection> second = new StochasticHillClimbingSearch<>(
					problem::value, new Random(seed));
			first.findState(problem);
			second.findState(problem);
			Assert.assertEquals(first.getLastState(), second.getLastState());
			// no neighbor is better than the local maximum
			for (GridDirection d : problem.getActions(first.getLastState()))
				Assert.assertTrue(problem.value(problem.getResult(first.getLastState(), d)) <= problem
						.value(first.getLastState()));
		}
	}

	// edge cases

	@Test
	public void testHillClimbingFromThePeak() {
		Assert.assertEquals(at(1, 3), climb(at(1, 3), THREE_ROWS));
	}

	@Test
	public void testSingleCellGrid() {
		double[][] one = { { 7 } };
		Assert.assertEquals(at(0, 0), climb(at(0, 0), one));
		PeakFindingProblem problem = new PeakFindingProblem(at(0, 0), one);
		LocalBeamSearch<XYLocation, GridDirection> beam = new LocalBeamSearch<>(problem::value, 3);
		beam.findState(problem);
		Assert.assertEquals(at(0, 0), beam.getLastState());
	}

	@Test
	public void testPlateauStopsHillClimbing() {
		// all values equal: no neighbour is better, so the search stays put
		double[][] flat = { { 1, 1 }, { 1, 1 } };
		Assert.assertEquals(at(0, 1), climb(at(0, 1), flat));
	}

	@Test(expected = IllegalArgumentException.class)
	public void testEmptyGridIsRejected() {
		new PeakFindingProblem(at(0, 0), new double[0][0]);
	}

	// edge cases

	@Test
	public void testStochasticVariantsAtTheGoal() {
		// the start is the goal: the empty plan, and no move
		GridProblem problem = new GridProblem(at(2, 2), at(2, 2), 4, 4, Collections.emptyList());
		ToDoubleFunction<Node<XYLocation, GridDirection>> value = n -> -problem.h(n);
		StochasticHillClimbingSearch<XYLocation, GridDirection> stochastic = new StochasticHillClimbingSearch<>(
				value, new Random(6));
		Assert.assertEquals(Optional.of(Collections.emptyList()), stochastic.findActions(problem));
		Assert.assertEquals(at(2, 2), stochastic.getLastState());
		FirstChoiceHillClimbingSearch<XYLocation, GridDirection> firstChoice = new FirstChoiceHillClimbingSearch<>(
				value, new Random(6));
		Assert.assertEquals(Optional.of(Collections.emptyList()), firstChoice.findActions(problem));
		Assert.assertEquals(at(2, 2), firstChoice.getLastState());
	}

	@Test
	public void testStochasticVariantsWithoutSuccessors() {
		// no action at the start, which is not a goal: failure, at the start
		GeneralProblem<XYLocation, GridDirection> stuck = new GeneralProblem<>(at(0, 0),
				s -> Collections.<GridDirection>emptyList(), (s, a) -> s, s -> s.equals(at(1, 1)));
		StochasticHillClimbingSearch<XYLocation, GridDirection> stochastic = new StochasticHillClimbingSearch<>(
				n -> 0, new Random(7));
		Assert.assertFalse(stochastic.findActions(stuck).isPresent());
		Assert.assertEquals(at(0, 0), stochastic.getLastState());
		FirstChoiceHillClimbingSearch<XYLocation, GridDirection> firstChoice = new FirstChoiceHillClimbingSearch<>(
				n -> 0, new Random(7));
		Assert.assertFalse(firstChoice.findActions(stuck).isPresent());
		Assert.assertEquals(at(0, 0), firstChoice.getLastState());
	}

	@Test
	public void testRandomRestartHillClimbingFromTheGoalAndWithNoRestarts() {
		GridProblem problem = new GridProblem(at(0, 0), at(3, 3), 4, 4, Collections.emptyList());
		RandomRestartHillClimbingSearch<XYLocation, GridDirection> fromGoal = new RandomRestartHillClimbingSearch<>(
				n -> -problem.h(n), () -> at(3, 3), 5);
		Assert.assertEquals(Optional.of(Collections.emptyList()), fromGoal.findActions(problem));
		Assert.assertEquals(1, fromGoal.getMetrics().getInt(RandomRestartHillClimbingSearch.METRIC_RESTARTS));
		// no restart allowed: no hill climbing is run, and the result is failure
		RandomRestartHillClimbingSearch<XYLocation, GridDirection> none = new RandomRestartHillClimbingSearch<>(
				n -> -problem.h(n), () -> at(3, 3), 0);
		Assert.assertFalse(none.findActions(problem).isPresent());
		Assert.assertEquals(0, none.getMetrics().getInt(RandomRestartHillClimbingSearch.METRIC_RESTARTS));
		Assert.assertNull(none.getLastState());
	}
	@Test
	public void testLocalBeamSearchWithABeamOfOne() {
		// a beam of a single state follows the best successor, as hill climbing
		// does on this problem without local maxima
		GridProblem problem = new GridProblem(at(0, 0), at(3, 2), 4, 4, Collections.emptyList());
		LocalBeamSearch<XYLocation, GridDirection> search = new LocalBeamSearch<>(n -> -problem.h(n), 1);
		Assert.assertEquals(5, search.findActions(problem).get().size());
		Assert.assertEquals(at(3, 2), search.getLastState());
	}
}

package aima.test.core.unit.search.informed;

import aima.core.agent.Action;
import aima.core.environment.eightpuzzle.BidirectionalEightPuzzleProblem;
import aima.core.environment.eightpuzzle.EightPuzzleBoard;
import aima.core.environment.eightpuzzle.EightPuzzleFunctions;
import aima.core.environment.grid.GridProblem;
import aima.core.environment.map.Map;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import aima.core.environment.map.SimplifiedRoadMapOfRomania;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.AStarSearch;
import aima.core.search.informed.IterativeDeepeningAStarSearch;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @author Donato Meoli
 */
public class IterativeDeepeningAStarSearchTest {

	private final Map romania = new SimplifiedRoadMapOfRomania();

	@Test
	public void testFromAradToBucharest() {
		Problem<String, MoveToAction> problem = new GeneralProblem<>(SimplifiedRoadMapOfRomania.ARAD,
				MapFunctions.createActionsFunction(romania), MapFunctions.createResultFunction(),
				Predicate.isEqual(SimplifiedRoadMapOfRomania.BUCHAREST),
				MapFunctions.createDistanceStepCostFunction(romania));
		IterativeDeepeningAStarSearch<String, MoveToAction> search = new IterativeDeepeningAStarSearch<>(
				MapFunctions.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romania));
		List<MoveToAction> actions = search.findActions(problem).get();
		Assert.assertEquals("Sibiu, RimnicuVilcea, Pitesti, Bucharest",
				actions.stream().map(MoveToAction::getToLocation).collect(Collectors.joining(", ")));
		Assert.assertEquals(418.0,
				search.getMetrics().getDouble(IterativeDeepeningAStarSearch.METRIC_PATH_COST), 1e-9);
	}

	@Test
	public void testOptimalOnTheEightPuzzle() {
		Problem<EightPuzzleBoard, Action> problem = new BidirectionalEightPuzzleProblem(
				new EightPuzzleBoard(new int[] { 1, 4, 2, 7, 5, 8, 3, 0, 6 }));
		List<Action> actions = new IterativeDeepeningAStarSearch<EightPuzzleBoard, Action>(
				EightPuzzleFunctions::getManhattanDistance).findActions(problem).get();
		List<Action> astar = new AStarSearch<>(new GraphSearch<EightPuzzleBoard, Action>(),
				EightPuzzleFunctions::getManhattanDistance).findActions(problem).get();
		Assert.assertEquals(astar.size(), actions.size());
		EightPuzzleBoard state = problem.getInitialState();
		for (Action a : actions)
			state = problem.getResult(state, a);
		Assert.assertEquals(EightPuzzleFunctions.GOAL_STATE, state);
	}

	@Test
	public void testFailsWithoutASolution() {
		// the goal is walled off, so the search ends when no bound is left
		GridProblem boxed = new GridProblem(new XYLocation(0, 0), new XYLocation(2, 2), 3, 3,
				Arrays.asList(new XYLocation(1, 2), new XYLocation(2, 1)));
		Optional<?> actions = new IterativeDeepeningAStarSearch<>(boxed::h).findActions(boxed);
		Assert.assertFalse(actions.isPresent());
	}
}

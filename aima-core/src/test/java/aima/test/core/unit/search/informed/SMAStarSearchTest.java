package aima.test.core.unit.search.informed;

import aima.core.agent.Action;
import aima.core.environment.eightpuzzle.BidirectionalEightPuzzleProblem;
import aima.core.environment.eightpuzzle.EightPuzzleBoard;
import aima.core.environment.eightpuzzle.EightPuzzleFunctions;
import aima.core.environment.map.Map;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import aima.core.environment.map.SimplifiedRoadMapOfRomania;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.informed.SMAStarSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @author Donato Meoli
 */
public class SMAStarSearchTest {

	private final Map romania = new SimplifiedRoadMapOfRomania();

	private Problem<String, MoveToAction> aradToBucharest() {
		return new GeneralProblem<>(SimplifiedRoadMapOfRomania.ARAD, MapFunctions.createActionsFunction(romania),
				MapFunctions.createResultFunction(), Predicate.isEqual(SimplifiedRoadMapOfRomania.BUCHAREST),
				MapFunctions.createDistanceStepCostFunction(romania));
	}

	private SMAStarSearch<String, MoveToAction> sma(int memory) {
		return new SMAStarSearch<>(
				MapFunctions.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romania), memory);
	}

	private static String locations(List<MoveToAction> actions) {
		return actions.stream().map(MoveToAction::getToLocation).collect(Collectors.joining(", "));
	}

	@Test
	public void testBestSolutionWithinTheMemory() {
		// the solutions need at least four nodes, Arad and three more
		Assert.assertFalse(sma(3).findActions(aradToBucharest()).isPresent());
		// with four nodes only the path through Fagaras fits
		SMAStarSearch<String, MoveToAction> four = sma(4);
		Assert.assertEquals("Sibiu, Fagaras, Bucharest", locations(four.findActions(aradToBucharest()).get()));
		Assert.assertEquals(450.0, four.getMetrics().getDouble(SMAStarSearch.METRIC_PATH_COST), 1e-9);
		// with five nodes the optimal one does
		for (int memory : new int[] { 5, 8 }) {
			SMAStarSearch<String, MoveToAction> search = sma(memory);
			Assert.assertEquals("Sibiu, RimnicuVilcea, Pitesti, Bucharest",
					locations(search.findActions(aradToBucharest()).get()));
			Assert.assertEquals(418.0, search.getMetrics().getDouble(SMAStarSearch.METRIC_PATH_COST), 1e-9);
		}
	}

	@Test
	public void testAmpleMemoryIsAStar() {
		Assert.assertEquals("Sibiu, RimnicuVilcea, Pitesti, Bucharest",
				locations(sma(100).findActions(aradToBucharest()).get()));
	}

	@Test
	public void testEightPuzzle() {
		Problem<EightPuzzleBoard, Action> problem = new BidirectionalEightPuzzleProblem(
				new EightPuzzleBoard(new int[] { 1, 4, 2, 7, 5, 8, 3, 0, 6 }));
		List<Action> actions = new SMAStarSearch<EightPuzzleBoard, Action>(
				EightPuzzleFunctions::getManhattanDistance, 1000).findActions(problem).get();
		Assert.assertEquals(9, actions.size());
		EightPuzzleBoard state = problem.getInitialState();
		for (Action a : actions)
			state = problem.getResult(state, a);
		Assert.assertEquals(EightPuzzleFunctions.GOAL_STATE, state);
	}
}

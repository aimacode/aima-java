package aima.test.core.unit.search.uninformed;

import aima.core.agent.Action;
import aima.core.environment.eightpuzzle.BidirectionalEightPuzzleProblem;
import aima.core.environment.eightpuzzle.EightPuzzleBoard;
import aima.core.environment.eightpuzzle.EightPuzzleFunctions;
import aima.core.environment.map.BidirectionalMapProblem;
import aima.core.environment.map.ExtendableMap;
import aima.core.environment.map.Map;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import aima.core.environment.map.SimplifiedRoadMapOfRomania;
import aima.core.search.framework.Node;
import aima.core.search.uninformed.BidirectionalBestFirstSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import java.util.Collections;

/**
 * @author Donato Meoli
 */
public class BidirectionalBestFirstSearchTest {

	private final Map romania = new SimplifiedRoadMapOfRomania();

	private static String locations(List<MoveToAction> actions) {
		return actions.stream().map(MoveToAction::getToLocation).collect(Collectors.joining(", "));
	}

	// AIMA4e Figure 3.14 with fF = fB = g: bidirectional uniform-cost search
	@Test
	public void testUniformCostFromAradToBucharest() {
		BidirectionalBestFirstSearch<String, MoveToAction> search = new BidirectionalBestFirstSearch<>();
		Optional<List<MoveToAction>> actions = search.findActions(new BidirectionalMapProblem(romania,
				SimplifiedRoadMapOfRomania.ARAD, SimplifiedRoadMapOfRomania.BUCHAREST));
		Assert.assertTrue(actions.isPresent());
		Assert.assertEquals("Sibiu, RimnicuVilcea, Pitesti, Bucharest", locations(actions.get()));
		Assert.assertEquals(418.0,
				search.getMetrics().getDouble(BidirectionalBestFirstSearch.METRIC_PATH_COST), 1e-9);
	}

	@Test
	public void testForwardHeuristic() {
		ToDoubleFunction<Node<String, MoveToAction>> h = MapFunctions
				.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romania);
		BidirectionalBestFirstSearch<String, MoveToAction> search = new BidirectionalBestFirstSearch<>(
				n -> n.getPathCost() + h.applyAsDouble(n), Node::getPathCost);
		Optional<List<MoveToAction>> actions = search.findActions(new BidirectionalMapProblem(romania,
				SimplifiedRoadMapOfRomania.ARAD, SimplifiedRoadMapOfRomania.BUCHAREST));
		Assert.assertEquals("Sibiu, RimnicuVilcea, Pitesti, Bucharest", locations(actions.get()));
	}

	@Test
	public void testEightPuzzle() {
		BidirectionalEightPuzzleProblem problem = new BidirectionalEightPuzzleProblem(
				new EightPuzzleBoard(new int[] { 1, 4, 2, 7, 5, 8, 3, 0, 6 }));
		Optional<List<Action>> actions = new BidirectionalBestFirstSearch<EightPuzzleBoard, Action>()
				.findActions(problem);
		Assert.assertEquals(9, actions.get().size());
		EightPuzzleBoard state = problem.getInitialState();
		for (Action a : actions.get())
			state = problem.getResult(state, a);
		Assert.assertEquals(EightPuzzleFunctions.GOAL_STATE, state);
	}

	@Test
	public void testStartingAtTheGoal() {
		Optional<List<MoveToAction>> actions = new BidirectionalBestFirstSearch<String, MoveToAction>()
				.findActions(new BidirectionalMapProblem(romania, SimplifiedRoadMapOfRomania.ARAD,
						SimplifiedRoadMapOfRomania.ARAD));
		Assert.assertTrue(actions.isPresent());
		Assert.assertTrue(actions.get().isEmpty());
	}

	@Test
	public void testUnreachableGoal() {
		ExtendableMap map = new ExtendableMap();
		map.addBidirectionalLink("A", "B", 1.0);
		map.addBidirectionalLink("C", "D", 1.0);
		Assert.assertFalse(new BidirectionalBestFirstSearch<String, MoveToAction>()
				.findActions(new BidirectionalMapProblem(map, "A", "D")).isPresent());
	}

	// edge cases

	/** A - B - C with unit links and A - C of length 2 (a tie), and Z, which only leads to A. */
	private static ExtendableMap edgeCaseMap() {
		ExtendableMap map = new ExtendableMap();
		map.addBidirectionalLink("A", "B", 1.0);
		map.addBidirectionalLink("B", "C", 1.0);
		map.addBidirectionalLink("A", "C", 2.0);
		map.addUnidirectionalLink("Z", "A", 1.0);
		return map;
	}

	private static Problem<String, MoveToAction> edgeCaseProblem(String from, String to) {
		ExtendableMap map = edgeCaseMap();
		return new BidirectionalMapProblem(map, from, to);
	}

	private static double edgeCaseCost(Problem<String, MoveToAction> p, List<MoveToAction> actions) {
		String s = p.getInitialState();
		double c = 0;
		for (MoveToAction a : actions) {
			String t = p.getResult(s, a);
			c += p.getStepCosts(s, a, t);
			s = t;
		}
		Assert.assertTrue(p.testGoal(s));
		return c;
	}

	@Test
	public void testEdgeCaseStartIsGoal() {
		Assert.assertEquals(Optional.of(Collections.emptyList()), new BidirectionalBestFirstSearch<String, MoveToAction>().findActions(edgeCaseProblem("A", "A")));
	}

	@Test
	public void testEdgeCaseGoalUnreachable() {
		Assert.assertFalse(new BidirectionalBestFirstSearch<String, MoveToAction>().findActions(edgeCaseProblem("A", "Z")).isPresent());
	}

	@Test
	public void testEdgeCaseTieBetweenEqualCostPaths() {
		Problem<String, MoveToAction> p = edgeCaseProblem("A", "C");
		Optional<List<MoveToAction>> actions = new BidirectionalBestFirstSearch<String, MoveToAction>().findActions(p);
		Assert.assertTrue(actions.isPresent());
		Assert.assertEquals(2.0, edgeCaseCost(p, actions.get()), 0.0);
	}
}

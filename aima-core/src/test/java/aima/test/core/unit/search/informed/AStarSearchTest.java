package aima.test.core.unit.search.informed;

import aima.core.agent.Action;
import aima.core.environment.eightpuzzle.BidirectionalEightPuzzleProblem;
import aima.core.environment.eightpuzzle.EightPuzzleBoard;
import aima.core.environment.eightpuzzle.EightPuzzleFunctions;
import aima.core.environment.map.*;
import aima.core.search.framework.Node;
import aima.core.search.agent.SearchAgent;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.framework.qsearch.GraphSearch4e;
import aima.core.search.framework.qsearch.QueueSearch;
import aima.core.search.framework.qsearch.TreeSearch;
import aima.core.search.informed.AStarSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import aima.core.environment.map.ExtendableMap;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import java.util.Optional;
import java.util.Collections;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ruediger Lunde
 */
public class AStarSearchTest {

	@Test
	public void testAStarSearch() {
		// added to narrow down bug report filed by L.N.Sudarshan of
		// Thoughtworks and Xin Lu of UCI
		try {
			// EightPuzzleBoard extreme = new EightPuzzleBoard(new int[]
			// {2,0,5,6,4,8,3,7,1});
			// EightPuzzleBoard extreme = new EightPuzzleBoard(new int[]
			// {0,8,7,6,5,4,3,2,1});
			EightPuzzleBoard board = new EightPuzzleBoard(new int[] { 7, 1, 8,
					0, 4, 6, 2, 3, 5 });

			Problem<EightPuzzleBoard, Action> problem = new BidirectionalEightPuzzleProblem(board);
			SearchForActions<EightPuzzleBoard, Action> search = new AStarSearch<>(new GraphSearch<>(),
					EightPuzzleFunctions::getManhattanDistance);
			SearchAgent<Object, EightPuzzleBoard, Action> agent = new SearchAgent<>(problem, search);
			Assert.assertEquals(23, agent.getActions().size());
			Assert.assertEquals("1133", // "926" GraphSearchReduced Frontier
					agent.getInstrumentation().getProperty("nodesExpanded"));
			Assert.assertEquals("676", // "534" GraphSearchReduced Frontier
					agent.getInstrumentation().getProperty("queueSize"));
			Assert.assertEquals("677", // "535" GraphSearchReduced Frontier
					agent.getInstrumentation().getProperty("maxQueueSize"));
		} catch (Exception e) {
			e.printStackTrace();
			Assert.fail("Exception thrown");
		}
	}

	@Test
	public void testAIMA3eFigure3_15() throws Exception {
		Map romaniaMap = new SimplifiedRoadMapOfRomania();
		Problem<String, MoveToAction> problem = new GeneralProblem<>(
				SimplifiedRoadMapOfRomania.SIBIU,
				MapFunctions.createActionsFunction(romaniaMap),
				MapFunctions.createResultFunction(),
				Predicate.isEqual(SimplifiedRoadMapOfRomania.BUCHAREST),
				MapFunctions.createDistanceStepCostFunction(romaniaMap));

		SearchForActions<String, MoveToAction> search = new AStarSearch<>(new GraphSearch<>(),
				MapFunctions.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romaniaMap));
		SearchAgent<Object, String, MoveToAction> agent = new SearchAgent<>(problem, search);

		List<MoveToAction> actions = agent.getActions();

		Assert.assertEquals(
				"[Action[name=moveTo, location=RimnicuVilcea], Action[name=moveTo, location=Pitesti], Action[name=moveTo, location=Bucharest]]",
				actions.toString());
		Assert.assertEquals("278.0",
				search.getMetrics().get(QueueSearch.METRIC_PATH_COST));
	}

	@Test
	public void testAIMA3eFigure3_24() throws Exception {
		Map romaniaMap = new SimplifiedRoadMapOfRomania();
		Problem<String, MoveToAction> problem = new GeneralProblem<>(
						SimplifiedRoadMapOfRomania.ARAD,
						MapFunctions.createActionsFunction(romaniaMap),
						MapFunctions.createResultFunction(),
						Predicate.isEqual(SimplifiedRoadMapOfRomania.BUCHAREST),
						MapFunctions.createDistanceStepCostFunction(romaniaMap));

		SearchForActions<String, MoveToAction> search = new AStarSearch<>(new TreeSearch<>(),
				MapFunctions.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romaniaMap));
		SearchAgent<Object, String, MoveToAction> agent = new SearchAgent<>(problem, search);
		Assert.assertEquals(
				"[Action[name=moveTo, location=Sibiu], Action[name=moveTo, location=RimnicuVilcea], Action[name=moveTo, location=Pitesti], Action[name=moveTo, location=Bucharest]]",
				agent.getActions().toString());
		Assert.assertEquals(4, agent.getActions().size());
		Assert.assertEquals("5",
				agent.getInstrumentation().getProperty("nodesExpanded"));
		Assert.assertEquals("10",
				agent.getInstrumentation().getProperty("queueSize"));
		Assert.assertEquals("11",
				agent.getInstrumentation().getProperty("maxQueueSize"));
	}

	@Test
	public void testAIMA3eFigure3_24_using_GraphSearch() throws Exception {
		Map romaniaMap = new SimplifiedRoadMapOfRomania();
		Problem<String, MoveToAction> problem = new GeneralProblem<>(
				SimplifiedRoadMapOfRomania.ARAD,
				MapFunctions.createActionsFunction(romaniaMap),
				MapFunctions.createResultFunction(),
				Predicate.isEqual(SimplifiedRoadMapOfRomania.BUCHAREST),
				MapFunctions.createDistanceStepCostFunction(romaniaMap));

		SearchForActions<String, MoveToAction> search = new AStarSearch<>(new GraphSearch<>(),
				MapFunctions.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romaniaMap));
		SearchAgent<Object, String, MoveToAction> agent = new SearchAgent<>(problem, search);
		Assert.assertEquals(
				"[Action[name=moveTo, location=Sibiu], Action[name=moveTo, location=RimnicuVilcea], Action[name=moveTo, location=Pitesti], Action[name=moveTo, location=Bucharest]]",
				agent.getActions().toString());
		Assert.assertEquals(4, agent.getActions().size());
		Assert.assertEquals("5",
				agent.getInstrumentation().getProperty("nodesExpanded"));
		Assert.assertEquals("6",
				agent.getInstrumentation().getProperty("queueSize"));
		Assert.assertEquals("7",
				agent.getInstrumentation().getProperty("maxQueueSize"));
	}

	@Test
	public void testCheckFrontierPathCost() throws Exception {
		ExtendableMap map = new ExtendableMap();
		map.addBidirectionalLink("start", "b", 2.5);
		map.addBidirectionalLink("start", "c", 1.0);
		map.addBidirectionalLink("b", "d", 2.0);
		map.addBidirectionalLink("c", "d", 4.0);
		map.addBidirectionalLink("c", "e", 1.0);
		map.addBidirectionalLink("d", "goal", 1.0);
		map.addBidirectionalLink("e", "goal", 5.0);
		Problem<String, MoveToAction> problem = new GeneralProblem<>("start",
				MapFunctions.createActionsFunction(map),
				MapFunctions.createResultFunction(), Predicate.isEqual("goal"),
				MapFunctions.createDistanceStepCostFunction(map));

		ToDoubleFunction<Node<String, MoveToAction>> h = node -> 0.0; // Don't have one for this test

		SearchForActions<String, MoveToAction> search = new AStarSearch<>(new GraphSearch<>(), h);
		SearchAgent<Object, String, MoveToAction> agent = new SearchAgent<>(problem, search);

		List<MoveToAction> actions = agent.getActions();

		Assert.assertEquals(
				"[Action[name=moveTo, location=b], Action[name=moveTo, location=d], Action[name=moveTo, location=goal]]",
				actions.toString());
		Assert.assertEquals("5.5",
				search.getMetrics().get(QueueSearch.METRIC_PATH_COST));
	}

	// h is admissible but not consistent: h(A) = 4 > c(A, C) + h(C) = 2, so
	// C is first reached through B, at cost 3, and only later through A, at
	// cost 2. A graph search that never reopens an explored state keeps the
	// first path, while GraphSearch4e puts C back in the frontier.
	@Test
	public void testInconsistentHeuristic() {
		ExtendableMap map = new ExtendableMap();
		map.addUnidirectionalLink("S", "A", 1.0);
		map.addUnidirectionalLink("S", "B", 1.0);
		map.addUnidirectionalLink("A", "C", 1.0);
		map.addUnidirectionalLink("B", "C", 2.0);
		map.addUnidirectionalLink("C", "G", 3.0);
		java.util.Map<String, Double> h = java.util.Map.of("S", 2.0, "A", 4.0, "B", 1.0, "C", 1.0, "G", 0.0);
		Problem<String, MoveToAction> problem = new GeneralProblem<>("S",
				MapFunctions.createActionsFunction(map), MapFunctions.createResultFunction(),
				Predicate.isEqual("G"), MapFunctions.createDistanceStepCostFunction(map));

		AStarSearch<String, MoveToAction> search = new AStarSearch<>(new GraphSearch4e<>(),
				node -> h.get(node.getState()));
		search.findActions(problem);
		Assert.assertEquals("5.0", search.getMetrics().get(QueueSearch.METRIC_PATH_COST));

		search = new AStarSearch<>(new GraphSearch<>(), node -> h.get(node.getState()));
		search.findActions(problem);
		Assert.assertEquals("6.0", search.getMetrics().get(QueueSearch.METRIC_PATH_COST));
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
		return new GeneralProblem<>(from, MapFunctions.createActionsFunction(map), MapFunctions.createResultFunction(), Predicate.isEqual(to), MapFunctions.createDistanceStepCostFunction(map));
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
		Assert.assertEquals(Optional.of(Collections.emptyList()), new AStarSearch<String, MoveToAction>(new GraphSearch<>(), n -> 0.0).findActions(edgeCaseProblem("A", "A")));
	}

	@Test
	public void testEdgeCaseGoalUnreachable() {
		Assert.assertFalse(new AStarSearch<String, MoveToAction>(new GraphSearch<>(), n -> 0.0).findActions(edgeCaseProblem("A", "Z")).isPresent());
	}

	@Test
	public void testEdgeCaseTieBetweenEqualCostPaths() {
		Problem<String, MoveToAction> p = edgeCaseProblem("A", "C");
		Optional<List<MoveToAction>> actions = new AStarSearch<String, MoveToAction>(new GraphSearch<>(), n -> 0.0).findActions(p);
		Assert.assertTrue(actions.isPresent());
		Assert.assertEquals(2.0, edgeCaseCost(p, actions.get()), 0.0);
	}

	// BEST-FIRST-SEARCH as GraphSearch4e (figure 3.7): the start is a goal, the
	// goal cannot be reached, and two paths to the goal tie on f = g

	@Test
	public void testBestFirstSearchOfFigure3_7FromTheGoalAndWithoutASolution() {
		Assert.assertEquals(Optional.of(Collections.emptyList()), new AStarSearch<String, MoveToAction>(
				new GraphSearch4e<>(), n -> 0.0).findActions(edgeCaseProblem("A", "A")));
		Assert.assertEquals(Optional.empty(), new AStarSearch<String, MoveToAction>(new GraphSearch4e<>(), n -> 0.0)
				.findActions(edgeCaseProblem("A", "Z")));
	}

	@Test
	public void testBestFirstSearchOfFigure3_7OnATie() {
		// S - A - G and S - B - G both cost 2: either is returned, at cost 2
		ExtendableMap map = new ExtendableMap();
		map.addUnidirectionalLink("S", "A", 1.0);
		map.addUnidirectionalLink("S", "B", 1.0);
		map.addUnidirectionalLink("A", "G", 1.0);
		map.addUnidirectionalLink("B", "G", 1.0);
		Problem<String, MoveToAction> p = new GeneralProblem<>("S", MapFunctions.createActionsFunction(map),
				MapFunctions.createResultFunction(), Predicate.isEqual("G"),
				MapFunctions.createDistanceStepCostFunction(map));
		Optional<List<MoveToAction>> actions = new AStarSearch<String, MoveToAction>(new GraphSearch4e<>(), n -> 0.0)
				.findActions(p);
		Assert.assertTrue(actions.isPresent());
		Assert.assertEquals(2, actions.get().size());
		Assert.assertTrue(Arrays.asList("A", "B").contains(actions.get().get(0).getToLocation()));
		Assert.assertEquals(2.0, edgeCaseCost(p, actions.get()), 0.0);
	}
}

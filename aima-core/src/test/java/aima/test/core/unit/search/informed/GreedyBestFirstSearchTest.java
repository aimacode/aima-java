package aima.test.core.unit.search.informed;

import aima.core.agent.Action;
import aima.core.environment.eightpuzzle.BidirectionalEightPuzzleProblem;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import aima.core.search.framework.problem.GeneralProblem;
import org.junit.Assert;
import org.junit.Test;

import aima.core.environment.eightpuzzle.EightPuzzleBoard;
import aima.core.environment.eightpuzzle.EightPuzzleFunctions;
import aima.core.environment.map.Map;
import aima.core.environment.map.SimplifiedRoadMapOfRomania;
import aima.core.search.framework.QueueBasedSearch;
import aima.core.search.agent.SearchAgent;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.problem.Problem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.framework.qsearch.GraphSearchReducedFrontier;
import aima.core.search.framework.qsearch.TreeSearch;
import aima.core.search.informed.GreedyBestFirstSearch;

import java.util.function.Predicate;
import aima.core.environment.map.ExtendableMap;
import java.util.Optional;
import java.util.List;
import java.util.Collections;

/**
 * @author Donato Meoli
 * @author Ruediger Lunde
 * @author Ciaran O'Reilly
 */
public class GreedyBestFirstSearchTest {

	@Test
	public void testGreedyBestFirstSearch() {
		try {
			// EightPuzzleBoard extreme = new EightPuzzleBoard(new int[]
			// {2,0,5,6,4,8,3,7,1});
			// EightPuzzleBoard extreme = new EightPuzzleBoard(new int[]
			// {0,8,7,6,5,4,3,2,1});
			EightPuzzleBoard board = new EightPuzzleBoard(new int[] { 7, 1, 8, 0, 4, 6, 2, 3, 5 });

			Problem<EightPuzzleBoard, Action> problem = new BidirectionalEightPuzzleProblem(board);
			SearchForActions<EightPuzzleBoard, Action> search = new GreedyBestFirstSearch<>
					(new GraphSearch<>(), EightPuzzleFunctions::getManhattanDistance);
			SearchAgent<Object, EightPuzzleBoard, Action> agent = new SearchAgent<>(problem, search);

			Assert.assertEquals(49, agent.getActions().size()); // GraphSearchReducedFrontier: "49"
			Assert.assertEquals("332", // GraphSearchReducedFrontier: "197"
					agent.getInstrumentation().getProperty("nodesExpanded"));
			Assert.assertEquals("241", // GraphSearchReducedFrontier: "140"
					agent.getInstrumentation().getProperty("queueSize"));
			Assert.assertEquals("242", // GraphSearchReducedFrontier: "141"
					agent.getInstrumentation().getProperty("maxQueueSize"));
		} catch (Exception e) {
			e.printStackTrace();
			Assert.fail("Exception thrown.");
		}
	}

	@Test
	public void testGreedyBestFirstSearchReducedFrontier() {
		try {
			// EightPuzzleBoard extreme = new EightPuzzleBoard(new int[]
			// {2,0,5,6,4,8,3,7,1});
			// EightPuzzleBoard extreme = new EightPuzzleBoard(new int[]
			// {0,8,7,6,5,4,3,2,1});
			EightPuzzleBoard board = new EightPuzzleBoard(new int[] { 7, 1, 8, 0, 4, 6, 2, 3, 5 });

			Problem<EightPuzzleBoard, Action> problem = new BidirectionalEightPuzzleProblem(board);
			QueueBasedSearch<EightPuzzleBoard, Action> search = new GreedyBestFirstSearch<>
					(new GraphSearchReducedFrontier<>(), EightPuzzleFunctions::getManhattanDistance);

			SearchAgent<Object, EightPuzzleBoard, Action> agent = new SearchAgent<>(problem, search);
			Assert.assertEquals(49, agent.getActions().size());
			Assert.assertEquals("197", agent.getInstrumentation().getProperty("nodesExpanded"));
			Assert.assertEquals("140", agent.getInstrumentation().getProperty("queueSize"));
			Assert.assertEquals("141", agent.getInstrumentation().getProperty("maxQueueSize"));
		} catch (Exception e) {
			e.printStackTrace();
			Assert.fail("Exception thrown.");
		}
	}

	@Test
	public void testAIMA3eFigure3_23() throws Exception {
		Map romaniaMap = new SimplifiedRoadMapOfRomania();
		Problem<String, MoveToAction> problem = new GeneralProblem<>(SimplifiedRoadMapOfRomania.ARAD,
				MapFunctions.createActionsFunction(romaniaMap), MapFunctions.createResultFunction(),
				Predicate.isEqual(SimplifiedRoadMapOfRomania.BUCHAREST),
				MapFunctions.createDistanceStepCostFunction(romaniaMap));

		SearchForActions<String, MoveToAction> search = new GreedyBestFirstSearch<>(new TreeSearch<>(),
				MapFunctions.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romaniaMap));
		SearchAgent<Object, String, MoveToAction> agent = new SearchAgent<>(problem, search);
		Assert.assertEquals(
				"[Action[name=moveTo, location=Sibiu], Action[name=moveTo, location=Fagaras], Action[name=moveTo, location=Bucharest]]",
				agent.getActions().toString());
		Assert.assertEquals(3, agent.getActions().size());
		Assert.assertEquals("3", agent.getInstrumentation().getProperty("nodesExpanded"));
		Assert.assertEquals("6", agent.getInstrumentation().getProperty("queueSize"));
		Assert.assertEquals("7", agent.getInstrumentation().getProperty("maxQueueSize"));
	}

	@Test
	public void testAIMA3eFigure3_23_using_GraphSearch() throws Exception {
		Map romaniaMap = new SimplifiedRoadMapOfRomania();
		Problem<String, MoveToAction> problem = new GeneralProblem<>(SimplifiedRoadMapOfRomania.ARAD,
				MapFunctions.createActionsFunction(romaniaMap), MapFunctions.createResultFunction(),
				Predicate.isEqual(SimplifiedRoadMapOfRomania.BUCHAREST),
				MapFunctions.createDistanceStepCostFunction(romaniaMap));

		SearchForActions<String, MoveToAction> search = new GreedyBestFirstSearch<>(new GraphSearch<>(),
				MapFunctions.createSLDHeuristicFunction(SimplifiedRoadMapOfRomania.BUCHAREST, romaniaMap));
		SearchAgent<Object, String, MoveToAction> agent = new SearchAgent<>(problem, search);
		Assert.assertEquals(
				"[Action[name=moveTo, location=Sibiu], Action[name=moveTo, location=Fagaras], Action[name=moveTo, location=Bucharest]]",
				agent.getActions().toString());
		Assert.assertEquals(3, agent.getActions().size());
		Assert.assertEquals("3", agent.getInstrumentation().getProperty("nodesExpanded"));
		Assert.assertEquals("4", agent.getInstrumentation().getProperty("queueSize"));
		Assert.assertEquals("5", agent.getInstrumentation().getProperty("maxQueueSize"));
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
		Assert.assertEquals(Optional.of(Collections.emptyList()), new GreedyBestFirstSearch<String, MoveToAction>(new GraphSearch<>(), n -> 0.0).findActions(edgeCaseProblem("A", "A")));
	}

	@Test
	public void testEdgeCaseGoalUnreachable() {
		Assert.assertFalse(new GreedyBestFirstSearch<String, MoveToAction>(new GraphSearch<>(), n -> 0.0).findActions(edgeCaseProblem("A", "Z")).isPresent());
	}

	// edge cases of BEST-FIRST-SEARCH, with graph and with tree search

	/** States 0..3 on a line, and 9 with no link to them. */
	private static Problem<Integer, Integer> line(int start, int goal) {
		return new GeneralProblem<>(start,
				s -> s == 9 ? Collections.<Integer>emptyList() : s == 0 ? Collections.singletonList(1)
						: s == 3 ? Collections.singletonList(-1) : java.util.Arrays.asList(-1, 1),
				(s, a) -> s + a, Predicate.isEqual(goal));
	}

	@Test
	public void testBestFirstSearchFromTheGoal() {
		for (QueueBasedSearch<Integer, Integer> search : java.util.Arrays.<QueueBasedSearch<Integer, Integer>>asList(
				new GreedyBestFirstSearch<>(new GraphSearch<>(), n -> Math.abs(n.getState() - 2)),
				new GreedyBestFirstSearch<>(new TreeSearch<>(), n -> Math.abs(n.getState() - 2)))) {
			Assert.assertEquals(Optional.of(Collections.emptyList()), search.findActions(line(2, 2)));
		}
	}

	@Test
	public void testBestFirstSearchWithoutASolution() {
		// the goal 2 cannot be reached from the isolated state 9: failure,
		// which differs from the empty plan
		SearchForActions<Integer, Integer> search = new GreedyBestFirstSearch<>(new GraphSearch<>(),
				n -> Math.abs(n.getState() - 2));
		Assert.assertEquals(Optional.empty(), search.findActions(line(9, 2)));
	}
}

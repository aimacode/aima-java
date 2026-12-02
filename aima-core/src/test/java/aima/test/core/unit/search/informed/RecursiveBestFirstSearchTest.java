package aima.test.core.unit.search.informed;

import aima.core.agent.*;
import aima.core.environment.map.*;
import aima.core.search.framework.Node;
import aima.core.search.informed.AStarSearch;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.search.informed.RecursiveBestFirstSearch;
import aima.core.util.math.geom.shapes.Point2D;

import java.util.function.ToDoubleFunction;
import aima.core.environment.map.ExtendableMap;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import java.util.Optional;
import java.util.List;
import java.util.Collections;
import java.util.function.Predicate;

/**
 * @author Ruediger Lunde
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 * 
 */
public class RecursiveBestFirstSearchTest {

	private StringBuffer envChanges;

	private Map aMap;

	private RecursiveBestFirstSearch<String, MoveToAction> recursiveBestFirstSearch;
	private RecursiveBestFirstSearch<String, MoveToAction> recursiveBestFirstSearchAvoidingLoops;

	@Before
	public void setUp() {
		envChanges = new StringBuffer();
		aMap = new SimplifiedRoadMapOfRomania();

		ToDoubleFunction<Node<String, MoveToAction>> heuristicFunction = (node) -> {
				Point2D pt1 = aMap.getPosition((String) node.getState());
				Point2D pt2 = aMap.getPosition(SimplifiedRoadMapOfRomania.BUCHAREST);
				return pt1.distance(pt2);
		};

		recursiveBestFirstSearch = new RecursiveBestFirstSearch<>
				(AStarSearch.createEvalFn(heuristicFunction));
		recursiveBestFirstSearchAvoidingLoops = new RecursiveBestFirstSearch<>
				(AStarSearch.createEvalFn(heuristicFunction), true);
	}

	@Test
	public void testStartingAtGoal() {
		MapEnvironment me = new MapEnvironment(aMap);
		SimpleMapAgent ma = new SimpleMapAgent(me.getMap(), recursiveBestFirstSearch,
				SimplifiedRoadMapOfRomania.BUCHAREST).setNotifier(me);

		me.addAgent(ma, SimplifiedRoadMapOfRomania.BUCHAREST);
		me.addEnvironmentListener(new TestEnvironmentView());
		me.stepUntilDone();

		Assert.assertEquals(
				"CurrentLocation=In(Bucharest), Goal=In(Bucharest):Search{maxRecursiveDepth=0, nodesExpanded=0, pathCost=0.0}:",
				envChanges.toString());
	}

	@Test
	public void testAIMA3eFigure3_27() {
		MapEnvironment me = new MapEnvironment(aMap);
		SimpleMapAgent ma = new SimpleMapAgent(me.getMap(), recursiveBestFirstSearch,
				SimplifiedRoadMapOfRomania.BUCHAREST).setNotifier(me);

		me.addAgent(ma, SimplifiedRoadMapOfRomania.ARAD);
		me.addEnvironmentListener(new TestEnvironmentView());
		me.stepUntilDone();

		Assert.assertEquals(
				"CurrentLocation=In(Arad), Goal=In(Bucharest):Search{maxRecursiveDepth=4, nodesExpanded=6, pathCost=418.0}:Action[name=moveTo, location=Sibiu]:Action[name=moveTo, location=RimnicuVilcea]:Action[name=moveTo, location=Pitesti]:Action[name=moveTo, location=Bucharest]:",
				envChanges.toString());
	}

	@Test
	public void testAIMA3eAradNeamtA() {
		MapEnvironment me = new MapEnvironment(aMap);
		SimpleMapAgent ma = new SimpleMapAgent(me.getMap(), recursiveBestFirstSearch,
				SimplifiedRoadMapOfRomania.NEAMT).setNotifier(me);

		me.addAgent(ma, SimplifiedRoadMapOfRomania.ARAD);
		me.addEnvironmentListener(new TestEnvironmentView());
		me.stepUntilDone();

		Assert.assertEquals(
				"CurrentLocation=In(Arad), Goal=In(Neamt):Search{maxRecursiveDepth=12, nodesExpanded=340208, pathCost=824.0}:Action[name=moveTo, location=Sibiu]:Action[name=moveTo, location=RimnicuVilcea]:Action[name=moveTo, location=Pitesti]:Action[name=moveTo, location=Bucharest]:Action[name=moveTo, location=Urziceni]:Action[name=moveTo, location=Vaslui]:Action[name=moveTo, location=Iasi]:Action[name=moveTo, location=Neamt]:",
				envChanges.toString());
	}

	@Test
	public void testAIMA3eAradNeamtB() {
		MapEnvironment me = new MapEnvironment(aMap);
		SimpleMapAgent ma = new SimpleMapAgent(me.getMap(), recursiveBestFirstSearchAvoidingLoops,
				SimplifiedRoadMapOfRomania.NEAMT).setNotifier(me);

		me.addAgent(ma, SimplifiedRoadMapOfRomania.ARAD);
		me.addEnvironmentListener(new TestEnvironmentView());
		me.stepUntilDone();

		// loops avoided, now much less number of expanded nodes ...
		Assert.assertEquals(
				"CurrentLocation=In(Arad), Goal=In(Neamt):Search{maxRecursiveDepth=9, nodesExpanded=1367, pathCost=824.0}:Action[name=moveTo, location=Sibiu]:Action[name=moveTo, location=RimnicuVilcea]:Action[name=moveTo, location=Pitesti]:Action[name=moveTo, location=Bucharest]:Action[name=moveTo, location=Urziceni]:Action[name=moveTo, location=Vaslui]:Action[name=moveTo, location=Iasi]:Action[name=moveTo, location=Neamt]:",
				envChanges.toString());
	}

	private class TestEnvironmentView implements EnvironmentListener<Object, Object> {
		public void notify(String msg) {
			envChanges.append(msg).append(":");
		}

		public void agentAdded(Agent agent, Environment source) {
			// Nothing
		}

		public void agentActed(Agent agent, Object percept, Object action, Environment source) {
			envChanges.append(action).append(":");
		}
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
		Assert.assertEquals(Optional.of(Collections.emptyList()), new RecursiveBestFirstSearch<String, MoveToAction>(AStarSearch.createEvalFn(n -> 0.0), true).findActions(edgeCaseProblem("A", "A")));
	}

	@Test
	public void testEdgeCaseGoalUnreachable() {
		Assert.assertFalse(new RecursiveBestFirstSearch<String, MoveToAction>(AStarSearch.createEvalFn(n -> 0.0), true).findActions(edgeCaseProblem("A", "Z")).isPresent());
	}

	@Test
	public void testEdgeCaseTieBetweenEqualCostPaths() {
		Problem<String, MoveToAction> p = edgeCaseProblem("A", "C");
		Optional<List<MoveToAction>> actions = new RecursiveBestFirstSearch<String, MoveToAction>(AStarSearch.createEvalFn(n -> 0.0), true).findActions(p);
		Assert.assertTrue(actions.isPresent());
		Assert.assertEquals(2.0, edgeCaseCost(p, actions.get()), 0.0);
	}
}

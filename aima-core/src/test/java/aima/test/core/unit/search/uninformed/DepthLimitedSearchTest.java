package aima.test.core.unit.search.uninformed;

import aima.core.environment.nqueens.NQueensBoard;
import aima.core.environment.nqueens.NQueensFunctions;
import aima.core.environment.nqueens.QueenAction;
import aima.core.search.framework.Node;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.uninformed.DepthLimitedSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Optional;
import aima.core.environment.map.ExtendableMap;
import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import java.util.Collections;
import java.util.function.Predicate;

/**
 * Tests depth-limited search.
 * @author Donato Meoli
 * @author Ruediger Lunde
 * @author Ciaran O'Reilly
 */
public class DepthLimitedSearchTest {

	@Test
	public void testSuccessfulDepthLimitedSearch() throws Exception {
		Problem<NQueensBoard, QueenAction> problem = new GeneralProblem<>(new NQueensBoard(8),
				NQueensFunctions::getIFActions, NQueensFunctions::getResult, NQueensFunctions::testGoal);
		SearchForActions<NQueensBoard, QueenAction> search = new DepthLimitedSearch<>(8);
		Optional<List<QueenAction>> actions = search.findActions(problem);
		Assert.assertTrue(actions.isPresent());
		assertCorrectPlacement(actions.get());
		Assert.assertEquals("113", search.getMetrics().get("nodesExpanded"));
	}

	@Test
	public void testCutOff() throws Exception {
		Problem<NQueensBoard, QueenAction> problem = new GeneralProblem<>(new NQueensBoard(8),
				NQueensFunctions::getIFActions, NQueensFunctions::getResult, NQueensFunctions::testGoal);
		DepthLimitedSearch<NQueensBoard, QueenAction> search = new DepthLimitedSearch<>(1);
		Optional<Node<NQueensBoard, QueenAction>> result = search.findNode(problem);
		Assert.assertEquals(true, search.isCutoffResult(result));
	}

	@Test
	public void testFailure() throws Exception {
		Problem<NQueensBoard, QueenAction> problem = new GeneralProblem<>(new NQueensBoard(3),
				NQueensFunctions::getIFActions, NQueensFunctions::getResult, NQueensFunctions::testGoal);
		DepthLimitedSearch<NQueensBoard, QueenAction> search = new DepthLimitedSearch<>(5);
		Optional<List<QueenAction>> actions = search.findActions(problem);
		Assert.assertFalse(actions.isPresent()); // failure
	}

	//
	// PRIVATE METHODS
	//
	private void assertCorrectPlacement(List<QueenAction> actions) {
		Assert.assertEquals(8, actions.size());
		Assert.assertEquals("Action[name=placeQueenAt, location=(0, 0)]", actions.get(0).toString());
		Assert.assertEquals("Action[name=placeQueenAt, location=(1, 4)]", actions.get(1).toString());
		Assert.assertEquals("Action[name=placeQueenAt, location=(2, 7)]", actions.get(2).toString());
		Assert.assertEquals("Action[name=placeQueenAt, location=(3, 5)]", actions.get(3).toString());
		Assert.assertEquals("Action[name=placeQueenAt, location=(4, 2)]", actions.get(4).toString());
		Assert.assertEquals("Action[name=placeQueenAt, location=(5, 6)]", actions.get(5).toString());
		Assert.assertEquals("Action[name=placeQueenAt, location=(6, 1)]", actions.get(6).toString());
		Assert.assertEquals("Action[name=placeQueenAt, location=(7, 3)]", actions.get(7).toString());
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
		Assert.assertEquals(Optional.of(Collections.emptyList()), new DepthLimitedSearch<String, MoveToAction>(5).findActions(edgeCaseProblem("A", "A")));
	}

	@Test
	public void testEdgeCaseGoalUnreachable() {
		Assert.assertFalse(new DepthLimitedSearch<String, MoveToAction>(5).findActions(edgeCaseProblem("A", "Z")).isPresent());
	}

	@Test
	public void testEdgeCaseLimitZero() {
		DepthLimitedSearch<String, MoveToAction> dls = new DepthLimitedSearch<>(0);
		Assert.assertEquals(Optional.of(Collections.emptyList()), dls.findActions(edgeCaseProblem("A", "A")));
		Assert.assertTrue(dls.isCutoffResult(dls.findNode(edgeCaseProblem("A", "C"))));
	}
}

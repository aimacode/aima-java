package aima.test.core.unit.environment.pour;

import aima.core.environment.pour.PourAction;
import aima.core.environment.pour.PourProblem;
import aima.core.search.uninformed.BreadthFirstSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

/**
 * @author Donato Meoli
 */
public class PourProblemTest {

	@Test
	public void testMeasuresFourWithJugsOfThreeAndFive() {
		PourProblem problem = new PourProblem(new int[] { 0, 0 }, new int[] { 3, 5 }, Collections.singleton(4));
		List<PourAction> actions = new BreadthFirstSearch<List<Integer>, PourAction>().findActions(problem).get();
		Assert.assertEquals(6, actions.size());
		List<Integer> state = problem.getInitialState();
		for (PourAction a : actions)
			state = problem.getResult(state, a);
		Assert.assertTrue(state.contains(4));
		Assert.assertTrue(problem.testGoal(state));
	}

	@Test
	public void testResults() {
		PourProblem problem = new PourProblem(new int[] { 0, 0 }, new int[] { 3, 5 }, Collections.singleton(4));
		Assert.assertEquals(PourProblem.levels(3, 0),
				problem.getResult(PourProblem.levels(0, 0), new PourAction(PourAction.Kind.FILL, 0)));
		Assert.assertEquals(PourProblem.levels(0, 3),
				problem.getResult(PourProblem.levels(3, 0), new PourAction(PourAction.Kind.POUR, 0, 1)));
		Assert.assertEquals(PourProblem.levels(1, 5),
				problem.getResult(PourProblem.levels(3, 3), new PourAction(PourAction.Kind.POUR, 0, 1)));
		Assert.assertEquals(PourProblem.levels(3, 0),
				problem.getResult(PourProblem.levels(3, 3), new PourAction(PourAction.Kind.DUMP, 1)));
	}
}

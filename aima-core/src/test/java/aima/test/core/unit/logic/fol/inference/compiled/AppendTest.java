package aima.test.core.unit.logic.fol.inference.compiled;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import aima.core.logic.fol.inference.compiled.Append;
import aima.core.logic.fol.inference.compiled.Cons;
import aima.core.logic.fol.inference.compiled.LogicVariable;
import aima.core.logic.fol.inference.compiled.Trail;

/**
 * The compiled APPEND of Figure 9.8, after aima-python's test_compiled_append.
 * 
 * @author Donato Meoli
 */
public class AppendTest {

	private static List<Object> list(Object... items) {
		return new ArrayList<>(Arrays.asList(items));
	}

	private static void assertSolution(Object[] expected, Object[] solution) {
		Assert.assertEquals(3, solution.length);
		for (int i = 0; i < 3; i++)
			Assert.assertEquals(expected[i], solution[i]);
	}

	@Test
	public void testAppendFindsEverySplitOfAList() {
		Append append = new Append();
		List<Object[]> solutions = append.appendSolutions(new LogicVariable(), new LogicVariable(), list(1, 2, 3));
		Assert.assertEquals(4, solutions.size());
		assertSolution(new Object[] { list(), list(1, 2, 3), list(1, 2, 3) }, solutions.get(0));
		assertSolution(new Object[] { list(1), list(2, 3), list(1, 2, 3) }, solutions.get(1));
		assertSolution(new Object[] { list(1, 2), list(3), list(1, 2, 3) }, solutions.get(2));
		assertSolution(new Object[] { list(1, 2, 3), list(), list(1, 2, 3) }, solutions.get(3));
		// every binding was undone
		Assert.assertEquals(0, append.getTrail().pointer());
	}

	@Test
	public void testAppendConcatenatesTwoLists() {
		Append append = new Append();
		List<Object[]> solutions = append.appendSolutions(list(1, 2), list(3), new LogicVariable());
		Assert.assertEquals(1, solutions.size());
		assertSolution(new Object[] { list(1, 2), list(3), list(1, 2, 3) }, solutions.get(0));
		Assert.assertTrue(append.appendSolutions(list(1), list(2), list(1, 3)).isEmpty());
		Assert.assertEquals(0, append.getTrail().pointer());
	}

	@Test
	public void testAppendCallsTheContinuationWithTheVariablesBound() {
		Append append = new Append();
		LogicVariable x = new LogicVariable();
		List<Object> found = new ArrayList<>();
		// Append(X, [c], [a, b, c])
		append.append(x, Cons.list("c"), Cons.list("a", "b", "c"), () -> found.add(Trail.resolve(x)));
		Assert.assertEquals(1, found.size());
		Assert.assertEquals(list("a", "b"), found.get(0));
	}

	@Test
	public void testTrailUndoesTheBindings() {
		Trail trail = new Trail();
		LogicVariable x = new LogicVariable();
		LogicVariable y = new LogicVariable();
		Assert.assertTrue(trail.unify(Cons.list(x, 2), Cons.list(1, y)));
		Assert.assertEquals(1, Trail.deref(x));
		Assert.assertEquals(2, Trail.deref(y));
		Assert.assertFalse(trail.unify(x, 3));
		trail.reset(0);
		Assert.assertSame(x, Trail.deref(x));
		Assert.assertEquals(0, trail.pointer());
		Assert.assertEquals("[1, 2]", Cons.list(1, 2).toString());
	}
	@Test
	public void testAppendOfEmptyLists() {
		Append append = new Append();
		// [] + [] = Z gives Z = []
		List<Object[]> solutions = append.appendSolutions(list(), list(), new LogicVariable());
		Assert.assertEquals(1, solutions.size());
		assertSolution(new Object[] { list(), list(), list() }, solutions.get(0));
		// the empty list splits only into two empty lists
		solutions = append.appendSolutions(new LogicVariable(), new LogicVariable(), list());
		Assert.assertEquals(1, solutions.size());
		assertSolution(new Object[] { list(), list(), list() }, solutions.get(0));
		// [] + [1] is not []
		Assert.assertTrue(append.appendSolutions(list(), list(1), list()).isEmpty());
		Assert.assertEquals(0, append.getTrail().pointer());
	}
}

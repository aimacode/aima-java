package aima.test.core.unit.search.csp;

import java.util.Optional;

import org.junit.Assert;
import org.junit.Test;

import aima.core.environment.sudoku.SudokuDifficulty;
import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Domain;
import aima.core.search.csp.Variable;
import aima.core.search.csp.examples.MapCSP;
import aima.core.search.csp.examples.NQueensCSP;
import aima.core.search.csp.examples.SudokuCSP;
import aima.core.search.csp.solver.AC3BackjumpingBacktrackingSolver;
import aima.core.search.csp.solver.BackjumpingBacktrackingSolver;

/**
 * Checks that backjumping with AC-3 finds a solution whenever one exists and reports none otherwise.
 *
 * @author Donato Meoli
 */
public class AC3BackjumpingBacktrackingSolverTest {

	private static <VAR extends Variable, VAL> void assertSolves(CSP<VAR, VAL> csp,
			AC3BackjumpingBacktrackingSolver<VAR, VAL> solver) {
		Optional<Assignment<VAR, VAL>> result = solver.solve(csp);
		Assert.assertTrue(result.isPresent());
		Assert.assertTrue(result.get().isSolution(csp));
	}

	@Test
	public void testMapColoring() {
		assertSolves(new MapCSP(), new AC3BackjumpingBacktrackingSolver<>());
		assertSolves(new MapCSP(), new AC3BackjumpingBacktrackingSolver<Variable, String>().setAll());
	}

	@Test
	public void testMapColoringWithTwoColorsHasNoSolution() {
		MapCSP csp = new MapCSP();
		for (Variable var : csp.getVariables())
			csp.setDomain(var, new Domain<>(MapCSP.RED, MapCSP.GREEN));
		Assert.assertFalse(new AC3BackjumpingBacktrackingSolver<Variable, String>().solve(csp).isPresent());
		Assert.assertFalse(new BackjumpingBacktrackingSolver<Variable, String>().solve(csp).isPresent());
	}

	@Test
	public void testNQueens() {
		for (int n : new int[] { 4, 6, 8 })
			assertSolves(new NQueensCSP(n), new AC3BackjumpingBacktrackingSolver<Variable, Integer>().setAll());
		// no placement of 3 queens on a 3x3 board
		Assert.assertFalse(new AC3BackjumpingBacktrackingSolver<Variable, Integer>().solve(new NQueensCSP(3))
				.isPresent());
	}

	@Test
	public void testSudoku() {
		for (SudokuDifficulty difficulty : SudokuDifficulty.values()) {
			SudokuCSP csp = new SudokuCSP();
			Assignment<Variable, Integer> start = csp.getStartingAssignment(difficulty);
			csp.setDomainsForStartingAssignment(start);
			Optional<Assignment<Variable, Integer>> result = new AC3BackjumpingBacktrackingSolver<Variable, Integer>()
					.setAll().solve(csp);
			Assert.assertTrue(difficulty.toString(), result.isPresent());
			Assert.assertTrue(difficulty.toString(), result.get().isSolution(csp));
			for (Variable var : start.getVariables())
				Assert.assertEquals(start.getValue(var), result.get().getValue(var));
		}
	}

	// edge cases

	@Test
	public void testOneQueen() {
		assertSolves(new NQueensCSP(1), new AC3BackjumpingBacktrackingSolver<>());
	}

	@Test
	public void testTwoAndThreeQueensHaveNoSolution() {
		Assert.assertFalse(new AC3BackjumpingBacktrackingSolver<Variable, Integer>().solve(new NQueensCSP(2)).isPresent());
		Assert.assertFalse(new AC3BackjumpingBacktrackingSolver<Variable, Integer>().solve(new NQueensCSP(3)).isPresent());
	}
}

package aima.test.core.unit.search.csp;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Variable;
import aima.core.search.csp.examples.MapColoringCSP;
import aima.core.search.csp.solver.AbstractBacktrackingSolver;
import aima.core.search.csp.solver.CspListener;
import aima.core.search.csp.solver.inference.InferenceLog;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Optional;

/**
 * Tests BACKTRACKING-SEARCH (Figure 6.5) in its plainest form: the variables
 * and the values in their given order, and no inference.
 *
 * @author Donato Meoli
 */
public class BacktrackingSearchTest {

	private static class ChronologicalBacktrackingSolver extends AbstractBacktrackingSolver<Variable, String> {
		@Override
		protected Variable selectUnassignedVariable(CSP<Variable, String> csp, Assignment<Variable, String> assignment) {
			return csp.getVariables().stream().filter(v -> !assignment.contains(v)).findFirst().get();
		}

		@Override
		protected Iterable<String> orderDomainValues(CSP<Variable, String> csp, Assignment<Variable, String> assignment,
				Variable var) {
			return csp.getDomain(var);
		}

		@Override
		protected InferenceLog<Variable, String> inference(CSP<Variable, String> csp,
				Assignment<Variable, String> assignment, Variable var) {
			return InferenceLog.emptyLog();
		}
	}

	@Test
	public void testColorsAustralia() {
		CSP<Variable, String> csp = new MapColoringCSP(Arrays.asList("R", "G", "B"), MapColoringCSP.AUSTRALIA);
		Optional<Assignment<Variable, String>> result = new ChronologicalBacktrackingSolver().solve(csp);
		Assert.assertTrue(result.isPresent());
		Assert.assertTrue(result.get().isSolution(csp));
		// variables in the order SA, WA, NT, Q, NSW, V, T, each with its first
		// consistent color
		String[] expected = { "SA=R", "WA=G", "NT=B", "Q=G", "NSW=B", "V=G", "T=R" };
		for (String e : expected) {
			String[] parts = e.split("=");
			Assert.assertEquals(e, parts[1], result.get().getValue(new Variable(parts[0])));
		}
	}

	@Test
	public void testBacktracksAndFails() {
		// SA, WA and NT are pairwise adjacent: two colors are not enough
		CSP<Variable, String> csp = new MapColoringCSP(Arrays.asList("R", "G"), MapColoringCSP.AUSTRALIA);
		ChronologicalBacktrackingSolver solver = new ChronologicalBacktrackingSolver();
		CspListener.StepCounter<Variable, String> counter = new CspListener.StepCounter<>();
		solver.addCspListener(counter);
		Assert.assertFalse(solver.solve(csp).isPresent());
		// every value tried is counted: SA=R, WA=R, WA=G, NT=R, NT=G, then
		// SA=G, WA=R, NT=R, NT=G, WA=G
		Assert.assertEquals(10, counter.getResults().getInt("assignmentCount"));
	}

	// edge cases

	@Test
	public void testNoVariables() {
		CSP<Variable, String> csp = new CSP<>(new java.util.ArrayList<>());
		Optional<Assignment<Variable, String>> result = new ChronologicalBacktrackingSolver().solve(csp);
		Assert.assertTrue(result.isPresent());
		Assert.assertTrue(result.get().getVariables().isEmpty());
	}

	@Test
	public void testCompleteStartAssignmentIsReturned() {
		CSP<Variable, String> csp = new MapColoringCSP(Arrays.asList("R", "G", "B"), MapColoringCSP.AUSTRALIA);
		Assignment<Variable, String> solution = new ChronologicalBacktrackingSolver().solve(csp).get();
		Optional<Assignment<Variable, String>> again = new ChronologicalBacktrackingSolver().solve(csp,
				solution.clone());
		Assert.assertTrue(again.isPresent());
		for (Variable v : csp.getVariables())
			Assert.assertEquals(solution.getValue(v), again.get().getValue(v));
	}

	@Test
	public void testSingleColorFailsAtOnce() {
		CSP<Variable, String> csp = new MapColoringCSP(Arrays.asList("R"), "A: B");
		Assert.assertFalse(new ChronologicalBacktrackingSolver().solve(csp).isPresent());
	}
}

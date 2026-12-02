package aima.test.core.unit.probability.mdp;

import java.util.HashMap;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.probability.example.MDPFactory;
import aima.core.probability.mdp.MarkovDecisionProcess;
import aima.core.probability.mdp.Policy;
import aima.core.probability.mdp.impl.ModifiedPolicyEvaluation;
import aima.core.probability.mdp.search.PolicyIteration;
import aima.core.agent.impl.DynamicAction;
import aima.core.probability.mdp.impl.MDP;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;

/**
 * 
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 */
public class PolicyIterationTest {
	private CellWorld<Double> cw = null;
	private MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = null;
	private PolicyIteration<Cell<Double>, CellWorldAction> pi = null;

	@Before
	public void setUp() {
		cw = CellWorldFactory.createCellWorldForFig17_1();
		mdp = MDPFactory.createMDPForFigure17_3(cw);
		pi = new PolicyIteration<Cell<Double>, CellWorldAction>(
				new ModifiedPolicyEvaluation<Cell<Double>, CellWorldAction>(50, 1.0));
	}

	@Test
	public void testPolicyIterationForFig17_2() {

		// AIMA3e check with Figure 17.2 (a)
		Policy<Cell<Double>, CellWorldAction> policy = pi.policyIteration(mdp);

		Assert.assertEquals(CellWorldAction.Up,
				policy.action(cw.getCellAt(1, 1)));
		Assert.assertEquals(CellWorldAction.Up,
				policy.action(cw.getCellAt(1, 2)));
		Assert.assertEquals(CellWorldAction.Right,
				policy.action(cw.getCellAt(1, 3)));

		Assert.assertEquals(CellWorldAction.Left,
				policy.action(cw.getCellAt(2, 1)));
		Assert.assertEquals(CellWorldAction.Right,
				policy.action(cw.getCellAt(2, 3)));

		Assert.assertEquals(CellWorldAction.Left,
				policy.action(cw.getCellAt(3, 1)));
		Assert.assertEquals(CellWorldAction.Up,
				policy.action(cw.getCellAt(3, 2)));
		Assert.assertEquals(CellWorldAction.Right,
				policy.action(cw.getCellAt(3, 3)));

		Assert.assertEquals(CellWorldAction.Left,
				policy.action(cw.getCellAt(4, 1)));
		Assert.assertNull(policy.action(cw.getCellAt(4, 2)));
		Assert.assertNull(policy.action(cw.getCellAt(4, 3)));
	}

	// edge cases

	/** One nonterminal state with reward -1 and action Stay, and one terminal state with reward 2. */
	private static MarkovDecisionProcess<Integer, DynamicAction> twoStates() {
		DynamicAction stay = new DynamicAction("Stay"), go = new DynamicAction("Go");
		return new MDP<>(new LinkedHashSet<>(Arrays.asList(0, 1)), 0,
				s -> s == 1 ? Collections.<DynamicAction>emptySet() : new LinkedHashSet<>(Arrays.asList(stay, go)),
				(t, s, a) -> a.getName().equals("Stay") ? (t.equals(s) ? 1.0 : 0.0) : (t == 1 ? 1.0 : 0.0),
				s -> s == 1 ? 2.0 : -1.0);
	}

	@Test
	public void testPolicyOfTheTwoStates() {
		Policy<Integer, DynamicAction> policy = new PolicyIteration<Integer, DynamicAction>(
				new ModifiedPolicyEvaluation<>(100, 0.9)).policyIteration(twoStates());
		Assert.assertEquals("Go", policy.action(0).getName());
		Assert.assertNull(policy.action(1));
	}
	/** As twoStates, with Go and Leave leading both to the terminal state. */
	private static MarkovDecisionProcess<Integer, DynamicAction> twoEqualActions() {
		DynamicAction go = new DynamicAction("Go"), leave = new DynamicAction("Leave");
		return new MDP<>(new LinkedHashSet<>(Arrays.asList(0, 1)), 0,
				s -> s == 1 ? Collections.<DynamicAction>emptySet() : new LinkedHashSet<>(Arrays.asList(go, leave)),
				(t, s, a) -> t == 1 ? 1.0 : 0.0, s -> s == 1 ? 2.0 : -1.0);
	}

	@Test
	public void testTiesKeepThePolicy() {
		// Go and Leave have the same expected utility, so no action is
		// strictly better than pi[0]: the random initial choice is kept, and
		// policy iteration stops
		for (int run = 0; run < 10; run++) {
			Policy<Integer, DynamicAction> policy = new PolicyIteration<Integer, DynamicAction>(
					new ModifiedPolicyEvaluation<>(10, 0.9)).policyIteration(twoEqualActions());
			Assert.assertTrue(Arrays.asList("Go", "Leave").contains(policy.action(0).getName()));
		}
	}

	@Test
	public void testPolicyEvaluationEdgeCases() {
		MarkovDecisionProcess<Integer, DynamicAction> mdp = twoStates();
		DynamicAction stay = mdp.actions(0).iterator().next();
		Map<Integer, DynamicAction> pi = Collections.singletonMap(0, stay);
		Map<Integer, Double> u = new HashMap<>();
		u.put(0, 5.0);
		u.put(1, 7.0);
		// 0 iterations leave the utilities as they are
		Assert.assertEquals(u, new ModifiedPolicyEvaluation<Integer, DynamicAction>(0, 0.9).evaluate(pi, u, mdp));
		// the utility of the terminal state, which has no action, is its reward;
		// staying at 0 forever is worth -1 / (1 - 0.9)
		Map<Integer, Double> evaluated = new ModifiedPolicyEvaluation<Integer, DynamicAction>(1000, 0.9).evaluate(pi,
				u, mdp);
		Assert.assertEquals(2, evaluated.get(1), 1e-12);
		Assert.assertEquals(-10, evaluated.get(0), 1e-9);
		// no states, no utilities
		Assert.assertTrue(new ModifiedPolicyEvaluation<Integer, DynamicAction>(10, 0.9)
				.evaluate(pi, new HashMap<>(), mdp).isEmpty());
	}
}

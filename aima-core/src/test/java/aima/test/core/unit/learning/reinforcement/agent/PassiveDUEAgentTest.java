package aima.test.core.unit.learning.reinforcement.agent;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.learning.reinforcement.agent.PassiveDUEAgent;
import aima.core.learning.reinforcement.example.CellWorldEnvironment;
import aima.core.probability.example.MDPFactory;
import aima.core.util.JavaRandomizer;

/**
 * @author Donato Meoli
 */
public class PassiveDUEAgentTest {
	private CellWorld<Double> cw = null;
	private CellWorldEnvironment cwe = null;
	private PassiveDUEAgent<Cell<Double>, CellWorldAction> due = null;

	@Before
	public void setUp() {
		cw = CellWorldFactory.createCellWorldForFig17_1();
		cwe = new CellWorldEnvironment(cw.getCellAt(1, 1), cw.getCells(),
				MDPFactory.createTransitionProbabilityFunctionForFigure17_1(cw),
				new JavaRandomizer(new Random(17)));

		// the policy of Figure 17.2
		Map<Cell<Double>, CellWorldAction> fixedPolicy = new HashMap<>();
		fixedPolicy.put(cw.getCellAt(1, 1), CellWorldAction.Up);
		fixedPolicy.put(cw.getCellAt(1, 2), CellWorldAction.Up);
		fixedPolicy.put(cw.getCellAt(1, 3), CellWorldAction.Right);
		fixedPolicy.put(cw.getCellAt(2, 1), CellWorldAction.Left);
		fixedPolicy.put(cw.getCellAt(2, 3), CellWorldAction.Right);
		fixedPolicy.put(cw.getCellAt(3, 1), CellWorldAction.Left);
		fixedPolicy.put(cw.getCellAt(3, 2), CellWorldAction.Up);
		fixedPolicy.put(cw.getCellAt(3, 3), CellWorldAction.Right);
		fixedPolicy.put(cw.getCellAt(4, 1), CellWorldAction.Left);

		due = new PassiveDUEAgent<>(fixedPolicy, 1.0);
		cwe.addAgent(due);
	}

	@Test
	public void testDirectUtilityEstimation() {
		cwe.executeTrials(2000);

		Map<Cell<Double>, Double> U = due.getUtility();
		// not reachable from (1, 1) with this policy
		Assert.assertNull(U.get(cw.getCellAt(3, 1)));
		Assert.assertNull(U.get(cw.getCellAt(4, 1)));
		Assert.assertEquals(9, U.size());
		Assert.assertEquals(1.0, U.get(cw.getCellAt(4, 3)), 1e-9);
		Assert.assertEquals(-1.0, U.get(cw.getCellAt(4, 2)), 1e-9);
		// the utilities of Figure 17.3: 0.705 in (1, 1), 0.762 in (1, 2)
		Assert.assertEquals(0.705, U.get(cw.getCellAt(1, 1)), 0.05);
		Assert.assertEquals(0.762, U.get(cw.getCellAt(1, 2)), 0.05);

		due.reset();
		Assert.assertTrue(due.getUtility().isEmpty());
	}
}

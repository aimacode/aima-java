package aima.test.core.unit.learning.reinforcement.agent;

import java.util.Map;
import java.util.Random;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.learning.reinforcement.agent.SARSAAgent;
import aima.core.learning.reinforcement.example.CellWorldEnvironment;
import aima.core.probability.example.MDPFactory;
import aima.core.util.JavaRandomizer;

/**
 * @author Donato Meoli
 */
public class SARSAAgentTest {
	private CellWorld<Double> cw = null;
	private CellWorldEnvironment cwe = null;
	private SARSAAgent<Cell<Double>, CellWorldAction> sarsa = null;

	@Before
	public void setUp() {
		cw = CellWorldFactory.createCellWorldForFig17_1();
		cwe = new CellWorldEnvironment(cw.getCellAt(1, 1), cw.getCells(),
				MDPFactory.createTransitionProbabilityFunctionForFigure17_1(cw),
				new JavaRandomizer(new Random(17)));
		sarsa = new SARSAAgent<>(MDPFactory.createActionsFunctionForFigure17_1(cw), 0.2, 1.0, 5, 2.0);
		cwe.addAgent(sarsa);
	}

	@Test
	public void testSARSALearnsSensibleQValues() {
		cwe.executeTrials(20000);

		Map<Cell<Double>, Double> U = sarsa.getUtility();
		Assert.assertEquals(11, U.size());
		Assert.assertEquals(1.0, U.get(cw.getCellAt(4, 3)), 1e-9);
		Assert.assertEquals(-1.0, U.get(cw.getCellAt(4, 2)), 1e-9);
		// up from (1, 2) is on the way to the reward
		Assert.assertTrue(sarsa.getQ(cw.getCellAt(1, 2), CellWorldAction.Up) >= -0.5);
		// right from (3, 3) reaches it
		Assert.assertTrue(sarsa.getQ(cw.getCellAt(3, 3), CellWorldAction.Right) > sarsa
				.getQ(cw.getCellAt(3, 3), CellWorldAction.Left));
		// the cell next to the reward is worth more than the start
		Assert.assertTrue(U.get(cw.getCellAt(3, 3)) > U.get(cw.getCellAt(1, 1)));
	}
}

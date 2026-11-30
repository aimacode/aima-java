package aima.test.core.unit.learning.reinforcement.agent;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.learning.reinforcement.agent.ExploratoryADPAgent;
import aima.core.learning.reinforcement.example.CellWorldEnvironment;
import aima.core.probability.example.MDPFactory;
import aima.core.util.JavaRandomizer;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Map;
import java.util.Random;

/**
 * Tests the exploratory ADP agent of section 22.3.1 on the 4 x 3 world of
 * Figure 17.1, with R<sup>+</sup> = 2 and N<sub>e</sub> = 5 as in the book.
 *
 * @author Donato Meoli
 */
public class ExploratoryADPAgentTest extends ReinforcementLearningAgentTest {
	private CellWorld<Double> cw = null;
	private CellWorldEnvironment cwe = null;
	private ExploratoryADPAgent<Cell<Double>, CellWorldAction> agent = null;

	@Before
	public void setUp() {
		cw = CellWorldFactory.createCellWorldForFig17_1();
		cwe = new CellWorldEnvironment(cw.getCellAt(1, 1), cw.getCells(),
				MDPFactory.createTransitionProbabilityFunctionForFigure17_1(cw), new JavaRandomizer(new Random(0)));
		agent = new ExploratoryADPAgent<>(MDPFactory.createActionsFunctionForFigure17_1(cw), 1.0, 5, 2.0);
		cwe.addAgent(agent);
	}

	@Test
	public void test_exploratory_ADP_learning() {
		agent.reset();
		cwe.executeTrials(200);
		Map<Cell<Double>, Double> U = agent.getUtility();
		// the agent explores: it reaches every state, the bad terminal state too
		Assert.assertEquals(11, U.size());
		Assert.assertEquals(-1.0, U.get(cw.getCellAt(4, 2)), 0);
		// and learns the utilities of the optimal policy, Figure 17.3
		Assert.assertEquals(0.705, U.get(cw.getCellAt(1, 1)), 0.05);
		Assert.assertEquals(0.918, U.get(cw.getCellAt(3, 3)), 0.05);
		Assert.assertEquals(0.660, U.get(cw.getCellAt(3, 2)), 0.05);
		Assert.assertTrue(U.get(cw.getCellAt(1, 2)) > U.get(cw.getCellAt(2, 1)));
	}
}

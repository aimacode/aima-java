package aima.test.core.unit.exercises;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.learning.reinforcement.agent.PassiveADPAgent;
import aima.core.learning.reinforcement.agent.PassiveDUEAgent;
import aima.core.learning.reinforcement.agent.PassiveTDAgent;
import aima.core.learning.reinforcement.agent.ReinforcementAgent;
import aima.core.learning.reinforcement.example.CellWorldEnvironment;
import aima.core.probability.example.MDPFactory;
import aima.core.probability.mdp.MarkovDecisionProcess;
import aima.core.probability.mdp.impl.ModifiedPolicyEvaluation;
import aima.core.util.JavaRandomizer;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Tests for the exercises of chapter 21 (Reinforcement Learning).
 */
public class Exercises21Test {

	private static Map<Cell<Double>, CellWorldAction> optimalPolicy(CellWorld<Double> cw) {
		Map<Cell<Double>, CellWorldAction> pi = new HashMap<>();
		pi.put(cw.getCellAt(1, 1), CellWorldAction.Up);
		pi.put(cw.getCellAt(1, 2), CellWorldAction.Up);
		pi.put(cw.getCellAt(1, 3), CellWorldAction.Right);
		pi.put(cw.getCellAt(2, 1), CellWorldAction.Left);
		pi.put(cw.getCellAt(2, 3), CellWorldAction.Right);
		pi.put(cw.getCellAt(3, 1), CellWorldAction.Left);
		pi.put(cw.getCellAt(3, 2), CellWorldAction.Up);
		pi.put(cw.getCellAt(3, 3), CellWorldAction.Right);
		pi.put(cw.getCellAt(4, 1), CellWorldAction.Left);
		return pi;
	}

	private static Map<Cell<Double>, Double> learn(CellWorld<Double> cw, ReinforcementAgent<Cell<Double>, CellWorldAction> agent,
			long seed, int trials) {
		CellWorldEnvironment env = new CellWorldEnvironment(cw.getCellAt(1, 1), cw.getCells(),
				MDPFactory.createTransitionProbabilityFunctionForFigure17_1(cw), new JavaRandomizer(new Random(seed)));
		env.addAgent(agent);
		env.executeTrials(trials);
		return agent.getUtility();
	}

	// 21-Reinforcement-Learning/ex_1
	@Test
	public void testCh21Ex01() {
		CellWorld<Double> cw = CellWorldFactory.createCellWorldForFig17_1();
		Map<Cell<Double>, CellWorldAction> pi = optimalPolicy(cw);
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = MDPFactory.createMDPForFigure17_3(cw);
		Map<Cell<Double>, Double> zero = new HashMap<>();
		for (Cell<Double> c : cw.getCells())
			zero.put(c, 0.0);
		Map<Cell<Double>, Double> truth = new ModifiedPolicyEvaluation<Cell<Double>, CellWorldAction>(1000, 1.0)
				.evaluate(pi, zero, mdp);
		Map<String, Map<Cell<Double>, Double>> learned = new HashMap<>();
		learned.put("ADP", learn(cw, new PassiveADPAgent<>(pi, cw.getCells(), cw.getCellAt(1, 1),
				MDPFactory.createActionsFunctionForFigure17_1(cw), new ModifiedPolicyEvaluation<>(20, 1.0)), 1, 800));
		learned.put("TD", learn(cw, new PassiveTDAgent<>(pi, 0.02, 1.0), 2, 3000));
		learned.put("DUE", learn(cw, new PassiveDUEAgent<>(pi, 1.0), 3, 3000));
		for (Map.Entry<String, Map<Cell<Double>, Double>> e : learned.entrySet()) {
			// (1,1) and the states on the way to the +1 are visited in every trial
			for (int[] xy : new int[][] { { 1, 1 }, { 1, 2 }, { 1, 3 }, { 2, 3 }, { 3, 3 } }) {
				Cell<Double> c = cw.getCellAt(xy[0], xy[1]);
				Assert.assertEquals(e.getKey() + " " + c, truth.get(c), e.getValue().get(c), 0.1);
			}
		}
	}
}

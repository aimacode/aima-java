package aima.test.core.unit.learning.reinforcement.agent;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.learning.reinforcement.PerceptStateReward;
import aima.core.learning.reinforcement.agent.ExploratoryADPAgent;
import aima.core.learning.reinforcement.agent.PassiveADPAgent;
import aima.core.learning.reinforcement.agent.PassiveDUEAgent;
import aima.core.learning.reinforcement.agent.PassiveTDAgent;
import aima.core.learning.reinforcement.agent.QLearningAgent;
import aima.core.learning.reinforcement.agent.SARSAAgent;
import aima.core.probability.example.MDPFactory;
import aima.core.probability.mdp.ActionsFunction;
import aima.core.probability.mdp.impl.ModifiedPolicyEvaluation;

/**
 * The reinforcement learning agents of Chapter 22 (3rd Edition: Chapter 21),
 * driven percept by percept in the 4 x 3 world of Figure 17.1: a trial that
 * starts in a terminal state, a trial of a single step from (3, 3) to the +1
 * terminal state (4, 3), a discount of 0 and ties among untried actions.
 *
 * @author Donato Meoli
 */
public class ReinforcementAgentEdgeCasesTest {

	private static final double R = -0.04;

	private CellWorld<Double> cw;
	private Cell<Double> start, plusOne;
	private ActionsFunction<Cell<Double>, CellWorldAction> actions;
	private Map<Cell<Double>, CellWorldAction> policy;

	@Before
	public void setUp() {
		cw = CellWorldFactory.createCellWorldForFig17_1();
		start = cw.getCellAt(3, 3);
		plusOne = cw.getCellAt(4, 3);
		actions = MDPFactory.createActionsFunctionForFigure17_1(cw);
		policy = new HashMap<>();
		policy.put(start, CellWorldAction.Right);
	}

	private static <S> PerceptStateReward<S> percept(S state, double reward) {
		return new PerceptStateReward<S>() {
			@Override
			public S state() {
				return state;
			}

			@Override
			public double reward() {
				return reward;
			}
		};
	}

	private PassiveADPAgent<Cell<Double>, CellWorldAction> adp(double gamma) {
		return new PassiveADPAgent<>(policy, cw.getCells(), start, actions,
				new ModifiedPolicyEvaluation<>(50, gamma));
	}

	@Test
	public void testATrialThatStartsInATerminalState() {
		// U[s'] <- r', and no action: the trial is over
		PassiveTDAgent<Cell<Double>, CellWorldAction> td = new PassiveTDAgent<>(policy, 0.2, 1.0);
		Assert.assertEquals(Optional.empty(), td.act(percept(plusOne, 1)));
		Assert.assertEquals(Collections.singletonMap(plusOne, 1.0), td.getUtility());

		PassiveADPAgent<Cell<Double>, CellWorldAction> adp = adp(1.0);
		Assert.assertEquals(Optional.empty(), adp.act(percept(plusOne, 1)));
		Assert.assertEquals(1.0, adp.getUtility().get(plusOne), 0);

		// Q[s', None] <- r'
		QLearningAgent<Cell<Double>, CellWorldAction> q = new QLearningAgent<>(actions, 0.2, 1.0, 5, 2.0);
		Assert.assertEquals(Optional.empty(), q.act(percept(plusOne, 1)));
		Assert.assertEquals(Collections.singletonMap(plusOne, 1.0), q.getUtility());
		// and the next percept starts a new trial
		Assert.assertTrue(q.act(percept(start, R)).isPresent());
		Assert.assertEquals(Collections.singletonMap(plusOne, 1.0), q.getUtility());

		PassiveDUEAgent<Cell<Double>, CellWorldAction> due = new PassiveDUEAgent<>(policy, 1.0);
		Assert.assertEquals(Optional.empty(), due.act(percept(plusOne, 1)));
		Assert.assertEquals(Collections.singletonMap(plusOne, 1.0), due.getUtility());

		ExploratoryADPAgent<Cell<Double>, CellWorldAction> exploratory = new ExploratoryADPAgent<>(actions, 1.0, 5,
				2.0);
		Assert.assertEquals(Optional.empty(), exploratory.act(percept(plusOne, 1)));
		Assert.assertEquals(1.0, exploratory.getUtility().get(plusOne), 0);
	}

	@Test
	public void testATrialOfASingleStep() {
		// U[(3,3)] <- U + alpha (r + gamma U[(4,3)] - U) = -0.04 + 0.2 * 1
		PassiveTDAgent<Cell<Double>, CellWorldAction> td = new PassiveTDAgent<>(policy, 0.2, 1.0);
		Assert.assertEquals(Optional.of(CellWorldAction.Right), td.act(percept(start, R)));
		Assert.assertEquals(Optional.empty(), td.act(percept(plusOne, 1)));
		Assert.assertEquals(R + 0.2, td.getUtility().get(start), 1e-12);

		// the learned model says that Right leads from (3,3) to (4,3), so
		// U[(3,3)] = R[(3,3)] + U[(4,3)]
		PassiveADPAgent<Cell<Double>, CellWorldAction> adp = adp(1.0);
		Assert.assertEquals(Optional.of(CellWorldAction.Right), adp.act(percept(start, R)));
		Assert.assertEquals(Optional.empty(), adp.act(percept(plusOne, 1)));
		Assert.assertEquals(R + 1, adp.getUtility().get(start), 1e-12);

		// the reward-to-go of (3,3) is -0.04 + 1
		PassiveDUEAgent<Cell<Double>, CellWorldAction> due = new PassiveDUEAgent<>(policy, 1.0);
		due.act(percept(start, R));
		// no utility before the end of the trial
		Assert.assertTrue(due.getUtility().isEmpty());
		due.act(percept(plusOne, 1));
		Assert.assertEquals(R + 1, due.getUtility().get(start), 1e-12);

		// the exploratory agent tries the actions in turn; after the step to
		// (4,3), that action from (3,3) has been tried once, the others none
		ExploratoryADPAgent<Cell<Double>, CellWorldAction> exploratory = new ExploratoryADPAgent<>(actions, 1.0, 1,
				2.0);
		CellWorldAction first = exploratory.act(percept(start, R)).get();
		Assert.assertEquals(Optional.empty(), exploratory.act(percept(plusOne, 1)));
		// U+ of (3,3) is still optimistic, R+ = 2 for the untried actions,
		// but no more than R[(3,3)] + R+
		Assert.assertEquals(R + 2, exploratory.getUtility().get(start), 1e-9);
		Assert.assertNotNull(first);
	}

	@Test
	public void testZeroDiscount() {
		// with gamma = 0 the utility of a state is its own reward
		for (int trial = 0; trial < 3; trial++) {
			PassiveTDAgent<Cell<Double>, CellWorldAction> td = new PassiveTDAgent<>(policy, 0.5, 0.0);
			for (int t = 0; t <= trial; t++) {
				td.act(percept(start, R));
				td.act(percept(plusOne, 1));
			}
			Assert.assertEquals(R, td.getUtility().get(start), 1e-12);
		}
		PassiveADPAgent<Cell<Double>, CellWorldAction> adp = adp(0.0);
		adp.act(percept(start, R));
		adp.act(percept(plusOne, 1));
		Assert.assertEquals(R, adp.getUtility().get(start), 1e-12);
		Assert.assertEquals(1, adp.getUtility().get(plusOne), 1e-12);
	}

	@Test
	public void testDirectUtilityEstimationWithoutTrials() {
		PassiveDUEAgent<Cell<Double>, CellWorldAction> due = new PassiveDUEAgent<>(policy, 1.0);
		Assert.assertTrue(due.getUtility().isEmpty());
	}

	@Test
	public void testTiesAmongUntriedActionsGoToTheFirstAction() {
		// every action is untried, so f gives R+ to all of them: the first in
		// the order of ACTIONS(s) is taken, by Q-learning and by SARSA
		for (CellWorldAction firstAction : new CellWorldAction[] { CellWorldAction.Left, CellWorldAction.Down }) {
			LinkedHashSet<CellWorldAction> ordered = new LinkedHashSet<>(Arrays.asList(firstAction,
					CellWorldAction.Up, CellWorldAction.Right));
			ActionsFunction<Cell<Double>, CellWorldAction> orderedActions = s -> s.equals(plusOne)
					? Collections.emptySet()
					: ordered;
			QLearningAgent<Cell<Double>, CellWorldAction> q = new QLearningAgent<>(orderedActions, 0.2, 1.0, 5, 2.0);
			Assert.assertEquals(Optional.of(firstAction), q.act(percept(start, R)));
			SARSAAgent<Cell<Double>, CellWorldAction> sarsa = new SARSAAgent<>(orderedActions, 0.2, 1.0, 5, 2.0);
			Assert.assertEquals(Optional.of(firstAction), sarsa.act(percept(start, R)));
		}
	}
}

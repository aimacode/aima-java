package aima.test.core.unit.probability.mdp;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import aima.core.agent.impl.DynamicAction;
import aima.core.probability.mdp.POMDP;
import aima.core.probability.mdp.search.DynamicDecisionNetwork;
import aima.test.core.unit.probability.POMDP.Action;
import aima.test.core.unit.probability.POMDP.State;
import aima.test.core.unit.probability.POMDPValueIterationTest.DeterministicPOMDP;

/**
 * @author Donato Meoli
 */
public class DynamicDecisionNetworkTest {

	private static final double DELTA = 1e-9;

	private static final List<String> STATES = Arrays.asList("0", "1");
	private static final List<String> ACTIONS = Arrays.asList("0", "1", "2");
	// for each action, P(s' | s, a), P(o | s') and R(s, a), as in the test of
	// aima-python: action 2 keeps the state and senses it through
	// [[0.8, 0.2], [0.3, 0.7]]
	private static final double[][][] T = { { { 0.65, 0.35 }, { 0.65, 0.35 } }, { { 0.65, 0.35 }, { 0.65, 0.35 } },
			{ { 1.0, 0.0 }, { 0.0, 1.0 } } };
	private static final double[][][] E = { { { 0.5, 0.5 }, { 0.5, 0.5 } }, { { 0.5, 0.5 }, { 0.5, 0.5 } },
			{ { 0.8, 0.2 }, { 0.3, 0.7 } } };
	private static final double[][] R = { { 5, -10 }, { -20, 5 }, { -1, -1 } };

	private static class TwoStatePOMDP implements POMDP<String, String> {
		@Override
		public Set<String> states() {
			return new LinkedHashSet<>(STATES);
		}

		@Override
		public String getInitialState() {
			return "0";
		}

		@Override
		public Set<String> actions(String s) {
			return getAllActions();
		}

		@Override
		public Set<String> getAllActions() {
			return new LinkedHashSet<>(ACTIONS);
		}

		@Override
		public double transitionProbability(String sDelta, String s, String a) {
			return T[ACTIONS.indexOf(a)][STATES.indexOf(s)][STATES.indexOf(sDelta)];
		}

		@Override
		public double reward(String s) {
			return 0;
		}

		@Override
		public double sensorModel(String observedState, String actualState) {
			return 0.5;
		}

		@Override
		public double getDiscount() {
			return 0.95;
		}
	}

	// the reward and the sensor model of the 4th edition, which depend on the
	// action
	private static DynamicDecisionNetwork<String, String> twoStateDDN() {
		return new DynamicDecisionNetwork<String, String>(new TwoStatePOMDP()) {
			@Override
			protected double reward(String s, String a) {
				return R[ACTIONS.indexOf(a)][STATES.indexOf(s)];
			}

			@Override
			protected double sensorModel(String observation, String s, String a) {
				return E[ACTIONS.indexOf(a)][STATES.indexOf(s)][STATES.indexOf(observation)];
			}
		};
	}

	private static Map<String, Double> belief(double p0, double p1) {
		return Map.of("0", p0, "1", p1);
	}

	@Test
	public void testUpdateBelief() {
		Map<String, Double> b = twoStateDDN().updateBelief(belief(0.5, 0.5), "2", "0");
		assertEquals(0.8 / 1.1, b.get("0"), DELTA);
		assertEquals(0.3 / 1.1, b.get("1"), DELTA);
		assertEquals(1.0, b.get("0") + b.get("1"), DELTA);
	}

	@Test
	public void testLookaheadCommitsWhenTheStateIsKnownAndSensesOtherwise() {
		DynamicDecisionNetwork<String, String> ddn = twoStateDDN();
		assertEquals("0", ddn.lookahead(belief(0.9, 0.1), 1));
		assertEquals("1", ddn.lookahead(belief(0.1, 0.9), 1));
		assertEquals("2", ddn.lookahead(belief(0.5, 0.5), 2));
		// the one-step utility is the best expected immediate reward
		assertEquals(0.9 * 5 + 0.1 * -10, ddn.utility(belief(0.9, 0.1), 1), DELTA);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testLookaheadNeedsADepth() {
		twoStateDDN().lookahead(belief(0.5, 0.5), 0);
	}

	@Test
	public void testLookaheadOnAStateRewardPOMDP() {
		// the POMDP of the tests of POMDPValueIteration, with R(ONE) = 1 and
		// the sensor model of the POMDP: GO moves to the other state with
		// probability 0.9, STAY keeps the state with probability 0.9
		DynamicDecisionNetwork<State, Action> ddn = new DynamicDecisionNetwork<>(
				new aima.test.core.unit.probability.POMDP());
		Map<State, Double> inZero = Map.of(State.ZERO, 1.0);
		Map<State, Double> inOne = Map.of(State.ONE, 1.0);
		assertEquals(Action.GO, ddn.lookahead(inZero, 2));
		assertEquals(Action.STAY, ddn.lookahead(inOne, 2));
		// with gamma = 1, Q(STAY) from ONE is R(ONE) + E[R(s')] = 1 + 0.9
		assertEquals(1.9, ddn.utility(inOne, 2), DELTA);
		// after STAY from ONE, perceiving ONE makes ONE more likely:
		// 0.9 * 0.9 / (0.9 * 0.9 + 0.1 * 0.1)
		assertEquals(0.81 / 0.82, ddn.updateBelief(inOne, Action.STAY, State.ONE).get(State.ONE), DELTA);
	}
	@Test
	public void testLookaheadWithASingleActionOrASingleState() {
		// a single action is always chosen, whatever the belief and the depth
		DynamicDecisionNetwork<Integer, DynamicAction> one = new DynamicDecisionNetwork<>(
				new DeterministicPOMDP(2, 0.5, "Stay"));
		for (int depth = 1; depth <= 3; depth++)
			assertEquals("Stay", one.lookahead(Map.of(0, 0.3, 1, 0.7), depth).getName());
		// with a single state the belief is certain, and the utility of d
		// steps is R (1 + gamma + ... + gamma^(d-1)) with R = 1
		DynamicDecisionNetwork<Integer, DynamicAction> single = new DynamicDecisionNetwork<>(
				new DeterministicPOMDP(1, 0.5, "Stay", "Move"));
		Map<Integer, Double> certain = Map.of(0, 1.0);
		assertEquals(1.75, single.utility(certain, 3), DELTA);
		assertEquals(certain, single.updateBelief(certain, new DynamicAction("Move"), 0));
		// both actions lead back to the state: the tie goes to the first
		assertEquals("Stay", single.lookahead(certain, 2).getName());
	}
}

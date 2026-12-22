package aima.core.probability.mdp.search;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import aima.core.agent.Action;
import aima.core.probability.mdp.MarkovDecisionProcess;
import aima.core.util.Util;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): page 653.<br>
 * <br>
 * 
 * <pre>
 * function VALUE-ITERATION(mdp, &epsilon;) returns a utility function
 *   inputs: mdp, an MDP with states S, actions A(s), transition model P(s' | s, a),
 *             rewards R(s), discount &gamma;
 *           &epsilon; the maximum error allowed in the utility of any state
 *   local variables: U, U', vectors of utilities for states in S, initially zero
 *                    &delta; the maximum change in the utility of any state in an iteration
 *                    
 *   repeat
 *       U <- U'; &delta; <- 0
 *       for each state s in S do
 *           U'[s] <- R(s) + &gamma;  max<sub>a &isin; A(s)</sub> &Sigma;<sub>s'</sub>P(s' | s, a) U[s']
 *           if |U'[s] - U[s]| > &delta; then &delta; <- |U'[s] - U[s]|
 *   until &delta; < &epsilon;(1 - &gamma;)/&gamma;
 *   return U
 * </pre>
 * 
 * Figure 17.4 The value iteration algorithm for calculating utilities of
 * states. The termination condition is from Equation (17.8):<br>
 * 
 * <pre>
 * if ||U<sub>i+1</sub> - U<sub>i</sub>|| < &epsilon;(1 - &gamma;)/&gamma; then ||U<sub>i+1</sub> - U|| < &epsilon;
 * </pre>
 * 
 * @param <S>
 *            the state type.
 * @param <A>
 *            the action type.
 * 
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 * 
 */
public class ValueIteration<S, A extends Action> {
	// discount &gamma; to be used.
	private double gamma = 0;

	/**
	 * Constructor.
	 * 
	 * @param gamma
	 *            discount &gamma; to be used.
	 */
	public ValueIteration(double gamma) {
		if (gamma > 1.0 || gamma <= 0.0) {
			throw new IllegalArgumentException("Gamma must be > 0 and <= 1.0");
		}
		this.gamma = gamma;
	}

	// function VALUE-ITERATION(mdp, &epsilon;) returns a utility function
	/**
	 * The value iteration algorithm for calculating the utility of states.
	 * 
	 * @param mdp
	 *            an MDP with states S, actions A(s), <br>
	 *            transition model P(s' | s, a), rewards R(s)
	 * @param epsilon
	 *            the maximum error allowed in the utility of any state
	 * @return a vector of utilities for states in S
	 */
	public Map<S, Double> valueIteration(MarkovDecisionProcess<S, A> mdp,
			double epsilon) {
		//
		// local variables: U, U', vectors of utilities for states in S,
		// initially zero
		Map<S, Double> U = Util.create(mdp.states(), 0.0);
		Map<S, Double> Udelta = Util.create(mdp.states(), 0.0);
		// &delta; the maximum change in the utility of any state in an
		// iteration
		double delta = 0;
		// Note: Just calculate this once for efficiency purposes:
		// &epsilon;(1 - &gamma;)/&gamma;
		double minDelta = epsilon * (1 - gamma) / gamma;

		// repeat
		do {
			// U <- U'; &delta; <- 0
			U.putAll(Udelta);
			delta = 0;
			// for each state s in S do
			for (S s : mdp.states()) {
				// max<sub>a &isin; A(s)</sub>
				Set<A> actions = mdp.actions(s);
				// Handle terminal states (i.e. no actions).
				double aMax = 0;
				if (actions.size() > 0) {
					aMax = Double.NEGATIVE_INFINITY;
				}
				for (A a : actions) {
					// &Sigma;<sub>s'</sub>P(s' | s, a) U[s']
					double aSum = 0;
					for (S sDelta : mdp.states()) {
						aSum += mdp.transitionProbability(sDelta, s, a)
								* U.get(sDelta);
					}
					if (aSum > aMax) {
						aMax = aSum;
					}
				}
				// U'[s] <- R(s) + &gamma;
				// max<sub>a &isin; A(s)</sub>
				Udelta.put(s, mdp.reward(s) + gamma * aMax);
				// if |U'[s] - U[s]| > &delta; then &delta; <- |U'[s] - U[s]|
				double aDiff = Math.abs(Udelta.get(s) - U.get(s));
				if (aDiff > delta) {
					delta = aDiff;
				}
			}
			// until &delta; < &epsilon;(1 - &gamma;)/&gamma;
		} while (delta > minDelta);

		// return U
		return U;
	}

	/**
	 * A reward R(s, a, s') on the transitions, as in the Bellman update of
	 * AIMA4e (Figure 17.6).
	 *
	 * @param <S>
	 *            the state type.
	 * @param <A>
	 *            the action type.
	 */
	public interface TransitionReward<S, A> {
		double reward(S s, A a, S sDelta);
	}

	/**
	 * The first k steps of value iteration from zero utilities, with the
	 * reward R(s) of the MDP.
	 *
	 * @see #valueIterationSequence(MarkovDecisionProcess, int,
	 *      TransitionReward, Map)
	 */
	public List<Map<S, Double>> valueIterationSequence(MarkovDecisionProcess<S, A> mdp, int k) {
		return valueIterationSequence(mdp, k, null, null);
	}

	/**
	 * Artificial Intelligence A Modern Approach (4th Edition): Figure 17.6.
	 * <br>
	 * The first k steps of value iteration, as the list [V<sub>0</sub>, ...,
	 * V<sub>k</sub>] of the utility estimates. Each step is the Bellman update
	 * of the 4th edition, with the reward on the transitions:
	 * 
	 * <pre>
	 * V<sub>i+1</sub>(s) = max<sub>a</sub> &Sigma;<sub>s'</sub> P(s' | s, a) [R(s, a, s') + &gamma; V<sub>i</sub>(s')]
	 * </pre>
	 * 
	 * With a null reward the reward is R(s), that of the state that is left,
	 * and the update is the one of {@link #valueIteration}, so that
	 * V<sub>k</sub> tends to its result. A terminal state, where no action
	 * applies, has value R(s) with the reward of the MDP and 0 with a given
	 * one (the reward of reaching it being on the transitions into it).
	 *
	 * @param mdp
	 *            an MDP with states S, actions A(s), transition model P(s' |
	 *            s, a), rewards R(s).
	 * @param k
	 *            the number of steps.
	 * @param reward
	 *            the reward R(s, a, s'), or null for R(s).
	 * @param U0
	 *            the utilities V<sub>0</sub>, or null for 0 in every state.
	 * @return the list [V<sub>0</sub>, ..., V<sub>k</sub>].
	 */
	public List<Map<S, Double>> valueIterationSequence(MarkovDecisionProcess<S, A> mdp, int k,
			TransitionReward<S, A> reward, Map<S, Double> U0) {
		List<Map<S, Double>> V = new ArrayList<>();
		V.add(U0 != null ? new HashMap<>(U0) : Util.create(mdp.states(), 0.0));
		for (int i = 0; i < k; i++) {
			Map<S, Double> U = V.get(i);
			Map<S, Double> U1 = new HashMap<>();
			for (S s : mdp.states()) {
				Set<A> actions = mdp.actions(s);
				if (actions.isEmpty()) {
					U1.put(s, reward == null ? mdp.reward(s) : 0.0);
					continue;
				}
				double aMax = Double.NEGATIVE_INFINITY;
				for (A a : actions) {
					double aSum = 0;
					for (S sDelta : mdp.states()) {
						double p = mdp.transitionProbability(sDelta, s, a);
						if (p != 0) {
							aSum += p * (reward == null ? U.get(sDelta)
									: reward.reward(s, a, sDelta) + gamma * U.get(sDelta));
						}
					}
					aMax = Math.max(aMax, aSum);
				}
				U1.put(s, reward == null ? mdp.reward(s) + gamma * aMax : aMax);
			}
			V.add(U1);
		}
		return V;
	}
}

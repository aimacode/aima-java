package aima.core.probability.mdp.search;

import java.util.LinkedHashMap;
import java.util.Map;

import aima.core.probability.mdp.POMDP;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 17.5.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 17.4.3.<br>
 * <br>
 * An online agent for a POMDP that decides with a dynamic decision network:
 * the network is projected a few steps into the future and solved by
 * expectimax search over the belief states, with decision nodes for the
 * actions and chance nodes for the possible observations; along each branch
 * the belief is updated by filtering (Equation 17.17 of the 3rd edition)<br>
 * b'(s') = &alpha; P(o | s') &Sigma;<sub>s</sub> P(s' | s, a) b(s).<br>
 * The action chosen is the one that maximizes the expected discounted reward
 * over the horizon. The observations are the states, as in the sensor model
 * P(e | s) of {@link POMDP}.<br>
 * <br>
 * <b>Note:</b> the reward of doing a in s is R(s) of the POMDP by default (the
 * reward depends on the state only, as in the 3rd edition and in
 * {@link POMDPValueIteration}), and the sensor model does not depend on the
 * action; a model whose reward R(s, a) or sensing depend on the action, as in
 * the 4th edition, overrides {@link #reward(Object, Object)} and
 * {@link #sensorModel(Object, Object, Object)}.
 *
 * @param <S>
 *            the state type.
 * @param <A>
 *            the action type.
 *
 * @author Donato Meoli
 */
public class DynamicDecisionNetwork<S, A> {

	private final POMDP<S, A> pomdp;

	public DynamicDecisionNetwork(POMDP<S, A> pomdp) {
		this.pomdp = pomdp;
	}

	/**
	 * @return the reward of doing the action in the state, R(s) by default.
	 */
	protected double reward(S s, A a) {
		return pomdp.reward(s);
	}

	/**
	 * @return the probability of perceiving the observation in the state after
	 *         the action, P(e | s) of the POMDP by default.
	 */
	protected double sensorModel(S observation, S s, A a) {
		return pomdp.sensorModel(observation, s);
	}

	/**
	 * POMDP filtering: the belief state after doing the action and perceiving
	 * the observation. If the observation is impossible, the predicted belief
	 * is returned.
	 */
	public Map<S, Double> updateBelief(Map<S, Double> belief, A a, S o) {
		Map<S, Double> predicted = predict(belief, a);
		Map<S, Double> updated = new LinkedHashMap<>();
		double total = 0;
		for (S sp : pomdp.states()) {
			double p = sensorModel(o, sp, a) * predicted.get(sp);
			updated.put(sp, p);
			total += p;
		}
		if (total == 0) {
			return predicted;
		}
		for (Map.Entry<S, Double> e : updated.entrySet()) {
			e.setValue(e.getValue() / total);
		}
		return updated;
	}

	/**
	 * @return the action that maximizes the expected discounted reward of the
	 *         next depth steps from the belief state (the first one of
	 *         getAllActions() in case of ties).
	 */
	public A lookahead(Map<S, Double> belief, int depth) {
		if (depth < 1) {
			throw new IllegalArgumentException("The depth of the look-ahead must be at least 1.");
		}
		A best = null;
		double bestValue = Double.NEGATIVE_INFINITY;
		for (A a : pomdp.getAllActions()) {
			double value = qValue(belief, a, depth);
			if (best == null || value > bestValue) {
				best = a;
				bestValue = value;
			}
		}
		return best;
	}

	/**
	 * @return the expected discounted reward of the best actions of the next
	 *         depth steps from the belief state.
	 */
	public double utility(Map<S, Double> belief, int depth) {
		if (depth == 0) {
			return 0;
		}
		double best = Double.NEGATIVE_INFINITY;
		for (A a : pomdp.getAllActions()) {
			best = Math.max(best, qValue(belief, a, depth));
		}
		return best;
	}

	/**
	 * @return the expected reward of the action in the belief state, plus the
	 *         discounted expectation, over the observations, of the utility of
	 *         the next belief state.
	 */
	public double qValue(Map<S, Double> belief, A a, int depth) {
		double immediate = 0;
		for (S s : pomdp.states()) {
			immediate += probability(belief, s) * reward(s, a);
		}
		Map<S, Double> predicted = predict(belief, a);
		double future = 0;
		for (S o : pomdp.states()) {
			double po = 0;
			for (S sp : pomdp.states()) {
				po += predicted.get(sp) * sensorModel(o, sp, a);
			}
			if (po > 0) {
				future += po * utility(updateBelief(belief, a, o), depth - 1);
			}
		}
		return immediate + pomdp.getDiscount() * future;
	}

	// b_pred(s') = sum_s b(s) P(s' | s, a)
	private Map<S, Double> predict(Map<S, Double> belief, A a) {
		Map<S, Double> predicted = new LinkedHashMap<>();
		for (S sp : pomdp.states()) {
			double p = 0;
			for (S s : pomdp.states()) {
				p += probability(belief, s) * pomdp.transitionProbability(sp, s, a);
			}
			predicted.put(sp, p);
		}
		return predicted;
	}

	private static <S> double probability(Map<S, Double> belief, S s) {
		return belief.getOrDefault(s, 0.0);
	}
}

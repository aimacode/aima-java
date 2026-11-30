package aima.core.learning.reinforcement.agent;

import aima.core.agent.Action;
import aima.core.learning.reinforcement.PerceptStateReward;
import aima.core.probability.mdp.ActionsFunction;
import aima.core.util.FrequencyCounter;
import aima.core.util.datastructure.Pair;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 22.3.1 (3rd
 * Edition: Section 21.3.1).<br>
 * <br>
 * An exploratory ADP agent: an active learner that estimates the transition
 * model P(s' | s, a) and the rewards R(s) from its percepts, as the passive
 * ADP agent does, and computes the optimistic utilities
 *
 * <pre>
 * U<sup>+</sup>(s) &larr; R(s) + &gamma; max<sub>a</sub> f(&Sigma;<sub>s'</sub> P(s' | s, a) U<sup>+</sup>(s'), N(s, a))
 * </pre>
 *
 * by value iteration; it then does the action that maximizes the same
 * expression in the current state. The exploration function f(u, n) returns
 * the optimistic reward R<sup>+</sup> while the action has been tried less
 * than N<sub>e</sub> times, so the agent tries every action in every state
 * before it trusts its estimates.
 *
 * @param <S> the state type.
 * @param <A> the action type.
 * @author Donato Meoli
 */
public class ExploratoryADPAgent<S, A extends Action> extends ReinforcementAgent<S, A> {
	private final ActionsFunction<S, A> actionsFunction;
	private final double gamma;
	private final int Ne;
	private final double Rplus;
	private final int maxSweeps;
	private final double epsilon;

	// R, the rewards of the states perceived so far
	private final Map<S, Double> R = new HashMap<>();
	// U+, the optimistic utilities
	private Map<S, Double> Uplus = new HashMap<>();
	// N<sub>sa</sub>, a table of frequencies for state-action pairs
	private final FrequencyCounter<Pair<S, A>> Nsa = new FrequencyCounter<>();
	// N<sub>s'|sa</sub>, the frequencies of the outcomes of each state-action
	// pair
	private final Map<Pair<S, A>, FrequencyCounter<S>> NsDelta_sa = new HashMap<>();
	// s, a, the previous state and action, initially null
	private S s = null;
	private A a = null;

	/**
	 * @param actionsFunction a function that lists the legal actions from a
	 *                        state; a state without actions is terminal.
	 * @param gamma           the discount factor.
	 * @param Ne              the number of tries of an action before its
	 *                        estimated utility is trusted.
	 * @param Rplus           an optimistic estimate of the best reward
	 *                        obtainable in any state.
	 */
	public ExploratoryADPAgent(ActionsFunction<S, A> actionsFunction, double gamma, int Ne, double Rplus) {
		this(actionsFunction, gamma, Ne, Rplus, 100, 1e-6);
	}

	/**
	 * @param maxSweeps the maximum number of sweeps of value iteration after
	 *                  each percept.
	 * @param epsilon   value iteration stops when no utility changes by more
	 *                  than this.
	 */
	public ExploratoryADPAgent(ActionsFunction<S, A> actionsFunction, double gamma, int Ne, double Rplus,
			int maxSweeps, double epsilon) {
		this.actionsFunction = actionsFunction;
		this.gamma = gamma;
		this.Ne = Ne;
		this.Rplus = Rplus;
		this.maxSweeps = maxSweeps;
		this.epsilon = epsilon;
	}

	@Override
	public Optional<A> act(PerceptStateReward<S> percept) {
		S sDelta = percept.state();
		// if s' is new then R[s'] <- r'
		if (!R.containsKey(sDelta)) {
			R.put(sDelta, percept.reward());
			Uplus.put(sDelta, percept.reward());
		}
		// if s is not null then increment N<sub>sa</sub>[s,a] and
		// N<sub>s'|sa</sub>[s',s,a]
		if (s != null) {
			Pair<S, A> sa = new Pair<>(s, a);
			Nsa.incrementFor(sa);
			NsDelta_sa.computeIfAbsent(sa, k -> new FrequencyCounter<>()).incrementFor(sDelta);
		}
		// U+ <- the optimistic utilities of the learned model
		updateOptimisticUtilities();
		// if s'.TERMINAL? then s,a <- null else s,a <- s', argmax_a f(...)
		if (isTerminal(sDelta)) {
			s = null;
			a = null;
		} else {
			s = sDelta;
			a = bestExploratoryAction(sDelta);
		}
		return Optional.ofNullable(a);
	}

	@Override
	public Map<S, Double> getUtility() {
		return Collections.unmodifiableMap(Uplus);
	}

	@Override
	public void reset() {
		R.clear();
		Uplus = new HashMap<>();
		Nsa.clear();
		NsDelta_sa.clear();
		s = null;
		a = null;
	}

	/**
	 * The exploration function: R<sup>+</sup> if n &lt; N<sub>e</sub>, u
	 * otherwise.
	 */
	protected double f(double u, int n) {
		return n < Ne ? Rplus : u;
	}

	/** &Sigma;<sub>s'</sub> P(s' | s, a) U<sup>+</sup>(s'). */
	private double expectedUtility(S state, A action, Map<S, Double> U) {
		Pair<S, A> sa = new Pair<>(state, action);
		int n = Nsa.getCount(sa);
		if (n == 0)
			return 0;
		double sum = 0;
		FrequencyCounter<S> outcomes = NsDelta_sa.get(sa);
		for (S t : outcomes.getStates())
			sum += outcomes.getCount(t).doubleValue() / n * U.get(t);
		return sum;
	}

	private double bestExploratoryValue(S state, Map<S, Double> U) {
		double best = Double.NEGATIVE_INFINITY;
		for (A action : actionsFunction.actions(state))
			best = Math.max(best, f(expectedUtility(state, action, U), Nsa.getCount(new Pair<>(state, action))));
		return best;
	}

	private A bestExploratoryAction(S state) {
		A best = null;
		double bestValue = Double.NEGATIVE_INFINITY;
		for (A action : actionsFunction.actions(state)) {
			double value = f(expectedUtility(state, action, Uplus), Nsa.getCount(new Pair<>(state, action)));
			if (best == null || value > bestValue) {
				best = action;
				bestValue = value;
			}
		}
		return best;
	}

	private void updateOptimisticUtilities() {
		for (int sweep = 0; sweep < maxSweeps; sweep++) {
			Map<S, Double> next = new HashMap<>();
			double delta = 0;
			for (Map.Entry<S, Double> entry : R.entrySet()) {
				S state = entry.getKey();
				double u = entry.getValue();
				if (!isTerminal(state))
					u += gamma * bestExploratoryValue(state, Uplus);
				next.put(state, u);
				delta = Math.max(delta, Math.abs(u - Uplus.get(state)));
			}
			Uplus = next;
			if (delta < epsilon)
				break;
		}
	}

	private boolean isTerminal(S state) {
		Set<A> actions = actionsFunction.actions(state);
		return actions.isEmpty();
	}
}

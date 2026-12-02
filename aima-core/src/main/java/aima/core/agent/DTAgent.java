package aima.core.agent;


import aima.core.agent.impl.SimpleAgent;
import aima.core.probability.BeliefState;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 12.1 (3rd
 * Edition: Figure 13.1, page 484).<br>
 * 
 * Figure 12.1 A decision-theoretic agent that selects rational actions.
 * <br>
 *
 * <pre>
 * function DT-AGENT(percept) returns an action
 *   persistent: belief_state, probabilistic beliefs about the current state of the world
 *               action, the agent's action
 *
 *   update belief_state based on action and percept
 *   calculate outcome probabilities for actions
 *      given action descriptions and current belief state
 *   select action with highest expected utility
 *      given probabilities of outcomes and utility information
 *   return action
 *
 * </pre>
 *
 * The belief state is updated by {@link BeliefState#update}, the outcome
 * probabilities of an action come from {@link #outcomeProbabilities} and their
 * utilities from {@link #utility}; the agent returns the action with the
 * highest expected utility &Sigma;<sub>s'</sub> P(s' | a, belief) U(s').
 *
 * @param <P> Type which is used to represent percepts
 * @param <A> Type which is used to represent actions
 * @param <O> Type which is used to represent outcomes
 * @author Donato Meoli
 * @author Ritwik Sharma
 * @author Samagra Sharma
 */
public abstract class DTAgent<P, A, O> extends SimpleAgent<P, A> {
	// persistent: belief_state, probabilistic beliefs about the current state
	// of the world
	protected final BeliefState<A, P> beliefState;
	// action, the agent's action
	private A action = null;

	public DTAgent(BeliefState<A, P> beliefState) {
		this.beliefState = beliefState;
	}

	// function DT-AGENT(percept) returns an action
	@Override
	public Optional<A> act(P percept) {
		// update belief_state based on action and percept
		beliefState.update(action, percept);
		// select action with highest expected utility given probabilities of
		// outcomes and utility information
		A best = null;
		double bestUtility = Double.NEGATIVE_INFINITY;
		for (A a : getActions()) {
			double eu = expectedUtility(a);
			if (best == null || eu > bestUtility) {
				best = a;
				bestUtility = eu;
			}
		}
		action = best;
		return Optional.ofNullable(action);
	}

	/**
	 * Returns the expected utility of an action, from the outcome
	 * probabilities given the current belief state.
	 */
	public double expectedUtility(A action) {
		double eu = 0;
		for (Map.Entry<O, Double> outcome : outcomeProbabilities(action).entrySet())
			eu += outcome.getValue() * utility(outcome.getKey());
		return eu;
	}

	/** The action descriptions: the actions available to the agent. */
	protected abstract List<A> getActions();

	/**
	 * Calculates the outcome probabilities of an action, given the action
	 * descriptions and the current belief state.
	 */
	protected abstract Map<O, Double> outcomeProbabilities(A action);

	/** The utility information: the utility of an outcome. */
	protected abstract double utility(O outcome);
}

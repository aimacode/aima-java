package aima.core.learning.reinforcement.agent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import aima.core.agent.Action;
import aima.core.learning.reinforcement.PerceptStateReward;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 22.2.1
 * (3rd Edition: Section 21.2.1).<br>
 * <br>
 * A passive agent that learns the utilities of a fixed policy by direct
 * utility estimation: each trial provides, for every state it visits, a
 * sample of the reward-to-go from that state (the discounted sum of the
 * rewards from it to the end of the trial), and the utility of a state is the
 * running average of its samples. The estimates are updated at the end of
 * each trial, when the agent reaches a state with no action in the policy (a
 * terminal state).
 * 
 * @param <S>
 *            the state type.
 * @param <A>
 *            the action type.
 * 
 * @author Donato Meoli
 */
public class PassiveDUEAgent<S, A extends Action> extends ReinforcementAgent<S, A> {
	private final Map<S, A> pi;
	private final double gamma;
	private final Map<S, Double> sums = new HashMap<>();
	private final Map<S, Integer> samples = new HashMap<>();
	// the states and rewards of the current trial
	private final List<S> states = new ArrayList<>();
	private final List<Double> rewards = new ArrayList<>();

	/**
	 * Constructor.
	 * 
	 * @param fixedPolicy
	 *            &pi; a fixed policy.
	 * @param gamma
	 *            the discount factor.
	 */
	public PassiveDUEAgent(Map<S, A> fixedPolicy, double gamma) {
		this.pi = new HashMap<>(fixedPolicy);
		this.gamma = gamma;
	}

	@Override
	public Optional<A> act(PerceptStateReward<S> percept) {
		states.add(percept.state());
		rewards.add(percept.reward());
		A action = pi.get(percept.state());
		if (action == null)
			endTrial();
		return Optional.ofNullable(action);
	}

	@Override
	public Map<S, Double> getUtility() {
		Map<S, Double> U = new HashMap<>();
		for (Map.Entry<S, Double> s : sums.entrySet())
			U.put(s.getKey(), s.getValue() / samples.get(s.getKey()));
		return U;
	}

	@Override
	public void reset() {
		sums.clear();
		samples.clear();
		states.clear();
		rewards.clear();
	}

	// the reward-to-go of each step of the trial, added to the samples of its
	// state
	private void endTrial() {
		double rewardToGo = 0;
		for (int i = states.size() - 1; i >= 0; i--) {
			rewardToGo = rewards.get(i) + gamma * rewardToGo;
			sums.merge(states.get(i), rewardToGo, Double::sum);
			samples.merge(states.get(i), 1, Integer::sum);
		}
		states.clear();
		rewards.clear();
	}
}

package aima.core.learning.reinforcement.agent;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import aima.core.agent.Action;
import aima.core.learning.reinforcement.PerceptStateReward;
import aima.core.probability.mdp.ActionsFunction;
import aima.core.util.FrequencyCounter;
import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 22.3.3
 * (3rd Edition: Section 21.3.2).<br>
 * <br>
 * SARSA (State-Action-Reward-State-Action), the on-policy version of
 * Q-learning: the update uses the Q-value of the action a' that the agent
 * actually takes in the next state, chosen with the same exploration function
 * f as Q-learning,<br>
 * Q[s,a] &larr; Q[s,a] + &alpha;(N<sub>sa</sub>[s,a])(r + &gamma; Q[s',a'] -
 * Q[s,a]),<br>
 * instead of the maximum over the actions in s'. It thus learns the value of
 * the policy it follows, exploration included. The Q-value of a terminal state
 * is its reward.
 * 
 * @param <S>
 *            the state type.
 * @param <A>
 *            the action type.
 * 
 * @author Donato Meoli
 */
public class SARSAAgent<S, A extends Action> extends ReinforcementAgent<S, A> {
	private final Map<Pair<S, A>, Double> Q = new HashMap<>();
	private final Map<S, Double> terminalQ = new HashMap<>();
	private final FrequencyCounter<Pair<S, A>> Nsa = new FrequencyCounter<>();
	private S s = null;
	private A a = null;
	private Double r = null;

	private final ActionsFunction<S, A> actionsFunction;
	private final double alpha;
	private final double gamma;
	private final int Ne;
	private final double Rplus;

	/**
	 * Constructor.
	 * 
	 * @param actionsFunction
	 *            a function that lists the legal actions from a state.
	 * @param alpha
	 *            the fixed learning rate.
	 * @param gamma
	 *            the discount factor.
	 * @param Ne
	 *            the number of times the agent tries an action before it
	 *            trusts its estimate (see f(u, n)).
	 * @param Rplus
	 *            an optimistic estimate of the best possible reward.
	 */
	public SARSAAgent(ActionsFunction<S, A> actionsFunction, double alpha, double gamma, int Ne, double Rplus) {
		this.actionsFunction = actionsFunction;
		this.alpha = alpha;
		this.gamma = gamma;
		this.Ne = Ne;
		this.Rplus = Rplus;
	}

	@Override
	public Optional<A> act(PerceptStateReward<S> percept) {
		S sPrime = percept.state();
		double rPrime = percept.reward();
		boolean terminal = actionsFunction.actions(sPrime).isEmpty();
		if (terminal)
			terminalQ.put(sPrime, rPrime);
		// the next action, by the exploration function
		A aPrime = terminal ? null : argmaxAPrime(sPrime);
		if (null != s) {
			Pair<S, A> sa = new Pair<>(s, a);
			Nsa.incrementFor(sa);
			double next = terminal ? terminalQ.get(sPrime) : Q.getOrDefault(new Pair<>(sPrime, aPrime), 0.0);
			double Q_sa = Q.getOrDefault(sa, 0.0);
			Q.put(sa, Q_sa + alpha(Nsa, s, a) * (r + gamma * next - Q_sa));
		}
		if (terminal) {
			s = null;
			a = null;
			r = null;
		} else {
			s = sPrime;
			a = aPrime;
			r = rPrime;
		}
		return Optional.ofNullable(a);
	}

	@Override
	public void reset() {
		Q.clear();
		terminalQ.clear();
		Nsa.clear();
		s = null;
		a = null;
		r = null;
	}

	@Override
	public Map<S, Double> getUtility() {
		// U(s) = max<sub>a</sub>Q(s,a)
		Map<S, Double> U = new HashMap<>(terminalQ);
		for (Map.Entry<Pair<S, A>, Double> sa : Q.entrySet()) {
			Double u = U.get(sa.getKey().getFirst());
			if (null == u || u < sa.getValue())
				U.put(sa.getKey().getFirst(), sa.getValue());
		}
		return U;
	}

	/**
	 * @return the learned Q-value of the action a in the state s (0 if the
	 *         agent never took it).
	 */
	public double getQ(S s, A a) {
		return Q.getOrDefault(new Pair<>(s, a), 0.0);
	}

	/**
	 * The learning rate, a fixed parameter by default.<br>
	 * <b>Note:</b> override this method to obtain a learning rate that
	 * decreases with N<sub>sa</sub>[s,a].
	 */
	protected double alpha(FrequencyCounter<Pair<S, A>> Nsa, S s, A a) {
		return alpha;
	}

	/**
	 * The exploration function f(u, n), as in {@link QLearningAgent}.
	 */
	protected double f(Double u, int n) {
		if (null == u || n < Ne)
			return Rplus;
		return u;
	}

	// argmax<sub>a'</sub>f(Q[s',a'],N<sub>sa</sub>[s',a'])
	private A argmaxAPrime(S sPrime) {
		A best = null;
		double max = Double.NEGATIVE_INFINITY;
		for (A aPrime : actionsFunction.actions(sPrime)) {
			Pair<S, A> sPrimeAPrime = new Pair<>(sPrime, aPrime);
			double explorationValue = f(Q.get(sPrimeAPrime), Nsa.getCount(sPrimeAPrime));
			if (explorationValue > max) {
				max = explorationValue;
				best = aPrime;
			}
		}
		return best;
	}
}

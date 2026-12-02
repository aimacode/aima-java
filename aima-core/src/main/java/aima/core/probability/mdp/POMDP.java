package aima.core.probability.mdp;

import aima.core.agent.Action;

import java.util.Set;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): page 658.<br>
 * <br>
 * <p>
 * <p>
 * A POMDP has the same elements as an MDP—the transition model P (s' | s, a), actions A(s), and reward function
 * R(s)—but, like the partially observable search problems, it also has a sensor
 * model P (e | s).
 *
 * @param <S> the state type.
 * @param <A> the action type.
 * @author Samagra Sharma
 * @author Donato Meoli
 */
public interface POMDP<S, A> extends MarkovDecisionProcess<S, A> {

    /**
     * @return The discount on future rewards i.e gamma.
     */
    double getDiscount();

    /**
     * Return the probability of observing a state e while being present in the state s based
     * on the underlying sendor model P(e | s).
     *
     * @param observedState the observed state e.
     * @param actualState   the state s in which the agent is actually present.
     * @return the probability of observing state e while being in state s.
     */
    double sensorModel(S observedState, S actualState);

    /**
     * @return All the actions available in the environment.
     */
    Set<A> getAllActions();

    /**
     * The reward R(s, a, s') of doing a in s and reaching s' (Equation 17.18 of
     * the 4th edition); by default R(s), the reward of the state of the 3rd
     * edition.
     *
     * @param s      the state in which the action is done.
     * @param action the action.
     * @param sDelta the state reached.
     * @return the reward.
     */
    default double reward(S s, A action, S sDelta) {
        return reward(s);
    }

}

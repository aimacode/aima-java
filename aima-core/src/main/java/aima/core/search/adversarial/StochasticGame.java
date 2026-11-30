package aima.core.search.adversarial;

import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 5.5 (3rd
 * Edition: Section 5.5, page 177).<br>
 * <br>
 * A game which includes a random element, such as the throw of dice. The game
 * tree of a stochastic game includes chance nodes in addition to MAX and MIN
 * nodes. In a chance node the outcome is not chosen by a player but drawn at
 * random among the possible outcomes, each with its probability; the state
 * reached by the outcome is again a node of a player or a chance node. This is
 * the StochasticGame of aima-python, where the chances, the outcome and the
 * probability of a chance are given by the game. In a chance node
 * {@link Game#getActions(Object)} is not called, and
 * {@link Game#getPlayer(Object)} may return any value.
 *
 * @param <S> Type which is used for states in the game.
 * @param <A> Type which is used for actions in the game.
 * @param <P> Type which is used for players in the game.
 * @param <C> Type which is used for the chance outcomes in the game.
 * @author Donato Meoli
 */
public interface StochasticGame<S, A, P, C> extends Game<S, A, P> {

	/** Returns true if the outcome of the given non-terminal state is drawn at random. */
	boolean isChanceNode(S state);

	/** Returns the possible outcomes of a chance node. */
	List<C> getChances(S state);

	/** Returns the state reached from a chance node by the given outcome. */
	S getOutcome(S state, C chance);

	/** Returns the probability of the given outcome in a chance node. */
	double getProbability(S state, C chance);
}

package aima.core.search.adversarial;

import aima.core.search.framework.Metrics;

import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * A player which chooses a legal move at random, the random_player of
 * aima-python. It serves as the weakest opponent in the tests of the
 * game-playing algorithms.
 *
 * @param <S> Type which is used for states in the game.
 * @param <A> Type which is used for actions in the game.
 * @param <P> Type which is used for players in the game.
 * @author Donato Meoli
 */
public class RandomPlayer<S, A, P> implements AdversarialSearch<S, A> {

	private final Game<S, A, P> game;
	private final Random random;
	private final Metrics metrics = new Metrics();

	public RandomPlayer(Game<S, A, P> game) {
		this(game, new Random());
	}

	public RandomPlayer(Game<S, A, P> game, Random random) {
		this.game = Objects.requireNonNull(game);
		this.random = random;
	}

	@Override
	public A makeDecision(S state) {
		// the game is over in a terminal state: there is no move to choose
		if (game.isTerminal(state))
			throw new IllegalArgumentException("No move can be made in a terminal state.");
		List<A> actions = game.getActions(state);
		return actions.get(random.nextInt(actions.size()));
	}

	@Override
	public Metrics getMetrics() {
		return metrics;
	}
}

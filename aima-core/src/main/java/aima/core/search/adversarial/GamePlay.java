package aima.core.search.adversarial;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Plays a game between players, the play_game of aima-python. Each player is
 * an {@link AdversarialSearch}, given in the order of
 * {@link Game#getPlayers()}; the player to move in a state chooses the move,
 * until a terminal state is reached.
 *
 * @author Donato Meoli
 */
public class GamePlay {

	private GamePlay() {
	}

	/**
	 * Plays the game from its initial state and returns the utility of the
	 * terminal state for the player who moves first.
	 */
	@SafeVarargs
	public static <S, A, P> double playGame(Game<S, A, P> game, AdversarialSearch<S, A>... players) {
		S state = play(game, game.getInitialState(), players, s -> false, null);
		return game.getUtility(state, game.getPlayer(game.getInitialState()));
	}

	/**
	 * Plays a stochastic game from its initial state, drawing the outcome of
	 * every chance node with the given random generator, and returns the utility
	 * of the terminal state for the first player of {@link Game#getPlayers()}.
	 */
	@SafeVarargs
	public static <S, A, P, C> double playStochasticGame(StochasticGame<S, A, P, C> game, Random random,
			AdversarialSearch<S, A>... players) {
		UnaryOperator<S> draw = s -> {
			List<C> chances = game.getChances(s);
			double r = random.nextDouble();
			double cumulative = 0;
			for (C chance : chances) {
				cumulative += game.getProbability(s, chance);
				if (r < cumulative)
					return game.getOutcome(s, chance);
			}
			return game.getOutcome(s, chances.get(chances.size() - 1));
		};
		S state = play(game, game.getInitialState(), players, game::isChanceNode, draw);
		return game.getUtility(state, game.getPlayers()[0]);
	}

	private static <S, A, P> S play(Game<S, A, P> game, S state, AdversarialSearch<S, A>[] players,
			Predicate<S> isChanceNode, UnaryOperator<S> draw) {
		List<P> order = Arrays.asList(game.getPlayers());
		if (players.length != order.size())
			throw new IllegalArgumentException("There must be a player for each player of the game.");
		while (!game.isTerminal(state)) {
			if (isChanceNode.test(state)) {
				state = draw.apply(state);
				continue;
			}
			int index = order.indexOf(game.getPlayer(state));
			state = game.getResult(state, players[index].makeDecision(state));
		}
		return state;
	}
}

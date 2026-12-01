package aima.core.learning.reinforcement;

import aima.core.search.adversarial.AlphaBetaCutoffSearch;
import aima.core.search.adversarial.Game;

import java.util.List;
import java.util.Random;
import java.util.function.Function;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Exercise 21.9.<br>
 * <br>
 * TD learning of a linear evaluation function by self-play: two reinforcement
 * learning agents, sharing one evaluation function U(s) = theta . f(s), play
 * each other, and after every move the weights take the generalized TD step of
 * Equation 21.13 (with gamma = 1) towards the evaluation of the next state:
 * theta<sub>i</sub> &lt;- theta<sub>i</sub> + alpha (R + U(s') - U(s))
 * f<sub>i</sub>(s). The game gives a reward only when it ends, the utility of
 * the final state for the first player, which is then the value of s'. Each
 * agent moves greedily on the current evaluation, or at random with
 * probability epsilon. The evaluation is from the point of view of the first
 * player, on the scale of the utilities of the game; for a zero-sum game with
 * utilities between 0 and 1 (as {@link Game} assumes), the value of a state
 * for the other player is 1 - U(s).
 *
 * @param <S> the type of the states.
 * @param <A> the type of the actions.
 * @param <P> the type of the players.
 * @author Donato Meoli
 */
public class TDSelfPlay<S, A, P> {
	private final Game<S, A, P> game;
	private final Function<S, double[]> features;
	private final P first;

	public TDSelfPlay(Game<S, A, P> game, Function<S, double[]> features) {
		this.game = game;
		this.features = features;
		this.first = game.getPlayer(game.getInitialState());
	}

	/** U(s) for the first player: the true utility in a terminal state, theta . f(s) otherwise. */
	public double evaluate(double[] weights, S state) {
		if (game.isTerminal(state))
			return game.getUtility(state, first);
		double[] f = features.apply(state);
		double u = 0;
		for (int i = 0; i < f.length; i++)
			u += weights[i] * f[i];
		return u;
	}

	/** The value of the state for the player. */
	private double evaluate(double[] weights, S state, P player) {
		double u = evaluate(weights, state);
		return player.equals(first) ? u : 1 - u;
	}

	/**
	 * The move of the player to move by alpha-beta search cut off after depth
	 * replies (with depth 0, a look one move ahead) on the linear evaluation.
	 */
	public A chooseMove(double[] weights, S state, int depth) {
		P player = game.getPlayer(state);
		if (depth > 0)
			return new AlphaBetaCutoffSearch<>(game, depth, (s, p) -> evaluate(weights, s, p)).makeDecision(state);
		A best = null;
		double bestValue = Double.NEGATIVE_INFINITY;
		for (A move : game.getActions(state)) {
			double v = evaluate(weights, game.getResult(state, move), player);
			if (v > bestValue) {
				bestValue = v;
				best = move;
			}
		}
		return best;
	}

	/** Plays the episodes from the initial weights and returns the weights learned. */
	public double[] train(double[] initialWeights, int episodes, double alpha, double epsilon, Random random) {
		double[] weights = initialWeights.clone();
		for (int episode = 0; episode < episodes; episode++) {
			S state = game.getInitialState();
			while (!game.isTerminal(state)) {
				List<A> moves = game.getActions(state);
				A move = random.nextDouble() < epsilon ? moves.get(random.nextInt(moves.size()))
						: chooseMove(weights, state, 0);
				S successor = game.getResult(state, move);
				double[] f = features.apply(state);
				double delta = evaluate(weights, successor) - evaluate(weights, state);
				for (int i = 0; i < weights.length; i++)
					weights[i] += alpha * delta * f[i];
				state = successor;
			}
		}
		return weights;
	}
}

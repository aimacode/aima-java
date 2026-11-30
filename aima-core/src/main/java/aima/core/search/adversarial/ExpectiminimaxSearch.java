package aima.core.search.adversarial;

import aima.core.search.framework.Metrics;

import java.util.List;
import java.util.Objects;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 5.5.1 (3rd
 * Edition: Section 5.5, page 178).<br>
 * <br>
 *
 * <pre>
 * EXPECTIMINIMAX(s) =
 *   UTILITY(s, MAX)                              if IS-TERMINAL(s)
 *   max<sub>a</sub> EXPECTIMINIMAX(RESULT(s, a))           if TO-MOVE(s) = MAX
 *   min<sub>a</sub> EXPECTIMINIMAX(RESULT(s, a))           if TO-MOVE(s) = MIN
 *   &sum;<sub>r</sub> P(r) EXPECTIMINIMAX(RESULT(s, r))      if TO-MOVE(s) = CHANCE
 * </pre>
 *
 * where r represents a possible dice roll (or other chance event) and RESULT(s,
 * r) is the same state as s, with the additional fact that the result of the
 * dice roll is r. This is expect_minmax of aima-python: MAX is the player to
 * move in the state of the decision, and every other player is MIN. The search
 * goes all the way to the terminal states, and ties are broken in favour of
 * the first action returned by ACTIONS.
 *
 * @param <S> Type which is used for states in the game.
 * @param <A> Type which is used for actions in the game.
 * @param <P> Type which is used for players in the game.
 * @param <C> Type which is used for the chance outcomes in the game.
 * @author Donato Meoli
 */
public class ExpectiminimaxSearch<S, A, P, C> implements AdversarialSearch<S, A> {

	public final static String METRICS_NODES_EXPANDED = "nodesExpanded";

	private final StochasticGame<S, A, P, C> game;
	private Metrics metrics = new Metrics();

	public ExpectiminimaxSearch(StochasticGame<S, A, P, C> game) {
		this.game = Objects.requireNonNull(game);
	}

	@Override
	public A makeDecision(S state) {
		metrics = new Metrics();
		if (game.isChanceNode(state))
			throw new IllegalArgumentException("Cannot make a decision in a chance node.");
		List<A> actions = game.getActions(state);
		P player = game.getPlayer(state);
		A result = actions.isEmpty() ? null : actions.get(0);
		double resultValue = Double.NEGATIVE_INFINITY;
		for (A action : actions) {
			double value = expectiminimax(game.getResult(state, action), player);
			if (value > resultValue) {
				result = action;
				resultValue = value;
			}
		}
		return result;
	}

	/** Returns EXPECTIMINIMAX(state) from the point of view of player, who is MAX. */
	public double expectiminimax(S state, P player) {
		metrics.incrementInt(METRICS_NODES_EXPANDED);
		if (game.isTerminal(state))
			return game.getUtility(state, player);
		if (game.isChanceNode(state)) {
			double sum = 0;
			for (C chance : game.getChances(state))
				sum += game.getProbability(state, chance) * expectiminimax(game.getOutcome(state, chance), player);
			return sum;
		}
		boolean isMax = Objects.equals(game.getPlayer(state), player);
		double v = isMax ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
		for (A action : game.getActions(state)) {
			double value = expectiminimax(game.getResult(state, action), player);
			v = isMax ? Math.max(v, value) : Math.min(v, value);
		}
		return v;
	}

	@Override
	public Metrics getMetrics() {
		return metrics;
	}
}

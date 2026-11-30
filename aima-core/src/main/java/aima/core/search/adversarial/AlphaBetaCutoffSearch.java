package aima.core.search.adversarial;

import aima.core.search.framework.Metrics;

import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.ToDoubleBiFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 5.3 (3rd
 * Edition: Section 5.4, page 171).<br>
 * <br>
 *
 * <pre>
 * H-MINIMAX(s, d) =
 *   EVAL(s, MAX)                                   if IS-CUTOFF(s, d)
 *   max<sub>a&isin;Actions(s)</sub> H-MINIMAX(RESULT(s, a), d + 1)    if TO-MOVE(s) = MAX
 *   min<sub>a&isin;Actions(s)</sub> H-MINIMAX(RESULT(s, a), d + 1)    if TO-MOVE(s) = MIN
 * </pre>
 *
 * The ALPHA-BETA-SEARCH of Figure 5.7 with IS-TERMINAL replaced by IS-CUTOFF(s,
 * d) and UTILITY replaced by EVAL(s), as in H-MINIMAX: this is
 * alpha_beta_cutoff_search of aima-python. The default cutoff test is true for
 * the terminal states and for the states deeper than the depth limit (the
 * children of the state of the decision are at depth 1), and the evaluation of
 * a terminal state is always its utility; the evaluation of the other states at
 * the cutoff must be given. For a search which deepens the limit iteratively
 * see {@link IterativeDeepeningAlphaBetaSearch}.
 *
 * @param <S> Type which is used for states in the game.
 * @param <A> Type which is used for actions in the game.
 * @param <P> Type which is used for players in the game.
 * @author Donato Meoli
 */
public class AlphaBetaCutoffSearch<S, A, P> implements AdversarialSearch<S, A> {

	public final static String METRICS_NODES_EXPANDED = "nodesExpanded";

	private final Game<S, A, P> game;
	private final BiPredicate<S, Integer> cutoffTest;
	private final ToDoubleBiFunction<S, P> evalFn;
	private Metrics metrics = new Metrics();

	/**
	 * Creates a search cut off below the given depth, which evaluates the
	 * non-terminal states at the cutoff with evalFn.
	 */
	public AlphaBetaCutoffSearch(Game<S, A, P> game, int depth, ToDoubleBiFunction<S, P> evalFn) {
		this(game, (state, d) -> d > depth || game.isTerminal(state), evalFn);
	}

	/** Creates a search with the given cutoff test and evaluation function. */
	public AlphaBetaCutoffSearch(Game<S, A, P> game, BiPredicate<S, Integer> cutoffTest,
			ToDoubleBiFunction<S, P> evalFn) {
		this.game = Objects.requireNonNull(game);
		this.cutoffTest = Objects.requireNonNull(cutoffTest);
		this.evalFn = Objects.requireNonNull(evalFn);
	}

	@Override
	public A makeDecision(S state) {
		metrics = new Metrics();
		List<A> actions = game.getActions(state);
		P player = game.getPlayer(state);
		A result = actions.isEmpty() ? null : actions.get(0);
		double alpha = Double.NEGATIVE_INFINITY;
		for (A action : actions) {
			double value = minValue(game.getResult(state, action), player, alpha, Double.POSITIVE_INFINITY, 1);
			if (value > alpha) {
				result = action;
				alpha = value;
			}
		}
		return result;
	}

	/** MAX-VALUE(state, alpha, beta, depth) from the point of view of player. */
	public double maxValue(S state, P player, double alpha, double beta, int depth) {
		metrics.incrementInt(METRICS_NODES_EXPANDED);
		if (cutoffTest.test(state, depth))
			return evaluate(state, player);
		double v = Double.NEGATIVE_INFINITY;
		for (A action : game.getActions(state)) {
			v = Math.max(v, minValue(game.getResult(state, action), player, alpha, beta, depth + 1));
			if (v >= beta)
				return v;
			alpha = Math.max(alpha, v);
		}
		return v;
	}

	/** MIN-VALUE(state, alpha, beta, depth) from the point of view of player. */
	public double minValue(S state, P player, double alpha, double beta, int depth) {
		metrics.incrementInt(METRICS_NODES_EXPANDED);
		if (cutoffTest.test(state, depth))
			return evaluate(state, player);
		double v = Double.POSITIVE_INFINITY;
		for (A action : game.getActions(state)) {
			v = Math.min(v, maxValue(game.getResult(state, action), player, alpha, beta, depth + 1));
			if (v <= alpha)
				return v;
			beta = Math.min(beta, v);
		}
		return v;
	}

	@Override
	public Metrics getMetrics() {
		return metrics;
	}

	private double evaluate(S state, P player) {
		return game.isTerminal(state) ? game.getUtility(state, player) : evalFn.applyAsDouble(state, player);
	}
}

package aima.core.search.local;

import aima.core.search.framework.Metrics;
import aima.core.search.framework.Node;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.SearchForStates;
import aima.core.search.framework.SearchUtils;
import aima.core.search.framework.problem.Problem;
import aima.core.util.Tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 4.1.1 (3rd
 * Edition: Section 4.1.1, page 124).<br>
 * <br>
 * Random-restart hill climbing "conducts a series of hill-climbing searches
 * from randomly generated initial states, until a goal is found". The book
 * gives no pseudocode for it; as random_restart_hill_climbing of aima-python,
 * this implementation runs at most a given number of searches of
 * {@link HillClimbingSearch} from the initial states made by a generator, and
 * keeps the best local maximum found. The search stops at the first local
 * maximum which is a goal state; then {@link #findActions(Problem)} returns the
 * actions which lead to it from {@link #getLastInitialState()}. The best state
 * found is given by {@link #getLastState()}.
 *
 * @param <S> The type used to represent states
 * @param <A> The type of the actions to be used to navigate through the state space
 *
 * @author Donato Meoli
 */
public class RandomRestartHillClimbingSearch<S, A> implements SearchForActions<S, A>, SearchForStates<S, A> {

	public static final String METRIC_RESTARTS = "restarts";
	public static final String METRIC_NODES_EXPANDED = "nodesExpanded";
	public static final String METRIC_NODE_VALUE = "nodeValue";

	private final ToDoubleFunction<Node<S, A>> evalFn;
	private final Supplier<S> newState;
	private final int restarts;
	private final Metrics metrics = new Metrics();
	private final List<Consumer<Node<S, A>>> listeners = new ArrayList<>();
	private S lastState = null;
	private S lastInitialState = null;

	/**
	 * @param evalFn   a function mapping nodes to the height of their state (the higher, the better).
	 * @param newState the generator of the random initial states.
	 * @param restarts the maximum number of hill-climbing searches.
	 */
	public RandomRestartHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn, Supplier<S> newState,
			int restarts) {
		this.evalFn = evalFn;
		this.newState = newState;
		this.restarts = restarts;
	}

	@Override
	public Optional<List<A>> findActions(Problem<S, A> p) {
		return SearchUtils.toActions(findNode(p));
	}

	@Override
	public Optional<S> findState(Problem<S, A> p) {
		return SearchUtils.toState(findNode(p));
	}

	/** Returns the node of the first local maximum which is a goal state, or empty. */
	public Optional<Node<S, A>> findNode(Problem<S, A> p) {
		metrics.set(METRIC_RESTARTS, 0);
		metrics.set(METRIC_NODES_EXPANDED, 0);
		lastState = null;
		lastInitialState = null;
		double best = Double.NEGATIVE_INFINITY;
		int expanded = 0;
		for (int i = 0; i < restarts && !Tasks.currIsCancelled(); i++) {
			S initial = newState.get();
			HillClimbingSearch<S, A> hillClimbing = new HillClimbingSearch<>(evalFn);
			listeners.forEach(hillClimbing::addNodeListener);
			Optional<Node<S, A>> node = hillClimbing.findNode(restartFrom(p, initial));
			expanded += hillClimbing.getMetrics().getInt(HillClimbingSearch.METRIC_NODES_EXPANDED);
			metrics.set(METRIC_RESTARTS, i + 1);
			metrics.set(METRIC_NODES_EXPANDED, expanded);
			double value = hillClimbing.getMetrics().getDouble(HillClimbingSearch.METRIC_NODE_VALUE);
			if (lastState == null || value > best || node.isPresent()) {
				best = value;
				lastState = hillClimbing.getLastState();
				lastInitialState = initial;
				metrics.set(METRIC_NODE_VALUE, value);
			}
			if (node.isPresent())
				return node;
		}
		return Optional.empty();
	}

	/** Returns the best local maximum found by the last search. */
	public S getLastState() {
		return lastState;
	}

	/** Returns the initial state of the search which found the best local maximum. */
	public S getLastInitialState() {
		return lastInitialState;
	}

	@Override
	public Metrics getMetrics() {
		return metrics;
	}

	@Override
	public void addNodeListener(Consumer<Node<S, A>> listener) {
		listeners.add(listener);
	}

	@Override
	public boolean removeNodeListener(Consumer<Node<S, A>> listener) {
		return listeners.remove(listener);
	}

	// the problem p with another initial state
	private static <S, A> Problem<S, A> restartFrom(Problem<S, A> p, S initial) {
		return new Problem<S, A>() {
			@Override
			public S getInitialState() {
				return initial;
			}

			@Override
			public List<A> getActions(S state) {
				return p.getActions(state);
			}

			@Override
			public S getResult(S state, A action) {
				return p.getResult(state, action);
			}

			@Override
			public boolean testGoal(S state) {
				return p.testGoal(state);
			}

			@Override
			public double getStepCosts(S state, A action, S stateDelta) {
				return p.getStepCosts(state, action, stateDelta);
			}

			@Override
			public boolean testSolution(Node<S, A> node) {
				return p.testSolution(node);
			}
		};
	}
}

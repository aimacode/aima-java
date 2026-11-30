package aima.core.search.local;

import aima.core.search.framework.Metrics;
import aima.core.search.framework.Node;
import aima.core.search.framework.NodeFactory;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.SearchForStates;
import aima.core.search.framework.SearchUtils;
import aima.core.search.framework.problem.Problem;
import aima.core.util.Tasks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 4.1.1 (3rd
 * Edition: Section 4.1.1, page 124).<br>
 * <br>
 * Stochastic hill climbing chooses at random from among the uphill moves,
 * instead of taking the steepest one, and stops when no neighbor is better than
 * the current state. The book gives no pseudocode for it; this is the
 * stochastic_hill_climbing of aima-python. As in {@link HillClimbingSearch},
 * the evaluation function gives the VALUE of a node (the higher, the better),
 * the search returns a node only if the local maximum is a goal state, and the
 * local maximum itself is given by {@link #getLastState()}.
 *
 * @param <S> The type used to represent states
 * @param <A> The type of the actions to be used to navigate through the state space
 *
 * @author Donato Meoli
 */
public class StochasticHillClimbingSearch<S, A> implements SearchForActions<S, A>, SearchForStates<S, A> {

	public static final String METRIC_NODES_EXPANDED = "nodesExpanded";
	public static final String METRIC_NODE_VALUE = "nodeValue";

	private final ToDoubleFunction<Node<S, A>> evalFn;
	private final Random random;
	private final NodeFactory<S, A> nodeFactory;
	private final Metrics metrics = new Metrics();
	private S lastState = null;

	public StochasticHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn) {
		this(evalFn, new Random());
	}

	public StochasticHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn, Random random) {
		this(evalFn, random, new NodeFactory<>());
	}

	public StochasticHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn, Random random,
			NodeFactory<S, A> nodeFactory) {
		this.evalFn = evalFn;
		this.random = random;
		this.nodeFactory = nodeFactory;
		nodeFactory.addNodeListener(node -> metrics.incrementInt(METRIC_NODES_EXPANDED));
	}

	@Override
	public Optional<List<A>> findActions(Problem<S, A> p) {
		nodeFactory.useParentLinks(true);
		return SearchUtils.toActions(findNode(p));
	}

	@Override
	public Optional<S> findState(Problem<S, A> p) {
		nodeFactory.useParentLinks(false);
		return SearchUtils.toState(findNode(p));
	}

	/** Returns the node of the local maximum if its state is a goal state, and empty otherwise. */
	public Optional<Node<S, A>> findNode(Problem<S, A> p) {
		metrics.set(METRIC_NODES_EXPANDED, 0);
		Node<S, A> current = nodeFactory.createNode(p.getInitialState());
		while (!Tasks.currIsCancelled()) {
			double currentValue = evalFn.applyAsDouble(current);
			metrics.set(METRIC_NODE_VALUE, currentValue);
			List<Node<S, A>> uphill = new ArrayList<>();
			for (Node<S, A> n : nodeFactory.getSuccessors(current, p))
				if (evalFn.applyAsDouble(n) > currentValue)
					uphill.add(n);
			if (uphill.isEmpty())
				break;
			current = uphill.get(random.nextInt(uphill.size()));
		}
		lastState = current.getState();
		return Optional.ofNullable(p.testSolution(current) ? current : null);
	}

	/** Returns the local maximum found by the last search. */
	public S getLastState() {
		return lastState;
	}

	@Override
	public Metrics getMetrics() {
		return metrics;
	}

	@Override
	public void addNodeListener(Consumer<Node<S, A>> listener) {
		nodeFactory.addNodeListener(listener);
	}

	@Override
	public boolean removeNodeListener(Consumer<Node<S, A>> listener) {
		return nodeFactory.removeNodeListener(listener);
	}
}

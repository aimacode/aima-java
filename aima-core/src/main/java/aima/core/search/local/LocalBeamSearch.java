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
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 4.1.3 (3rd
 * Edition: Section 4.1.3, page 125).<br>
 * <br>
 * The local beam search algorithm keeps track of k states rather than just
 * one. It begins with k states; at each step all the successors of all k
 * states are generated. If any one is a goal, the algorithm halts. Otherwise,
 * it selects the k best successors from the complete list and repeats. The book
 * gives no pseudocode for it; as local_beam_search of aima-python, this
 * implementation also stops when the best successor is no better than the best
 * current state, or after a given number of iterations. The k initial states
 * are made by a generator, or are all the initial state of the problem. As in
 * {@link HillClimbingSearch}, the evaluation function gives the VALUE of a node
 * (the higher, the better); ties among the successors are broken in favour of
 * the first generated.
 *
 * @param <S> The type used to represent states
 * @param <A> The type of the actions to be used to navigate through the state space
 *
 * @author Donato Meoli
 */
public class LocalBeamSearch<S, A> implements SearchForActions<S, A>, SearchForStates<S, A> {

	public static final String METRIC_NODES_EXPANDED = "nodesExpanded";
	public static final String METRIC_NODE_VALUE = "nodeValue";

	private final ToDoubleFunction<Node<S, A>> evalFn;
	private final int k;
	private final Supplier<S> newState;
	private final int iterations;
	private final NodeFactory<S, A> nodeFactory;
	private final Metrics metrics = new Metrics();
	private S lastState = null;

	public LocalBeamSearch(ToDoubleFunction<Node<S, A>> evalFn, int k) {
		this(evalFn, k, null);
	}

	public LocalBeamSearch(ToDoubleFunction<Node<S, A>> evalFn, int k, Supplier<S> newState) {
		this(evalFn, k, newState, 1000, new NodeFactory<>());
	}

	/**
	 * @param evalFn     a function mapping nodes to the height of their state (the higher, the better).
	 * @param k          the number of states kept.
	 * @param newState   the generator of the k initial states, or null to start k times from the
	 *                   initial state of the problem.
	 * @param iterations the maximum number of steps.
	 */
	public LocalBeamSearch(ToDoubleFunction<Node<S, A>> evalFn, int k, Supplier<S> newState, int iterations,
			NodeFactory<S, A> nodeFactory) {
		this.evalFn = evalFn;
		this.k = k;
		this.newState = newState;
		this.iterations = iterations;
		this.nodeFactory = nodeFactory;
		nodeFactory.addNodeListener(node -> metrics.incrementInt(METRIC_NODES_EXPANDED));
	}

	@Override
	public Optional<List<A>> findActions(Problem<S, A> p) {
		return SearchUtils.toActions(findNode(p));
	}

	@Override
	public Optional<S> findState(Problem<S, A> p) {
		return SearchUtils.toState(findNode(p));
	}

	/**
	 * Returns the goal node found, or empty if the search stopped without
	 * generating a goal; the best state found is given by {@link #getLastState()}.
	 */
	public Optional<Node<S, A>> findNode(Problem<S, A> p) {
		metrics.set(METRIC_NODES_EXPANDED, 0);
		List<Node<S, A>> current = new ArrayList<>();
		for (int i = 0; i < k; i++)
			current.add(nodeFactory.createNode(newState != null ? newState.get() : p.getInitialState()));
		for (Node<S, A> node : current)
			if (p.testSolution(node))
				return found(node);
		Comparator<Node<S, A>> byValue = Comparator.comparingDouble(evalFn).reversed();
		for (int i = 0; i < iterations && !Tasks.currIsCancelled(); i++) {
			List<Node<S, A>> successors = new ArrayList<>();
			for (Node<S, A> node : current)
				successors.addAll(nodeFactory.getSuccessors(node, p));
			if (successors.isEmpty())
				break;
			for (Node<S, A> node : successors)
				if (p.testSolution(node))
					return found(node);
			// List.sort is stable, so ties keep the order of generation
			successors.sort(byValue);
			List<Node<S, A>> best = new ArrayList<>(successors.subList(0, Math.min(k, successors.size())));
			current.sort(byValue);
			if (evalFn.applyAsDouble(best.get(0)) <= evalFn.applyAsDouble(current.get(0)))
				break;
			current = best;
		}
		current.sort(byValue);
		lastState = current.get(0).getState();
		metrics.set(METRIC_NODE_VALUE, evalFn.applyAsDouble(current.get(0)));
		return Optional.empty();
	}

	/** Returns the goal state, or the best state found by the last search. */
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

	private Optional<Node<S, A>> found(Node<S, A> node) {
		lastState = node.getState();
		metrics.set(METRIC_NODE_VALUE, evalFn.applyAsDouble(node));
		return Optional.of(node);
	}
}

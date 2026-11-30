package aima.core.search.informed;

import aima.core.search.framework.Metrics;
import aima.core.search.framework.Node;
import aima.core.search.framework.NodeFactory;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.SearchForStates;
import aima.core.search.framework.SearchUtils;
import aima.core.search.framework.problem.Problem;
import aima.core.util.Tasks;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 3.5.5 (3rd
 * Edition: Section 3.5.3, page 99).<br>
 * <br>
 * Iterative-deepening A* (IDA*) is to A* what iterative deepening is to
 * depth-first search: each iteration is a depth-first search which prunes the
 * nodes whose f = g + h exceeds the current cutoff, and the cutoff of the next
 * iteration is the smallest f among the nodes pruned by the previous one. The
 * search uses memory linear in the depth of the solution and, with an
 * admissible heuristic, returns an optimal solution. As in aima-python
 * (iterative_deepening_astar_search), the states already on the current path
 * are not expanded again, so that the search terminates on graphs with
 * cycles.
 *
 * @param <S> The type used to represent states
 * @param <A> The type of the actions to be used to navigate through the state space
 *
 * @author Donato Meoli
 */
public class IterativeDeepeningAStarSearch<S, A> implements SearchForActions<S, A>, SearchForStates<S, A>,
		Informed<S, A> {

	public static final String METRIC_NODES_EXPANDED = "nodesExpanded";
	public static final String METRIC_PATH_COST = "pathCost";
	public static final String METRIC_BOUND = "bound";

	private ToDoubleFunction<Node<S, A>> h;
	private final NodeFactory<S, A> nodeFactory;
	private final Metrics metrics = new Metrics();
	// the smallest f-value among the nodes pruned by the last contour
	private double nextBound;

	public IterativeDeepeningAStarSearch(ToDoubleFunction<Node<S, A>> h) {
		this(h, new NodeFactory<>());
	}

	public IterativeDeepeningAStarSearch(ToDoubleFunction<Node<S, A>> h, NodeFactory<S, A> nodeFactory) {
		this.h = h;
		this.nodeFactory = nodeFactory;
		nodeFactory.addNodeListener(node -> metrics.incrementInt(METRIC_NODES_EXPANDED));
		clearMetrics();
	}

	@Override
	public void setHeuristicFunction(ToDoubleFunction<Node<S, A>> h) {
		this.h = h;
	}

	@Override
	public Optional<List<A>> findActions(Problem<S, A> p) {
		return SearchUtils.toActions(findNode(p));
	}

	@Override
	public Optional<S> findState(Problem<S, A> p) {
		return SearchUtils.toState(findNode(p));
	}

	/** Returns the goal node found, or empty if there is no solution. */
	public Optional<Node<S, A>> findNode(Problem<S, A> p) {
		clearMetrics();
		Node<S, A> root = nodeFactory.createNode(p.getInitialState());
		double bound = f(root);
		while (!Tasks.currIsCancelled()) {
			metrics.set(METRIC_BOUND, bound);
			nextBound = Double.POSITIVE_INFINITY;
			Node<S, A> result = contour(p, root, bound);
			if (result != null) {
				metrics.set(METRIC_PATH_COST, result.getPathCost());
				return Optional.of(result);
			}
			if (nextBound == Double.POSITIVE_INFINITY)
				break;
			bound = nextBound;
		}
		return Optional.empty();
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

	// depth-first search pruned at f(node) > bound; returns a goal node, or null
	// after recording in nextBound the smallest f which exceeded the bound
	private Node<S, A> contour(Problem<S, A> p, Node<S, A> node, double bound) {
		double fNode = f(node);
		if (fNode > bound) {
			nextBound = Math.min(nextBound, fNode);
			return null;
		}
		if (p.testSolution(node))
			return node;
		for (Node<S, A> child : nodeFactory.getSuccessors(node, p)) {
			// avoid cycles along the current path
			if (isOnPath(child.getState(), node))
				continue;
			Node<S, A> result = contour(p, child, bound);
			if (result != null)
				return result;
		}
		return null;
	}

	private boolean isOnPath(S state, Node<S, A> node) {
		for (Node<S, A> n = node; n != null; n = n.getParent())
			if (n.getState().equals(state))
				return true;
		return false;
	}

	private double f(Node<S, A> n) {
		return n.getPathCost() + h.applyAsDouble(n);
	}

	private void clearMetrics() {
		metrics.set(METRIC_NODES_EXPANDED, 0);
		metrics.set(METRIC_PATH_COST, 0.0);
		metrics.set(METRIC_BOUND, 0.0);
	}
}

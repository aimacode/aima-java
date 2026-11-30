package aima.core.search.local;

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
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 4.1.1 (3rd
 * Edition: Section 4.1.1, page 124).<br>
 * <br>
 * First-choice hill climbing implements stochastic hill climbing by
 * generating successors randomly until one is generated that is better than
 * the current state, which is a good strategy when a state has many
 * successors. The book gives no pseudocode for it; this is the
 * first_choice_hill_climbing of aima-python, which gives up after a given
 * number of tries without a better successor. As in {@link HillClimbingSearch},
 * the evaluation function gives the VALUE of a node (the higher, the better),
 * the search returns a node only if the local maximum is a goal state, and the
 * local maximum itself is given by {@link #getLastState()}.
 *
 * @param <S> The type used to represent states
 * @param <A> The type of the actions to be used to navigate through the state space
 *
 * @author Donato Meoli
 */
public class FirstChoiceHillClimbingSearch<S, A> implements SearchForActions<S, A>, SearchForStates<S, A> {

	public static final String METRIC_NODES_EXPANDED = "nodesExpanded";
	public static final String METRIC_NODE_VALUE = "nodeValue";

	private final ToDoubleFunction<Node<S, A>> evalFn;
	private final Random random;
	private final int tries;
	private final NodeFactory<S, A> nodeFactory;
	private final Metrics metrics = new Metrics();
	private S lastState = null;

	public FirstChoiceHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn) {
		this(evalFn, new Random());
	}

	public FirstChoiceHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn, Random random) {
		this(evalFn, random, 100);
	}

	public FirstChoiceHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn, Random random, int tries) {
		this(evalFn, random, tries, new NodeFactory<>());
	}

	/**
	 * @param evalFn a function mapping nodes to the height of their state (the higher, the better).
	 * @param random the source of the random successors.
	 * @param tries  the number of random successors tried before giving up.
	 */
	public FirstChoiceHillClimbingSearch(ToDoubleFunction<Node<S, A>> evalFn, Random random, int tries,
			NodeFactory<S, A> nodeFactory) {
		this.evalFn = evalFn;
		this.random = random;
		this.tries = tries;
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
			List<Node<S, A>> neighbors = nodeFactory.getSuccessors(current, p);
			Node<S, A> better = null;
			for (int i = 0; i < tries && !neighbors.isEmpty(); i++) {
				Node<S, A> candidate = neighbors.get(random.nextInt(neighbors.size()));
				if (evalFn.applyAsDouble(candidate) > currentValue) {
					better = candidate;
					break;
				}
			}
			if (better == null)
				break;
			current = better;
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

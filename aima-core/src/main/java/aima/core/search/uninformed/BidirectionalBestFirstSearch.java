package aima.core.search.uninformed;

import aima.core.search.framework.Metrics;
import aima.core.search.framework.Node;
import aima.core.search.framework.NodeFactory;
import aima.core.search.framework.QueueFactory;
import aima.core.search.framework.SearchForActions;
import aima.core.search.framework.SearchForStates;
import aima.core.search.framework.SearchUtils;
import aima.core.search.framework.problem.BidirectionalProblem;
import aima.core.search.framework.problem.Problem;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 3.14.<br>
 * <br>
 *
 * <pre>
 * function BIBF-SEARCH(problem<sub>F</sub>, f<sub>F</sub>, problem<sub>B</sub>, f<sub>B</sub>) returns a solution node, or failure
 *   node<sub>F</sub> &larr; NODE(problem<sub>F</sub>.INITIAL)   // Node for a start state
 *   node<sub>B</sub> &larr; NODE(problem<sub>B</sub>.INITIAL)   // Node for a goal state
 *   frontier<sub>F</sub> &larr; a priority queue ordered by f<sub>F</sub>, with node<sub>F</sub> as an element
 *   frontier<sub>B</sub> &larr; a priority queue ordered by f<sub>B</sub>, with node<sub>B</sub> as an element
 *   reached<sub>F</sub> &larr; a lookup table, with one key node<sub>F</sub>.STATE and value node<sub>F</sub>
 *   reached<sub>B</sub> &larr; a lookup table, with one key node<sub>B</sub>.STATE and value node<sub>B</sub>
 *   solution &larr; failure
 *   while not TERMINATED(solution, frontier<sub>F</sub>, frontier<sub>B</sub>) do
 *     if f<sub>F</sub>(TOP(frontier<sub>F</sub>)) &lt; f<sub>B</sub>(TOP(frontier<sub>B</sub>)) then
 *       solution &larr; PROCEED(F, problem<sub>F</sub>, frontier<sub>F</sub>, reached<sub>F</sub>, reached<sub>B</sub>, solution)
 *     else solution &larr; PROCEED(B, problem<sub>B</sub>, frontier<sub>B</sub>, reached<sub>B</sub>, reached<sub>F</sub>, solution)
 *   return solution
 *
 * function PROCEED(dir, problem, frontier, reached, reached<sub>2</sub>, solution) returns a solution
 *   // Expand node on frontier; check against the other frontier in reached<sub>2</sub>.
 *   // The variable "dir" is the direction: either F for forward or B for backward.
 *   node &larr; POP(frontier)
 *   for each child in EXPAND(problem, node) do
 *     s &larr; child.STATE
 *     if s not in reached or PATH-COST(child) &lt; PATH-COST(reached[s]) then
 *       reached[s] &larr; child
 *       add child to frontier
 *       if s is in reached<sub>2</sub> then
 *         solution<sub>2</sub> &larr; JOIN-NODES(dir, child, reached<sub>2</sub>[s]))
 *         if PATH-COST(solution<sub>2</sub>) &lt; PATH-COST(solution) then
 *           solution &larr; solution<sub>2</sub>
 *   return solution
 * </pre>
 *
 * Figure 3.14 Bidirectional best-first search keeps two frontiers and two
 * tables of reached states. When a path in one frontier reaches a state that
 * was also reached in the other half of the search, the two paths are joined
 * (by the function JOIN-NODES) to form a solution. The first solution we get
 * is not guaranteed to be the best; the function TERMINATED determines when to
 * stop looking for new solutions.<br>
 * <br>
 * The problem must be a {@link BidirectionalProblem}, whose reverse problem
 * searches backward from the goal state. TERMINATED holds when a frontier is
 * empty, or when the cost of the solution is not greater than the larger of
 * the f-values of the two top nodes; this stops at the optimal solution if
 * f<sub>F</sub> and f<sub>B</sub> never overestimate the cost of a solution
 * through a node (e.g., the path cost, which is the default and gives
 * bidirectional uniform-cost search, or the path cost plus an admissible
 * heuristic). JOIN-NODES follows the backward path from the meeting state to
 * the goal state and, for each of its steps, looks for the action of the
 * original problem which performs it; a join fails if some step cannot be
 * reversed.
 *
 * @param <S> The type used to represent states
 * @param <A> The type of the actions to be used to navigate through the state space
 *
 * @author Donato Meoli
 */
public class BidirectionalBestFirstSearch<S, A> implements SearchForActions<S, A>, SearchForStates<S, A> {

	public static final String METRIC_NODES_EXPANDED = "nodesExpanded";
	public static final String METRIC_PATH_COST = "pathCost";

	private final ToDoubleFunction<Node<S, A>> fF;
	private final ToDoubleFunction<Node<S, A>> fB;
	private final NodeFactory<S, A> nodeFactory;
	private final Metrics metrics = new Metrics();

	/** Bidirectional uniform-cost search: both frontiers are ordered by path cost. */
	public BidirectionalBestFirstSearch() {
		this(Node::getPathCost, Node::getPathCost);
	}

	public BidirectionalBestFirstSearch(ToDoubleFunction<Node<S, A>> fF, ToDoubleFunction<Node<S, A>> fB) {
		this(fF, fB, new NodeFactory<>());
	}

	public BidirectionalBestFirstSearch(ToDoubleFunction<Node<S, A>> fF, ToDoubleFunction<Node<S, A>> fB,
			NodeFactory<S, A> nodeFactory) {
		this.fF = fF;
		this.fB = fB;
		this.nodeFactory = nodeFactory;
		nodeFactory.addNodeListener(node -> metrics.incrementInt(METRIC_NODES_EXPANDED));
		clearMetrics();
	}

	@Override
	public Optional<List<A>> findActions(Problem<S, A> p) {
		return SearchUtils.toActions(findNode(p));
	}

	@Override
	public Optional<S> findState(Problem<S, A> p) {
		return SearchUtils.toState(findNode(p));
	}

	// function BIBF-SEARCH(problemF, fF, problemB, fB) returns a solution node,
	// or failure
	public Optional<Node<S, A>> findNode(Problem<S, A> p) {
		clearMetrics();
		BidirectionalProblem<S, A> bp = (BidirectionalProblem<S, A>) p;
		Problem<S, A> problemF = bp.getOriginalProblem();
		Problem<S, A> problemB = bp.getReverseProblem();
		// nodeF <- NODE(problemF.INITIAL)
		Node<S, A> nodeF = nodeFactory.createNode(problemF.getInitialState());
		// nodeB <- NODE(problemB.INITIAL)
		Node<S, A> nodeB = nodeFactory.createNode(problemB.getInitialState());
		// missing in pseudocode: the start state can be the goal state
		if (problemF.testSolution(nodeF))
			return Optional.of(nodeF);
		// frontierF <- a priority queue ordered by fF, with nodeF as an element
		Queue<Node<S, A>> frontierF = QueueFactory.createPriorityQueue(Comparator.comparingDouble(fF));
		frontierF.add(nodeF);
		// frontierB <- a priority queue ordered by fB, with nodeB as an element
		Queue<Node<S, A>> frontierB = QueueFactory.createPriorityQueue(Comparator.comparingDouble(fB));
		frontierB.add(nodeB);
		// reachedF <- a lookup table, with one key nodeF.STATE and value nodeF
		Map<S, Node<S, A>> reachedF = new HashMap<>();
		reachedF.put(nodeF.getState(), nodeF);
		// reachedB <- a lookup table, with one key nodeB.STATE and value nodeB
		Map<S, Node<S, A>> reachedB = new HashMap<>();
		reachedB.put(nodeB.getState(), nodeB);
		// solution <- failure
		Node<S, A> solution = null;
		// while not TERMINATED(solution, frontierF, frontierB) do
		while (!terminated(solution, frontierF, frontierB)) {
			// if fF(TOP(frontierF)) < fB(TOP(frontierB)) then
			if (fF.applyAsDouble(frontierF.peek()) < fB.applyAsDouble(frontierB.peek()))
				// solution <- PROCEED(F, problemF, frontierF, reachedF, reachedB, solution)
				solution = proceed(true, problemF, frontierF, reachedF, reachedB, solution, problemF);
			else
				// else solution <- PROCEED(B, problemB, frontierB, reachedB, reachedF, solution)
				solution = proceed(false, problemB, frontierB, reachedB, reachedF, solution, problemF);
		}
		if (solution != null)
			metrics.set(METRIC_PATH_COST, solution.getPathCost());
		// return solution
		return Optional.ofNullable(solution);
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

	private boolean terminated(Node<S, A> solution, Queue<Node<S, A>> frontierF, Queue<Node<S, A>> frontierB) {
		if (frontierF.isEmpty() || frontierB.isEmpty())
			return true;
		return solution != null && solution.getPathCost() <= Math.max(fF.applyAsDouble(frontierF.peek()),
				fB.applyAsDouble(frontierB.peek()));
	}

	// function PROCEED(dir, problem, frontier, reached, reached2, solution)
	// returns a solution
	private Node<S, A> proceed(boolean forward, Problem<S, A> problem, Queue<Node<S, A>> frontier,
			Map<S, Node<S, A>> reached, Map<S, Node<S, A>> reached2, Node<S, A> solution, Problem<S, A> problemF) {
		// node <- POP(frontier)
		Node<S, A> node = frontier.remove();
		// for each child in EXPAND(problem, node) do
		for (Node<S, A> child : nodeFactory.getSuccessors(node, problem)) {
			// s <- child.STATE
			S s = child.getState();
			// if s not in reached or PATH-COST(child) < PATH-COST(reached[s]) then
			Node<S, A> old = reached.get(s);
			if (old == null || child.getPathCost() < old.getPathCost()) {
				// reached[s] <- child
				reached.put(s, child);
				// add child to frontier
				frontier.add(child);
				// if s is in reached2 then
				Node<S, A> other = reached2.get(s);
				if (other != null) {
					// solution2 <- JOIN-NODES(dir, child, reached2[s]))
					Node<S, A> solution2 = forward ? joinNodes(problemF, child, other)
							: joinNodes(problemF, other, child);
					// if PATH-COST(solution2) < PATH-COST(solution) then
					if (solution2 != null && (solution == null || solution2.getPathCost() < solution.getPathCost()))
						// solution <- solution2
						solution = solution2;
				}
			}
		}
		// return solution
		return solution;
	}

	/**
	 * Computes a node whose path from the root leads from the initial state of
	 * the original problem to the state of nodeF and then, following the
	 * reversed actions of the parents of nodeB, to the initial state of the
	 * reverse problem. Returns null if some step of the backward path cannot be
	 * reversed.
	 */
	private Node<S, A> joinNodes(Problem<S, A> problemF, Node<S, A> nodeF, Node<S, A> nodeB) {
		Node<S, A> result = nodeF;
		for (Node<S, A> revNode = nodeB; revNode.getParent() != null; revNode = revNode.getParent()) {
			S currState = revNode.getState();
			S nextState = revNode.getParent().getState();
			A action = getReverseAction(problemF, currState, nextState);
			if (action == null)
				return null;
			double stepCost = problemF.getStepCosts(currState, action, nextState);
			result = nodeFactory.createNode(nextState, result, action, stepCost);
		}
		return result;
	}

	/** Returns the action of the original problem which leads from currState to nextState, if any. */
	private A getReverseAction(Problem<S, A> problemF, S currState, S nextState) {
		for (A action : problemF.getActions(currState))
			if (nextState.equals(problemF.getResult(currState, action)))
				return action;
		return null;
	}

	private void clearMetrics() {
		metrics.set(METRIC_NODES_EXPANDED, 0);
		metrics.set(METRIC_PATH_COST, 0.0);
	}
}

package aima.core.search.informed;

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
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 3.5.5 (3rd
 * Edition: Section 3.5.3, page 101).<br>
 * <br>
 *
 * <pre>
 * function SMA*(problem, memory) returns a solution node or failure
 *   root &larr; NODE(problem.INITIAL)
 *   tree &larr; a tree holding root as its only node
 *   while true do
 *     n &larr; the newest node of tree with the lowest PRIORITY, among the goal nodes
 *          and the nodes with a successor not in tree
 *     if there is no such n or PRIORITY(n) = &infin; then return failure
 *     if problem.IS-GOAL(n.STATE) then return n
 *     if tree holds memory nodes then
 *       worst &larr; the oldest leaf of tree other than root and n with the highest f
 *       if there is no such worst then // tree is one path that fills the memory
 *         n.f &larr; &infin;; mark every successor of n as generated; BACKUP(n.PARENT)
 *         continue
 *       remove worst from tree
 *       worst.PARENT.FORGOTTEN[worst.ACTION] &larr; worst.f
 *       BACKUP(worst.PARENT)
 *     s &larr; NEXT-SUCCESSOR(n) // a new one, else the forgotten one with the lowest f
 *     if problem.IS-GOAL(s.STATE) then s.f &larr; max(n.f, g(s) + h(s))
 *     else if DEPTH(s) &ge; memory - 1 or s has no successors then s.f &larr; &infin;
 *     else s.f &larr; max(n.f, g(s) + h(s), the f remembered for s, if any)
 *     add s to tree as a child of n
 *     BACKUP(n)
 *
 * function PRIORITY(n) returns the f of the next successor n would generate
 *   if n is a goal or n has successors never generated then return n.f
 *   return the lowest value in n.FORGOTTEN
 *
 * function BACKUP(n)
 *   while n is not null and every successor of n has been generated do
 *     f &larr; the lowest f among the children of n in tree and the values in n.FORGOTTEN
 *     if f = n.f then return
 *     n.f &larr; f
 *     n &larr; n.PARENT
 * </pre>
 *
 * SMA* (simplified memory-bounded A*) proceeds like A* until the search tree
 * holds memory nodes; then it drops the worst leaf and backs its f-value up to
 * the parent, which regenerates the forgotten subtree only when every other
 * path looks worse. It expands the newest best leaf and deletes the oldest
 * worst leaf, so the two never coincide, and it returns the best solution
 * reachable within the memory. The book describes the algorithm in words only;
 * this implementation follows sma_star_search of aima-python.
 *
 * @param <S> The type used to represent states
 * @param <A> The type of the actions to be used to navigate through the state space
 *
 * @author Donato Meoli
 */
public class SMAStarSearch<S, A> implements SearchForActions<S, A>, SearchForStates<S, A>, Informed<S, A> {

	public static final String METRIC_NODES_GENERATED = "nodesGenerated";
	public static final String METRIC_PATH_COST = "pathCost";

	private ToDoubleFunction<Node<S, A>> h;
	private final int memory;
	private final NodeFactory<S, A> nodeFactory;
	private final Metrics metrics = new Metrics();
	private Problem<S, A> problem;
	private long clock;

	/**
	 * Constructs an SMA* search with the specified heuristic function and the
	 * maximum number of nodes the search tree can hold.
	 */
	public SMAStarSearch(ToDoubleFunction<Node<S, A>> h, int memory) {
		this(h, memory, new NodeFactory<>());
	}

	public SMAStarSearch(ToDoubleFunction<Node<S, A>> h, int memory, NodeFactory<S, A> nodeFactory) {
		this.h = h;
		this.memory = memory;
		this.nodeFactory = nodeFactory;
		metrics.set(METRIC_NODES_GENERATED, 0);
		metrics.set(METRIC_PATH_COST, 0.0);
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

	/** Returns the goal node of the best solution within the memory, or empty. */
	public Optional<Node<S, A>> findNode(Problem<S, A> p) {
		problem = p;
		clock = 0;
		metrics.set(METRIC_NODES_GENERATED, 0);
		metrics.set(METRIC_PATH_COST, 0.0);
		// root <- NODE(problem.INITIAL)
		SmaNode root = make(nodeFactory.createNode(p.getInitialState()), null, 0, null);
		// tree <- a tree holding root as its only node
		List<SmaNode> tree = new ArrayList<>();
		tree.add(root);
		while (!Tasks.currIsCancelled()) {
			// n <- the newest node of tree with the lowest PRIORITY, among the goal
			// nodes and the nodes with a successor not in tree
			SmaNode n = null;
			for (SmaNode x : tree)
				if ((!x.isComplete() || x.goal) && (n == null || priority(x) < priority(n)
						|| priority(x) == priority(n) && x.time > n.time))
					n = x;
			// if there is no such n or PRIORITY(n) = infinity then return failure
			if (n == null || priority(n) == Double.POSITIVE_INFINITY)
				return Optional.empty();
			// if problem.IS-GOAL(n.STATE) then return n
			if (n.goal) {
				metrics.set(METRIC_PATH_COST, n.node.getPathCost());
				return Optional.of(n.node);
			}
			// if tree holds memory nodes then
			if (tree.size() >= memory) {
				// worst <- the oldest leaf of tree other than root and n with the
				// highest f
				SmaNode worst = null;
				for (SmaNode x : tree)
					if (x.children.isEmpty() && x != root && x != n
							&& (worst == null || x.f > worst.f || x.f == worst.f && x.time < worst.time))
						worst = x;
				// if there is no such worst then (tree is one path that fills the
				// memory)
				if (worst == null) {
					// n.f <- infinity; mark every successor of n as generated;
					// BACKUP(n.PARENT)
					n.f = Double.POSITIVE_INFINITY;
					n.pending.clear();
					n.forgottenActions.clear();
					n.forgottenFs.clear();
					backup(n.parent);
					continue;
				}
				// remove worst from tree
				tree.remove(worst);
				SmaNode parent = worst.parent;
				parent.children.remove(worst);
				// worst.PARENT.FORGOTTEN[worst.ACTION] <- worst.f
				parent.forgottenActions.add(worst.node.getAction());
				parent.forgottenFs.add(worst.f);
				// BACKUP(worst.PARENT)
				backup(parent);
			}
			// s <- NEXT-SUCCESSOR(n): a new one, else the forgotten one with the
			// lowest f
			A action;
			Double remembered = null;
			if (!n.pending.isEmpty()) {
				action = n.pending.remove(0);
			} else {
				int best = 0;
				for (int i = 1; i < n.forgottenFs.size(); i++)
					if (n.forgottenFs.get(i) < n.forgottenFs.get(best))
						best = i;
				action = n.forgottenActions.remove(best);
				remembered = n.forgottenFs.remove(best);
			}
			S state = p.getResult(n.node.getState(), action);
			double stepCost = p.getStepCosts(n.node.getState(), action, state);
			SmaNode s = make(nodeFactory.createNode(state, n.node, action, stepCost), n, n.f, remembered);
			// add s to tree as a child of n
			n.children.add(s);
			tree.add(s);
			// BACKUP(n)
			backup(n);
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

	private SmaNode make(Node<S, A> node, SmaNode parent, double parentF, Double remembered) {
		SmaNode result = new SmaNode(node, parent, clock++);
		result.pending.addAll(problem.getActions(node.getState()));
		result.goal = problem.testSolution(node);
		metrics.incrementInt(METRIC_NODES_GENERATED);
		double g = node.getPathCost();
		if (result.goal)
			// s.f <- max(n.f, g(s) + h(s))
			result.f = Math.max(parentF, g + h.applyAsDouble(node));
		else if (result.depth >= memory - 1 || result.pending.isEmpty())
			// it cannot lead to a solution that fits in memory
			result.f = Double.POSITIVE_INFINITY;
		else
			// s.f <- max(n.f, g(s) + h(s), the f remembered for s, if any)
			result.f = Math.max(Math.max(parentF, g + h.applyAsDouble(node)), remembered != null ? remembered : 0);
		return result;
	}

	// the f of the next successor node would generate
	private double priority(SmaNode n) {
		if (!n.pending.isEmpty() || n.goal)
			return n.f;
		double min = Double.POSITIVE_INFINITY;
		for (double f : n.forgottenFs)
			min = Math.min(min, f);
		return min;
	}

	// once all its successors are generated, a node is worth the best of them
	private void backup(SmaNode n) {
		while (n != null && n.pending.isEmpty()) {
			double f = Double.POSITIVE_INFINITY;
			for (SmaNode c : n.children)
				f = Math.min(f, c.f);
			for (double fc : n.forgottenFs)
				f = Math.min(f, fc);
			if (f == n.f)
				return;
			n.f = f;
			n = n.parent;
		}
	}

	private class SmaNode {
		final Node<S, A> node;
		final SmaNode parent;
		final long time;
		final int depth;
		// successors currently in memory
		final List<SmaNode> children = new ArrayList<>();
		// actions not tried yet
		final List<A> pending = new ArrayList<>();
		// backed-up f of the dropped successors, with their actions
		final List<A> forgottenActions = new ArrayList<>();
		final List<Double> forgottenFs = new ArrayList<>();
		double f;
		boolean goal;

		SmaNode(Node<S, A> node, SmaNode parent, long time) {
			this.node = node;
			this.parent = parent;
			this.time = time;
			depth = parent == null ? 0 : parent.depth + 1;
		}

		// all the successors of the node are in memory
		boolean isComplete() {
			return pending.isEmpty() && forgottenActions.isEmpty();
		}
	}
}

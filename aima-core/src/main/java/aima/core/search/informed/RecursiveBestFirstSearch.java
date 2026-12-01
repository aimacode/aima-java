package aima.core.search.informed;

import aima.core.search.framework.*;
import aima.core.search.framework.problem.Problem;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 3.26, page
 * 99.<br>
 * <br>
 * <p>
 * <pre>
 * function RECURSIVE-BEST-FIRST-SEARCH(problem) returns a solution, or failure
 *   return RBFS(problem, MAKE-NODE(problem.INITIAL-STATE), infinity)
 *
 * function RBFS(problem, node, f_limit) returns a solution, or failure and a new f-cost limit
 *   if problem.GOAL-TEST(node.STATE) then return SOLUTION(node)
 *   successors &lt;- []
 *   for each action in problem.ACTION(node.STATE) do
 *       add CHILD-NODE(problem, node, action) into successors
 *   if successors is empty then return failure, infinity
 *   for each s in successors do // update f with value from previous search, if any
 *     s.f &lt;- max(s.g + s.h, node.f)
 *   repeat
 *     best &lt;- the lowest f-value node in successors
 *     if best.f &gt; f_limit then return failure, best.f
 *     alternative &lt;- the second-lowest f-value among successors
 *     result, best.f &lt;- RBFS(problem, best, min(f_limit, alternative))
 *     if result != failure then return result
 * </pre>
 * <p>
 * Figure 3.26 The algorithm for recursive best-first search.
 * <p>
 * <br>
 * This version additionally provides an option to avoid loops. States on the
 * current path are stored in a hash set if the loop avoidance option is enabled.
 *
 * @author Ruediger Lunde
 * @author Ciaran O'Reilly
 * @author Mike Stampone
 */
public class RecursiveBestFirstSearch<S, A> implements SearchForActions<S, A>, Informed<S, A> {

    public static final String METRIC_NODES_EXPANDED = "nodesExpanded";
    public static final String METRIC_MAX_RECURSIVE_DEPTH = "maxRecursiveDepth";
    public static final String METRIC_PATH_COST = "pathCost";

    private static final Double INFINITY = Double.MAX_VALUE;

    private final EvaluationFunction<S, A> evalFn;
    private final boolean avoidLoops;
    private final NodeFactory<S, A> nodeFactory;

    // stores the states on the current path if avoidLoops is true.
    private final Set<S> explored = new HashSet<>();
    private Metrics metrics;

    public RecursiveBestFirstSearch(EvaluationFunction<S, A> evalFn) {
        this(evalFn, false);
    }

    /**
     * Constructor which allows to enable the loop avoidance strategy.
     */
    public RecursiveBestFirstSearch(EvaluationFunction<S, A> evalFn, boolean avoidLoops) {
        this(evalFn, avoidLoops, new NodeFactory<>());
    }

    public RecursiveBestFirstSearch(EvaluationFunction<S, A> evalFn, boolean avoidLoops,
                                    NodeFactory<S, A> nodeFactory) {
        this.evalFn = evalFn;
        this.avoidLoops = avoidLoops;
        this.nodeFactory = nodeFactory;
        nodeFactory.addNodeListener((node) -> metrics.incrementInt(METRIC_NODES_EXPANDED));
        metrics = new Metrics();
    }

    /**
     * Modifies the evaluation function.
     */
    @Override
    public void setHeuristicFunction(ToDoubleFunction<Node<S, A>> h) {
        evalFn.setHeuristicFunction(h);
    }

    // function RECURSIVE-BEST-FIRST-SEARCH(problem) returns a solution, or
    // failure
    @Override
    public Optional<List<A>> findActions(Problem<S, A> p) {
        explored.clear();
        clearMetrics();

        // RBFS(problem, MAKE-NODE(INITIAL-STATE[problem]), infinity)
        Node<S, A> n = nodeFactory.createNode(p.getInitialState());
        SearchResult<S, A> sr = rbfs(p, n, evalFn.applyAsDouble(n), INFINITY, 0);
        if (sr.hasSolution()) {
            Node<S, A> s = sr.getSolutionNode();
            metrics.set(METRIC_PATH_COST, s.getPathCost());
            return Optional.of(SearchUtils.getSequenceOfActions(s));
        }
        return Optional.empty();
    }

    /**
     * Returns all the search metrics.
     */
    @Override
    public Metrics getMetrics() {
        return metrics;
    }

    /**
     * Sets all metrics to zero.
     */
    private void clearMetrics() {
        metrics.set(METRIC_NODES_EXPANDED, 0);
        metrics.set(METRIC_MAX_RECURSIVE_DEPTH, 0);
        metrics.set(METRIC_PATH_COST, 0.0);
    }

    @Override
    public void addNodeListener(Consumer<Node<S, A>> listener) {
        nodeFactory.addNodeListener(listener);
    }

    @Override
    public boolean removeNodeListener(Consumer<Node<S, A>> listener) {
        return nodeFactory.removeNodeListener(listener);
    }

    //
    // PRIVATE METHODS
    //
    // function RBFS(problem, node, f_limit) returns a solution, or failure and
    // a new f-cost limit
    private SearchResult<S, A> rbfs(Problem<S, A> p, Node<S, A> node, double node_f, double fLimit, int recursiveDepth) {
        updateMetrics(recursiveDepth);

        // if problem.GOAL-TEST(node.STATE) then return SOLUTION(node)
        if (p.testSolution(node))
            return getResult(null, node, fLimit);

        // successors <- []
        // for each action in problem.ACTION(node.STATE) do
        // add CHILD-NODE(problem, node, action) into successors
        List<Node<S, A>> successors = expandNode(node, p);

        // if successors is empty then return failure, infinity
        if (successors.isEmpty())
            return getResult(node, null, INFINITY);

        double[] f = new double[successors.size()];
        // for each s in successors do
        // update f with value from previous search, if any
        int size = successors.size();
        for (int s = 0; s < size; s++) {
            // s.f <- max(s.g + s.h, node.f)
            f[s] = Math.max(evalFn.applyAsDouble(successors.get(s)), node_f);
        }

        // repeat
        while (true) {
            // best <- the lowest f-value node in successors
            int bestIndex = getBestFValueIndex(f);
            // if best.f > f_limit then return failure, best.f
            // (also when best.f is infinite: no successor leads to a goal, and
            // with f_limit = infinity the comparison alone would loop forever)
            if (f[bestIndex] > fLimit || f[bestIndex] == INFINITY) {
                return getResult(node, null, f[bestIndex]);
            }
            // if best.f > f_limit then return failure, best.f
            int altIndex = getNextBestFValueIndex(f, bestIndex);
            // result, best.f <- RBFS(problem, best, min(f_limit, alternative))
            SearchResult<S, A> sr = rbfs(p, successors.get(bestIndex), f[bestIndex], Math.min(fLimit, f[altIndex]),
                    recursiveDepth + 1);
            f[bestIndex] = sr.getFCostLimit();
            // if result != failure then return result
            if (sr.hasSolution()) {
                return getResult(node, sr.getSolutionNode(), sr.getFCostLimit());
            }
        }
    }

    // the lowest f-value node
    private int getBestFValueIndex(double[] f) {
        int lidx = 0;
        double lowestSoFar = INFINITY;

        for (int i = 0; i < f.length; i++) {
            if (f[i] < lowestSoFar) {
                lowestSoFar = f[i];
                lidx = i;
            }
        }

        return lidx;
    }

    // the second-lowest f-value
    private int getNextBestFValueIndex(double[] f, int bestIndex) {
        // Array may only contain 1 item (i.e. no alternative),
        // therefore default to bestIndex initially
        int lidx = bestIndex;
        double lowestSoFar = INFINITY;

        for (int i = 0; i < f.length; i++) {
            if (i != bestIndex && f[i] < lowestSoFar) {
                lowestSoFar = f[i];
                lidx = i;
            }
        }

        return lidx;
    }

    private List<Node<S, A>> expandNode(Node<S, A> node, Problem<S, A> problem) {
        List<Node<S, A>> result = nodeFactory.getSuccessors(node, problem);
        if (avoidLoops) {
            explored.add(node.getState());
            result = result.stream().filter(n -> !explored.contains(n.getState())).collect(Collectors.toList());
        }
        return result;
    }

    private SearchResult<S, A> getResult(Node<S, A> currNode, Node<S, A> solutionNode, double fCostLimit) {
        if (avoidLoops && currNode != null)
            explored.remove(currNode.getState());
        return new SearchResult<>(solutionNode, fCostLimit);
    }

    /**
     * Increases the maximum recursive depth if the specified depth is greater
     * than the current maximum.
     *
     * @param recursiveDepth the depth of the current path
     */
    private void updateMetrics(int recursiveDepth) {
        int maxRdepth = metrics.getInt(METRIC_MAX_RECURSIVE_DEPTH);
        if (recursiveDepth > maxRdepth) {
            metrics.set(METRIC_MAX_RECURSIVE_DEPTH, recursiveDepth);
        }
    }

    private static class SearchResult<S, A> {

        private Node<S, A> solNode;
        private final double fCostLimit;

        public SearchResult(Node<S, A> solutionNode, double fCostLimit) {
            this.solNode = solutionNode;
            this.fCostLimit = fCostLimit;
        }

        public boolean hasSolution() {
            return solNode != null;
        }

        public Node<S, A> getSolutionNode() {
            return solNode;
        }

        public Double getFCostLimit() {
            return fCostLimit;
        }
    }
}

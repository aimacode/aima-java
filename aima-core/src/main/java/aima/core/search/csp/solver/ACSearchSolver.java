package aima.core.search.csp.solver;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.Variable;
import aima.core.search.framework.problem.Problem;
import aima.core.search.framework.qsearch.TreeSearch;
import aima.core.search.uninformed.DepthFirstSearch;
import aima.core.util.datastructure.Pair;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.2.2.<br>
 * <br>
 * The search problem of arc consistency with domain splitting, after Poole and
 * Mackworth, Artificial Intelligence: Foundations of Computational Agents,
 * chapter 4, as in aima-python's csp.py (ACSearchSolver and
 * ac_search_solver). A state maps the variables to their domains, made
 * generalized arc consistent by {@link ACSolver}; its successors split the
 * first domain with more than one value in two halves, keeping each half which
 * stays consistent after GAC; a goal leaves a single value in each domain. An
 * action is the successor state itself. {@link #acSearchSolver(CSP)} solves
 * the problem by depth-first tree search.
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public class ACSearchSolver<VAR extends Variable, VAL>
        implements Problem<Map<VAR, Domain<VAL>>, Map<VAR, Domain<VAL>>> {

    private final CSP<VAR, VAL> csp;
    private final ACSolver<VAR, VAL> cons;
    private final Map<VAR, Domain<VAL>> initialState;

    public ACSearchSolver(CSP<VAR, VAL> csp) {
        this(csp, GacHeuristic.satUp());
    }

    /**
     * Creates the problem, whose initial state holds the domains of the CSP
     * made generalized arc consistent.
     *
     * @throws IllegalArgumentException if the CSP is inconsistent.
     */
    public ACSearchSolver(CSP<VAR, VAL> csp, GacHeuristic<VAR, VAL> heuristic) {
        this.csp = csp;
        cons = new ACSolver<>(heuristic);
        initialState = cons.gac(csp, null, null);
        if (initialState == null)
            throw new IllegalArgumentException("CSP is inconsistent");
    }

    /** Solves the CSP by depth-first tree search of the problem (ac_search_solver). */
    public static <VAR extends Variable, VAL> Optional<Assignment<VAR, VAL>> acSearchSolver(
            CSP<VAR, VAL> csp, GacHeuristic<VAR, VAL> heuristic) {
        ACSearchSolver<VAR, VAL> problem;
        try {
            problem = new ACSearchSolver<>(csp, heuristic);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        Optional<Map<VAR, Domain<VAL>>> solution = new DepthFirstSearch<>(
                new TreeSearch<Map<VAR, Domain<VAL>>, Map<VAR, Domain<VAL>>>()).findState(problem);
        return solution.map(domains -> {
            Assignment<VAR, VAL> result = new Assignment<>();
            for (VAR var : csp.getVariables())
                result.add(var, domains.get(var).get(0));
            return result;
        });
    }

    /** Solves the CSP by depth-first tree search of the problem, with the sat_up heuristic. */
    public static <VAR extends Variable, VAL> Optional<Assignment<VAR, VAL>> acSearchSolver(CSP<VAR, VAL> csp) {
        return acSearchSolver(csp, GacHeuristic.satUp());
    }

    /** Returns the successor states of the domains, obtained by splitting a domain and enforcing GAC. */
    public List<Map<VAR, Domain<VAL>>> successors(Map<VAR, Domain<VAL>> domains) {
        List<Map<VAR, Domain<VAL>>> result = new ArrayList<>();
        VAR splitVar = ACSolver.firstSplittable(csp, domains);
        if (splitVar != null) {
            Pair<Domain<VAL>, Domain<VAL>> halves = ACSolver.partitionDomain(domains.get(splitVar));
            List<Pair<VAR, Constraint<VAR, VAL>>> toDo = cons.newToDo(csp, splitVar, null);
            for (Domain<VAL> half : List.of(halves.getFirst(), halves.getSecond())) {
                Map<VAR, Domain<VAL>> newDomains = new LinkedHashMap<>(domains);
                newDomains.put(splitVar, half);
                Map<VAR, Domain<VAL>> consDomains = cons.gac(csp, newDomains, toDo);
                if (consDomains != null)
                    result.add(consDomains);
            }
        }
        return result;
    }

    @Override
    public Map<VAR, Domain<VAL>> getInitialState() {
        return initialState;
    }

    @Override
    public List<Map<VAR, Domain<VAL>>> getActions(Map<VAR, Domain<VAL>> state) {
        return successors(state);
    }

    @Override
    public Map<VAR, Domain<VAL>> getResult(Map<VAR, Domain<VAL>> state, Map<VAR, Domain<VAL>> action) {
        return action;
    }

    @Override
    public boolean testGoal(Map<VAR, Domain<VAL>> state) {
        return state.values().stream().allMatch(domain -> domain.size() == 1);
    }

    @Override
    public double getStepCosts(Map<VAR, Domain<VAL>> state, Map<VAR, Domain<VAL>> action,
                               Map<VAR, Domain<VAL>> stateDelta) {
        return 1;
    }
}

package aima.core.logic.planning.hierarchicalsearch;

import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.Linearize;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.State;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 11.8, page
 * 414 (4th Edition: Figure 11.11).<br>
 * <br>
 *
 * <pre>
 * function ANGELIC-SEARCH(problem, hierarchy, initialPlan) returns solution or fail
 *   frontier ← a FIFO queue with initialPlan as the only element
 *   loop do
 *     if EMPTY?(frontier) then return fail
 *     plan ← POP(frontier) // chooses the shallowest node in frontier
 *     if REACH<sup>+</sup>(problem.INITIAL-STATE, plan) intersects problem.GOAL then
 *       if plan is primitive then return plan // REACH<sup>+</sup> is exact for primitive plans
 *       guaranteed ← REACH<sup>-</sup>(problem.INITIAL-STATE, plan) ∩ problem.GOAL
 *       if guaranteed ≠ { } and MAKING-PROGRESS(plan, initialPlan) then
 *         finalState ← any element of guaranteed
 *         return DECOMPOSE(hierarchy, problem.INITIAL-STATE, plan, finalState)
 *       hla ← some HLA in plan
 *       prefix,suffix ← the action subsequences before and after hla in plan
 *       for each sequence in REFINEMENTS(hla, outcome, hierarchy) do
 *         frontier ← INSERT(APPEND(prefix, sequence, suffix), frontier)
 *
 * --------------------------------------------------------------------------------
 *
 * function DECOMPOSE(hierarchy, s<sub>0</sub>, plan, s<sub>f</sub>) returns a solution
 *   solution ← an empty plan
 *   while plan is not empty do
 *     action ← REMOVE-LAST(plan)
 *     s<sub>i</sub> ← a state in REACH<sup>-</sup>(s<sub>0</sub>, plan) such that s<sub>f</sub> ∈ REACH<sup>-</sup>(s<sub>i</sub>, action)
 *     problem ← a problem with INITIAL-STATE = s<sub>i</sub> and GOAL = s<sub>f</sub>
 *     solution ← APPEND(ANGELIC-SEARCH(problem, hierarchy, action), solution)
 *     s<sub>f</sub> ← s<sub>i</sub>
 *   return solution
 * </pre>
 * <p>
 * Figure 11.8 A hierarchical planning algorithm that uses angelic semantics to
 * identify and commit to high-level plans that work while avoiding high-level
 * plans that don't. The predicate MAKING-PROGRESS checks to make sure that we
 * aren't stuck in an infinite regression of refinements. At top level, call
 * ANGELIC-SEARCH with [Act] as the initialPlan.<br>
 * <br>
 * Note: the hierarchy is given by the refinements of each
 * {@link HighLevelAction}, as in {@link HierarchicalSearchAlgorithm}. The
 * reachable sets of an {@link AngelicHighLevelAction} come from its optimistic
 * and pessimistic descriptions, while those of a primitive action, and of an
 * HLA without angelic descriptions, are the single state given by its
 * precondition and effect. The HLA refined is the first one of the plan, so
 * that the prefix is primitive and its outcome is defined; a plan makes
 * progress when it is not the initial plan; DECOMPOSE fails if one of the
 * angelic searches it calls fails.
 *
 * @author Donato Meoli
 */
public class AngelicSearchAlgorithm {
    private final HierarchicalSearchAlgorithm hierarchicalSearch = new HierarchicalSearchAlgorithm();

    /**
     * function ANGELIC-SEARCH(problem, hierarchy, initialPlan) returns solution
     * or fail
     *
     * @param problem     the planning problem.
     * @param initialPlan the initial plan, e.g. [Act].
     * @return a primitive plan solving the problem, or null for failure.
     */
    public List<ActionSchema> angelicSearch(PlanningProblem problem, List<ActionSchema> initialPlan) {
        return angelicSearch(problem.getInitialState(), s -> s.satisfies(problem.getGoal()), initialPlan);
    }

    /**
     * function ANGELIC-SEARCH(problem, hierarchy, initialPlan) returns solution
     * or fail
     *
     * @param initial     the initial state of the problem.
     * @param isGoal      the goal test of the problem.
     * @param initialPlan the initial plan.
     * @return a primitive plan reaching a goal state from the initial state, or
     * null for failure.
     */
    public List<ActionSchema> angelicSearch(State initial, Predicate<State> isGoal, List<ActionSchema> initialPlan) {
        // frontier ← a FIFO queue with initialPlan as the only element
        Queue<List<ActionSchema>> frontier = new LinkedList<>();
        frontier.add(new ArrayList<>(initialPlan));
        // loop do
        while (true) {
            // if EMPTY?(frontier) then return fail
            if (frontier.isEmpty())
                return null;
            // plan ← POP(frontier) /* chooses the shallowest node in frontier */
            List<ActionSchema> plan = frontier.remove();
            // if REACH+(problem.INITIAL-STATE, plan) intersects problem.GOAL then
            if (reachOptimistic(initial, plan).stream().anyMatch(isGoal)) {
                // if plan is primitive then return plan /* REACH+ is exact for primitive plans */
                if (isPrimitive(plan))
                    return plan;
                // guaranteed ← REACH−(problem.INITIAL-STATE, plan) ∩ problem.GOAL
                List<State> guaranteed = reachPessimistic(initial, plan).stream().filter(isGoal)
                        .collect(Collectors.toList());
                // if guaranteed ≠ { } and MAKING-PROGRESS(plan, initialPlan) then
                if (!guaranteed.isEmpty() && makingProgress(plan, initialPlan)) {
                    // finalState ← any element of guaranteed
                    State finalState = guaranteed.get(0);
                    // return DECOMPOSE(hierarchy, problem.INITIAL-STATE, plan, finalState)
                    return decompose(initial, plan, finalState);
                }
                // hla ← some HLA in plan
                int i = 0;
                while (!(plan.get(i) instanceof HighLevelAction))
                    i++;
                ActionSchema hla = plan.get(i);
                // prefix,suffix ← the action subsequences before and after hla in plan
                List<ActionSchema> prefix = new ArrayList<>(plan.subList(0, i));
                List<ActionSchema> suffix = new ArrayList<>(plan.subList(i + 1, plan.size()));
                // outcome ← RESULT(problem.INITIAL-STATE, prefix), a failure
                // (and the plan is dropped) when the prefix cannot be executed
                if (!Linearize.isExecutable(initial, prefix))
                    continue;
                State outcome = initial.result(prefix);
                // for each sequence in REFINEMENTS(hla, outcome, hierarchy) do
                for (List<ActionSchema> sequence : hierarchicalSearch.refinements(hla, outcome)) {
                    // frontier ← INSERT(APPEND(prefix, sequence, suffix), frontier)
                    List<ActionSchema> refined = new ArrayList<>(prefix);
                    refined.addAll(sequence);
                    refined.addAll(suffix);
                    frontier.add(refined);
                }
            }
        }
    }

    /**
     * function DECOMPOSE(hierarchy, s<sub>0</sub>, plan, s<sub>f</sub>) returns
     * a solution
     *
     * @param s0   the initial state.
     * @param plan a plan whose pessimistic reachable set from s0 contains sf.
     * @param sf   the final state.
     * @return a primitive plan from s0 to sf, or null for failure.
     */
    public List<ActionSchema> decompose(State s0, List<ActionSchema> plan, State sf) {
        // solution ← an empty plan
        List<ActionSchema> solution = new ArrayList<>();
        List<ActionSchema> rest = new ArrayList<>(plan);
        // while plan is not empty do
        while (!rest.isEmpty()) {
            // action ← REMOVE-LAST(plan)
            ActionSchema action = rest.remove(rest.size() - 1);
            // si ← a state in REACH−(s0, plan) such that sf ∈ REACH−(si, action)
            State finalState = sf;
            Optional<State> si = reachPessimistic(s0, rest).stream()
                    .filter(s -> reach(s, action, false).contains(finalState)).findFirst();
            if (!si.isPresent())
                return null;
            // problem ← a problem with INITIAL-STATE = si and GOAL = sf
            // solution ← APPEND(ANGELIC-SEARCH(problem, hierarchy, action), solution)
            List<ActionSchema> actionSolution = angelicSearch(si.get(), s -> s.equals(finalState),
                    new ArrayList<>(Collections.singletonList(action)));
            if (actionSolution == null)
                return null;
            solution.addAll(0, actionSolution);
            // sf ← si
            sf = si.get();
        }
        return solution;
    }

    /**
     * @return REACH<sup>+</sup>(s, plan), the states which the plan can reach
     * from s under the optimistic descriptions of its HLAs.
     */
    public Set<State> reachOptimistic(State s, List<ActionSchema> plan) {
        return reach(s, plan, true);
    }

    /**
     * @return REACH<sup>-</sup>(s, plan), the states which the plan surely
     * reaches from s under the pessimistic descriptions of its HLAs.
     */
    public Set<State> reachPessimistic(State s, List<ActionSchema> plan) {
        return reach(s, plan, false);
    }

    /**
     * @return true if no action of the plan is an HLA.
     */
    public boolean isPrimitive(List<ActionSchema> plan) {
        return plan.stream().noneMatch(a -> a instanceof HighLevelAction);
    }

    /**
     * MAKING-PROGRESS(plan, initialPlan): prevents an infinite regression of
     * refinements, which happens when the plan whose pessimistic reachable set
     * intersects the goal is decomposed in the same circumstances.
     *
     * @return true if the plan is not the initial plan.
     */
    public boolean makingProgress(List<ActionSchema> plan, List<ActionSchema> initialPlan) {
        return !plan.equals(initialPlan);
    }

    // PRIVATE

    private Set<State> reach(State s, List<ActionSchema> plan, boolean optimistic) {
        Set<State> states = new LinkedHashSet<>(Collections.singletonList(s));
        for (ActionSchema action : plan) {
            Set<State> next = new LinkedHashSet<>();
            for (State state : states)
                next.addAll(reach(state, action, optimistic));
            states = next;
        }
        return states;
    }

    private Set<State> reach(State s, ActionSchema action, boolean optimistic) {
        List<ActionSchema> alternatives;
        if (action instanceof AngelicHighLevelAction) {
            AngelicHighLevelAction angelic = (AngelicHighLevelAction) action;
            alternatives = optimistic ? angelic.getOptimisticActions() : angelic.getPessimisticActions();
        } else {
            alternatives = Collections.singletonList(action);
        }
        Set<State> result = new LinkedHashSet<>();
        for (ActionSchema alternative : alternatives)
            if (s.isApplicable(alternative))
                result.add(s.result(alternative));
        return result;
    }
}

package aima.core.logic.planning.hierarchicalsearch;

import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.Linearize;
import aima.core.logic.planning.PlanningProblemFactory;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.State;

import java.util.*;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 11.5, page
 * 409.<br>
 * <br>
 *
 * <pre>
 * function HIERARCHICAL-SEARCH(problem, hierarchy) returns a solution, or failure
 *  frontier ← a FIFO queue with [Act] as the only element
 *  loop do
 *    if EMPTY?(frontier) then return failure
 *    plan ← POP(frontier) / chooses the shallowest plan in frontier /
 *    hla ← the first HLA in plan,or null if none
 *    prefix,suffix ← the action subsequences before and after hla in plan
 *    outcome ← RESULT(problem.INITIAL-STATE,prefix)
 *    if hla is null then / so plan is primitive and outcome is its result /
 *      if outcome satisfies problem.GOAL then return plan
 *    else for each sequence in REFINEMENTS(hla,outcome,hierarchy)do
 *      frontier ← INSERT(APPEND(prefix,sequence,suffix),frontier)
 * </pre>
 * <p>
 * Figure 9.3 A breadth-first implementation of hierarchical forward planning
 * search. The initial plan supplied to the algorithm is [Act]. The REFINEMENTS
 * function returns a set of action sequences, one for each refinement of the
 * HLA whose preconditions are satisfied by the specified state, outcome.
 *
 * @author Samagra Sharma
 * @author Donato Meoli
 */
public class HierarchicalSearchAlgorithm {

    /**
     * function HIERARCHICAL-SEARCH(problem, hierarchy) returns a solution, or failure
     *
     * @param problem The planning problem.
     * @return A list of actions representing the plan.
     */
    public List<ActionSchema> hierarchicalSearch(PlanningProblem problem) {
        return hierarchicalSearch(problem, new ArrayList<>(
                Collections.singletonList(PlanningProblemFactory.getHlaAct(problem))));
    }

    /**
     * function HIERARCHICAL-SEARCH(problem, hierarchy) returns a solution, or
     * failure, starting from the given plan instead of [Act].
     *
     * @param problem     The planning problem.
     * @param initialPlan The plan the frontier starts with, e.g. [Act] or an HLA
     *                    whose refinements make the hierarchy.
     * @return A list of actions representing the plan, or null for failure.
     */
    public List<ActionSchema> hierarchicalSearch(PlanningProblem problem, List<ActionSchema> initialPlan) {
        // frontier ← a FIFO queue with [Act] as the only element
        LinkedList<List<ActionSchema>> frontier = new LinkedList<>();
        frontier.add(new ArrayList<>(initialPlan));
        // loop do
        while (true) {
            // if EMPTY?(frontier) then return failure
            if (frontier.isEmpty())
                return null;
            // plan ← POP(frontier) /* chooses the shallowest plan in frontier */
            List<ActionSchema> plan = frontier.poll();
            // hla ← the first HLA in plan, or null if none
            int i = 0;
            ActionSchema hla;
            while (i < plan.size() && !(plan.get(i) instanceof HighLevelAction))
                i++;
            if (i < plan.size())
                hla = plan.get(i);
            else
                hla = null;
            // prefix,suffix ← the action subsequences before and after hla in plan
            List<ActionSchema> prefix = new ArrayList<>();
            List<ActionSchema> suffix = new ArrayList<>();
            for (int j = 0; j < i; j++) {
                prefix.add(plan.get(j));
            }
            for (int j = i + 1; j < plan.size(); j++) {
                suffix.add(plan.get(j));
            }
            // outcome ← RESULT(problem.INITIAL-STATE, prefix), a failure (and
            // the plan is dropped) when the prefix cannot be executed
            if (!Linearize.isExecutable(problem.getInitialState(), prefix))
                continue;
            State outcome = problem.getInitialState().result(prefix);
            // if hla is null then /* so plan is primitive and outcome is its result */
            if (hla == null) {
                // if outcome satisfies problem.GOAL then return plan
                if (outcome.satisfies(problem.getGoal()))
                    return plan;
            } else {
                // else for each sequence in REFINEMENTS(hla, outcome, hierarchy) do
                for (List<ActionSchema> sequence : refinements(hla, outcome)) {
                    // frontier ← INSERT(APPEND(prefix, sequence, suffix), frontier)
                    List<ActionSchema> list = new ArrayList<>();
                    list.addAll(prefix);
                    list.addAll(sequence);
                    list.addAll(suffix);
                    frontier.addLast(list);
                }
            }
        }
    }

    /**
     * The REFINEMENTS function returns a set of action sequences,
     * one for each refinement of the HLA whose preconditions are
     * satisfied by the specified state, outcome.
     *
     * @param hla     The hla to which the refinements are to be applied.
     * @param outcome The state in which the refinements are to be applied.
     * @return List of all refinements of the current hla in a given outcome state.
     */
    public List<List<ActionSchema>> refinements(ActionSchema hla, State outcome) {
        List<List<ActionSchema>> result = new ArrayList<>();
        for (List<ActionSchema> refinement : ((HighLevelAction) hla).getRefinements()) {
            if (refinement.size() > 0) {
                if (outcome.isApplicable(refinement.get(0)))
                    result.add(refinement);
            } else
                result.add(refinement);
        }
        return result;
    }
}

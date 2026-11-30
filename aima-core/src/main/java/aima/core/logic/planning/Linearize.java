package aima.core.logic.planning;

import aima.core.util.math.permute.PermutationGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): section 10.3.2,
 * page 383 (4th Edition: section 11.3).<br>
 * <br>
 * Turns the partially ordered solution of {@link GraphPlanAlgorithm}, a list of
 * steps whose actions are not mutex, into a total-order plan: the actions of
 * each step are put in the first order (among the permutations of the step) in
 * which they can be applied one after the other from the state reached by the
 * previous steps (the Linearize class of aima-python).
 *
 * @author Donato Meoli
 */
public class Linearize {
    private final PlanningProblem problem;

    public Linearize(PlanningProblem problem) {
        this.problem = problem;
    }

    /**
     * Finds a total-order solution of the problem with GraphPlan.
     *
     * @return the ground actions of the plan, or null for failure.
     */
    public List<ActionSchema> execute() {
        List<List<ActionSchema>> steps = new GraphPlanAlgorithm().graphPlan(problem);
        return steps == null ? null : linearize(problem.getInitialState(), steps);
    }

    /**
     * Orders the actions of each step of a partially ordered plan.
     *
     * @param state the state the plan starts from.
     * @param steps the steps of the plan.
     * @return the total-order plan, or null if the actions of some step cannot
     * be applied in any order.
     */
    public static List<ActionSchema> linearize(State state, List<List<ActionSchema>> steps) {
        List<ActionSchema> plan = new ArrayList<>();
        for (List<ActionSchema> step : steps) {
            List<ActionSchema> actions = step.stream().filter(a -> !a.isNoOp()).collect(Collectors.toList());
            List<ActionSchema> ordered = null;
            if (actions.isEmpty())
                ordered = actions;
            else {
                for (List<ActionSchema> permutation : PermutationGenerator.generatePermutations(actions, actions.size())) {
                    if (isExecutable(state, permutation)) {
                        ordered = permutation;
                        break;
                    }
                }
            }
            if (ordered == null)
                return null;
            state = state.result(ordered);
            plan.addAll(ordered);
        }
        return plan;
    }

    /**
     * @param state   the state the actions start from.
     * @param actions a sequence of actions.
     * @return true if the actions can be applied one after the other from the
     * state.
     */
    public static boolean isExecutable(State state, List<ActionSchema> actions) {
        for (ActionSchema action : actions) {
            if (!state.isApplicable(action))
                return false;
            state = state.result(action);
        }
        return true;
    }
}

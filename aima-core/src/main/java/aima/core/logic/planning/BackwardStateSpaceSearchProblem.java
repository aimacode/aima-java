package aima.core.logic.planning;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.search.framework.Node;
import aima.core.search.framework.problem.GeneralProblem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): page 380.<br>
 * <p>
 * In regression search we start at the goal and apply the actions backward until we find a
 * sequence of steps that reaches the initial state. It is called relevant-states search because we
 * only consider actions that are relevant to the goal (or current state).
 *
 * <p>
 * {@link #getHeuristicFunction()} gives the max-level heuristic of the relaxed
 * planning graph from the initial state, for A* search (the ignore delete lists
 * heuristic of aima-python's BackwardPlan). A search returns the actions from
 * the goal back to the initial state: {@link #toPlan(List)} reverses them into
 * the order of execution.
 *
 * @author Ruediger Lunde
 * @author Donato Meoli
 */
public class BackwardStateSpaceSearchProblem extends GeneralProblem<List<Literal>, ActionSchema> {
    protected PlanningProblem pProblem;
    protected List<ActionSchema> propositionalisedActions;

    public BackwardStateSpaceSearchProblem(PlanningProblem pProblem) {
        this.pProblem = pProblem;
        propositionalisedActions = pProblem.getPropositionalisedActions();

        initialState = pProblem.getGoal();
        actionsFn = this::actions;
        resultFn = this::result;
        goalTest = this::goalTest;
        stepCostFn = (s, a, sp) -> 1;
    }

    List<ActionSchema> actions(List<Literal> state) {
        List<ActionSchema> result = new ArrayList<>();
        for (ActionSchema action : propositionalisedActions) {
            boolean relevant = false;
            for (Literal literal : action.getEffect()) {
                if (state.contains(literal)) {
                    relevant = true; // effect unifies with one of the goal literals
                } else if (state.contains(literal.getComplementaryLiteral())) {
                    relevant = false; // effect contradicts state specification
                    break;
                }
            }
            if (relevant) {
                for (Literal literal : action.getPrecondition()) {
                    Literal cLit = literal.getComplementaryLiteral();
                    if (state.contains(cLit) && !action.getEffect().contains(cLit)) {
                        relevant = false; // unchanged precondition contradicts state specification
                        break;
                    }
                }
            }
            if (relevant)
                result.add(action);
        }
        return result;
    }

    List<Literal> result(List<Literal> state, ActionSchema action) {
        List<Literal> result = new ArrayList<>(state);
        result.removeAll(action.getEffect());
        for (Literal literal : action.getPrecondition()) {
            if (!result.contains(literal))
                result.add(literal);
        }
        result.sort(Comparator.comparing(Literal::toString));
        return result;
    }

    boolean goalTest(List<Literal> state) {
        List<Literal> initialState = pProblem.getInitialState().getFluents();
        for (Literal literal : state) {
            if (literal.isPositiveLiteral()
                    ? !initialState.contains(literal)
                    : initialState.contains(literal.getComplementaryLiteral()))
                return false;
        }
        return true;
    }

    /**
     * @return the max-level heuristic of the relaxed planning graph from the
     * initial state to the description of a node.
     */
    public ToDoubleFunction<Node<List<Literal>, ActionSchema>> getHeuristicFunction() {
        Map<Literal, Integer> levels = MaxLevelHeuristic.literalLevels(
                pProblem.getClosedWorldLiterals(pProblem.getInitialState()), pProblem.getReachableActions());
        return node -> MaxLevelHeuristic.maxLevel(levels, node.getState());
    }

    /**
     * Returns the plan of a solution found by a search.
     *
     * @param actions the actions returned by the search, from the goal back.
     * @return the ground actions of the plan, in the order of execution.
     */
    public static List<ActionSchema> toPlan(List<ActionSchema> actions) {
        List<ActionSchema> plan = new ArrayList<>(actions);
        Collections.reverse(plan);
        return plan;
    }
}

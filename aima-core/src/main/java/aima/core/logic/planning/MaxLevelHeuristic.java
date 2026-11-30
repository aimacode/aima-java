package aima.core.logic.planning;

import aima.core.logic.fol.kb.data.Literal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): section 10.3.1,
 * page 382 (4th Edition: section 11.3.1).<br>
 * <br>
 * The max-level heuristic of the planning graph: the level at which all the
 * literals of a goal first appear in the planning graph of the relaxed
 * problem, which ignores the delete lists and the mutex links (so the levels
 * only grow). The level of a literal is a lower bound on the number of steps
 * needed to achieve it, so the heuristic is admissible. aima-python computes the
 * ignore delete lists heuristic of ForwardPlan and BackwardPlan with the length
 * of the plan that GraphPlan finds for the relaxed problem; here the levels are
 * computed directly.
 *
 * @author Donato Meoli
 */
public class MaxLevelHeuristic {

    /**
     * Returns the level of the literals in the relaxed planning graph.
     *
     * @param literals the literals true at level 0 (under the closed-world
     *                 assumption, the negations of the absent atoms too).
     * @param actions  the ground actions.
     * @return the first level of each literal that appears in the graph.
     */
    public static Map<Literal, Integer> literalLevels(Collection<Literal> literals, List<ActionSchema> actions) {
        Map<Literal, Integer> levels = new HashMap<>();
        for (Literal literal : literals)
            levels.put(literal, 0);
        boolean[] applied = new boolean[actions.size()];
        int level = 0;
        boolean changed = true;
        while (changed) {
            changed = false;
            level++;
            List<Literal> added = new ArrayList<>();
            for (int i = 0; i < actions.size(); i++) {
                if (!applied[i] && levels.keySet().containsAll(actions.get(i).getPrecondition())) {
                    applied[i] = true;
                    added.addAll(actions.get(i).getEffect());
                }
            }
            for (Literal literal : added) {
                if (!levels.containsKey(literal)) {
                    levels.put(literal, level);
                    changed = true;
                }
            }
        }
        return levels;
    }

    /**
     * Returns the max-level heuristic of a goal.
     *
     * @param levels the levels of the literals, by {@link #literalLevels}.
     * @param goal   the conjunction of literals to achieve.
     * @return the greatest level of the literals of the goal, or infinity if
     * one of them never appears.
     */
    public static double maxLevel(Map<Literal, Integer> levels, Collection<Literal> goal) {
        int result = 0;
        for (Literal literal : goal) {
            Integer level = levels.get(literal);
            if (level == null)
                return Double.POSITIVE_INFINITY;
            result = Math.max(result, level);
        }
        return result;
    }
}

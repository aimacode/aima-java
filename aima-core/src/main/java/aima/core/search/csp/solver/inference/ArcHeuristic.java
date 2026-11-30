package aima.core.search.csp.solver.inference;

import aima.core.search.csp.CSP;
import aima.core.search.csp.Variable;

import java.util.List;

/**
 * An ordering heuristic for the queue of arcs (Xi, Xj) of the arc-consistency
 * algorithms AC-3, AC-3b and AC-4 (Artificial Intelligence A Modern Approach
 * (4th Edition): Section 6.2.2): given the second variable Xj of each queued
 * arc, it chooses the arc to pop next. The heuristics are those of
 * aima-python's csp.py, no_arc_heuristic and dom_j_up.
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public interface ArcHeuristic<VAR extends Variable, VAL> {

    /**
     * Returns the position in the queue of the arc to pop next; the queue is
     * given by the second variable Xj of each arc.
     */
    int select(CSP<VAR, VAL> csp, List<VAR> secondVariables);

    /**
     * Pops the arcs in the order in which they were queued (no_arc_heuristic).
     */
    static <VAR extends Variable, VAL> ArcHeuristic<VAR, VAL> noArcHeuristic() {
        return new ArcHeuristic<VAR, VAL>() {
            @Override
            public int select(CSP<VAR, VAL> csp, List<VAR> secondVariables) {
                return 0;
            }

            @Override
            public String toString() {
                return "no_arc_heuristic";
            }
        };
    }

    /**
     * Pops first the arcs whose second variable Xj has the smallest current
     * domain (dom_j_up); ties go to the arc queued first.
     */
    static <VAR extends Variable, VAL> ArcHeuristic<VAR, VAL> domJUp() {
        return new ArcHeuristic<VAR, VAL>() {
            @Override
            public int select(CSP<VAR, VAL> csp, List<VAR> secondVariables) {
                int result = 0;
                int minSize = Integer.MAX_VALUE;
                for (int i = 0; i < secondVariables.size(); i++) {
                    int size = csp.getDomain(secondVariables.get(i)).size();
                    if (size < minSize) {
                        minSize = size;
                        result = i;
                    }
                }
                return result;
            }

            @Override
            public String toString() {
                return "dom_j_up";
            }
        };
    }
}

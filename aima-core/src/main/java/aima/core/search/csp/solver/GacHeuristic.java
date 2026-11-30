package aima.core.search.csp.solver;

import aima.core.search.csp.Constraint;
import aima.core.search.csp.Variable;

/**
 * An ordering heuristic for the to-do set of (variable, constraint) pairs of
 * the generalized arc consistency of {@link ACSolver}: the pairs with the
 * lowest priority are popped first, and those with the same priority in the
 * order in which they were added. The heuristics are those of aima-python's
 * csp.py, no_heuristic and sat_up.
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public interface GacHeuristic<VAR extends Variable, VAL> {

    /** Returns the priority of the pair; lower priorities are popped first. */
    int priority(VAR var, Constraint<VAR, VAL> constraint);

    /** Pops the pairs in the order in which they were added (no_heuristic). */
    static <VAR extends Variable, VAL> GacHeuristic<VAR, VAL> noHeuristic() {
        return new GacHeuristic<VAR, VAL>() {
            @Override
            public int priority(VAR var, Constraint<VAR, VAL> constraint) {
                return 0;
            }

            @Override
            public String toString() {
                return "no_heuristic";
            }
        };
    }

    /** Pops first the pairs whose constraint has the smallest scope (sat_up). */
    static <VAR extends Variable, VAL> GacHeuristic<VAR, VAL> satUp() {
        return new GacHeuristic<VAR, VAL>() {
            @Override
            public int priority(VAR var, Constraint<VAR, VAL> constraint) {
                return constraint.getScope().size();
            }

            @Override
            public String toString() {
                return "sat_up";
            }
        };
    }
}

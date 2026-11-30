package aima.core.search.csp.solver.inference;

import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Variable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A queue of arcs (Xi, Xj, C), one for each binary constraint C between Xi and
 * Xj, without duplicates, whose pop order is given by an {@link ArcHeuristic};
 * it is shared by AC-3b and AC-4. Constraints which are not binary are ignored.
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public class ArcQueue<VAR extends Variable, VAL> {

    /**
     * An arc (Xi, Xj) of the binary constraint C; two arcs are equal if they
     * have the same variables and the same constraint object.
     */
    public static class Arc<VAR extends Variable, VAL> {
        private final VAR xi;
        private final VAR xj;
        private final Constraint<VAR, VAL> constraint;

        public Arc(VAR xi, VAR xj, Constraint<VAR, VAL> constraint) {
            this.xi = xi;
            this.xj = xj;
            this.constraint = constraint;
        }

        public VAR getXi() {
            return xi;
        }

        public VAR getXj() {
            return xj;
        }

        public Constraint<VAR, VAL> getConstraint() {
            return constraint;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof Arc))
                return false;
            Arc<?, ?> other = (Arc<?, ?>) obj;
            return xi.equals(other.xi) && xj.equals(other.xj) && constraint == other.constraint;
        }

        @Override
        public int hashCode() {
            return Objects.hash(xi, xj, System.identityHashCode(constraint));
        }

        @Override
        public String toString() {
            return "(" + xi + ", " + xj + ")";
        }
    }

    private final List<Arc<VAR, VAL>> arcs = new ArrayList<>();
    private final List<VAR> secondVariables = new ArrayList<>();
    private final Set<Arc<VAR, VAL>> elements = new HashSet<>();
    private final ArcHeuristic<VAR, VAL> heuristic;

    public ArcQueue(ArcHeuristic<VAR, VAL> heuristic) {
        this.heuristic = heuristic;
    }

    /**
     * Queues all the arcs of the binary constraints of the CSP, in both
     * directions.
     */
    public void addAll(CSP<VAR, VAL> csp) {
        for (Constraint<VAR, VAL> constraint : csp.getConstraints()) {
            List<VAR> scope = constraint.getScope();
            if (scope.size() == 2) {
                add(scope.get(0), scope.get(1), constraint);
                add(scope.get(1), scope.get(0), constraint);
            }
        }
    }

    /**
     * Queues the arcs (Xk, Xi, C) of all the binary constraints C of Xi but the
     * excluded one, which may be null.
     */
    public void addArcsInto(CSP<VAR, VAL> csp, VAR xi, Constraint<VAR, VAL> excluded) {
        for (Constraint<VAR, VAL> constraint : csp.getConstraints(xi)) {
            VAR xk = csp.getNeighbor(xi, constraint);
            if (xk != null && constraint != excluded)
                add(xk, xi, constraint);
        }
    }

    public void add(VAR xi, VAR xj, Constraint<VAR, VAL> constraint) {
        Arc<VAR, VAL> arc = new Arc<>(xi, xj, constraint);
        if (elements.add(arc)) {
            arcs.add(arc);
            secondVariables.add(xj);
        }
    }

    public boolean contains(VAR xi, VAR xj, Constraint<VAR, VAL> constraint) {
        return elements.contains(new Arc<>(xi, xj, constraint));
    }

    public boolean remove(VAR xi, VAR xj, Constraint<VAR, VAL> constraint) {
        Arc<VAR, VAL> arc = new Arc<>(xi, xj, constraint);
        if (elements.remove(arc)) {
            int index = arcs.indexOf(arc);
            arcs.remove(index);
            secondVariables.remove(index);
            return true;
        }
        return false;
    }

    /** Removes and returns the arc chosen by the heuristic. */
    public Arc<VAR, VAL> pop(CSP<VAR, VAL> csp) {
        int index = heuristic.select(csp, secondVariables);
        Arc<VAR, VAL> result = arcs.remove(index);
        secondVariables.remove(index);
        elements.remove(result);
        return result;
    }

    public boolean isEmpty() {
        return arcs.isEmpty();
    }

    public int size() {
        return arcs.size();
    }
}

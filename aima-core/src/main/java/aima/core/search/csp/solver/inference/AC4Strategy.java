package aima.core.search.csp.solver.inference;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.Variable;
import aima.core.util.datastructure.Pair;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.2.2.<br>
 * <br>
 * AC-4, the arc-consistency algorithm of Mohr and Henderson, "Arc and Path
 * Consistency Revisited" (1986), as in aima-python's csp.py.<br>
 * <br>
 * AC-4 first counts, for each arc (Xi, Xj) and value x of Di, the values of Dj
 * which support x, recording for each value y of Dj the pairs (Xi, x) it
 * supports, and deletes the values without support; then it propagates each
 * deletion of a value y by decrementing the counters of the pairs y supported,
 * deleting in turn those whose counter drops to zero. The arcs, one for each
 * binary constraint and direction (constraints which are not binary are
 * ignored), are popped as the {@link ArcHeuristic} says, by default dom_j_up.
 * The strategy can be used as inference of the backtracking search (MAC,
 * maintaining arc consistency).
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public class AC4Strategy<VAR extends Variable, VAL> implements InferenceStrategy<VAR, VAL> {

    private final ArcHeuristic<VAR, VAL> heuristic;
    private int checks;

    public AC4Strategy() {
        this(ArcHeuristic.domJUp());
    }

    public AC4Strategy(ArcHeuristic<VAR, VAL> heuristic) {
        this.heuristic = heuristic;
    }

    /** Returns the number of consistency checks performed since the creation of this strategy. */
    public int getChecks() {
        return checks;
    }

    /** Makes the CSP arc-consistent. */
    @Override
    public InferenceLog<VAR, VAL> apply(CSP<VAR, VAL> csp) {
        DomainLog<VAR, VAL> log = new DomainLog<>();
        reduceDomains(csp, log);
        return log.compactify();
    }

    /**
     * Reduces the domain of var to its value in the assignment and makes the
     * CSP arc-consistent again (the support counters are rebuilt for all the
     * arcs).
     */
    @Override
    public InferenceLog<VAR, VAL> apply(CSP<VAR, VAL> csp, Assignment<VAR, VAL> assignment, VAR var) {
        Domain<VAL> domain = csp.getDomain(var);
        VAL value = assignment.getValue(var);
        DomainLog<VAR, VAL> log = new DomainLog<>();
        if (domain.size() > 1) {
            log.storeDomainFor(var, domain);
            csp.setDomain(var, new Domain<>(value));
            reduceDomains(csp, log);
        }
        return log.compactify();
    }

    private void reduceDomains(CSP<VAR, VAL> csp, DomainLog<VAR, VAL> log) {
        ArcQueue<VAR, VAL> queue = new ArcQueue<>(heuristic);
        queue.addAll(csp);
        // the number of values of Dj which support Xi = x, for each arc (Xi, Xj, C)
        Map<Support, Integer> supportCounter = new HashMap<>();
        // the pairs (Xi = x, C) supported by Xj = y, for each (Xj, y)
        Map<Pair<VAR, VAL>, List<Support>> supported = new HashMap<>();
        List<Pair<VAR, VAL>> unsupported = new ArrayList<>();
        // construction and initialization of the support sets
        while (!queue.isEmpty()) {
            ArcQueue.Arc<VAR, VAL> arc = queue.pop(csp);
            VAR xi = arc.getXi();
            VAR xj = arc.getXj();
            Constraint<VAR, VAL> constraint = arc.getConstraint();
            Domain<VAL> di = csp.getDomain(xi);
            List<VAL> newValues = new ArrayList<>();
            for (VAL x : di) {
                Support support = new Support(xi, x, constraint);
                int count = 0;
                for (VAL y : csp.getDomain(xj)) {
                    if (check(constraint, xi, x, xj, y)) {
                        count++;
                        supported.computeIfAbsent(new Pair<>(xj, y), k -> new ArrayList<>()).add(support);
                    }
                }
                supportCounter.put(support, count);
                if (count == 0)
                    unsupported.add(new Pair<>(xi, x));
                else
                    newValues.add(x);
            }
            if (newValues.size() < di.size()) {
                log.storeDomainFor(xi, di);
                csp.setDomain(xi, new Domain<>(newValues));
                if (newValues.isEmpty()) {
                    log.setEmptyDomainFound(true);
                    return;
                }
            }
        }
        // propagation of the removed values
        while (!unsupported.isEmpty()) {
            Pair<VAR, VAL> removed = unsupported.remove(unsupported.size() - 1);
            for (Support support : supported.getOrDefault(removed, Collections.emptyList())) {
                if (csp.getDomain(support.var).contains(support.value)) {
                    int count = supportCounter.getOrDefault(support, 0) - 1;
                    supportCounter.put(support, count);
                    if (count == 0) {
                        log.storeDomainFor(support.var, csp.getDomain(support.var));
                        csp.removeValueFromDomain(support.var, support.value);
                        unsupported.add(new Pair<>(support.var, support.value));
                        if (csp.getDomain(support.var).isEmpty()) {
                            log.setEmptyDomainFound(true);
                            return;
                        }
                    }
                }
            }
        }
    }

    private boolean check(Constraint<VAR, VAL> constraint, VAR xi, VAL vi, VAR xj, VAL vj) {
        checks++;
        Assignment<VAR, VAL> assignment = new Assignment<>();
        assignment.add(xi, vi);
        assignment.add(xj, vj);
        return constraint.isSatisfiedWith(assignment);
    }

    /** The value x of Xi with respect to the constraint C. */
    private class Support {
        private final VAR var;
        private final VAL value;
        private final Constraint<VAR, VAL> constraint;

        Support(VAR var, VAL value, Constraint<VAR, VAL> constraint) {
            this.var = var;
            this.value = value;
            this.constraint = constraint;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof AC4Strategy.Support))
                return false;
            @SuppressWarnings("unchecked")
            Support other = (Support) obj;
            return var.equals(other.var) && value.equals(other.value) && constraint == other.constraint;
        }

        @Override
        public int hashCode() {
            return 31 * (31 * var.hashCode() + value.hashCode()) + System.identityHashCode(constraint);
        }
    }
}

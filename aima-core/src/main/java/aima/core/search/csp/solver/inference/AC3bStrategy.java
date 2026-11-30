package aima.core.search.csp.solver.inference;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.Variable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.2.2.<br>
 * <br>
 * AC-3b, an improvement of AC-3 (Figure 6.3) by double-support checks, as in
 * aima-python's csp.py (after Lecoutre et al., "Exploiting multidirectionality
 * in coarse-grained arc consistency algorithms", 2003).<br>
 * <br>
 * When the arc (Xi, Xj) is revised, the values of Dj which support some value
 * of Di are recorded; if the reverse arc (Xj, Xi) is also in the queue, it is
 * removed from it and revised at once, checking only the values of Dj not yet
 * known to be supported. A check (x, y) where neither x nor y is known to be
 * supported is a double-support check, and such checks are tried first. The
 * queue holds one arc for each binary constraint and direction (constraints
 * which are not binary are ignored), popped as the {@link ArcHeuristic} says,
 * by default dom_j_up. The strategy can be used as inference of the
 * backtracking search (MAC, maintaining arc consistency).
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public class AC3bStrategy<VAR extends Variable, VAL> implements InferenceStrategy<VAR, VAL> {

    private final ArcHeuristic<VAR, VAL> heuristic;
    private int checks;

    public AC3bStrategy() {
        this(ArcHeuristic.domJUp());
    }

    public AC3bStrategy(ArcHeuristic<VAR, VAL> heuristic) {
        this.heuristic = heuristic;
    }

    /** Returns the number of consistency checks performed since the creation of this strategy. */
    public int getChecks() {
        return checks;
    }

    /** Makes the CSP arc-consistent, starting from all its arcs. */
    @Override
    public InferenceLog<VAR, VAL> apply(CSP<VAR, VAL> csp) {
        ArcQueue<VAR, VAL> queue = new ArcQueue<>(heuristic);
        queue.addAll(csp);
        DomainLog<VAR, VAL> log = new DomainLog<>();
        reduceDomains(queue, csp, log);
        return log.compactify();
    }

    /**
     * Reduces the domain of var to its value in the assignment and
     * reestablishes arc consistency from the arcs (X, var).
     */
    @Override
    public InferenceLog<VAR, VAL> apply(CSP<VAR, VAL> csp, Assignment<VAR, VAL> assignment, VAR var) {
        Domain<VAL> domain = csp.getDomain(var);
        VAL value = assignment.getValue(var);
        DomainLog<VAR, VAL> log = new DomainLog<>();
        if (domain.size() > 1) {
            log.storeDomainFor(var, domain);
            csp.setDomain(var, new Domain<>(value));
            ArcQueue<VAR, VAL> queue = new ArcQueue<>(heuristic);
            queue.addArcsInto(csp, var, null);
            reduceDomains(queue, csp, log);
        }
        return log.compactify();
    }

    private void reduceDomains(ArcQueue<VAR, VAL> queue, CSP<VAR, VAL> csp, DomainLog<VAR, VAL> log) {
        while (!queue.isEmpty()) {
            ArcQueue.Arc<VAR, VAL> arc = queue.pop(csp);
            VAR xi = arc.getXi();
            VAR xj = arc.getXj();
            Constraint<VAR, VAL> constraint = arc.getConstraint();
            // siP: the values of Di supported by Xj; sjP: the values of Dj known
            // to be supported by Xi; sjU: the other values of Dj
            Set<VAL> siP = new LinkedHashSet<>();
            Set<VAL> sjP = new LinkedHashSet<>();
            List<VAL> sjU = partition(csp, xi, xj, constraint, siP, sjP);
            if (siP.isEmpty()) {
                log.storeDomainFor(xi, csp.getDomain(xi));
                csp.setDomain(xi, new Domain<>(new ArrayList<>()));
                log.setEmptyDomainFound(true);
                return;
            }
            if (restrict(csp, xi, siP, log))
                queue.addArcsInto(csp, xi, constraint);
            if (queue.remove(xj, xi, constraint)) {
                // the values of Dj supported by Xi are those of sjP and those
                // of sjU which are supported by some value of siP
                for (VAL vj : sjU) {
                    for (VAL vi : siP) {
                        if (check(constraint, xj, vj, xi, vi)) {
                            sjP.add(vj);
                            break;
                        }
                    }
                }
                if (restrict(csp, xj, sjP, log))
                    queue.addArcsInto(csp, xj, constraint);
            }
        }
    }

    /**
     * Computes the double-support partition of the domains of Xi and Xj: fills
     * siP and sjP and returns sjU.
     */
    private List<VAL> partition(CSP<VAR, VAL> csp, VAR xi, VAR xj, Constraint<VAR, VAL> constraint,
                                Set<VAL> siP, Set<VAL> sjP) {
        List<VAL> dj = csp.getDomain(xj).asList();
        for (VAL vi : csp.getDomain(xi)) {
            boolean supported = false;
            // double-support checks first, with the values of Dj not yet
            // known to be supported...
            for (VAL vj : dj) {
                if (!sjP.contains(vj) && check(constraint, xi, vi, xj, vj)) {
                    supported = true;
                    siP.add(vi);
                    sjP.add(vj);
                    break;
                }
            }
            // ... and only then single-support checks with the others
            if (!supported) {
                for (VAL vj : sjP) {
                    if (check(constraint, xi, vi, xj, vj)) {
                        siP.add(vi);
                        break;
                    }
                }
            }
        }
        List<VAL> sjU = new ArrayList<>();
        for (VAL vj : dj)
            if (!sjP.contains(vj))
                sjU.add(vj);
        return sjU;
    }

    /** Restricts the domain of var to the given values, and tells whether it shrank. */
    private boolean restrict(CSP<VAR, VAL> csp, VAR var, Set<VAL> values, DomainLog<VAR, VAL> log) {
        Domain<VAL> domain = csp.getDomain(var);
        List<VAL> newValues = new ArrayList<>();
        for (VAL v : domain)
            if (values.contains(v))
                newValues.add(v);
        if (newValues.size() < domain.size()) {
            log.storeDomainFor(var, domain);
            csp.setDomain(var, new Domain<>(newValues));
            return true;
        }
        return false;
    }

    private boolean check(Constraint<VAR, VAL> constraint, VAR xi, VAL vi, VAR xj, VAL vj) {
        checks++;
        Assignment<VAR, VAL> assignment = new Assignment<>();
        assignment.add(xi, vi);
        assignment.add(xj, vj);
        return constraint.isSatisfiedWith(assignment);
    }
}

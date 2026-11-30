package aima.core.search.csp.solver;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.Variable;
import aima.core.util.datastructure.Pair;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.2.2.<br>
 * <br>
 * Solves a CSP with generalized arc consistency (GAC) and domain splitting,
 * after Poole and Mackworth, Artificial Intelligence: Foundations of
 * Computational Agents, chapter 4, as in aima-python's csp.py (ACSolver and
 * ac_solver).<br>
 * <br>
 * A variable X is generalized arc consistent with an n-ary constraint if every
 * value of its domain is part of some tuple of values of the other variables
 * of the constraint which satisfies it. GAC keeps a to-do set of (variable,
 * constraint) pairs, popped as the {@link GacHeuristic} says (by default
 * sat_up); when the domain of X shrinks, the pairs (Z, C') of the other
 * constraints C' of X are added again. The domains are not those of the CSP,
 * which is left untouched, but maps from the variables to their domains. If
 * GAC leaves some domain with more than one value, the first such domain is
 * split in two halves and each half is solved in turn.
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public class ACSolver<VAR extends Variable, VAL> extends CspSolver<VAR, VAL> {

    private final GacHeuristic<VAR, VAL> heuristic;
    private int checks;

    public ACSolver() {
        this(GacHeuristic.satUp());
    }

    public ACSolver(GacHeuristic<VAR, VAL> heuristic) {
        this.heuristic = heuristic;
    }

    public GacHeuristic<VAR, VAL> getHeuristic() {
        return heuristic;
    }

    /** Returns the number of consistency checks performed since the creation of this solver. */
    public int getChecks() {
        return checks;
    }

    /** Solves the CSP by GAC and domain splitting (ac_solver). */
    @Override
    public Optional<Assignment<VAR, VAL>> solve(CSP<VAR, VAL> csp) {
        return Optional.ofNullable(domainSplitting(csp, null, null));
    }

    /**
     * Solves the CSP by GAC and domain splitting, with the variables of the start assignment fixed to
     * their values (the domains of the given CSP are not changed).
     */
    @Override
    public Optional<Assignment<VAR, VAL>> solve(CSP<VAR, VAL> csp, Assignment<VAR, VAL> startAssignment) {
        CSP<VAR, VAL> fixed = csp.copyDomains();
        for (VAR var : startAssignment.getVariables())
            fixed.setDomain(var, new Domain<>(Collections.singletonList(startAssignment.getValue(var))));
        return solve(fixed);
    }

    /** Returns the map from the variables of the CSP to their current domains. */
    public static <VAR extends Variable, VAL> Map<VAR, Domain<VAL>> getDomains(CSP<VAR, VAL> csp) {
        Map<VAR, Domain<VAL>> result = new LinkedHashMap<>();
        for (VAR var : csp.getVariables())
            result.put(var, csp.getDomain(var));
        return result;
    }

    /**
     * Makes the domains generalized arc consistent.
     *
     * @param origDomains the domains, which are not changed (null for those of the CSP).
     * @param toDo        the (variable, constraint) pairs to check (null for all).
     * @return the reduced domains, or null if some domain became empty.
     */
    public Map<VAR, Domain<VAL>> gac(CSP<VAR, VAL> csp, Map<VAR, Domain<VAL>> origDomains,
                                     Collection<Pair<VAR, Constraint<VAR, VAL>>> toDo) {
        Map<VAR, Domain<VAL>> domains = new LinkedHashMap<>(origDomains != null ? origDomains : getDomains(csp));
        ToDo queue = new ToDo();
        if (toDo == null) {
            for (Constraint<VAR, VAL> constraint : csp.getConstraints())
                for (VAR var : constraint.getScope())
                    queue.add(new Pair<>(var, constraint));
        } else {
            toDo.forEach(queue::add);
        }
        while (!queue.isEmpty()) {
            Pair<VAR, Constraint<VAR, VAL>> pair = queue.pop();
            VAR xi = pair.getFirst();
            Constraint<VAR, VAL> constraint = pair.getSecond();
            List<VAR> otherVars = new ArrayList<>();
            for (VAR v : constraint.getScope())
                if (!v.equals(xi))
                    otherVars.add(v);
            Domain<VAL> domain = domains.get(xi);
            List<VAL> newValues = new ArrayList<>();
            for (VAL val : domain) {
                Assignment<VAR, VAL> env = new Assignment<>();
                env.add(xi, val);
                if (anyHolds(domains, constraint, env, otherVars, 0))
                    newValues.add(val);
            }
            if (newValues.size() < domain.size()) {
                domains.put(xi, new Domain<>(newValues));
                if (newValues.isEmpty())
                    return null;
                newToDo(csp, xi, constraint).forEach(queue::add);
            }
        }
        return domains;
    }

    /**
     * Returns the pairs (Z, C') to be checked again after the domain of var has
     * been reduced by the constraint (which may be null), i.e., those of the
     * other variables Z of the other constraints C' of var.
     */
    public List<Pair<VAR, Constraint<VAR, VAL>>> newToDo(CSP<VAR, VAL> csp, VAR var,
                                                       Constraint<VAR, VAL> constraint) {
        Set<Pair<VAR, Constraint<VAR, VAL>>> result = new LinkedHashSet<>();
        for (Constraint<VAR, VAL> nconst : csp.getConstraints(var))
            if (nconst != constraint)
                for (VAR nvar : nconst.getScope())
                    if (!nvar.equals(var))
                        result.add(new Pair<>(nvar, nconst));
        return new ArrayList<>(result);
    }

    /**
     * Returns true if the constraint holds for an assignment which extends env
     * with values of the domains of otherVars[ind..]; env is changed.
     */
    private boolean anyHolds(Map<VAR, Domain<VAL>> domains, Constraint<VAR, VAL> constraint,
                             Assignment<VAR, VAL> env, List<VAR> otherVars, int ind) {
        if (ind == otherVars.size()) {
            checks++;
            return constraint.isSatisfiedWith(env);
        }
        VAR var = otherVars.get(ind);
        for (VAL val : domains.get(var)) {
            env.add(var, val);
            if (anyHolds(domains, constraint, env, otherVars, ind + 1))
                return true;
        }
        env.remove(var);
        return false;
    }

    /**
     * Returns a solution of the CSP whose variables have the given domains (null
     * for those of the CSP), after checking again the given pairs (null for
     * all), or null if there is none.
     */
    public Assignment<VAR, VAL> domainSplitting(CSP<VAR, VAL> csp, Map<VAR, Domain<VAL>> domains,
                                                Collection<Pair<VAR, Constraint<VAR, VAL>>> toDo) {
        Map<VAR, Domain<VAL>> newDomains = gac(csp, domains, toDo);
        if (newDomains == null)
            return null;
        VAR splitVar = firstSplittable(csp, newDomains);
        if (splitVar == null) {
            Assignment<VAR, VAL> result = new Assignment<>();
            for (VAR var : csp.getVariables())
                result.add(var, newDomains.get(var).get(0));
            return result;
        }
        Pair<Domain<VAL>, Domain<VAL>> halves = partitionDomain(newDomains.get(splitVar));
        List<Pair<VAR, Constraint<VAR, VAL>>> splitToDo = newToDo(csp, splitVar, null);
        for (Domain<VAL> half : List.of(halves.getFirst(), halves.getSecond())) {
            Map<VAR, Domain<VAL>> newDoms = new LinkedHashMap<>(newDomains);
            newDoms.put(splitVar, half);
            Assignment<VAR, VAL> solution = domainSplitting(csp, newDoms, splitToDo);
            if (solution != null)
                return solution;
        }
        return null;
    }

    /** Returns the first variable of the CSP with more than one value in its domain, or null. */
    static <VAR extends Variable, VAL> VAR firstSplittable(CSP<VAR, VAL> csp, Map<VAR, Domain<VAL>> domains) {
        for (VAR var : csp.getVariables())
            if (domains.get(var).size() > 1)
                return var;
        return null;
    }

    /** Splits the domain into its first half and the rest (partition_domain). */
    public static <VAL> Pair<Domain<VAL>, Domain<VAL>> partitionDomain(Domain<VAL> domain) {
        List<VAL> values = domain.asList();
        int split = values.size() / 2;
        return new Pair<>(new Domain<>(new ArrayList<>(values.subList(0, split))),
                new Domain<>(new ArrayList<>(values.subList(split, values.size()))));
    }

    /** The to-do set, whose pairs are popped by priority and then in FIFO order. */
    private class ToDo {
        private final TreeMap<Integer, ArrayDeque<Pair<VAR, Constraint<VAR, VAL>>>> buckets = new TreeMap<>();
        private final Set<Pair<VAR, Constraint<VAR, VAL>>> elements = new HashSet<>();

        void add(Pair<VAR, Constraint<VAR, VAL>> pair) {
            if (elements.add(pair))
                buckets.computeIfAbsent(heuristic.priority(pair.getFirst(), pair.getSecond()),
                        k -> new ArrayDeque<>()).add(pair);
        }

        Pair<VAR, Constraint<VAR, VAL>> pop() {
            Map.Entry<Integer, ArrayDeque<Pair<VAR, Constraint<VAR, VAL>>>> entry = buckets.firstEntry();
            Pair<VAR, Constraint<VAR, VAL>> result = entry.getValue().poll();
            if (entry.getValue().isEmpty())
                buckets.remove(entry.getKey());
            elements.remove(result);
            return result;
        }

        boolean isEmpty() {
            return elements.isEmpty();
        }
    }
}

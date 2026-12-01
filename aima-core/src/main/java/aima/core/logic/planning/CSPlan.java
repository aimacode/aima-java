package aima.core.logic.planning;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryCSP;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;
import aima.core.search.csp.solver.ACSearchSolver;
import aima.core.search.csp.solver.GacHeuristic;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): section 10.4.3,
 * page 390 (4th Edition: section 11.2.4).<br>
 * <br>
 * Planning as a constraint satisfaction problem (CSPlan in aima-python). For a
 * plan of T actions, the CSP has a variable action_t for each step t from 0 to
 * T - 1, whose values are (the indices of) the ground actions, and a variable
 * F_t with values 0 and 1 for each fluent F and step t from 0 to T. Unary
 * constraints fix the fluents at step 0 to the initial state (closed world) and
 * those of the goal at step T; for each ground action A, the precondition
 * constraints say that action_t = A implies the preconditions of A at step t,
 * the effect constraints that it implies its effects at step t + 1, and the
 * frame constraints that F_t = F_t+1 unless action_t is one of the actions
 * which have F or its negation among their effects. The CSP is built and solved
 * for T = 1, 2, ... up to the given solution length, and the first solution
 * gives the plan.<br>
 * <br>
 * The predicates which appear in no effect are static: the ground actions whose
 * static preconditions do not hold in the initial state are dropped, as
 * aima-python does with the domain of the actions, and the static literals are
 * left out of the CSP.
 *
 * @author Donato Meoli
 */
public class CSPlan {

    /**
     * Solves the CSPs with arc consistency and domain splitting by search
     * (ac_search_solver with the sat_up heuristic).
     *
     * @param problem        the planning problem.
     * @param solutionLength the greatest number of actions of the plan.
     * @return the shortest plan found, or null if there is none.
     */
    public static List<ActionSchema> csPlan(PlanningProblem problem, int solutionLength) {
        return csPlan(problem, solutionLength,
                csp -> ACSearchSolver.acSearchSolver(csp, GacHeuristic.satUp()));
    }

    /**
     * Returns a plan of at most solutionLength actions, the shortest one found
     * by the CSP solver, or null if there is none.
     *
     * @param problem        the planning problem.
     * @param solutionLength the greatest number of actions of the plan.
     * @param cspSolver      the CSP solver, e.g. a
     *                       {@link aima.core.search.csp.solver.CspSolver}'s
     *                       solve method.
     * @return the shortest plan found, or null if there is none.
     */
    public static List<ActionSchema> csPlan(PlanningProblem problem, int solutionLength,
                                            Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> cspSolver) {
        Set<String> fluentPredicates = new HashSet<>();
        for (ActionSchema schema : problem.getActionSchemas())
            for (Literal effect : schema.getEffect())
                fluentPredicates.add(effect.getAtomicSentence().getSymbolicName());
        Predicate<Literal> isFluent = literal -> fluentPredicates.contains(literal.getAtomicSentence().getSymbolicName());
        State initialState = problem.getInitialState();
        // the shortest plan is the empty one when the goal already holds
        if (initialState.satisfies(problem.getGoal()))
            return new ArrayList<>();
        if (!initialState.satisfies(problem.getGoal().stream().filter(isFluent.negate()).collect(Collectors.toList())))
            return null;
        List<ActionSchema> actions = problem.getPropositionalisedActions().stream()
                .filter(a -> initialState.satisfies(a.getPrecondition().stream().filter(isFluent.negate())
                        .collect(Collectors.toList())))
                .collect(Collectors.toList());
        // the fluents, as positive literals, in the order in which they are met
        List<Literal> atoms = new ArrayList<>();
        Set<Literal> seen = new HashSet<>();
        List<Literal> literals = new ArrayList<>(initialState.getFluents());
        literals.addAll(problem.getGoal());
        for (ActionSchema action : actions) {
            literals.addAll(action.getPrecondition());
            literals.addAll(action.getEffect());
        }
        for (Literal literal : literals)
            if (isFluent.test(literal) && seen.add(atom(literal)))
                atoms.add(atom(literal));
        Set<Literal> initialFluents = new HashSet<>(initialState.getFluents());
        List<Integer> actionIndices = new ArrayList<>();
        for (int k = 0; k < actions.size(); k++)
            actionIndices.add(k);
        for (int horizon = 0; horizon < solutionLength; horizon++) {
            NaryCSP<Integer> csp = new NaryCSP<>();
            for (int stage = 0; stage <= horizon; stage++)
                csp.addVariable(actionVar(stage), new Domain<>(actionIndices));
            for (Literal fluent : atoms)
                for (int stage = 0; stage <= horizon + 1; stage++)
                    csp.addVariable(fluentVar(fluent, stage), new Domain<>(0, 1));
            // initial state constraints
            for (Literal fluent : atoms)
                csp.addConstraint(new NaryConstraint<>(Collections.singletonList(fluentVar(fluent, 0)),
                        NaryConstraint.equalTo(initialFluents.contains(fluent) ? 1 : 0), "initial"));
            // goal state constraints
            for (Literal literal : problem.getGoal())
                if (isFluent.test(literal))
                    csp.addConstraint(new NaryConstraint<>(
                            Collections.singletonList(fluentVar(atom(literal), horizon + 1)),
                            NaryConstraint.equalTo(literal.isPositiveLiteral() ? 1 : 0), "goal"));
            for (int k = 0; k < actions.size(); k++) {
                for (int stage = 0; stage <= horizon; stage++) {
                    // precondition constraints: action_t = A implies the preconditions at t
                    for (Literal literal : actions.get(k).getPrecondition())
                        if (isFluent.test(literal))
                            csp.addConstraint(ifThen(fluentVar(atom(literal), stage), actionVar(stage), k,
                                    literal.isPositiveLiteral() ? 1 : 0, "precondition"));
                    // effect constraints: action_t = A implies the effects at t + 1
                    for (Literal literal : actions.get(k).getEffect())
                        csp.addConstraint(ifThen(fluentVar(atom(literal), stage + 1), actionVar(stage), k,
                                literal.isPositiveLiteral() ? 1 : 0, "effect"));
                }
            }
            // frame constraints: F_t = F_t+1 unless action_t has F or its negation among its effects
            for (Literal fluent : atoms) {
                Set<Integer> affecting = new HashSet<>();
                for (int k = 0; k < actions.size(); k++)
                    if (actions.get(k).getEffect().stream().anyMatch(effect -> atom(effect).equals(fluent)))
                        affecting.add(k);
                for (int stage = 0; stage <= horizon; stage++)
                    csp.addConstraint(new NaryConstraint<>(
                            Arrays.asList(fluentVar(fluent, stage), actionVar(stage), fluentVar(fluent, stage + 1)),
                            v -> affecting.contains(v.get(1)) || v.get(0).equals(v.get(2)), "frame"));
            }
            Optional<Assignment<Variable, Integer>> solution = cspSolver.apply(csp);
            if (solution.isPresent()) {
                List<ActionSchema> plan = new ArrayList<>();
                for (int stage = 0; stage <= horizon; stage++)
                    plan.add(actions.get(solution.get().getValue(actionVar(stage))));
                return plan;
            }
        }
        return null;
    }

    // the constraint: if the action variable is the action, the fluent has the value
    private static NaryConstraint<Variable, Integer> ifThen(Variable fluent, Variable actionVariable, int action,
                                                           int value, String name) {
        return new NaryConstraint<>(Arrays.asList(fluent, actionVariable),
                v -> v.get(1) != action || v.get(0) == value, name);
    }

    private static Literal atom(Literal literal) {
        return literal.isPositiveLiteral() ? literal : literal.getComplementaryLiteral();
    }

    private static Variable actionVar(int stage) {
        return new Variable("action_" + stage);
    }

    private static Variable fluentVar(Literal fluent, int stage) {
        return new Variable(fluent + "_" + stage);
    }
}

package aima.core.logic.planning;

import aima.core.logic.propositional.inference.DPLL;
import aima.core.logic.propositional.inference.SATSolver;
import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): section 10.4.1, page
 * 387 (4th Edition: section 11.2.3), with the SATPLAN algorithm of Figure
 * 7.22.<br>
 * <br>
 * Planning as Boolean satisfiability: the planning problem is translated into a
 * CNF sentence, for t = 0, 1, ..., T<sub>max</sub>, whose models are the plans
 * of length t, and a SAT solver looks for one. As in the SATPlan of
 * aima-python, the translation is over the states reachable from the initial
 * state: a symbol S_i_k says that the state is the i-th one at time k and a
 * symbol T_j_k that the j-th transition is taken at time k. The sentence
 * asserts the initial state at time 0, a state satisfying the goal at time t,
 * that a transition at time k implies its source state at time k and its target
 * state at time k + 1, that there is exactly one state at each time and exactly
 * one transition at each time step before t. A state is considered at time k
 * only if it is reachable in at most k steps.<br>
 * <br>
 * The SAT solver is a parameter (DPLL by default), as SAT_solver is in
 * aima-python.
 *
 * @author Donato Meoli
 */
public class SATPlanner {
    private final SATSolver satSolver;

    public SATPlanner() {
        this(new DPLL());
    }

    public SATPlanner(SATSolver satSolver) {
        this.satSolver = satSolver;
    }

    /**
     * Looks for a plan of at most tMax steps.
     *
     * @param problem the planning problem.
     * @param tMax    the maximum length of the plan.
     * @return the ground actions of a shortest plan, or null if there is no
     * plan of at most tMax steps.
     */
    public List<ActionSchema> plan(PlanningProblem problem, int tMax) {
        // the states reachable in at most tMax steps, with their depth, and the
        // transitions between them
        List<State> states = new ArrayList<>(Collections.singletonList(problem.getInitialState()));
        Map<State, Integer> index = new HashMap<>();
        index.put(problem.getInitialState(), 0);
        List<Integer> depth = new ArrayList<>(Collections.singletonList(0));
        List<Transition> transitions = new ArrayList<>();
        for (int i = 0; i < states.size(); i++) {
            if (depth.get(i) >= tMax)
                continue;
            for (ActionSchema action : problem.getReachableActions()) {
                if (states.get(i).isApplicable(action)) {
                    State next = states.get(i).result(action);
                    Integer j = index.get(next);
                    if (j == null) {
                        j = states.size();
                        index.put(next, j);
                        states.add(next);
                        depth.add(depth.get(i) + 1);
                    }
                    transitions.add(new Transition(i, action, j));
                }
            }
        }

        for (int t = 0; t <= tMax; t++) {
            Set<Clause> cnf = translateToSAT(problem, states, depth, transitions, t);
            if (cnf == null)
                continue;
            Model model = satSolver.solve(cnf);
            if (model != null)
                return extractSolution(model, transitions, t);
        }
        return null;
    }

    // PRIVATE

    private static class Transition {
        final int from;
        final ActionSchema action;
        final int to;

        Transition(int from, ActionSchema action, int to) {
            this.from = from;
            this.action = action;
            this.to = to;
        }
    }

    private static PropositionSymbol stateSymbol(int i, int k) {
        return new PropositionSymbol("S_" + i + "_" + k);
    }

    private static PropositionSymbol transitionSymbol(int j, int k) {
        return new PropositionSymbol("T_" + j + "_" + k);
    }

    // Returns null if no goal state is reachable in t steps.
    private static Set<Clause> translateToSAT(PlanningProblem problem, List<State> states, List<Integer> depth,
                                              List<Transition> transitions, int t) {
        Set<Clause> clauses = new LinkedHashSet<>();
        // initial state axiom
        clauses.add(new Clause(new aima.core.logic.propositional.kb.data.Literal(stateSymbol(0, 0))));
        // goal state axiom
        List<aima.core.logic.propositional.kb.data.Literal> goalStates = new ArrayList<>();
        for (int i = 0; i < states.size(); i++)
            if (depth.get(i) <= t && states.get(i).satisfies(problem.getGoal()))
                goalStates.add(new aima.core.logic.propositional.kb.data.Literal(stateSymbol(i, t)));
        if (goalStates.isEmpty())
            return null;
        clauses.add(new Clause(goalStates));
        // a transition at time k goes from its source state at time k to its
        // target state at time k + 1
        for (int k = 0; k < t; k++) {
            List<PropositionSymbol> transitionsAtK = new ArrayList<>();
            for (int j = 0; j < transitions.size(); j++) {
                Transition tr = transitions.get(j);
                if (depth.get(tr.from) <= k) {
                    PropositionSymbol symbol = transitionSymbol(j, k);
                    transitionsAtK.add(symbol);
                    clauses.add(new Clause(negative(symbol), positive(stateSymbol(tr.from, k))));
                    clauses.add(new Clause(negative(symbol), positive(stateSymbol(tr.to, k + 1))));
                }
            }
            // exactly one transition at each time step
            addExactlyOne(clauses, transitionsAtK);
        }
        // exactly one state at each time
        for (int k = 0; k <= t; k++) {
            List<PropositionSymbol> statesAtK = new ArrayList<>();
            for (int i = 0; i < states.size(); i++)
                if (depth.get(i) <= k)
                    statesAtK.add(stateSymbol(i, k));
            addExactlyOne(clauses, statesAtK);
        }
        return clauses;
    }

    private static aima.core.logic.propositional.kb.data.Literal positive(PropositionSymbol symbol) {
        return new aima.core.logic.propositional.kb.data.Literal(symbol, true);
    }

    private static aima.core.logic.propositional.kb.data.Literal negative(PropositionSymbol symbol) {
        return new aima.core.logic.propositional.kb.data.Literal(symbol, false);
    }

    private static void addExactlyOne(Set<Clause> clauses, List<PropositionSymbol> symbols) {
        clauses.add(new Clause(symbols.stream().map(SATPlanner::positive).collect(Collectors.toList())));
        for (int i = 0; i < symbols.size(); i++)
            for (int j = i + 1; j < symbols.size(); j++)
                clauses.add(new Clause(negative(symbols.get(i)), negative(symbols.get(j))));
    }

    private static List<ActionSchema> extractSolution(Model model, List<Transition> transitions, int t) {
        List<ActionSchema> plan = new ArrayList<>();
        for (int k = 0; k < t; k++) {
            for (int j = 0; j < transitions.size(); j++) {
                if (model.isTrue(transitionSymbol(j, k))) {
                    plan.add(transitions.get(j).action);
                    break;
                }
            }
        }
        return plan;
    }
}

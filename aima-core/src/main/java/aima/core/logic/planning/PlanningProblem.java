package aima.core.logic.planning;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.ast.Constant;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.util.math.permute.PermutationGenerator;

import java.util.*;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): page
 * 383.<br>
 * <br>
 * <p>
 * A set of action schemas serves as a definition of a planning domain. A specific problem
 * within the domain is defined with the addition of an initial state and a goal. The initial
 * state is a conjunction of ground atoms.The goal is just like a
 * precondition: a conjunction of literals (positive or negative) that may contain variables, such
 * as At(p, SFO) ∧ Plane(p). Any variables are treated as existentially quantified, so this goal
 * is to have any plane at SFO. The problem is solved when we can find a sequence of actions
 * that end in a state s that entails the goal.
 *
 * @author Donato Meoli
 * @author Samagra Sharma
 * @author Ruediger Lunde
 */
public class PlanningProblem {
    private final State initialState;
    private final Set<ActionSchema> actionSchemas;
    private final List<Literal> goal;

    private List<ActionSchema> propositionalisedActionSchemas;


    public PlanningProblem(State initialState, List<Literal> goal, Set<ActionSchema> actionSchemas) {
        this.initialState = initialState;
        this.actionSchemas = actionSchemas;
        this.goal = goal;
    }

    public PlanningProblem(State initialState, List<Literal> goal, ActionSchema... actions) {
        this(initialState, goal, new LinkedHashSet<>(Arrays.asList(actions)));
    }

    public State getInitialState() {
        return initialState;
    }

    public Set<ActionSchema> getActionSchemas() {
        return actionSchemas;
    }

    public List<Literal> getGoal() {
        return goal;
    }

    /**
     * @return Constants for a particular problem domain.
     */
    public List<Constant> getProblemConstants() {
        List<Constant> constants = new ArrayList<>();
        for (Literal literal : getInitialState().getFluents()) {
            for (Term term : literal.getAtomicSentence().getArgs()) {
                if (term instanceof Constant) {
                    if (!constants.contains((Constant) term))
                        constants.add((Constant) term);
                }
            }
        }
        for (Literal literal : getGoal()) {
            for (Term term : literal.getAtomicSentence().getArgs()) {
                if (term instanceof Constant) {
                    if (!constants.contains((Constant) term))
                        constants.add((Constant) term);
                }
            }
        }
        for (ActionSchema actionSchema : getActionSchemas()) {
            for (Constant constant : actionSchema.getConstants()) {
                if (!constants.contains(constant))
                    constants.add(constant);
            }
        }
        return constants;
    }

    /**
     * Note: Here, all variables are replaced by different constants. It is assumed that preconditions contain
     * x != y literals for every pair of variables.
     * @return Propositionalises all the actionschemas to return a set of possible ground actions
     */
    public List<ActionSchema> getPropositionalisedActions() {
        if (propositionalisedActionSchemas == null) {
            List<Constant> problemConstants = getProblemConstants();
            propositionalisedActionSchemas = new ArrayList<>();
            for (ActionSchema actionSchema : getActionSchemas()) {
                int numberOfVars = actionSchema.getVariables().size();
                for (List<Constant> constants : PermutationGenerator.generatePermutations(problemConstants, numberOfVars))
                    propositionalisedActionSchemas.add(actionSchema.getActionBySubstitution(constants));
            }
        }
        return propositionalisedActionSchemas;
    }

    /**
     * Returns the ground actions that are reachable in the relaxed problem
     * that ignores the delete lists and the negative preconditions, i.e. those
     * whose positive preconditions can all become true from the initial state.
     * The others can never be applied, so the planners need to consider only
     * these, as aima-python's expand_actions does with the domain of the
     * actions.
     *
     * @return the reachable ground actions, in the order of
     * {@link #getPropositionalisedActions()}.
     */
    public List<ActionSchema> getReachableActions() {
        if (reachableActions == null) {
            Set<Literal> reached = new HashSet<>();
            for (Literal literal : initialState.getFluents())
                if (literal.isPositiveLiteral())
                    reached.add(literal);
            List<ActionSchema> candidates = getPropositionalisedActions();
            boolean[] added = new boolean[candidates.size()];
            boolean changed = true;
            while (changed) {
                changed = false;
                for (int i = 0; i < candidates.size(); i++) {
                    if (!added[i] && candidates.get(i).getPrecondition().stream()
                            .filter(Literal::isPositiveLiteral).allMatch(reached::contains)) {
                        added[i] = true;
                        changed = true;
                        reached.addAll(candidates.get(i).getEffectsPositiveLiterals());
                    }
                }
            }
            reachableActions = new ArrayList<>();
            for (int i = 0; i < candidates.size(); i++)
                if (added[i])
                    reachableActions.add(candidates.get(i));
        }
        return reachableActions;
    }

    /**
     * Returns the ground atoms (as positive literals) of the problem: those of
     * the initial state, of the goal and of the preconditions and effects of
     * the reachable ground actions.
     *
     * @return the atoms, sorted by their names.
     */
    public List<Literal> getAtoms() {
        if (atoms == null) {
            Set<Literal> result = new HashSet<>();
            List<Literal> literals = new ArrayList<>(initialState.getFluents());
            literals.addAll(goal);
            for (ActionSchema action : getReachableActions()) {
                literals.addAll(action.getPrecondition());
                literals.addAll(action.getEffect());
            }
            for (Literal literal : literals)
                result.add(literal.isPositiveLiteral() ? literal : literal.getComplementaryLiteral());
            atoms = new ArrayList<>(result);
            atoms.sort(Comparator.comparing(Literal::toString));
        }
        return atoms;
    }

    /**
     * Returns the literals that hold in a state under the closed-world
     * assumption: its fluents, and the negation of every atom of the problem
     * that is not one of them.
     *
     * @param state a state of the problem.
     * @return the positive and negative literals true in the state.
     */
    public List<Literal> getClosedWorldLiterals(State state) {
        Set<Literal> fluents = new HashSet<>(state.getFluents());
        List<Literal> result = new ArrayList<>(state.getFluents());
        for (Literal atom : getAtoms())
            if (!fluents.contains(atom))
                result.add(atom.getComplementaryLiteral());
        return result;
    }

    private List<ActionSchema> reachableActions;
    private List<Literal> atoms;
}

package aima.core.logic.planning;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A factory of multiagent planning problems, i.e., problems whose actions
 * name the actor that executes them, so that a joint plan interleaves the
 * plans of several actors.
 *
 * @author Donato Meoli
 */
public class MultiagentPlanningProblemFactory {

    /**
     * Generates the doubles tennis problem. Artificial Intelligence A Modern
     * Approach (4th Edition): Figure 18.1 (3rd Edition: Figure 11.10).<br>
     *
     * <pre>
     * Actors(A, B)
     * Init(At(A, LeftBaseline) &and; At(B, RightNet) &and;
     *      Approaching(Ball, RightBaseline) &and; Partner(A, B) &and; Partner(B, A))
     * Goal(Returned(Ball) &and; (At(x, RightNet) &or; At(x, LeftNet)))
     * Action(Hit(actor, Ball),
     *   PRECOND: Approaching(Ball, loc) &and; At(actor, loc)
     *   EFFECT: Returned(Ball))
     * Action(Go(actor, to),
     *   PRECOND: At(actor, loc) &and; to &ne; loc,
     *   EFFECT: At(actor, to) &and; &not; At(actor, loc))
     * </pre>
     *
     * Figure 18.1 The doubles tennis problem. Two actors, A and B, are playing
     * together and can be in one of four locations: LeftBaseline,
     * RightBaseline, LeftNet, and RightNet. The ball can be returned only if a
     * player is in the right place. The NoOp action is a dummy, which has no
     * effect. Note that each action must include the actor as an argument.<br>
     * <br>
     * Note: the planning classes ground every variable of an action, so loc
     * is an argument of Hit(actor, loc) and Go(actor, to, loc), and the actors
     * and the locations are given by the fluents Actor(x) and Location(x) of
     * the initial state (the inequality to &ne; loc holds because different
     * variables take different constants). Goals are conjunctions of ground
     * literals, so the disjunction &exist;x At(x, RightNet) &or; At(x, LeftNet)
     * is written as At(B, RightNet), the disjunct that the joint plan of the
     * book, A: [Go(A, RightBaseline), Hit(A, Ball)] and B: [NoOp(B), NoOp(B)],
     * keeps true.
     *
     * @return The doubles tennis problem.
     */
    public static PlanningProblem doublesTennisProblem() {
        State initialState = new State("At(A,LeftBaseline)^At(B,RightNet)^Approaching(Ball,RightBaseline)"
                + "^Partner(A,B)^Partner(B,A)^Actor(A)^Actor(B)^Location(LeftBaseline)"
                + "^Location(RightBaseline)^Location(LeftNet)^Location(RightNet)");
        List<Literal> goal = Utils.parse("Returned(Ball)^At(B,RightNet)");
        Variable actor = new Variable("actor");
        Variable to = new Variable("to");
        Variable loc = new Variable("loc");
        List<Term> hitVars = Arrays.asList(actor, loc);
        List<Term> goVars = Arrays.asList(actor, to, loc);
        List<Term> noOpVars = Collections.singletonList(actor);
        ActionSchema hitAction = new ActionSchema("Hit", hitVars,
                "Approaching(Ball,loc)^At(actor,loc)^Actor(actor)",
                "Returned(Ball)");
        ActionSchema goAction = new ActionSchema("Go", goVars,
                "At(actor,loc)^Actor(actor)^Location(to)",
                "At(actor,to)^~At(actor,loc)");
        ActionSchema noOpAction = new ActionSchema("NoOp", noOpVars,
                "Actor(actor)",
                "");
        return new PlanningProblem(initialState, goal, hitAction, goAction, noOpAction);
    }
}

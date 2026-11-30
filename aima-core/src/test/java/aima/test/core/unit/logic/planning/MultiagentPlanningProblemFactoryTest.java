package aima.test.core.unit.logic.planning;

import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.MultiagentPlanningProblemFactory;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;
import aima.core.logic.planning.hierarchicalsearch.HierarchicalSearchAlgorithm;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author Donato Meoli
 */
public class MultiagentPlanningProblemFactoryTest {

    private static ActionSchema ground(PlanningProblem problem, String fullName) {
        List<ActionSchema> matches = problem.getPropositionalisedActions().stream()
                .filter(a -> a.getFullName().equals(fullName)).collect(Collectors.toList());
        Assert.assertEquals(fullName, 1, matches.size());
        return matches.get(0);
    }

    private static boolean satisfiesGoal(State state, PlanningProblem problem) {
        return state.getFluents().containsAll(problem.getGoal());
    }

    @Test
    public void testDoublesTennisProblem() {
        PlanningProblem problem = MultiagentPlanningProblemFactory.doublesTennisProblem();
        State initialState = problem.getInitialState();
        Assert.assertEquals(3, problem.getActionSchemas().size());
        Assert.assertFalse(satisfiesGoal(initialState, problem));
        // nobody is where the ball is approaching
        Assert.assertFalse(initialState.isApplicable(ground(problem, "Hit(A, RightBaseline)")));
        Assert.assertFalse(initialState.isApplicable(ground(problem, "Hit(B, RightBaseline)")));
        // an actor goes only to a location
        Assert.assertFalse(initialState.isApplicable(ground(problem, "Go(A, Ball, LeftBaseline)")));

        // the joint plan of the book, its steps interleaved
        List<ActionSchema> jointPlan = Arrays.asList(
                ground(problem, "Go(A, RightBaseline, LeftBaseline)"), ground(problem, "NoOp(B)"),
                ground(problem, "Hit(A, RightBaseline)"), ground(problem, "NoOp(B)"));
        State state = initialState;
        for (ActionSchema action : jointPlan) {
            Assert.assertTrue(action.getFullName(), state.isApplicable(action));
            state = state.result(action);
        }
        Assert.assertTrue(satisfiesGoal(state, problem));
        Assert.assertEquals(initialState.result(jointPlan), state);

        // B returns the ball but leaves the net uncovered
        State bHits = initialState.result(Arrays.asList(
                ground(problem, "Go(B, RightBaseline, RightNet)"), ground(problem, "Hit(B, RightBaseline)")));
        Assert.assertTrue(bHits.getFluents().contains(Utils.parse("Returned(Ball)").get(0)));
        Assert.assertFalse(satisfiesGoal(bHits, problem));

        // the shortest plan is the one of A, without the NoOps of B
        List<ActionSchema> solution = new HierarchicalSearchAlgorithm().hierarchicalSearch(problem);
        Assert.assertEquals(Arrays.asList("Go(A, RightBaseline, LeftBaseline)", "Hit(A, RightBaseline)"),
                solution.stream().map(ActionSchema::getFullName).collect(Collectors.toList()));
    }
}

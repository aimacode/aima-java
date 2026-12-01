package aima.test.core.unit.logic.planning;

import aima.core.logic.planning.*;
import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Variable;
import aima.core.search.csp.solver.ACSearchSolver;
import aima.core.search.csp.solver.ACSolver;
import aima.core.search.csp.solver.GacHeuristic;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;

/**
 * Ported from test_CSPlan of aima-python's tests/test_planning.py.
 *
 * @author Donato Meoli
 */
public class CSPlanTest {

    // the plan is executable from the initial state and reaches the goal
    private static void assertSolves(PlanningProblem problem, List<ActionSchema> plan) {
        Assert.assertNotNull(plan);
        Assert.assertTrue(StateSpacePlanningTest.reachesGoal(problem, plan));
    }

    @Test
    public void spareTireProblem() {
        PlanningProblem problem = PlanningProblemFactory.spareTireProblem();
        List<ActionSchema> plan = CSPlan.csPlan(problem, 3);
        assertSolves(problem, plan);
        Assert.assertEquals(3, plan.size());
        List<String> names = StateSpacePlanningTest.names(plan);
        Assert.assertTrue(names.contains("Remove(Flat, Axle)"));
        Assert.assertTrue(names.contains("Remove(Spare, Trunk)"));
        Assert.assertEquals("PutOn(Spare)", names.get(2));
    }

    @Test
    public void haveCakeAndEatCakeTooProblem() {
        PlanningProblem problem = PlanningProblemFactory.haveCakeAndEatCakeTooProblem();
        List<Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>>> solvers = Arrays.asList(
                ACSearchSolver::acSearchSolver,
                csp -> new ACSolver<Variable, Integer>().solve(csp),
                csp -> new ACSolver<Variable, Integer>(GacHeuristic.noHeuristic()).solve(csp));
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver : solvers) {
            List<ActionSchema> plan = CSPlan.csPlan(problem, 2, solver);
            assertSolves(problem, plan);
            Assert.assertEquals(Arrays.asList("Eat(Cake)", "Bake(Cake)"), StateSpacePlanningTest.names(plan));
        }
    }

    @Test
    public void tooShortAPlanIsNotFound() {
        Assert.assertNull(CSPlan.csPlan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem(), 1));
        // with length 0 only the empty plan is tried, and the goal does not hold
        Assert.assertNull(CSPlan.csPlan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem(), 0));
    }

    @Test
    public void theEmptyPlanIsTheShortestWhenTheGoalHolds() {
        // a longer bound does not give a longer plan when no action is needed
        PlanningProblem problem = new PlanningProblem(new State("Have(Cake)"), Utils.parse("Have(Cake)"),
                PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getActionSchemas());
        List<ActionSchema> plan = CSPlan.csPlan(problem, 3);
        Assert.assertNotNull(plan);
        Assert.assertTrue(plan.isEmpty());
    }

    @Test
    public void sussmanAnomaly() {
        PlanningProblem problem = PlanningProblemFactory.threeBlockTowerProblem();
        List<ActionSchema> plan = CSPlan.csPlan(problem, 3);
        assertSolves(problem, plan);
        Assert.assertEquals(Arrays.asList("MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)"),
                StateSpacePlanningTest.names(plan));
    }

    @Test
    public void simpleBlocksWorldProblem() {
        PlanningProblem problem = PlanningProblemFactory.simpleBlocksWorldProblem();
        List<ActionSchema> plan = CSPlan.csPlan(problem, 3);
        assertSolves(problem, plan);
        Assert.assertEquals(Arrays.asList("ToTable(A, B)", "FromTable(B, A)", "FromTable(C, B)"),
                StateSpacePlanningTest.names(plan));
    }

    @Test
    public void airCargoTransportProblem() {
        PlanningProblem problem = PlanningProblemFactory.airCargoTransportProblem();
        List<ActionSchema> plan = CSPlan.csPlan(problem, 6);
        assertSolves(problem, plan);
        Assert.assertEquals(6, plan.size());
    }

    // edge cases

    @Test
    public void emptyPlanWhenTheGoalHoldsAtTheStart() {
        PlanningProblem problem = new PlanningProblem(new State("Have(Cake)"), Utils.parse("Have(Cake)"),
                PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getActionSchemas());
        List<ActionSchema> plan = CSPlan.csPlan(problem, 0);
        Assert.assertNotNull(plan);
        Assert.assertTrue(plan.isEmpty());
    }
}

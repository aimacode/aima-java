package aima.test.core.unit.logic.planning;

import aima.core.logic.planning.*;
import aima.core.logic.propositional.inference.CDCL;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/**
 * Ported from test_SATPlan of aima-python's tests/test_planning.py.
 *
 * @author Donato Meoli
 */
public class SATPlannerTest {

    @Test
    public void satPlanSolvesTheStandardProblems() {
        SATPlanner planner = new SATPlanner();

        PlanningProblem spareTire = PlanningProblemFactory.spareTireProblem();
        List<ActionSchema> spareTirePlan = planner.plan(spareTire, 3);
        Assert.assertEquals(3, spareTirePlan.size());
        List<String> names = StateSpacePlanningTest.names(spareTirePlan);
        Assert.assertTrue(names.contains("Remove(Flat, Axle)"));
        Assert.assertTrue(names.contains("Remove(Spare, Trunk)"));
        Assert.assertTrue(StateSpacePlanningTest.reachesGoal(spareTire, spareTirePlan));

        Assert.assertEquals(Arrays.asList("Eat(Cake)", "Bake(Cake)"), StateSpacePlanningTest.names(
                planner.plan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem(), 2)));
        Assert.assertEquals(Arrays.asList("MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)"),
                StateSpacePlanningTest.names(planner.plan(PlanningProblemFactory.threeBlockTowerProblem(), 3)));
        Assert.assertEquals(Arrays.asList("ToTable(A, B)", "FromTable(B, A)", "FromTable(C, B)"),
                StateSpacePlanningTest.names(planner.plan(PlanningProblemFactory.simpleBlocksWorldProblem(), 3)));
    }

    @Test
    public void satPlanWithTheCDCLSolver() {
        SATPlanner planner = new SATPlanner(new CDCL());
        Assert.assertEquals(Arrays.asList("Eat(Cake)", "Bake(Cake)"), StateSpacePlanningTest.names(
                planner.plan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem(), 2)));
        PlanningProblem spareTire = PlanningProblemFactory.spareTireProblem();
        List<ActionSchema> spareTirePlan = planner.plan(spareTire, 3);
        Assert.assertEquals(3, spareTirePlan.size());
        Assert.assertTrue(StateSpacePlanningTest.reachesGoal(spareTire, spareTirePlan));
        Assert.assertNull(planner.plan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem(), 1));
    }

    @Test
    public void satPlanFailsWithTooFewSteps() {
        Assert.assertNull(new SATPlanner().plan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem(), 1));
        // the empty plan when the initial state satisfies the goal
        PlanningProblem problem = new PlanningProblem(new State("Have(Cake)"), Utils.parse("Have(Cake)"),
                PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getActionSchemas());
        Assert.assertTrue(new SATPlanner().plan(problem, 2).isEmpty());
    }

    @Test
    public void satPlanWithNoSteps() {
        // T_max = 0 still tries t = 0: the empty plan if the goal holds at the
        // start, failure otherwise
        PlanningProblem solved = new PlanningProblem(new State("Have(Cake)"), Utils.parse("Have(Cake)"),
                PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getActionSchemas());
        List<ActionSchema> plan = new SATPlanner().plan(solved, 0);
        Assert.assertNotNull(plan);
        Assert.assertTrue(plan.isEmpty());
        Assert.assertNull(new SATPlanner().plan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem(), 0));
    }
}

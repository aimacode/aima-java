package aima.test.core.unit.logic.planning;

import aima.core.logic.fol.parsing.ast.Variable;
import aima.core.logic.planning.*;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;
import aima.core.logic.planning.Linearize;
import aima.core.logic.planning.ActionSchema;

/**
 * @author Donato Meoli
 * @author Ruediger Lunde
 */
public class GraphPlanAlgorithmTest {
    @Test
    public void spareTireTest() {
        GraphPlanAlgorithm algorithm = new GraphPlanAlgorithm();
        PlanningProblem spareTireProblem = PlanningProblemFactory.spareTireProblem();
        List<List<ActionSchema>> solution = algorithm.graphPlan(spareTireProblem);
        ActionSchema removeSpareTrunk = new ActionSchema("Remove", null,
                "At(Spare,Trunk)",
                "~At(Spare,Trunk)^At(Spare,Ground)");
        ActionSchema removeFlatAxle = new ActionSchema("Remove", null,
                "At(Flat,Axle)",
                "~At(Flat,Axle)^At(Flat,Ground)");
        ActionSchema putOnSpareAxle = new ActionSchema("PutOn", null,
                "Tire(Spare)^At(Spare,Ground)^~At(Flat,Axle)",
                "~At(Spare,Ground)^At(Spare,Axle)");
        Assert.assertEquals(2, solution.size());
        Assert.assertTrue(solution.get(0).contains(removeFlatAxle));
        Assert.assertTrue(solution.get(0).contains(removeSpareTrunk));
        Assert.assertTrue(solution.get(1).contains(putOnSpareAxle));
    }

    @Test
    public void levelOffTest() {
        PlanningProblem stProblem = PlanningProblemFactory.spareTireProblem();
        State initialState = new State("Tire(Flat)^Tire(Spare)^At(Flat,Axle)");
        PlanningProblem modifiedProblem = new PlanningProblem(initialState,
                stProblem.getGoal(), stProblem.getActionSchemas());
        GraphPlanAlgorithm algorithm = new GraphPlanAlgorithm();
        List<List<ActionSchema>> solution = algorithm.graphPlan(modifiedProblem);
        Assert.assertEquals(4, algorithm.getGraph().numLevels());
        Assert.assertNull(solution);
    }

    @Test
    public void negativeLiteralsNeededInFirstGraphLevel() {
        State initialState = new State("Device(Radio1)");
        State goalState = new State("On(Radio1)");
        Variable d = new Variable("d");
        ActionSchema switchOnAction = new ActionSchema("switch-on", List.of(d),
                "Device(d)^~On(d)",
                "On(d)");
        PlanningProblem problem = new PlanningProblem(initialState, goalState.getFluents(), switchOnAction);
        GraphPlanAlgorithm algorithm = new GraphPlanAlgorithm();
        List<List<ActionSchema>> solution = algorithm.graphPlan(problem);
        Assert.assertEquals(1, solution.size());
    }

    private static List<String> linearizedGraphPlan(PlanningProblem problem) {
        return StateSpacePlanningTest.names(new Linearize(problem).execute());
    }

    @Test
    public void graphPlanSolvesTheCakeProblem() {
        List<List<ActionSchema>> solution = new GraphPlanAlgorithm()
                .graphPlan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem());
        Assert.assertEquals(2, solution.size());
        Assert.assertEquals(List.of("Eat(Cake)"), linearizedNames(solution.get(0)));
        Assert.assertEquals(List.of("Bake(Cake)"), linearizedNames(solution.get(1)));
    }

    private static List<String> linearizedNames(List<ActionSchema> step) {
        List<String> result = new ArrayList<>();
        for (ActionSchema action : step)
            if (!action.isNoOp())
                result.add(action.getFullName());
        return result;
    }

    // ported from aima-python's tests/test_planning.py
    @Test
    public void graphPlanSolvesTheStandardProblems() {
        List<String> spareTire = linearizedGraphPlan(PlanningProblemFactory.spareTireProblem());
        Assert.assertTrue(spareTire.containsAll(List.of("Remove(Flat, Axle)", "Remove(Spare, Trunk)", "PutOn(Spare)")));

        Assert.assertEquals(List.of("Eat(Cake)", "Bake(Cake)"),
                linearizedGraphPlan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem()));

        List<String> airCargo = linearizedGraphPlan(PlanningProblemFactory.airCargoTransportProblem());
        Assert.assertTrue(airCargo.containsAll(List.of("Load(C1, P1, SFO)", "Load(C2, P2, JFK)",
                "Fly(P1, SFO, JFK)", "Fly(P2, JFK, SFO)", "Unload(C1, P1, JFK)", "Unload(C2, P2, SFO)")));

        Assert.assertEquals(List.of("MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)"),
                linearizedGraphPlan(PlanningProblemFactory.threeBlockTowerProblem()));
        Assert.assertEquals(List.of("ToTable(A, B)", "FromTable(B, A)", "FromTable(C, B)"),
                linearizedGraphPlan(PlanningProblemFactory.simpleBlocksWorldProblem()));

        List<String> shopping = linearizedGraphPlan(PlanningProblemFactory.shoppingProblem());
        Assert.assertTrue(shopping.contains("Go(Home, HW)") || shopping.contains("Go(SM, HW)"));
        Assert.assertTrue(shopping.contains("Go(Home, SM)") || shopping.contains("Go(HW, SM)"));
        Assert.assertTrue(shopping.containsAll(List.of("Buy(Drill, HW)", "Buy(Banana, SM)", "Buy(Milk, SM)")));
    }

    @Test
    public void graphPlanFailsOnAnUnsolvableProblem() {
        // nothing can make the cake eaten without an Eat action
        PlanningProblem cake = PlanningProblemFactory.haveCakeAndEatCakeTooProblem();
        Set<ActionSchema> bakeOnly = new LinkedHashSet<>();
        for (ActionSchema action : cake.getActionSchemas())
            if (action.getName().equals("Bake"))
                bakeOnly.add(action);
        PlanningProblem problem = new PlanningProblem(cake.getInitialState(), cake.getGoal(), bakeOnly);
        Assert.assertNull(new GraphPlanAlgorithm().graphPlan(problem));
    }

    // edge cases

    @Test
    public void graphPlanWithTheGoalAtTheStart() {
        PlanningProblem problem = new PlanningProblem(new State("Have(Cake)"), Utils.parse("Have(Cake)"),
                PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getActionSchemas());
        List<List<ActionSchema>> solution = new GraphPlanAlgorithm().graphPlan(problem);
        Assert.assertNotNull(solution);
        Assert.assertTrue(Linearize.linearize(problem.getInitialState(), solution).stream().allMatch(ActionSchema::isNoOp));
    }
}

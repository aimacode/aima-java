package aima.test.core.unit.logic.planning;

import aima.core.logic.planning.*;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.AStarSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;
import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.PlanningProblemFactory;
import aima.core.logic.planning.ForwardStateSpaceSearchProblem;

/**
 * Ported from aima-python's tests/test_planning.py: the planning problems,
 * forward and backward state-space search.
 *
 * @author Donato Meoli
 */
public class StateSpacePlanningTest {

    static List<ActionSchema> ground(PlanningProblem problem, String... fullNames) {
        List<ActionSchema> result = new ArrayList<>();
        for (String name : fullNames) {
            List<ActionSchema> matches = problem.getPropositionalisedActions().stream()
                    .filter(a -> a.getFullName().equals(name)).collect(Collectors.toList());
            Assert.assertEquals(name, 1, matches.size());
            result.add(matches.get(0));
        }
        return result;
    }

    static List<String> names(List<ActionSchema> plan) {
        return plan.stream().map(ActionSchema::getFullName).collect(Collectors.toList());
    }

    static boolean reachesGoal(PlanningProblem problem, List<ActionSchema> plan) {
        return Linearize.isExecutable(problem.getInitialState(), plan)
                && problem.getInitialState().result(plan).satisfies(problem.getGoal());
    }

    private static List<ActionSchema> forwardPlan(PlanningProblem problem) {
        ForwardStateSpaceSearchProblem search = new ForwardStateSpaceSearchProblem(problem);
        return new AStarSearch<>(new GraphSearch<>(), search.getHeuristicFunction()).findActions(search).get();
    }

    private static List<ActionSchema> backwardPlan(PlanningProblem problem) {
        BackwardStateSpaceSearchProblem search = new BackwardStateSpaceSearchProblem(problem);
        return BackwardStateSpaceSearchProblem.toPlan(
                new AStarSearch<>(new GraphSearch<>(), search.getHeuristicFunction()).findActions(search).get());
    }

    @Test
    public void haveCakeAndEatCakeTooProblem() {
        PlanningProblem problem = PlanningProblemFactory.haveCakeAndEatCakeTooProblem();
        Assert.assertFalse(problem.getInitialState().satisfies(problem.getGoal()));
        Assert.assertFalse(reachesGoal(problem, ground(problem, "Eat(Cake)")));
        Assert.assertTrue(reachesGoal(problem, ground(problem, "Eat(Cake)", "Bake(Cake)")));
        // Bake needs the cake to be eaten first
        Assert.assertFalse(reachesGoal(problem, ground(problem, "Bake(Cake)", "Eat(Cake)")));
    }

    @Test
    public void threeBlockTowerProblem() {
        PlanningProblem problem = PlanningProblemFactory.threeBlockTowerProblem();
        Assert.assertFalse(problem.getInitialState().satisfies(problem.getGoal()));
        Assert.assertTrue(reachesGoal(problem,
                ground(problem, "MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)")));
    }

    @Test
    public void simpleBlocksWorldProblem() {
        PlanningProblem problem = PlanningProblemFactory.simpleBlocksWorldProblem();
        Assert.assertFalse(reachesGoal(problem, ground(problem, "ToTable(A, B)", "FromTable(B, A)")));
        Assert.assertTrue(reachesGoal(problem,
                ground(problem, "ToTable(A, B)", "FromTable(B, A)", "FromTable(C, B)")));
    }

    @Test
    public void shoppingProblem() {
        PlanningProblem problem = PlanningProblemFactory.shoppingProblem();
        Assert.assertFalse(reachesGoal(problem, ground(problem,
                "Go(Home, HW)", "Buy(Drill, HW)", "Go(HW, SM)", "Buy(Banana, SM)")));
        Assert.assertTrue(reachesGoal(problem, ground(problem,
                "Go(Home, SM)", "Buy(Banana, SM)", "Buy(Milk, SM)", "Go(SM, HW)", "Buy(Drill, HW)")));
        Assert.assertTrue(reachesGoal(problem, ground(problem,
                "Go(Home, HW)", "Buy(Drill, HW)", "Go(HW, SM)", "Buy(Banana, SM)", "Buy(Milk, SM)")));
    }

    @Test
    public void socksAndShoesProblem() {
        PlanningProblem problem = PlanningProblemFactory.socksAndShoesProblem();
        Assert.assertFalse(reachesGoal(problem, ground(problem, "RightSock()", "RightShoe()", "LeftSock()")));
        Assert.assertTrue(reachesGoal(problem,
                ground(problem, "RightSock()", "RightShoe()", "LeftSock()", "LeftShoe()")));
        // a shoe cannot go on before its sock
        Assert.assertFalse(Linearize.isExecutable(problem.getInitialState(), ground(problem, "LeftShoe()")));
    }

    @Test
    public void logisticsProblem() {
        PlanningProblem problem = PlanningProblemFactory.logisticsProblem("In(C2,D3)^In(C3,D3)");
        Assert.assertFalse(reachesGoal(problem, ground(problem, "PutDown(R1, C1, D1)", "PickUp(R1, C2, D1)",
                "Move(R1, D1, D3)", "PutDown(R1, C2, D3)", "Move(R1, D3, D2)", "PickUp(R1, C3, D2)",
                "Move(R1, D2, D3)")));
        Assert.assertTrue(reachesGoal(problem, ground(problem, "PutDown(R1, C1, D1)", "PickUp(R1, C2, D1)",
                "Move(R1, D1, D3)", "PutDown(R1, C2, D3)", "Move(R1, D3, D2)", "PickUp(R1, C3, D2)",
                "Move(R1, D2, D3)", "PutDown(R1, C3, D3)")));
    }

    @Test
    public void sussmanAnomalyFromTheBlocksWorldGenerator() {
        PlanningProblem problem = PlanningProblemFactory.blocksWorldProblem(
                "On(C,A)^On(A,Table)^On(B,Table)^Clear(C)^Clear(B)", "On(A,B)^On(B,C)", "A", "B", "C");
        Assert.assertTrue(reachesGoal(problem,
                ground(problem, "MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)")));
    }

    @Test
    public void reachableActions() {
        Assert.assertEquals(8, PlanningProblemFactory.spareTireProblem().getReachableActions().size());
        Assert.assertEquals(20, PlanningProblemFactory.airCargoTransportProblem().getReachableActions().size());
        Assert.assertEquals(2, PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getReachableActions().size());
        Assert.assertEquals(4, PlanningProblemFactory.socksAndShoesProblem().getReachableActions().size());
        Assert.assertEquals(12, PlanningProblemFactory.simpleBlocksWorldProblem().getReachableActions().size());
        Assert.assertEquals(18, PlanningProblemFactory.threeBlockTowerProblem().getReachableActions().size());
        Assert.assertEquals(9, PlanningProblemFactory.shoppingProblem().getReachableActions().size());
    }

    // forward state-space search (section 10.2.1)

    @Test
    public void forwardPlanSolvesTheSpareTireProblem() {
        PlanningProblem problem = PlanningProblemFactory.spareTireProblem();
        List<ActionSchema> plan = forwardPlan(problem);
        Assert.assertEquals(3, plan.size());
        Assert.assertTrue(names(plan).contains("Remove(Flat, Axle)"));
        Assert.assertTrue(names(plan).contains("Remove(Spare, Trunk)"));
        Assert.assertEquals("PutOn(Spare)", plan.get(2).getFullName());
        Assert.assertTrue(reachesGoal(problem, plan));
    }

    @Test
    public void forwardPlanSolvesTheStandardProblems() {
        Assert.assertEquals(Arrays.asList("Eat(Cake)", "Bake(Cake)"),
                names(forwardPlan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem())));
        Assert.assertEquals(Arrays.asList("MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)"),
                names(forwardPlan(PlanningProblemFactory.threeBlockTowerProblem())));
        Assert.assertEquals(Arrays.asList("ToTable(A, B)", "FromTable(B, A)", "FromTable(C, B)"),
                names(forwardPlan(PlanningProblemFactory.simpleBlocksWorldProblem())));

        PlanningProblem airCargo = PlanningProblemFactory.airCargoTransportProblem();
        List<ActionSchema> airCargoPlan = forwardPlan(airCargo);
        Assert.assertEquals(6, airCargoPlan.size());
        Assert.assertTrue(reachesGoal(airCargo, airCargoPlan));

        PlanningProblem shopping = PlanningProblemFactory.shoppingProblem();
        List<ActionSchema> shoppingPlan = forwardPlan(shopping);
        Assert.assertEquals(5, shoppingPlan.size());
        Assert.assertTrue(names(shoppingPlan).containsAll(
                Arrays.asList("Buy(Banana, SM)", "Buy(Milk, SM)", "Buy(Drill, HW)")));
        Assert.assertTrue(reachesGoal(shopping, shoppingPlan));
    }

    // backward relevant-states search (section 10.2.2)

    @Test
    public void backwardPlanSolvesTheStandardProblems() {
        PlanningProblem spareTire = PlanningProblemFactory.spareTireProblem();
        List<ActionSchema> spareTirePlan = backwardPlan(spareTire);
        Assert.assertEquals(3, spareTirePlan.size());
        Assert.assertTrue(names(spareTirePlan).contains("Remove(Flat, Axle)"));
        Assert.assertTrue(names(spareTirePlan).contains("Remove(Spare, Trunk)"));
        Assert.assertTrue(reachesGoal(spareTire, spareTirePlan));

        Assert.assertEquals(Arrays.asList("Eat(Cake)", "Bake(Cake)"),
                names(backwardPlan(PlanningProblemFactory.haveCakeAndEatCakeTooProblem())));
        Assert.assertEquals(Arrays.asList("MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)"),
                names(backwardPlan(PlanningProblemFactory.threeBlockTowerProblem())));
        Assert.assertEquals(Arrays.asList("ToTable(A, B)", "FromTable(B, A)", "FromTable(C, B)"),
                names(backwardPlan(PlanningProblemFactory.simpleBlocksWorldProblem())));

        PlanningProblem airCargo = PlanningProblemFactory.airCargoTransportProblem();
        List<ActionSchema> airCargoPlan = backwardPlan(airCargo);
        Assert.assertEquals(6, airCargoPlan.size());
        Assert.assertTrue(reachesGoal(airCargo, airCargoPlan));

        PlanningProblem shopping = PlanningProblemFactory.shoppingProblem();
        List<ActionSchema> shoppingPlan = backwardPlan(shopping);
        Assert.assertEquals(5, shoppingPlan.size());
        Assert.assertTrue(reachesGoal(shopping, shoppingPlan));
    }

    @Test
    public void doublesTennisProblem() {
        PlanningProblem problem = PlanningProblemFactory.doublesTennisProblem();
        Assert.assertFalse(problem.getInitialState().satisfies(problem.getGoal()));
        // the joint plan of the book: A goes to the right baseline and hits the ball
        Assert.assertTrue(reachesGoal(problem, ground(problem, "Go(A, RightBaseline, LeftBaseline)",
                "Hit(A, RightBaseline)")));
        Assert.assertFalse(reachesGoal(problem, ground(problem, "Hit(A, RightBaseline)")));
        List<ActionSchema> plan = forwardPlan(problem);
        Assert.assertEquals(2, plan.size());
        Assert.assertTrue(reachesGoal(problem, plan));
    }

    @Test
    public void maxLevelHeuristic() {
        // spare tire: Remove(Spare, Trunk) and Remove(Flat, Axle) at level 1,
        // then PutOn(Spare, Axle) at level 2
        PlanningProblem tire = PlanningProblemFactory.spareTireProblem();
        java.util.Map<aima.core.logic.fol.kb.data.Literal, Integer> levels = MaxLevelHeuristic.literalLevels(
                tire.getClosedWorldLiterals(tire.getInitialState()), tire.getReachableActions());
        Assert.assertEquals(2.0, MaxLevelHeuristic.maxLevel(levels, tire.getGoal()), 0);
        // have cake: Eaten(Cake) at level 1, while the true cost is 2 (Eat,
        // then Bake): the relaxed problem never overestimates
        PlanningProblem cake = PlanningProblemFactory.haveCakeAndEatCakeTooProblem();
        Assert.assertEquals(1.0, MaxLevelHeuristic.maxLevel(MaxLevelHeuristic.literalLevels(
                cake.getClosedWorldLiterals(cake.getInitialState()), cake.getReachableActions()),
                cake.getGoal()), 0);
        // without actions, a goal that does not hold now is unreachable
        Assert.assertEquals(Double.POSITIVE_INFINITY, MaxLevelHeuristic.maxLevel(MaxLevelHeuristic.literalLevels(
                tire.getClosedWorldLiterals(tire.getInitialState()), new ArrayList<>()), tire.getGoal()), 0);
    }

    // edge cases

    private static PlanningProblem goalAtTheStart() {
        return new PlanningProblem(new State("Have(Cake)"), Utils.parse("Have(Cake)"),
                PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getActionSchemas());
    }

    @Test
    public void goalSatisfiedInTheInitialState() {
        Assert.assertTrue(forwardPlan(goalAtTheStart()).isEmpty());
        Assert.assertTrue(backwardPlan(goalAtTheStart()).isEmpty());
    }

    @Test
    public void unsolvableProblemHasNoForwardPlan() {
        // nothing bakes a cake that is not had
        PlanningProblem problem = new PlanningProblem(new State("Eaten(Cake)"), Utils.parse("Have(Cake)^Eaten(Cake)"),
                new ActionSchema("Wait", null, "", "Eaten(Cake)"));
        ForwardStateSpaceSearchProblem search = new ForwardStateSpaceSearchProblem(problem);
        Assert.assertFalse(new AStarSearch<>(new GraphSearch<>(), search.getHeuristicFunction()).findActions(search)
                .isPresent());
    }
    // the standard problems with a goal that holds at the start, and with one
    // that no action achieves (a static fluent of the wrong object)
    private static final String[][] STANDARD_GOALS = {
            { "air cargo", "At(C1,SFO)^Plane(P1)", "Plane(C1)" },
            { "spare tire", "At(Flat,Axle)", "Tire(Axle)" },
            { "three-block tower", "On(C,A)^Clear(B)", "Block(Table)" },
            { "blocks world", "On(A,Table)^Clear(C)", "Block(Table)" },
            { "doubles tennis", "At(A,LeftBaseline)^Partner(A,B)", "Actor(Ball)" } };

    private static PlanningProblem standardProblem(int i, String goal) {
        PlanningProblem p = i == 0 ? PlanningProblemFactory.airCargoTransportProblem()
                : i == 1 ? PlanningProblemFactory.spareTireProblem()
                : i == 2 ? PlanningProblemFactory.threeBlockTowerProblem()
                : i == 3 ? PlanningProblemFactory.blocksWorldProblem(
                "On(A,Table)^On(B,A)^On(C,Table)^Clear(B)^Clear(C)", "On(A,B)", "A", "B", "C")
                : PlanningProblemFactory.doublesTennisProblem();
        return new PlanningProblem(p.getInitialState(), Utils.parse(goal), p.getActionSchemas());
    }

    @Test
    public void standardProblemsWithTheGoalAtTheStart() {
        for (int i = 0; i < STANDARD_GOALS.length; i++) {
            PlanningProblem problem = standardProblem(i, STANDARD_GOALS[i][1]);
            Assert.assertTrue(STANDARD_GOALS[i][0], forwardPlan(problem).isEmpty());
            Assert.assertTrue(STANDARD_GOALS[i][0], backwardPlan(problem).isEmpty());
            // the planning graph needs no level to reach the goal
            Assert.assertEquals(0.0, MaxLevelHeuristic.maxLevel(MaxLevelHeuristic.literalLevels(
                    problem.getClosedWorldLiterals(problem.getInitialState()), problem.getReachableActions()),
                    problem.getGoal()), 0);
        }
    }

    @Test
    public void standardProblemsWithAnUnreachableGoal() {
        for (int i = 0; i < STANDARD_GOALS.length; i++) {
            PlanningProblem problem = standardProblem(i, STANDARD_GOALS[i][2]);
            ForwardStateSpaceSearchProblem forward = new ForwardStateSpaceSearchProblem(problem);
            Assert.assertFalse(STANDARD_GOALS[i][0], new AStarSearch<>(new GraphSearch<>(),
                    forward.getHeuristicFunction()).findActions(forward).isPresent());
            BackwardStateSpaceSearchProblem backward = new BackwardStateSpaceSearchProblem(problem);
            Assert.assertFalse(STANDARD_GOALS[i][0], new AStarSearch<>(new GraphSearch<>(),
                    backward.getHeuristicFunction()).findActions(backward).isPresent());
            Assert.assertNull(STANDARD_GOALS[i][0], new Linearize(problem).execute());
        }
    }
}

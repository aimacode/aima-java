package aima.test.core.unit.logic.planning;

import aima.core.logic.planning.*;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;

/**
 * Ported from aima-python's tests/test_planning.py: the partial-order planner
 * and the linearization of the solutions of GraphPlan.
 *
 * @author Donato Meoli
 */
public class PartialOrderPlannerTest {

    @Test
    public void findOpenPrecondition() {
        PartialOrderPlanner pop = new PartialOrderPlanner(PlanningProblemFactory.spareTireProblem());
        PartialOrderPlanner.OpenPrecondition open = pop.findOpenPrecondition();
        Assert.assertEquals(Utils.parse("At(Spare,Axle)").get(0), open.getPrecondition());
        Assert.assertEquals(pop.getFinish(), open.getAction());
        Assert.assertEquals("PutOn", open.getAchievers().get(0).getName());

        pop = new PartialOrderPlanner(PlanningProblemFactory.socksAndShoesProblem());
        open = pop.findOpenPrecondition();
        // both shoes have a single achiever, the tie is broken by name
        Assert.assertEquals(Utils.parse("LeftShoeOn").get(0), open.getPrecondition());
        Assert.assertEquals(pop.getFinish(), open.getAction());
        Assert.assertEquals("LeftShoe", open.getAchievers().get(0).getName());

        pop = new PartialOrderPlanner(PlanningProblemFactory.haveCakeAndEatCakeTooProblem());
        open = pop.findOpenPrecondition();
        // Eaten(Cake) has one achiever, Have(Cake) two (Start and Bake)
        Assert.assertEquals(Utils.parse("Eaten(Cake)").get(0), open.getPrecondition());
        Assert.assertEquals(pop.getFinish(), open.getAction());
        Assert.assertEquals("Eat", open.getAchievers().get(0).getName());
    }

    private static List<Pair<String, String>> graph(String... edges) {
        return Arrays.stream(edges).map(e -> new Pair<>(e.substring(0, 1), e.substring(1)))
                .collect(Collectors.toList());
    }

    @Test
    public void cyclic() {
        Assert.assertFalse(PartialOrderPlanner.cyclic(graph("ab", "ac", "bc", "bd", "de", "ec")));
        Assert.assertTrue(PartialOrderPlanner.cyclic(graph("ab", "ac", "bc", "bd", "de", "ec", "eb")));
        Assert.assertFalse(PartialOrderPlanner.cyclic(graph("ab", "ac", "bc", "bd", "de", "ec", "be", "ae")));
        Assert.assertTrue(PartialOrderPlanner.cyclic(graph("ab", "ac", "bc", "bd", "de", "ec", "eb", "be", "ae")));
    }

    // Figure 10.13: the partial-order plan for putting on shoes and socks
    @Test
    public void partialOrderPlanOfSocksAndShoes() {
        PartialOrderPlanner pop = new PartialOrderPlanner(PlanningProblemFactory.socksAndShoesProblem());
        Assert.assertTrue(pop.execute());
        List<List<String>> levels = pop.toposort().stream()
                .map(level -> level.stream().map(ActionSchema::getName).collect(Collectors.toList()))
                .collect(Collectors.toList());
        Assert.assertEquals(4, levels.size());
        Assert.assertEquals(Collections.singletonList("Start"), levels.get(0));
        Assert.assertEquals(Arrays.asList("LeftSock", "RightSock"), levels.get(1));
        Assert.assertEquals(Arrays.asList("LeftShoe", "RightShoe"), levels.get(2));
        Assert.assertEquals(Collections.singletonList("Finish"), levels.get(3));
        // each shoe achieves a goal and each sock the precondition of its shoe
        Assert.assertEquals(4, pop.getCausalLinks().size());
    }

    @Test
    public void partialOrderPlannerSolvesTheStandardProblems() {
        List<Supplier<PlanningProblem>> factories = Arrays.asList(
                PlanningProblemFactory::spareTireProblem,
                PlanningProblemFactory::socksAndShoesProblem,
                PlanningProblemFactory::haveCakeAndEatCakeTooProblem,
                PlanningProblemFactory::threeBlockTowerProblem,
                PlanningProblemFactory::airCargoTransportProblem,
                PlanningProblemFactory::shoppingProblem,
                PlanningProblemFactory::simpleBlocksWorldProblem);
        for (Supplier<PlanningProblem> factory : factories) {
            PlanningProblem problem = factory.get();
            PartialOrderPlanner pop = new PartialOrderPlanner(problem);
            Assert.assertTrue(pop.execute());
            List<ActionSchema> plan = pop.getPlan();
            Assert.assertFalse(plan.isEmpty());
            Assert.assertTrue(StateSpacePlanningTest.reachesGoal(problem, plan));
        }
    }

    @Test
    public void partialOrderPlanOfTheCakeProblem() {
        PartialOrderPlanner pop = new PartialOrderPlanner(PlanningProblemFactory.haveCakeAndEatCakeTooProblem());
        Assert.assertTrue(pop.execute());
        Assert.assertEquals(Arrays.asList("Eat(Cake)", "Bake(Cake)"), StateSpacePlanningTest.names(pop.getPlan()));
    }

    // Linearize

    @Test
    public void linearizeTheSpareTireProblem() {
        List<String> plan = StateSpacePlanningTest.names(new Linearize(PlanningProblemFactory.spareTireProblem()).execute());
        Assert.assertTrue(plan.equals(Arrays.asList("Remove(Spare, Trunk)", "Remove(Flat, Axle)", "PutOn(Spare)"))
                || plan.equals(Arrays.asList("Remove(Flat, Axle)", "Remove(Spare, Trunk)", "PutOn(Spare)")));
    }

    @Test
    public void linearizeTheAirCargoProblem() {
        List<String> plan = StateSpacePlanningTest.names(
                new Linearize(PlanningProblemFactory.airCargoTransportProblem()).execute());
        Assert.assertEquals(6, plan.size());
        PlanningProblem problem = PlanningProblemFactory.airCargoTransportProblem();
        Assert.assertTrue(StateSpacePlanningTest.reachesGoal(problem,
                StateSpacePlanningTest.ground(problem, plan.toArray(new String[0]))));
    }

    @Test
    public void linearizeTheSocksAndShoesProblem() {
        List<String> plan = StateSpacePlanningTest.names(
                new Linearize(PlanningProblemFactory.socksAndShoesProblem()).execute());
        Assert.assertEquals(4, plan.size());
        Assert.assertTrue(plan.indexOf("LeftSock()") < plan.indexOf("LeftShoe()"));
        Assert.assertTrue(plan.indexOf("RightSock()") < plan.indexOf("RightShoe()"));
    }

    @Test
    public void linearizeTheCakeProblem() {
        Assert.assertEquals(Arrays.asList("Eat(Cake)", "Bake(Cake)"), StateSpacePlanningTest.names(
                new Linearize(PlanningProblemFactory.haveCakeAndEatCakeTooProblem()).execute()));
    }

    // edge cases

    @Test
    public void partialOrderPlanWithTheGoalAtTheStart() {
        PlanningProblem problem = new PlanningProblem(new State("Have(Cake)"), Utils.parse("Have(Cake)"),
                PlanningProblemFactory.haveCakeAndEatCakeTooProblem().getActionSchemas());
        PartialOrderPlanner pop = new PartialOrderPlanner(problem);
        Assert.assertTrue(pop.execute());
        Assert.assertTrue(pop.getPlan().isEmpty());
    }

    @Test
    public void linearizeNoSteps() {
        Assert.assertTrue(Linearize.linearize(new State("Have(Cake)"), new java.util.ArrayList<>()).isEmpty());
    }
    @Test
    public void partialOrderPlannerFailsWithoutAnAchiever() {
        // no action achieves Tire(Axle): its open precondition cannot be closed
        PlanningProblem tire = PlanningProblemFactory.spareTireProblem();
        PlanningProblem problem = new PlanningProblem(tire.getInitialState(), Utils.parse("Tire(Axle)"),
                tire.getActionSchemas());
        Assert.assertFalse(new PartialOrderPlanner(problem).execute());
    }
}

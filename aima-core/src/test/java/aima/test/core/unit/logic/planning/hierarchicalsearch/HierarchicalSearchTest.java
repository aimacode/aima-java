package aima.test.core.unit.logic.planning.hierarchicalsearch;

import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.PlanningProblemFactory;
import aima.core.logic.planning.State;
import aima.core.logic.planning.hierarchicalsearch.HierarchicalSearchAlgorithm;
import aima.core.logic.planning.hierarchicalsearch.HighLevelAction;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author Donato Meoli
 * @author Samagra Sharma
 */
public class HierarchicalSearchTest {
    @Test
    public void hierarchicalSearchTest() {
        HierarchicalSearchAlgorithm algo = new HierarchicalSearchAlgorithm();
        ActionSchema taxiAction = new ActionSchema("Taxi", null,
                "At(Home)",
                "~At(Home)^At(SFO)");
        for (ActionSchema action :
                algo.hierarchicalSearch(PlanningProblemFactory.goHomeToSFOProblem())) {
            Assert.assertEquals(action, taxiAction);
        }
    }

    // ported from aima-python's tests/test_planning.py
    @Test
    public void hierarchicalSearchWithTheRefinementsOfGo() {
        PlanningProblem problem = PlanningProblemFactory.goHomeToSFOProblem();
        HighLevelAction go = PlanningProblemFactory.getHlaGoHomeToSFO(problem);
        Assert.assertEquals("Go(Home, SFO)", go.getFullName());
        Assert.assertEquals(2, go.getRefinements().size());

        HierarchicalSearchAlgorithm search = new HierarchicalSearchAlgorithm();
        // both refinements start with an action applicable at home
        Assert.assertEquals(2, search.refinements(go, problem.getInitialState()).size());
        Assert.assertTrue(search.refinements(go, new State("At(SFO)")).isEmpty());
        // the plans are searched breadth first, and the refinements in their order
        List<ActionSchema> solution = search.hierarchicalSearch(problem,
                new ArrayList<>(Collections.singletonList(go)));
        Assert.assertEquals(Arrays.asList("Drive", "Shuttle"),
                solution.stream().map(ActionSchema::getName).collect(Collectors.toList()));
        Assert.assertNull(search.hierarchicalSearch(problem, new ArrayList<>()));
    }

    @Test
    public void hierarchicalSearchDropsAPlanWhosePrefixCannotBeExecuted() {
        PlanningProblem problem = PlanningProblemFactory.goHomeToSFOProblem();
        ActionSchema shuttle = problem.getActionSchemas().stream()
                .filter(a -> a.getName().equals("Shuttle")).findFirst().get();
        ActionSchema taxi = problem.getActionSchemas().stream()
                .filter(a -> a.getName().equals("Taxi")).findFirst().get();
        HighLevelAction go = PlanningProblemFactory.getHlaGoHomeToSFO(problem);
        HierarchicalSearchAlgorithm search = new HierarchicalSearchAlgorithm();
        // the shuttle cannot leave from home, so RESULT of the prefix fails
        // and no refinement of [Shuttle, Go] is a solution
        Assert.assertNull(search.hierarchicalSearch(problem, new ArrayList<>(Arrays.asList(shuttle, go))));
        // nor is the primitive plan whose second taxi starts from SFO
        Assert.assertNull(search.hierarchicalSearch(problem, new ArrayList<>(Arrays.asList(taxi, taxi))));
        Assert.assertEquals(Collections.singletonList(taxi),
                search.hierarchicalSearch(problem, new ArrayList<>(Collections.singletonList(taxi))));
    }
    @Test
    public void hierarchicalSearchWhenTheGoalHoldsAtTheStart() {
        // the empty plan is primitive and its outcome, the initial state,
        // satisfies the goal
        PlanningProblem sfo = PlanningProblemFactory.goHomeToSFOProblem();
        PlanningProblem problem = new PlanningProblem(sfo.getInitialState(),
                aima.core.logic.planning.Utils.parse("At(Home)"), sfo.getActionSchemas());
        HierarchicalSearchAlgorithm search = new HierarchicalSearchAlgorithm();
        Assert.assertEquals(Collections.emptyList(), search.hierarchicalSearch(problem, new ArrayList<>()));
        Assert.assertEquals(Collections.emptyList(), search.hierarchicalSearch(problem,
                new ArrayList<>(Collections.singletonList(PlanningProblemFactory.getHlaAct(problem)))));
    }

    @Test
    public void anHLAWithoutRefinementsCannotBeRefined() {
        // an HLA the hierarchy knows no refinement of
        PlanningProblem problem = PlanningProblemFactory.goHomeToSFOProblem();
        HighLevelAction fly = new HighLevelAction("Fly", null, "At(Home)", "~At(Home)^At(SFO)", new ArrayList<>());
        HierarchicalSearchAlgorithm search = new HierarchicalSearchAlgorithm();
        Assert.assertTrue(search.refinements(fly, problem.getInitialState()).isEmpty());
        Assert.assertNull(search.hierarchicalSearch(problem, new ArrayList<>(Collections.singletonList(fly))));
    }
}

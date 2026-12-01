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
 * @author samagra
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
}

package aima.test.core.unit.logic.planning.hierarchicalsearch;

import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;
import aima.core.logic.planning.hierarchicalsearch.AngelicHighLevelAction;
import aima.core.logic.planning.hierarchicalsearch.AngelicSearchAlgorithm;
import aima.core.logic.planning.hierarchicalsearch.HighLevelAction;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ported from aima-python's tests/test_planning.py: ANGELIC-SEARCH.
 *
 * @author Donato Meoli
 */
public class AngelicSearchTest {

    private static final ActionSchema taxi = new ActionSchema("Taxi", null,
            "At(Home)", "At(SFO)^~At(Home)^~Have(Cash)");
    private static final ActionSchema drive = new ActionSchema("Drive", null,
            "At(Home)^Have(Car)", "At(SFOLongTermParking)^~At(Home)");
    private static final ActionSchema shuttle = new ActionSchema("Shuttle", null,
            "At(SFOLongTermParking)", "At(SFO)^~At(SFOLongTermParking)");

    // the problem of aima-python: go to SFO, keeping the cash
    private static PlanningProblem keepTheCashProblem() {
        return new PlanningProblem(new State("At(Home)^Have(Cash)^Have(Car)"), Utils.parse("At(SFO)^Have(Cash)"),
                taxi, drive, shuttle);
    }

    @SafeVarargs
    private static AngelicHighLevelAction angelicGo(List<ActionSchema>... refinements) {
        return new AngelicHighLevelAction("Go", null, "At(Home)", "$+At(SFO)^$-At(Home)",
                "At(Home)", "$+At(SFO)^~At(Home)", new ArrayList<>(Arrays.asList(refinements)));
    }

    private static List<String> names(List<ActionSchema> plan) {
        return plan.stream().map(ActionSchema::getName).collect(Collectors.toList());
    }

    @Test
    public void angelicDescriptionsExpandIntoTheirPossibleEffects() {
        AngelicHighLevelAction h = new AngelicHighLevelAction("h", null, "", "$+A^$$B", "", "A^~B", null);
        AngelicSearchAlgorithm search = new AngelicSearchAlgorithm();
        Assert.assertEquals(6, h.getOptimisticActions().size());
        Assert.assertEquals(1, h.getPessimisticActions().size());
        List<ActionSchema> plan = Collections.singletonList(h);
        // optimistic: A & B, A & ~B, A, B, ~B, nothing
        Set<State> reachable = search.reachOptimistic(new State("B"), plan);
        Assert.assertEquals(4, reachable.size());
        Assert.assertTrue(reachable.contains(new State("A^B")));
        Assert.assertTrue(reachable.contains(new State("A")));
        Assert.assertTrue(reachable.contains(new State("B")));
        Assert.assertTrue(reachable.contains(new State(new ArrayList<>())));
        Set<State> guaranteed = search.reachPessimistic(new State("B"), plan);
        Assert.assertEquals(1, guaranteed.size());
        Assert.assertTrue(guaranteed.contains(new State("A")));
    }

    @Test
    public void reachableSetsApplyEachStepOnce() {
        // the drive needs At(Home), which the taxi has left
        AngelicSearchAlgorithm search = new AngelicSearchAlgorithm();
        State home = new State("At(Home)^Have(Cash)^Have(Car)");
        Assert.assertEquals(1, search.reachOptimistic(home, Collections.singletonList(taxi)).size());
        Assert.assertTrue(search.reachOptimistic(home, Arrays.asList(taxi, drive)).isEmpty());
        Assert.assertTrue(search.isPrimitive(Arrays.asList(taxi, drive)));
        Assert.assertFalse(search.isPrimitive(Arrays.asList(taxi, angelicGo())));
    }

    @Test
    public void angelicSearchRefinesTheHLAThatWorks() {
        AngelicHighLevelAction go = angelicGo(Arrays.asList(drive, shuttle), Collections.singletonList(taxi));
        List<ActionSchema> initialPlan = Collections.singletonList(go);
        AngelicSearchAlgorithm search = new AngelicSearchAlgorithm();
        Assert.assertFalse(search.makingProgress(initialPlan, initialPlan));
        // the taxi takes the cash
        List<ActionSchema> solution = search.angelicSearch(keepTheCashProblem(), initialPlan);
        Assert.assertEquals(Arrays.asList("Drive", "Shuttle"), names(solution));
    }

    @Test
    public void angelicSearchDecomposesAGuaranteedPlan() {
        // Go refines to [Bus, Metro], where Metro is an HLA which refines to
        // Metro1 or Metro2, or to [Taxi]
        ActionSchema bus = new ActionSchema("Bus", null, "At(Home)", "At(MetroStop)^~At(Home)");
        ActionSchema metro1 = new ActionSchema("Metro1", null, "At(MetroStop)", "At(SFO)^~At(MetroStop)");
        ActionSchema metro2 = new ActionSchema("Metro2", null, "At(MetroStop)", "At(SFO)^~At(MetroStop)");
        List<List<ActionSchema>> metroRefinements = new ArrayList<>();
        metroRefinements.add(Collections.singletonList(metro1));
        metroRefinements.add(Collections.singletonList(metro2));
        HighLevelAction metro = new HighLevelAction("Metro", null, "At(MetroStop)", "At(SFO)^~At(MetroStop)",
                metroRefinements);
        ActionSchema taxiWithCash = new ActionSchema("Taxi", null,
                "At(Home)^Have(Cash)", "At(SFO)^~At(Home)^~Have(Cash)");
        AngelicHighLevelAction go = angelicGo(Arrays.asList(bus, metro), Collections.singletonList(taxiWithCash));
        PlanningProblem problem = new PlanningProblem(new State("At(Home)^Have(Cash)^Have(Car)"),
                Utils.parse("At(SFO)^Have(Cash)"), bus, metro, taxiWithCash);

        List<ActionSchema> solution = new AngelicSearchAlgorithm().angelicSearch(problem,
                Collections.singletonList(go));
        Assert.assertEquals(Arrays.asList("Bus", "Metro1"), names(solution));
        Assert.assertTrue(problem.getInitialState().result(solution).satisfies(problem.getGoal()));
    }

    @Test
    public void angelicSearchFailsWhenNoRefinementReachesTheGoal() {
        AngelicHighLevelAction go = angelicGo(Collections.singletonList(taxi));
        Assert.assertNull(new AngelicSearchAlgorithm().angelicSearch(keepTheCashProblem(),
                Collections.singletonList(go)));
    }

    @Test
    public void angelicSearchDropsAPlanWhosePrefixCannotBeExecuted() {
        // the shuttle cannot leave from home, so RESULT of the prefix fails
        AngelicHighLevelAction go = angelicGo(Arrays.asList(drive, shuttle), Collections.singletonList(taxi));
        Assert.assertNull(new AngelicSearchAlgorithm().angelicSearch(keepTheCashProblem(),
                Arrays.asList(shuttle, go)));
        Assert.assertNull(new AngelicSearchAlgorithm().angelicSearch(keepTheCashProblem(),
                Arrays.asList(drive, shuttle, shuttle)));
    }
    @Test
    public void angelicSearchWhenTheGoalHoldsAtTheStart() {
        // REACH+ of the empty plan is the initial state, a goal state, and the
        // empty plan is primitive
        PlanningProblem problem = new PlanningProblem(new State("At(Home)^Have(Cash)"), Utils.parse("Have(Cash)"),
                taxi, drive, shuttle);
        Assert.assertEquals(Collections.emptyList(),
                new AngelicSearchAlgorithm().angelicSearch(problem, new ArrayList<>()));
    }
}

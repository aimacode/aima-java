package aima.test.core.unit.logic.planning.scheduling;

import aima.core.logic.planning.scheduling.JobShopSchedulingProblem;
import aima.core.logic.planning.scheduling.ResourceAction;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Ported from aima-python's tests/test_planning.py: the
 * JOB-SHOP-SCHEDULING-PROBLEM of Figure 11.1.
 *
 * @author Donato Meoli
 */
public class JobShopSchedulingProblemTest {

    @Test
    public void jobShopScheduling() {
        JobShopSchedulingProblem problem = JobShopSchedulingProblem.jobShopProblem();
        Assert.assertEquals(2, problem.getJobs().size());
        Assert.assertEquals(Arrays.asList(30, 30, 10), problem.getJobs().get(0).stream()
                .map(ResourceAction::getDuration).collect(Collectors.toList()));
        Assert.assertEquals(Arrays.asList(60, 15, 10), problem.getJobs().get(1).stream()
                .map(ResourceAction::getDuration).collect(Collectors.toList()));
        Assert.assertEquals(6, problem.getActionSchemas().size());

        // the wheels of a car go on after its engine
        try {
            problem.act(problem.getJobs().get(0).get(1));
            Assert.fail();
        } catch (IllegalStateException e) {
            // expected
        }
        Assert.assertFalse(problem.goalTest());
        List<ResourceAction> schedule = new ArrayList<>(problem.getJobs().get(1));
        schedule.addAll(problem.getJobs().get(0));
        for (ResourceAction action : schedule)
            problem.act(action);
        Assert.assertTrue(problem.goalTest());
        Assert.assertEquals(500 - 2 * 20, (int) problem.getResources().get("LugNuts"));
        // an action is not done twice
        try {
            problem.act(problem.getJobs().get(0).get(0));
            Assert.fail();
        } catch (IllegalStateException e) {
            // expected
        }
    }

    @Test
    public void notEnoughResources() {
        JobShopSchedulingProblem problem = JobShopSchedulingProblem.jobShopProblem();
        ResourceAction addWheels1 = problem.getJobs().get(0).get(1);
        Assert.assertTrue(addWheels1.hasResources(problem.getResources()));
        Assert.assertFalse(addWheels1.hasResources(java.util.Map.of("WheelStations", 1, "LugNuts", 10)));
    }
}

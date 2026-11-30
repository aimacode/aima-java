package aima.core.logic.planning.scheduling;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;

import java.util.*;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 11.1, page
 * 402 (4th Edition: Figure 11.13).<br>
 * <br>
 *
 * <pre>
 * Jobs({AddEngine1 ≺ AddWheels1 ≺ Inspect1},
 *      {AddEngine2 ≺ AddWheels2 ≺ Inspect2})
 *
 * Resources(EngineHoists(1), WheelStations(1), Inspectors(2), LugNuts(500))
 *
 * Action(AddEngine1, DURATION:30,
 *   USE:EngineHoists(1))
 * Action(AddEngine2, DURATION:60,
 *   USE:EngineHoists(1))
 * Action(AddWheels1, DURATION:30,
 *   CONSUME:LugNuts(20), USE:WheelStations(1))
 * Action(AddWheels2, DURATION:15,
 *   CONSUME:LugNuts(20), USE:WheelStations(1))
 * Action(Inspect<sub>i</sub>, DURATION:10,
 *   USE:Inspectors(1))
 * </pre>
 * <p>
 * Figure 11.1 A job-shop scheduling problem for assembling two cars, with
 * resource constraints. The notation A ≺ B means that action A must precede
 * action B.<br>
 * <br>
 * A job-shop scheduling problem is a planning problem whose actions are grouped
 * into jobs, the actions of a job having to be executed in their order, and
 * which use and consume resources. The problem keeps the current state and the
 * available resources, so that a schedule can be executed action by action: as
 * in aima-python, each action has a precondition and an effect saying that it
 * has not been and that it has been done.
 *
 * @author Donato Meoli
 */
public class JobShopSchedulingProblem extends PlanningProblem {
    private final List<List<ResourceAction>> jobs;
    private final Map<String, Integer> resources;
    private final Set<ResourceAction> completed = new HashSet<>();
    private State currentState;

    public JobShopSchedulingProblem(State initialState, List<Literal> goal, List<List<ResourceAction>> jobs,
                                    Map<String, Integer> resources) {
        super(initialState, goal, allActions(jobs));
        this.jobs = jobs;
        this.resources = new LinkedHashMap<>(resources);
        this.currentState = initialState;
    }

    /**
     * Generates the job-shop scheduling problem of Figure 11.1 (4th Edition:
     * Figure 11.13) for assembling two cars.
     *
     * @return The job-shop scheduling problem.
     */
    public static JobShopSchedulingProblem jobShopProblem() {
        Map<String, Integer> resources = new LinkedHashMap<>();
        resources.put("EngineHoists", 1);
        resources.put("WheelStations", 1);
        resources.put("Inspectors", 2);
        resources.put("LugNuts", 500);
        ResourceAction addEngine1 = new ResourceAction("AddEngine1", "~Has(C1,E1)", "Has(C1,E1)", 30,
                Map.of("EngineHoists", 1), null);
        ResourceAction addEngine2 = new ResourceAction("AddEngine2", "~Has(C2,E2)", "Has(C2,E2)", 60,
                Map.of("EngineHoists", 1), null);
        ResourceAction addWheels1 = new ResourceAction("AddWheels1", "~Has(C1,W1)", "Has(C1,W1)", 30,
                Map.of("WheelStations", 1), Map.of("LugNuts", 20));
        ResourceAction addWheels2 = new ResourceAction("AddWheels2", "~Has(C2,W2)", "Has(C2,W2)", 15,
                Map.of("WheelStations", 1), Map.of("LugNuts", 20));
        ResourceAction inspect1 = new ResourceAction("Inspect1", "~Inspected(C1)", "Inspected(C1)", 10,
                Map.of("Inspectors", 1), null);
        ResourceAction inspect2 = new ResourceAction("Inspect2", "~Inspected(C2)", "Inspected(C2)", 10,
                Map.of("Inspectors", 1), null);
        List<List<ResourceAction>> jobs = new ArrayList<>();
        jobs.add(Arrays.asList(addEngine1, addWheels1, inspect1));
        jobs.add(Arrays.asList(addEngine2, addWheels2, inspect2));
        return new JobShopSchedulingProblem(
                new State("Car(C1)^Car(C2)^Wheels(W1)^Wheels(W2)^Engine(E1)^Engine(E2)"),
                Utils.parse("Has(C1,W1)^Has(C1,E1)^Inspected(C1)^Has(C2,W2)^Has(C2,E2)^Inspected(C2)"),
                jobs, resources);
    }

    /**
     * @return the jobs, each a list of actions to be executed in their order.
     */
    public List<List<ResourceAction>> getJobs() {
        return jobs;
    }

    /**
     * @return the quantities of the resources available now.
     */
    public Map<String, Integer> getResources() {
        return Collections.unmodifiableMap(resources);
    }

    public State getCurrentState() {
        return currentState;
    }

    /**
     * Executes the action in the current state, consuming the resources it
     * consumes.
     *
     * @param action an action of the problem.
     * @throws IllegalStateException if the resources are not enough, if an
     *                               action preceding it in its job has not
     *                               been executed, or if its precondition does
     *                               not hold.
     */
    public void act(ResourceAction action) {
        if (!action.hasResources(resources))
            throw new IllegalStateException("Not enough resources to execute " + action.getName());
        if (!inOrder(action))
            throw new IllegalStateException("Can't execute " + action.getName()
                    + " - execute prerequisite actions first");
        if (!currentState.isApplicable(action))
            throw new IllegalStateException("The precondition of " + action.getName() + " does not hold");
        currentState = currentState.result(action);
        for (Map.Entry<String, Integer> consume : action.getConsumes().entrySet())
            resources.put(consume.getKey(), resources.getOrDefault(consume.getKey(), 0) - consume.getValue());
        completed.add(action);
    }

    /**
     * @return true if the current state satisfies the goal.
     */
    public boolean goalTest() {
        return currentState.satisfies(getGoal());
    }

    // PRIVATE

    private static Set<ActionSchema> allActions(List<List<ResourceAction>> jobs) {
        Set<ActionSchema> result = new LinkedHashSet<>();
        for (List<ResourceAction> job : jobs)
            result.addAll(job);
        return result;
    }

    // All the actions which precede the given one in its job have been executed.
    private boolean inOrder(ResourceAction action) {
        for (List<ResourceAction> job : jobs) {
            int index = job.indexOf(action);
            if (index >= 0)
                return completed.containsAll(job.subList(0, index));
        }
        return true;
    }
}

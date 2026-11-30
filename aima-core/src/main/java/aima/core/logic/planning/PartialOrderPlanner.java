package aima.core.logic.planning;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.util.datastructure.Pair;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): section 10.4.4,
 * page 387, and Figure 10.13 (4th Edition: section 11.2.4).<br>
 * <br>
 * Partial-order planning searches the space of plans rather than the space of
 * states. A partially ordered plan is a set of actions, a set of ordering
 * constraints A &prec; B (A before B), a set of causal links A --p--&gt; B (A
 * achieves the precondition p of B, which no action may negate between A and
 * B) and a set of open preconditions. The initial plan has the actions Start,
 * whose effects are the literals of the initial state (under the closed-world
 * assumption), and Finish, whose preconditions are the goal, with
 * Start &prec; Finish and the goal as the open preconditions. The planner
 * repeatedly
 * <ol>
 * <li>resolves a threat to a causal link, i.e. an action C that negates p and
 * may come between A and B, by demotion (C &prec; A) or promotion
 * (B &prec; C);</li>
 * <li>otherwise picks an open precondition p of an action B (the one with the
 * fewest achievers) and an action A that achieves it, either already in the
 * plan or a new ground action (whose preconditions become open), and adds
 * A &prec; B and the causal link A --p--&gt; B;</li>
 * </ol>
 * until no open precondition is left. As in aima-python, the choices of the
 * achiever and of the resolution of each threat are backtracking points; the
 * search is an iterative deepening on the number of actions of the plan, with a
 * bound on the expansions of each iteration, so the planner returns a short
 * plan and does not depend on the order of hash sets.
 *
 * @author Donato Meoli
 */
public class PartialOrderPlanner {

    /**
     * A causal link A --p--&gt; B: the action A achieves the precondition p of
     * the action B.
     */
    public static class CausalLink {
        private final ActionSchema from;
        private final Literal precondition;
        private final ActionSchema to;

        public CausalLink(ActionSchema from, Literal precondition, ActionSchema to) {
            this.from = from;
            this.precondition = precondition;
            this.to = to;
        }

        public ActionSchema getFrom() {
            return from;
        }

        public Literal getPrecondition() {
            return precondition;
        }

        public ActionSchema getTo() {
            return to;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj)
                return true;
            if (obj == null || getClass() != obj.getClass())
                return false;
            CausalLink other = (CausalLink) obj;
            return from.equals(other.from) && precondition.equals(other.precondition) && to.equals(other.to);
        }

        @Override
        public int hashCode() {
            return Objects.hash(from, precondition, to);
        }

        @Override
        public String toString() {
            return from.getFullName() + " --" + precondition + "--> " + to.getFullName();
        }
    }

    /**
     * An open precondition, the action that needs it and its achievers.
     */
    public static class OpenPrecondition {
        private final Literal precondition;
        private final ActionSchema action;
        private final List<ActionSchema> achievers;

        public OpenPrecondition(Literal precondition, ActionSchema action, List<ActionSchema> achievers) {
            this.precondition = precondition;
            this.action = action;
            this.achievers = achievers;
        }

        public Literal getPrecondition() {
            return precondition;
        }

        public ActionSchema getAction() {
            return action;
        }

        public List<ActionSchema> getAchievers() {
            return achievers;
        }
    }

    private static final int MAX_PLAN_ACTIONS = 12;
    private static final int MAX_EXPANSIONS = 20000;

    private final ActionSchema start;
    private final ActionSchema finish;
    private final List<ActionSchema> expandedActions;

    private Set<ActionSchema> actions = new LinkedHashSet<>();
    private Set<Pair<ActionSchema, ActionSchema>> constraints = new LinkedHashSet<>();
    private List<CausalLink> causalLinks = new ArrayList<>();
    private Set<Pair<Literal, ActionSchema>> agenda = new LinkedHashSet<>();
    private int budget;

    public PartialOrderPlanner(PlanningProblem problem) {
        start = new ActionSchema("Start", null, new ArrayList<>(),
                problem.getClosedWorldLiterals(problem.getInitialState()));
        finish = new ActionSchema("Finish", null, problem.getGoal(), new ArrayList<>());
        actions.add(start);
        actions.add(finish);
        constraints.add(new Pair<>(start, finish));
        for (Literal precondition : finish.getPrecondition())
            agenda.add(new Pair<>(precondition, finish));
        expandedActions = problem.getReachableActions();
    }

    public ActionSchema getStart() {
        return start;
    }

    public ActionSchema getFinish() {
        return finish;
    }

    public Set<ActionSchema> getActions() {
        return Collections.unmodifiableSet(actions);
    }

    /**
     * @return the ordering constraints, each a pair (A, B) for A &prec; B.
     */
    public Set<Pair<ActionSchema, ActionSchema>> getConstraints() {
        return Collections.unmodifiableSet(constraints);
    }

    public List<CausalLink> getCausalLinks() {
        return causalLinks;
    }

    /**
     * Finds the open precondition with the fewest achieving actions (a
     * most-constrained-variable heuristic), ties broken by name.
     *
     * @return the open precondition, the action that needs it and its
     * achievers (in the plan or not), or null if some open precondition has
     * no achiever, a dead end for the current plan.
     */
    public OpenPrecondition findOpenPrecondition() {
        List<ActionSchema> possibleActions = sorted(actions);
        for (ActionSchema action : expandedActions)
            if (!actions.contains(action))
                possibleActions.add(action);
        List<Pair<Literal, ActionSchema>> sortedAgenda = new ArrayList<>(agenda);
        sortedAgenda.sort(Comparator.comparing((Pair<Literal, ActionSchema> e) -> e.getFirst().toString())
                .thenComparing(e -> key(e.getSecond())));
        Map<Literal, List<ActionSchema>> achievers = new HashMap<>();
        Pair<Literal, ActionSchema> chosen = null;
        for (Pair<Literal, ActionSchema> entry : sortedAgenda) {
            Literal precondition = entry.getFirst();
            if (achievers.containsKey(precondition))
                continue;
            List<ActionSchema> list = possibleActions.stream()
                    .filter(a -> a.getEffect().contains(precondition)).collect(Collectors.toList());
            if (list.isEmpty())
                return null;
            achievers.put(precondition, list);
            if (chosen == null || list.size() < achievers.get(chosen.getFirst()).size())
                chosen = entry;
        }
        if (chosen == null)
            return null;
        return new OpenPrecondition(chosen.getFirst(), chosen.getSecond(), achievers.get(chosen.getFirst()));
    }

    /**
     * Runs the planner.
     *
     * @return true if a plan was found; it is then given by the actions, the
     * constraints and the causal links of the planner.
     */
    public boolean execute() {
        Snapshot pristine = snapshot();
        for (int limit = 1; limit <= MAX_PLAN_ACTIONS; limit++) {
            restore(pristine);
            budget = MAX_EXPANSIONS;
            if (search(limit))
                return true;
        }
        restore(pristine);
        return false;
    }

    /**
     * @return the actions of the plan in levels: each level holds the actions
     * (sorted by name) whose predecessors are all in the previous levels,
     * from Start to Finish.
     */
    public List<List<ActionSchema>> toposort() {
        List<List<ActionSchema>> levels = new ArrayList<>();
        Set<ActionSchema> placed = new HashSet<>();
        List<ActionSchema> remaining = sorted(actions);
        while (!remaining.isEmpty()) {
            List<ActionSchema> level = remaining.stream()
                    .filter(a -> constraints.stream().allMatch(c -> !c.getSecond().equals(a)
                            || c.getFirst().equals(a) || placed.contains(c.getFirst())))
                    .collect(Collectors.toList());
            if (level.isEmpty())
                throw new IllegalStateException("The ordering constraints are cyclic");
            levels.add(level);
            placed.addAll(level);
            remaining = remaining.stream().filter(a -> !placed.contains(a)).collect(Collectors.toList());
        }
        return levels;
    }

    /**
     * @return a linearization of the plan, Start and Finish excluded.
     */
    public List<ActionSchema> getPlan() {
        return toposort().stream().flatMap(List::stream)
                .filter(a -> !a.equals(start) && !a.equals(finish)).collect(Collectors.toList());
    }

    /**
     * @param graph the edges of a directed graph.
     * @return true if the directed graph has a cycle.
     */
    public static <T> boolean cyclic(Collection<Pair<T, T>> graph) {
        Map<T, List<T>> successors = new LinkedHashMap<>();
        for (Pair<T, T> edge : graph)
            successors.computeIfAbsent(edge.getFirst(), k -> new ArrayList<>()).add(edge.getSecond());
        Set<T> path = new HashSet<>();
        Set<T> done = new HashSet<>();
        for (T vertex : new ArrayList<>(successors.keySet()))
            if (visit(vertex, successors, path, done))
                return true;
        return false;
    }

    /**
     * @return true if the effect negates the precondition.
     */
    public static boolean isThreat(Literal precondition, Literal effect) {
        return effect.equals(precondition.getComplementaryLiteral());
    }

    // PRIVATE

    private static <T> boolean visit(T vertex, Map<T, List<T>> successors, Set<T> path, Set<T> done) {
        if (done.contains(vertex))
            return false;
        path.add(vertex);
        for (T next : successors.getOrDefault(vertex, Collections.emptyList()))
            if (path.contains(next) || visit(next, successors, path, done))
                return true;
        path.remove(vertex);
        done.add(vertex);
        return false;
    }

    private static String key(ActionSchema action) {
        return action.getFullName() + " " + action;
    }

    private static List<ActionSchema> sorted(Collection<ActionSchema> actions) {
        List<ActionSchema> result = new ArrayList<>(actions);
        result.sort(Comparator.comparing(PartialOrderPlanner::key));
        return result;
    }

    // Adds the ordering if it is allowed (nothing before Start or after Finish)
    // and keeps the constraints acyclic.
    private Set<Pair<ActionSchema, ActionSchema>> addConstraint(Pair<ActionSchema, ActionSchema> constraint,
                                                                Set<Pair<ActionSchema, ActionSchema>> current) {
        if (constraint.getFirst().equals(finish) || constraint.getSecond().equals(start))
            return current;
        Set<Pair<ActionSchema, ActionSchema>> result = new LinkedHashSet<>(current);
        result.add(constraint);
        return cyclic(result) ? current : result;
    }

    // True if the constraints force target after source.
    private boolean reachable(ActionSchema source, ActionSchema target) {
        Deque<ActionSchema> stack = new ArrayDeque<>();
        Set<ActionSchema> seen = new HashSet<>();
        stack.push(source);
        while (!stack.isEmpty()) {
            ActionSchema node = stack.pop();
            if (node.equals(target))
                return true;
            if (!seen.add(node))
                continue;
            for (Pair<ActionSchema, ActionSchema> c : constraints)
                if (c.getFirst().equals(node))
                    stack.push(c.getSecond());
        }
        return false;
    }

    // A causal link threatened by an action not yet ordered before its source
    // or after its target, or null.
    private Pair<ActionSchema, CausalLink> openThreat() {
        List<ActionSchema> sortedActions = sorted(actions);
        for (CausalLink link : causalLinks) {
            for (ActionSchema action : sortedActions) {
                if (action.equals(link.getFrom()) || action.equals(link.getTo()))
                    continue;
                if (action.getEffect().stream().anyMatch(e -> isThreat(link.getPrecondition(), e))
                        && !(reachable(action, link.getFrom()) || reachable(link.getTo(), action)))
                    return new Pair<>(action, link);
            }
        }
        return null;
    }

    private static class Snapshot {
        final Set<ActionSchema> actions;
        final Set<Pair<ActionSchema, ActionSchema>> constraints;
        final List<CausalLink> causalLinks;
        final Set<Pair<Literal, ActionSchema>> agenda;

        Snapshot(Set<ActionSchema> actions, Set<Pair<ActionSchema, ActionSchema>> constraints,
                 List<CausalLink> causalLinks, Set<Pair<Literal, ActionSchema>> agenda) {
            this.actions = new LinkedHashSet<>(actions);
            this.constraints = new LinkedHashSet<>(constraints);
            this.causalLinks = new ArrayList<>(causalLinks);
            this.agenda = new LinkedHashSet<>(agenda);
        }
    }

    private Snapshot snapshot() {
        return new Snapshot(actions, constraints, causalLinks, agenda);
    }

    private void restore(Snapshot s) {
        actions = new LinkedHashSet<>(s.actions);
        constraints = new LinkedHashSet<>(s.constraints);
        causalLinks = new ArrayList<>(s.causalLinks);
        agenda = new LinkedHashSet<>(s.agenda);
    }

    // Completes the partial plan, backtracking on failure, with at most limit
    // actions besides Start and Finish.
    private boolean search(int limit) {
        if (budget <= 0)
            return false;
        budget--;

        // first, resolve a threat to a causal link, by demotion or promotion
        Pair<ActionSchema, CausalLink> threat = openThreat();
        if (threat != null) {
            ActionSchema action = threat.getFirst();
            CausalLink link = threat.getSecond();
            Snapshot saved = snapshot();
            List<Pair<ActionSchema, ActionSchema>> orderings = Arrays.asList(
                    new Pair<>(action, link.getFrom()), new Pair<>(link.getTo(), action));
            for (Pair<ActionSchema, ActionSchema> ordering : orderings) {
                Set<Pair<ActionSchema, ActionSchema>> newConstraints = addConstraint(ordering, constraints);
                if (newConstraints.contains(ordering)) {
                    constraints = newConstraints;
                    if (search(limit))
                        return true;
                }
                restore(saved);
            }
            return false;
        }

        // no threats: a plan without open preconditions is a solution
        if (agenda.isEmpty())
            return true;

        OpenPrecondition open = findOpenPrecondition();
        if (open == null)
            return false;
        Literal g = open.getPrecondition();
        ActionSchema act1 = open.getAction();
        int introduced = actions.size() - 2;
        Snapshot before = snapshot();
        List<ActionSchema> candidates = open.getAchievers().stream().distinct()
                .sorted(Comparator.comparing((ActionSchema a) -> actions.contains(a) ? 0 : 1)
                        .thenComparing(PartialOrderPlanner::key))
                .collect(Collectors.toList());
        for (ActionSchema act0 : candidates) {
            // an action cannot achieve its own precondition (e.g. Remove(Spare,
            // Ground) of the spare tire problem, whose effect At(Spare, Ground)
            // is also its precondition)
            if (act0.equals(act1))
                continue;
            boolean isNew = !actions.contains(act0);
            if (isNew && introduced >= limit)
                continue;
            agenda.remove(new Pair<>(g, act1));
            actions.add(act0);
            constraints = addConstraint(new Pair<>(start, act0), constraints);
            constraints = addConstraint(new Pair<>(act0, act1), constraints);
            // the causal link requires act0 after Start and before act1
            if (reachable(act0, act1) && (act0.equals(start) || reachable(start, act0))) {
                CausalLink link = new CausalLink(act0, g, act1);
                if (!causalLinks.contains(link))
                    causalLinks.add(link);
                if (isNew)
                    for (Literal precondition : act0.getPrecondition())
                        agenda.add(new Pair<>(precondition, act0));
                if (search(limit))
                    return true;
            }
            restore(before);
        }
        return false;
    }
}

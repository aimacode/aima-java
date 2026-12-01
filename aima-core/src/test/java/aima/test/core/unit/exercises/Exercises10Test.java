package aima.test.core.unit.exercises;

import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.ast.Constant;
import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.ForwardStateSpaceSearchProblem;
import aima.core.logic.planning.Graph;
import aima.core.logic.planning.GraphPlanAlgorithm;
import aima.core.logic.planning.Level;
import aima.core.logic.planning.Linearize;
import aima.core.logic.planning.PartialOrderPlanner;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.PlanningProblemFactory;
import aima.core.logic.planning.State;
import aima.core.logic.planning.Utils;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.AStarSearch;
import aima.core.search.uninformed.BreadthFirstSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Tests for the exercises of chapter 10 (Classical Planning).
 */
public class Exercises10Test {

	// 10-Classical-Planning/ex_3
	@Test
	public void testCh10Ex03() {
		State state = new State("At(P1,JFK)^At(P2,SFO)^Plane(P1)^Plane(P2)^Airport(JFK)^Airport(SFO)");
		PlanningProblem cargo = PlanningProblemFactory.airCargoTransportProblem();
		PlanningProblem p = new PlanningProblem(state, Utils.parse("At(P1,SFO)"), cargo.getActionSchemas());
		Set<ActionSchema> applicable = new HashSet<>();
		ActionSchema fly = null;
		for (ActionSchema a : p.getActionSchemas())
			if (a.getName().equals("Fly"))
				fly = a;
		for (ActionSchema a : p.getPropositionalisedActions())
			if (a.getName().equals("Fly") && state.isApplicable(a))
				applicable.add(a);
		// enumerated from the facts: a plane flies from where it is to any other airport
		Set<ActionSchema> expected = new HashSet<>();
		String[][] at = { { "P1", "JFK" }, { "P2", "SFO" } };
		for (String[] pa : at)
			for (String to : new String[] { "JFK", "SFO" })
				if (!to.equals(pa[1]))
					expected.add(fly.getActionBySubstitution(
							Arrays.asList(new Constant(pa[0]), new Constant(pa[1]), new Constant(to))));
		Assert.assertEquals(expected, applicable);
	}

	private static boolean reachesGoal(PlanningProblem p, List<ActionSchema> plan) {
		return Linearize.isExecutable(p.getInitialState(), plan)
				&& p.getInitialState().result(plan).satisfies(p.getGoal());
	}

	private static List<ActionSchema> forwardPlan(PlanningProblem problem) {
		ForwardStateSpaceSearchProblem search = new ForwardStateSpaceSearchProblem(problem);
		return new AStarSearch<>(new GraphSearch<>(), search.getHeuristicFunction()).findActions(search).get();
	}

	/** Executes the actions while they are applicable. */
	private static State execute(State s, List<ActionSchema> plan) {
		for (ActionSchema a : plan) {
			if (!s.isApplicable(a))
				break;
			s = s.result(a);
		}
		return s;
	}

	// 10-Classical-Planning/ex_8
	@Test
	public void testCh10Ex08() {
		PlanningProblem sussman = PlanningProblemFactory.threeBlockTowerProblem();
		Assert.assertTrue(reachesGoal(sussman, forwardPlan(sussman)));
		GraphPlanAlgorithm graphPlan = new GraphPlanAlgorithm();
		List<List<ActionSchema>> steps = graphPlan.graphPlan(sussman);
		Assert.assertTrue(reachesGoal(sussman, Linearize.linearize(sussman.getInitialState(), steps)));
		PartialOrderPlanner pop = new PartialOrderPlanner(PlanningProblemFactory.threeBlockTowerProblem());
		Assert.assertTrue(pop.execute());
		Assert.assertTrue(reachesGoal(sussman, pop.getPlan()));
		// a plan per subgoal, each found from the initial state
		List<Literal> goal = sussman.getGoal();
		List<List<ActionSchema>> subplans = new ArrayList<>();
		for (Literal g : goal) {
			PlanningProblem sub = new PlanningProblem(sussman.getInitialState(), Arrays.asList(g),
					sussman.getActionSchemas());
			List<ActionSchema> plan = forwardPlan(sub);
			Assert.assertTrue(reachesGoal(sub, plan));
			subplans.add(plan);
		}
		for (int first = 0; first < 2; first++) {
			List<ActionSchema> concatenated = new ArrayList<>(subplans.get(first));
			concatenated.addAll(subplans.get(1 - first));
			State end = execute(sussman.getInitialState(), concatenated);
			Assert.assertFalse(end.satisfies(goal));
		}
	}

	// 10-Classical-Planning/ex_10
	@Test
	public void testCh10Ex10() {
		PlanningProblem cargo = PlanningProblemFactory.airCargoTransportProblem();
		Graph graph = new Graph(cargo);
		for (int i = 0; i < 3; i++)
			graph.expand(cargo);
		Set<Literal> level0 = new HashSet<>(graph.getLiteralLevel(0).getLevelObjects());
		Assert.assertTrue(level0.containsAll(cargo.getInitialState().getFluents()));
		for (Literal l : level0)
			if (l.isPositiveLiteral())
				Assert.assertTrue(cargo.getInitialState().getFluents().contains(l));
		for (int i = 1; i < graph.numLevels(); i++) {
			Level<Literal, ActionSchema> level = graph.getLiteralLevel(i);
			Assert.assertTrue(level.getLevelObjects().containsAll(graph.getLiteralLevel(i - 1).getLevelObjects()));
			assertSymmetric(level.getMutexLinks());
			assertSymmetric(graph.getActionLevel(i - 1).getMutexLinks());
		}
	}

	private static <T> void assertSymmetric(Map<T, List<T>> mutex) {
		for (Map.Entry<T, List<T>> e : mutex.entrySet())
			for (T other : e.getValue())
				Assert.assertTrue(mutex.containsKey(other) && mutex.get(other).contains(e.getKey()));
	}

	// ---- partial exercises ----

	// 10-Classical-Planning/ex_11
	@Test
	public void testCh10Ex11() {
		PlanningProblem tire = PlanningProblemFactory.spareTireProblem();
		Graph graph = new Graph(tire);
		while (!graph.levelledOff())
			graph.expand(tire);
		Set<Literal> last = new HashSet<>(graph.getLiteralLevel(graph.numLevels() - 1).getLevelObjects());
		for (Literal atom : tire.getAtoms()) {
			PlanningProblem sub = new PlanningProblem(tire.getInitialState(), Arrays.asList(atom),
					tire.getActionSchemas());
			Optional<List<ActionSchema>> plan = new BreadthFirstSearch<List<Literal>, ActionSchema>()
					.findActions(new ForwardStateSpaceSearchProblem(sub));
			if (!last.contains(atom))
				Assert.assertFalse(atom.toString(), plan.isPresent());
			else if (plan.isPresent())
				Assert.assertTrue(atom.toString(), graph.getFirstLevelOfOccurrence(atom) <= plan.get().size());
		}
	}
}

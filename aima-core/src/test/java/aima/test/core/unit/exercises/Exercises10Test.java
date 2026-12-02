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
import aima.core.logic.fol.parsing.ast.Term;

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
		// as in the community answer: two flights, and two more with from = to, which the preconditions allow;
		// the ground actions of the library skip them, as they give distinct constants to distinct variables
		for (String[] pa : at)
			Assert.assertTrue(state.isApplicable(fly.getActionBySubstitution(
					Arrays.asList(new Constant(pa[0]), new Constant(pa[1]), new Constant(pa[1])))));
		Assert.assertEquals(2, applicable.size());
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
		// as in the community answer: the three-step plan, and the subplans of the noninterleaved planner, which
		// plans for one subgoal and then, from the state it reaches, for the other
		Assert.assertEquals(Arrays.asList("MoveToTable(C, A)", "Move(B, Table, C)", "Move(A, Table, B)"),
				names(bfsPlan(sussman)));
		java.util.Map<String, List<List<String>>> noninterleaved = new java.util.TreeMap<>();
		for (int first = 0; first < 2; first++) {
			State s = sussman.getInitialState();
			List<List<String>> plans = new ArrayList<>();
			for (Literal g : Arrays.asList(goal.get(first), goal.get(1 - first))) {
				List<ActionSchema> plan = bfsPlan(new PlanningProblem(s, Arrays.asList(g), sussman.getActionSchemas()));
				plans.add(names(plan));
				s = s.result(plan);
			}
			noninterleaved.put(goal.get(first).toString(), plans);
		}
		Assert.assertEquals(Arrays.asList(Arrays.asList("MoveToTable(C, A)", "Move(A, Table, B)"),
				Arrays.asList("MoveToTable(A, B)", "Move(B, Table, C)")), noninterleaved.get("On(A,B)"));
		Assert.assertEquals(Arrays.asList(Arrays.asList("Move(B, Table, C)"),
				Arrays.asList("MoveToTable(B, C)", "MoveToTable(C, A)", "Move(A, Table, B)")), noninterleaved.get("On(B,C)"));
	}

	/** A shortest plan, by breadth-first search in the state space. */
	private static List<ActionSchema> bfsPlan(PlanningProblem problem) {
		return new BreadthFirstSearch<List<Literal>, ActionSchema>()
				.findActions(new ForwardStateSpaceSearchProblem(problem)).get();
	}

	private static List<String> names(List<ActionSchema> plan) {
		List<String> result = new ArrayList<>();
		for (ActionSchema a : plan)
			result.add(a.getFullName());
		return result;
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
		// a literal and its negation are mutex (inconsistent support), as are At(C1, SFO) and In(C1, P1), whose
		// only supports are the persistence of the one and Load
		Level<Literal, ActionSchema> s1 = graph.getLiteralLevel(1);
		Literal atC1 = Utils.parse("At(C1,SFO)").get(0);
		Assert.assertTrue(s1.getMutexLinks().get(atC1).contains(Utils.parse("~At(C1,SFO)").get(0)));
		Assert.assertTrue(s1.getMutexLinks().get(atC1).contains(Utils.parse("In(C1,P1)").get(0)));
		// as in the community answer: literals per level, actions per level (besides the persistence actions), the
		// 16 mutexes of S1, and the goal first in S3
		List<Integer> literals = new ArrayList<>(), actions = new ArrayList<>();
		for (int i = 0; i < 3; i++)
			literals.add(graph.getLiteralLevel(i).getLevelObjects().size());
		for (int i = 0; i < 2; i++)
			actions.add((int) graph.getActionLevel(i).getLevelObjects().stream().filter(a -> !a.isNoOp()).count());
		Assert.assertEquals(Arrays.asList(10, 18, 24), literals);
		Assert.assertEquals(Arrays.asList(4, 10), actions);
		int pairs = 0;
		for (List<Literal> mutex : s1.getMutexLinks().values())
			pairs += mutex.size();
		Assert.assertEquals(16, pairs / 2);
		List<Literal> goal = cargo.getGoal();
		for (Literal g : goal) {
			Assert.assertFalse(graph.getLiteralLevel(2).getLevelObjects().contains(g));
			Assert.assertTrue(graph.getLiteralLevel(3).getLevelObjects().contains(g));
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
		// as in the community answer: the literals of the graph of the cake problem level off after one level, at
		// three literals, and Eaten(Cake) takes one action
		PlanningProblem cake = PlanningProblemFactory.haveCakeAndEatCakeTooProblem();
		Graph cakeGraph = new Graph(cake);
		while (!cakeGraph.levelledOff())
			cakeGraph.expand(cake);
		Set<Literal> finalLevel = new HashSet<>(cakeGraph.getLiteralLevel(cakeGraph.numLevels() - 1).getLevelObjects());
		Assert.assertEquals(new HashSet<>(Utils.parse("Have(Cake)^Eaten(Cake)^~Have(Cake)")), finalLevel);
		Assert.assertEquals(finalLevel, new HashSet<>(cakeGraph.getLiteralLevel(1).getLevelObjects()));
		Assert.assertEquals(1, bfsPlan(new PlanningProblem(cake.getInitialState(), Utils.parse("Eaten(Cake)"),
				cake.getActionSchemas())).size());
	}

	// ---- parity with the other ports ----

	private static List<Term> vars(String... names) {
		List<Term> result = new ArrayList<>();
		for (String n : names)
			result.add(new aima.core.logic.fol.parsing.ast.Variable(n));
		return result;
	}

	/** The states along the plan, from the initial one, each action applicable when it is taken. */
	private static List<State> trace(PlanningProblem p, List<ActionSchema> plan) {
		List<State> states = new ArrayList<>(Arrays.asList(p.getInitialState()));
		for (ActionSchema a : plan) {
			State s = states.get(states.size() - 1);
			Assert.assertTrue(a.toString(), s.isApplicable(a));
			states.add(s.result(a));
		}
		Assert.assertTrue(states.get(states.size() - 1).satisfies(p.getGoal()));
		return states;
	}

	// 10-Classical-Planning/ex_1
	@Test
	public void testCh10Ex01() {
		PlanningProblem p = new PlanningProblem(
				new State("At(Robot,R1)^At(O1,R1)^At(O2,R1)^EmptyHand^Room(R1)^Room(R2)^Obj(O1)^Obj(O2)"),
				Utils.parse("At(O1,R2)^At(O2,R2)"),
				new ActionSchema("Go", vars("x", "y"), "At(Robot,x)^Room(x)^Room(y)", "~At(Robot,x)^At(Robot,y)"),
				new ActionSchema("Pick", vars("o", "x"), "At(Robot,x)^At(o,x)^EmptyHand^Obj(o)^Room(x)",
						"~At(o,x)^Holding(o)^~EmptyHand"),
				new ActionSchema("Drop", vars("o", "x"), "At(Robot,x)^Holding(o)^Obj(o)^Room(x)",
						"At(o,x)^~Holding(o)^EmptyHand"));
		for (State s : trace(p, forwardPlan(p)))
			Assert.assertTrue(s.getFluents().stream().filter(l -> l.getAtomicSentence().getSymbolicName().equals("Holding"))
					.count() <= 1);
		// as in the community answer: one object at a time, so three trips
		List<String> actions = new ArrayList<>();
		for (ActionSchema a : bfsPlan(p))
			actions.add(a.getName());
		java.util.Collections.sort(actions);
		Assert.assertEquals(Arrays.asList("Drop", "Drop", "Go", "Go", "Go", "Pick", "Pick"), actions);
	}

	// 10-Classical-Planning/ex_4
	@Test
	public void testCh10Ex04() {
		PlanningProblem p = new PlanningProblem(
				new State("At(Monkey,A)^At(Bananas,B)^At(Box,C)^Low^Box(Box)^Banana(Bananas)^Place(A)^Place(B)^Place(C)"),
				Utils.parse("Have(Bananas)"),
				new ActionSchema("Go", vars("x", "y"), "At(Monkey,x)^Low^Place(x)^Place(y)",
						"At(Monkey,y)^~At(Monkey,x)"),
				new ActionSchema("Push", vars("b", "x", "y"), "At(Monkey,x)^At(b,x)^Low^Box(b)^Place(x)^Place(y)",
						"At(Monkey,y)^At(b,y)^~At(Monkey,x)^~At(b,x)"),
				new ActionSchema("ClimbUp", vars("b", "x"), "At(Monkey,x)^At(b,x)^Low^Box(b)^Place(x)", "High^~Low"),
				new ActionSchema("ClimbDown", vars("b", "x"), "At(Monkey,x)^At(b,x)^High^Box(b)^Place(x)", "Low^~High"),
				new ActionSchema("Grasp", vars("o", "x"), "At(Monkey,x)^At(o,x)^High^Banana(o)^Place(x)", "Have(o)"));
		List<ActionSchema> plan = forwardPlan(p);
		trace(p, plan);
		List<String> names = new ArrayList<>();
		for (ActionSchema a : plan)
			names.add(a.getName());
		Assert.assertEquals(Arrays.asList("Go", "Push", "ClimbUp", "Grasp"), names);
		// as in the community answer: grab the bananas and leave the box where it was, in the encoding with the
		// heights of the monkey and of the objects, and a ClimbDown action
		PlanningProblem back = new PlanningProblem(
				new State("At(Monkey,A)^At(Bananas,B)^At(Box,C)^Height(Monkey,Low)^Height(Box,Low)^Height(Bananas,High)"
						+ "^Pushable(Box)^Climbable(Box)^OnFloor^Place(A)^Place(B)^Place(C)^Level(Low)^Level(High)"),
				Utils.parse("Have(Bananas)^At(Box,C)"),
				new ActionSchema("Go", vars("x", "y"), "At(Monkey,x)^OnFloor^Place(x)^Place(y)",
						"At(Monkey,y)^~At(Monkey,x)"),
				new ActionSchema("Push", vars("b", "x", "y"), "At(Monkey,x)^At(b,x)^Pushable(b)^OnFloor^Place(x)^Place(y)",
						"At(b,y)^At(Monkey,y)^~At(b,x)^~At(Monkey,x)"),
				new ActionSchema("ClimbUp", vars("b", "x"), "At(Monkey,x)^At(b,x)^Climbable(b)^OnFloor^Place(x)",
						"On(Monkey,b)^Height(Monkey,High)^~Height(Monkey,Low)^~OnFloor"),
				new ActionSchema("Grasp", vars("o", "x", "h"), "At(Monkey,x)^At(o,x)^Height(Monkey,h)^Height(o,h)^Place(x)^Level(h)",
						"Have(o)"),
				new ActionSchema("ClimbDown", vars("b"), "On(Monkey,b)^Climbable(b)",
						"~On(Monkey,b)^~Height(Monkey,High)^Height(Monkey,Low)^OnFloor"));
		Assert.assertEquals(Arrays.asList("Go(A, C)", "Push(Box, C, B)", "ClimbUp(Box, B)", "Grasp(Bananas, B, High)",
				"ClimbDown(Box)", "Push(Box, B, C)"), names(bfsPlan(back)));
	}

	// 10-Classical-Planning/ex_5
	@Test
	public void testCh10Ex05() {
		StringBuilder init = new StringBuilder(
				"At(Shakey,Room3)^On(Shakey,Floor)^At(Box1,Room1)^At(Box2,Room1)^At(Box3,Room4)^Switch(S2,Room2)"
						+ "^Box(Box1)^Box(Box2)^Box(Box3)");
		for (int r = 1; r <= 4; r++)
			init.append("^Connected(Room").append(r).append(",Corridor)^Connected(Corridor,Room").append(r).append(")");
		PlanningProblem p = new PlanningProblem(new State(init.toString()), Utils.parse("At(Box2,Room2)"),
				new ActionSchema("Go", vars("x", "y"), "At(Shakey,x)^Connected(x,y)^On(Shakey,Floor)",
						"At(Shakey,y)^~At(Shakey,x)"),
				new ActionSchema("Push", vars("b", "x", "y"), "At(Shakey,x)^At(b,x)^Box(b)^Connected(x,y)^On(Shakey,Floor)",
						"At(b,y)^At(Shakey,y)^~At(b,x)^~At(Shakey,x)"),
				new ActionSchema("ClimbUp", vars("b", "x"), "At(Shakey,x)^At(b,x)^Box(b)^On(Shakey,Floor)",
						"On(Shakey,b)^~On(Shakey,Floor)"),
				new ActionSchema("ClimbDown", vars("b"), "On(Shakey,b)^Box(b)", "On(Shakey,Floor)^~On(Shakey,b)"),
				new ActionSchema("TurnOn", vars("s", "b", "x"), "On(Shakey,b)^Box(b)^At(b,x)^Switch(s,x)^~LightOn(s)",
						"LightOn(s)"));
		trace(p, forwardPlan(p));
		// as in the community answer: in the encoding with the door D12 between the rooms, two pushes
		PlanningProblem doors = new PlanningProblem(
				new State("At(Shakey,L1)^At(Box2,L1)^In(L1,R1)^In(D12,R1)^In(D12,R2)^In(L2,R2)^Box(Box2)^OnFloor"
						+ "^Loc(L1)^Loc(D12)^Loc(L2)^Room(R1)^Room(R2)"),
				Utils.parse("At(Box2,L2)"),
				new ActionSchema("Go", vars("x", "y", "r"), "At(Shakey,x)^In(x,r)^In(y,r)^OnFloor^Loc(x)^Loc(y)^Room(r)",
						"At(Shakey,y)^~At(Shakey,x)"),
				new ActionSchema("Push", vars("b", "x", "y", "r"),
						"At(Shakey,x)^At(b,x)^Box(b)^In(x,r)^In(y,r)^OnFloor^Loc(x)^Loc(y)^Room(r)",
						"At(b,y)^At(Shakey,y)^~At(b,x)^~At(Shakey,x)"));
		Assert.assertEquals(Arrays.asList("Push(Box2, L1, D12, R1)", "Push(Box2, D12, L2, R2)"), names(bfsPlan(doors)));
	}

	// 10-Classical-Planning/ex_16
	@Test
	public void testCh10Ex16() {
		aima.core.logic.propositional.kb.KnowledgeBase kb = new aima.core.logic.propositional.kb.KnowledgeBase();
		// the successor-state axioms, and an illegal Shoot without the arrow
		kb.tell("(HaveArrow1 <=> (HaveArrow0 & ~Shoot0)) & (WumpusAlive1 <=> (WumpusAlive0 & ~(Shoot0 & HaveArrow0)))");
		kb.tell("~HaveArrow0 & Shoot0 & WumpusAlive0");
		// the state does not change
		Assert.assertTrue(kb.askWithTTEntails("~HaveArrow1 & WumpusAlive1"));
		// as in the community answer: with the arrow the same axioms kill the wumpus
		aima.core.logic.propositional.kb.KnowledgeBase armed = new aima.core.logic.propositional.kb.KnowledgeBase();
		armed.tell("(HaveArrow1 <=> (HaveArrow0 & ~Shoot0)) & (WumpusAlive1 <=> (WumpusAlive0 & ~(Shoot0 & HaveArrow0)))");
		armed.tell("HaveArrow0 & Shoot0 & WumpusAlive0");
		Assert.assertTrue(armed.askWithTTEntails("~HaveArrow1 & ~WumpusAlive1"));
	}

	/** One SAT call: states S_s_t and actions A_a_t, with the goal holding at some step up to tMax. */
	private static List<String> satPlanDisjunctive(java.util.Map<String, java.util.Map<String, String>> transitions,
			String init, String goal, int tMax) {
		List<String> states = new ArrayList<>(new java.util.TreeSet<>(transitions.keySet()));
		java.util.TreeSet<String> actionSet = new java.util.TreeSet<>();
		transitions.values().forEach(m -> actionSet.addAll(m.keySet()));
		List<String> actions = new ArrayList<>(actionSet);
		List<String> clauses = new ArrayList<>(Arrays.asList("S_" + init + "_0"));
		for (String x : states)
			if (!x.equals(init))
				clauses.add("~S_" + x + "_0");
		for (int t = 0; t < tMax; t++) {
			List<String> some = new ArrayList<>();
			for (String a : actions)
				some.add("A_" + a + "_" + t);
			clauses.add("(" + String.join(" | ", some) + ")");
			for (int i = 0; i < actions.size(); i++)
				for (int j = i + 1; j < actions.size(); j++)
					clauses.add("(~A_" + actions.get(i) + "_" + t + " | ~A_" + actions.get(j) + "_" + t + ")");
			for (String x : states)
				for (String a : actions) {
					String to = transitions.get(x).get(a);
					clauses.add("(~S_" + x + "_" + t + " | ~A_" + a + "_" + t
							+ (to == null ? "" : " | S_" + to + "_" + (t + 1)) + ")");
				}
			for (int i = 0; i < states.size(); i++)
				for (int j = i + 1; j < states.size(); j++)
					clauses.add("(~S_" + states.get(i) + "_" + (t + 1) + " | ~S_" + states.get(j) + "_" + (t + 1) + ")");
		}
		List<String> goals = new ArrayList<>();
		for (int t = 0; t <= tMax; t++)
			goals.add("S_" + goal + "_" + t);
		clauses.add("(" + String.join(" | ", goals) + ")");
		aima.core.logic.propositional.kb.data.Model model = new aima.core.logic.propositional.inference.DPLL()
				.solve(aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses
						.apply(new aima.core.logic.propositional.parsing.PLParser().parse(String.join(" & ", clauses)))
						.getClauses());
		if (model == null)
			return null;
		List<String> plan = new ArrayList<>();
		for (int t = 0; t < tMax; t++)
			for (String a : actions)
				if (Boolean.TRUE.equals(model.getValue(new aima.core.logic.propositional.parsing.ast.PropositionSymbol(
						"A_" + a + "_" + t))))
					plan.add(a);
		return plan;
	}

	// 10-Classical-Planning/ex_18
	@Test
	public void testCh10Ex18() {
		java.util.Map<String, java.util.Map<String, String>> transitions = new java.util.HashMap<>();
		String[][] t = { { "A", "A", "B" }, { "B", "A", "C" }, { "C", "B", "C" } }; // state, Left, Right
		for (String[] row : t) {
			java.util.Map<String, String> m = new java.util.HashMap<>();
			m.put("Left", row[1]);
			m.put("Right", row[2]);
			transitions.put(row[0], m);
		}
		List<String> plan = satPlanDisjunctive(transitions, "A", "C", 4);
		Assert.assertNotNull(plan);
		Assert.assertEquals(4, plan.size());
		String state = "A";
		boolean reached = false;
		for (String a : plan) {
			state = transitions.get(state).get(a);
			reached |= state.equals("C");
		}
		Assert.assertTrue(reached);
		Assert.assertNull(satPlanDisjunctive(transitions, "A", "C", 1));
		// as in the community answer: the model may go on after the goal (which state it ends in depends on the
		// model DPLL finds), and with T_max = 2 the plan is Right, Right
		Assert.assertEquals(Arrays.asList("Right", "Right"), satPlanDisjunctive(transitions, "A", "C", 2));
	}
}

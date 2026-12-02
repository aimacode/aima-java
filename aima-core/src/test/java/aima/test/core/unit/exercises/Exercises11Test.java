package aima.test.core.unit.exercises;

import aima.core.logic.planning.ActionSchema;
import aima.core.logic.planning.State;
import aima.core.logic.planning.hierarchicalsearch.AngelicHighLevelAction;
import aima.core.logic.planning.hierarchicalsearch.AngelicSearchAlgorithm;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import aima.core.logic.planning.PlanningProblem;
import aima.core.logic.planning.PlanningProblemFactory;
import java.util.HashSet;
import aima.core.search.nondeterministic.AndOrSearch;
import aima.core.search.nondeterministic.NondeterministicProblem;
import aima.core.search.nondeterministic.Plan;

/**
 * Tests for the exercises of chapter 11 (Planning and Acting in the Real World).
 */
public class Exercises11Test {

	// 11-Planning-And-Acting-In-The-Real-World/ex_5
	@Test
	public void testCh11Ex05() {
		ActionSchema taxi = new ActionSchema("Taxi", null, "At(Home)", "At(SFO)^~At(Home)^~Have(Cash)");
		ActionSchema drive = new ActionSchema("Drive", null, "At(Home)^Have(Car)", "At(SFOLongTermParking)^~At(Home)");
		ActionSchema shuttle = new ActionSchema("Shuttle", null, "At(SFOLongTermParking)",
				"At(SFO)^~At(SFOLongTermParking)");
		AngelicHighLevelAction go = new AngelicHighLevelAction("Go", null, "At(Home)", "$+At(SFO)^$-At(Home)",
				"At(Home)", "$+At(SFO)^~At(Home)", new ArrayList<>(Arrays.asList(Arrays.asList(drive, shuttle),
						Collections.singletonList(taxi))));
		AngelicHighLevelAction h = new AngelicHighLevelAction("h", null, "", "$+A^$$B", "", "A^~B", null);
		AngelicSearchAlgorithm search = new AngelicSearchAlgorithm();
		List<State> starts = Arrays.asList(new State("At(Home)^Have(Cash)^Have(Car)"), new State("At(Home)"),
				new State("B"), new State("A^B"));
		List<List<ActionSchema>> plans = Arrays.asList(Collections.singletonList(go), Collections.singletonList(h),
				Arrays.asList(h, go), Arrays.asList(go, h), Arrays.asList(taxi, h));
		int nonEmpty = 0;
		for (State s : starts)
			for (List<ActionSchema> plan : plans) {
				Set<State> optimistic = search.reachOptimistic(s, plan);
				Set<State> pessimistic = search.reachPessimistic(s, plan);
				Assert.assertTrue(optimistic.containsAll(pessimistic));
				if (!pessimistic.isEmpty())
					nonEmpty++;
			}
		Assert.assertTrue(nonEmpty > 0);
		// as in the community answer: 4 optimistic and 2 pessimistic states after the HLA, and the pessimistic set
		// contains a goal state
		AngelicHighLevelAction angelic = new AngelicHighLevelAction("Go", null, "At(Home)", "$+At(SFO)^$-At(Home)",
				"At(Home)", "$+At(SFO)^~At(Home)", null);
		State home = new State("At(Home)^Have(Cash)");
		Set<State> optimistic = search.reachOptimistic(home, Collections.singletonList(angelic));
		Set<State> pessimistic = search.reachPessimistic(home, Collections.singletonList(angelic));
		Assert.assertEquals(4, optimistic.size());
		Assert.assertEquals(2, pessimistic.size());
		Assert.assertTrue(optimistic.containsAll(pessimistic));
		Assert.assertTrue(pessimistic.stream().anyMatch(s -> s.satisfies(aima.core.logic.planning.Utils.parse("At(SFO)"))));
	}

	// ---- parity with the other ports ----

	// 11-Planning-And-Acting-In-The-Real-World/ex_7
	@Test
	public void testCh11Ex07() {
		List<aima.core.logic.fol.parsing.ast.Term> vars = new ArrayList<>();
		for (String v : new String[] { "x", "y", "v", "w" })
			vars.add(new aima.core.logic.fol.parsing.ast.Variable(v));
		PlanningProblem p = new PlanningProblem(
				new State("Value(R1,Va)^Value(R2,Vb)^Value(T,Vz)^Register(R1)^Register(R2)^Register(T)^Val(Va)^Val(Vb)^Val(Vz)"),
				aima.core.logic.planning.Utils.parse("Value(R1,Vb)^Value(R2,Va)"),
				new ActionSchema("Assign", vars, "Value(y,v)^Value(x,w)^Register(x)^Register(y)^Val(v)^Val(w)",
						"Value(x,v)^~Value(x,w)"));
		aima.core.logic.planning.ForwardStateSpaceSearchProblem search = new aima.core.logic.planning.ForwardStateSpaceSearchProblem(
				p);
		List<ActionSchema> plan = new aima.core.search.uninformed.BreadthFirstSearch<List<aima.core.logic.fol.kb.data.Literal>, ActionSchema>()
				.findActions(search).get();
		Assert.assertEquals(3, plan.size());
		State s = p.getInitialState();
		for (ActionSchema a : plan) {
			Assert.assertTrue(s.isApplicable(a));
			s = s.result(a);
		}
		Assert.assertTrue(s.satisfies(p.getGoal()));
		// the temporary register is used
		Assert.assertTrue(plan.stream().anyMatch(a -> a.getConstants().contains(new aima.core.logic.fol.parsing.ast.Constant("T"))));
		// as in the community answer: no plan with only the two registers, and T = R1; R1 = R2; R2 = T works
		PlanningProblem two = new PlanningProblem(
				new State("Value(R1,Va)^Value(R2,Vb)^Register(R1)^Register(R2)^Val(Va)^Val(Vb)"), p.getGoal(),
				p.getActionSchemas());
		Assert.assertFalse(new aima.core.search.uninformed.BreadthFirstSearch<List<aima.core.logic.fol.kb.data.Literal>, ActionSchema>()
				.findActions(new aima.core.logic.planning.ForwardStateSpaceSearchProblem(two)).isPresent());
		ActionSchema assign = p.getActionSchemas().iterator().next();
		s = p.getInitialState();
		for (String[] step : new String[][] { { "T", "R1", "Va", "Vz" }, { "R1", "R2", "Vb", "Va" }, { "R2", "T", "Va", "Vb" } }) {
			List<aima.core.logic.fol.parsing.ast.Constant> args = new ArrayList<>();
			for (String c : step)
				args.add(new aima.core.logic.fol.parsing.ast.Constant(c));
			ActionSchema a = assign.getActionBySubstitution(args);
			Assert.assertTrue(s.isApplicable(a));
			s = s.result(a);
		}
		Assert.assertTrue(s.satisfies(p.getGoal()));
	}

	/** A ground STRIPS step: preconditions, additions, deletions. */
	private static Set<String> apply(Set<String> state, List<Set<String>> step) {
		if (state == null || !state.containsAll(step.get(0)))
			return null;
		Set<String> next = new java.util.TreeSet<>(state);
		next.removeAll(step.get(2));
		next.addAll(step.get(1));
		return next;
	}

	private static Set<String> set(String... s) {
		return new java.util.TreeSet<>(Arrays.asList(s));
	}

	// 11-Planning-And-Acting-In-The-Real-World/ex_3
	@Test
	public void testCh11Ex03() {
		List<List<Set<String>>> steps = Arrays.asList(Arrays.asList(set("AtHome", "HaveCar"), set("AtParking"), set("AtHome")),
				Arrays.asList(set("AtParking"), set("AtSFO"), set("AtParking")),
				Arrays.asList(set("AtSFO", "HaveCash"), set("HaveTicket"), set("HaveCash")));
		// the HLA: a precondition is needed unless an earlier step provides it
		Set<String> pre = set(), add = set(), del = set();
		for (List<Set<String>> step : steps) {
			Set<String> need = new java.util.TreeSet<>(step.get(0));
			need.removeAll(add);
			pre.addAll(need);
			Set<String> newAdd = new java.util.TreeSet<>(add), newDel = new java.util.TreeSet<>(del);
			newAdd.removeAll(step.get(2));
			newAdd.addAll(step.get(1));
			newDel.removeAll(step.get(1));
			newDel.addAll(step.get(2));
			add = newAdd;
			del = newDel;
		}
		List<Set<String>> hla = Arrays.asList(pre, add, del);
		// as in the community answer: Pre collects the preconditions no earlier step supplies, Eff the net effect
		Assert.assertEquals(Arrays.asList(set("AtHome", "HaveCar", "HaveCash"), set("AtSFO", "HaveTicket"),
				set("AtHome", "AtParking", "HaveCash")), hla);
		List<String> fluents = new ArrayList<>(set("AtHome", "HaveCar", "AtParking", "AtSFO", "HaveCash", "HaveTicket"));
		for (int mask = 0; mask < 1 << fluents.size(); mask++) {
			Set<String> state = set();
			for (int i = 0; i < fluents.size(); i++)
				if ((mask >> i & 1) == 1)
					state.add(fluents.get(i));
			Set<String> primitive = state;
			for (List<Set<String>> step : steps)
				primitive = apply(primitive, step);
			Assert.assertEquals(primitive, apply(state, hla));
		}
	}

	/** Breadth-first plan length with the single Move(b, x, y) schema whose effects depend on x and y. */
	private static int conditionalPlanLength(Set<String> initial, Set<String> goal, List<String> blocks) {
		java.util.ArrayDeque<Set<String>> frontier = new java.util.ArrayDeque<>(Collections.singleton(initial));
		java.util.Map<Set<String>, Integer> depth = new java.util.HashMap<>();
		depth.put(initial, 0);
		List<String> places = new ArrayList<>(blocks);
		places.add("Table");
		while (!frontier.isEmpty()) {
			Set<String> s = frontier.poll();
			if (s.containsAll(goal))
				return depth.get(s);
			for (String b : blocks)
				for (String x : places)
					for (String y : places) {
						if (b.equals(x) || b.equals(y) || x.equals(y) || !s.contains("On(" + b + "," + x + ")")
								|| !s.contains("Clear(" + b + ")") || !(y.equals("Table") || s.contains("Clear(" + y + ")")))
							continue;
						Set<String> next = new java.util.TreeSet<>(s);
						next.remove("On(" + b + "," + x + ")");
						next.add("On(" + b + "," + y + ")");
						if (!x.equals("Table"))
							next.add("Clear(" + x + ")");
						if (!y.equals("Table"))
							next.remove("Clear(" + y + ")");
						if (!depth.containsKey(next)) {
							depth.put(next, depth.get(s) + 1);
							frontier.add(next);
						}
					}
		}
		return -1;
	}

	// 11-Planning-And-Acting-In-The-Real-World/ex_10
	@Test
	public void testCh11Ex10() {
		String[][] problems = { { "On(C,A)^On(A,Table)^On(B,Table)^Clear(C)^Clear(B)", "On(A,B)^On(B,C)", "ABC" },
				{ "On(A,B)^On(B,Table)^Clear(A)", "On(B,A)", "AB" } };
		List<Integer> lengths = new ArrayList<>();
		for (String[] pr : problems) {
			String[] blocks = pr[2].split("");
			PlanningProblem p = PlanningProblemFactory.blocksWorldProblem(pr[0], pr[1], blocks);
			int twoSchemas = new aima.core.search.uninformed.BreadthFirstSearch<List<aima.core.logic.fol.kb.data.Literal>, ActionSchema>()
					.findActions(new aima.core.logic.planning.ForwardStateSpaceSearchProblem(p)).get().size();
			Set<String> initial = set(pr[0].split("\\^")), goal = set(pr[1].split("\\^"));
			Assert.assertEquals(twoSchemas, conditionalPlanLength(initial, goal, Arrays.asList(blocks)));
			lengths.add(twoSchemas);
		}
		Assert.assertEquals(Arrays.asList(3, 2), lengths); // as in the community answer
	}

	// the medication problem: a world is (dehydrated, disease, side effect)
	private static List<Boolean> drink(List<Boolean> w) {
		return Arrays.asList(false, w.get(1), w.get(2));
	}

	private static List<Boolean> medicate(List<Boolean> w) {
		return Arrays.asList(w.get(0), false, w.get(2) || w.get(0));
	}

	private static boolean cured(Set<List<Boolean>> belief) {
		return belief.stream().allMatch(w -> !w.get(0) && !w.get(1) && !w.get(2));
	}

	private static Set<List<Boolean>> apply(Set<List<Boolean>> belief, java.util.function.UnaryOperator<List<Boolean>> a) {
		Set<List<Boolean>> out = new HashSet<>();
		for (List<Boolean> w : belief)
			out.add(a.apply(w));
		return out;
	}

	private static final Set<List<Boolean>> PATIENT = new HashSet<>(
			Arrays.asList(Arrays.asList(true, false, false), Arrays.asList(false, true, false)));

	// 11-Planning-And-Acting-In-The-Real-World/ex_14
	@Test
	public void testCh11Ex14() {
		Assert.assertTrue(cured(apply(apply(PATIENT, Exercises11Test::drink), Exercises11Test::medicate)));
		// medicating first gives the dehydrated patient the side effect
		Assert.assertFalse(cured(apply(apply(PATIENT, Exercises11Test::medicate), Exercises11Test::drink)));
		// as in the community answer: Drink gives the two worlds (~Dehydrated, ~Disease) and (~Dehydrated, Disease),
		// and neither action alone cures
		Set<List<Boolean>> drunk = apply(PATIENT, Exercises11Test::drink);
		Assert.assertEquals(new HashSet<>(Arrays.asList(Arrays.asList(false, false, false), Arrays.asList(false, true, false))),
				drunk);
		Assert.assertFalse(cured(drunk));
		Assert.assertFalse(cured(apply(PATIENT, Exercises11Test::medicate)));
	}

	private static List<Set<List<Boolean>>> medicationResults(Set<List<Boolean>> belief, String action) {
		List<Set<List<Boolean>>> out = new ArrayList<>();
		if (action.equals("Test")) {
			Set<List<Boolean>> sick = new HashSet<>(), healthy = new HashSet<>();
			for (List<Boolean> w : belief)
				(w.get(1) ? sick : healthy).add(w);
			if (!sick.isEmpty())
				out.add(sick);
			if (!healthy.isEmpty())
				out.add(healthy);
		} else
			out.add(apply(belief, action.equals("Drink") ? Exercises11Test::drink : Exercises11Test::medicate));
		return out;
	}

	/** The actions used along each branch of the conditional plan. */
	private static void run(Set<List<Boolean>> belief, Plan<Set<List<Boolean>>, String> plan, List<String> used,
			List<List<String>> leaves) {
		for (int i = 0;; i++) {
			if (i == plan.size()) {
				Assert.assertTrue(cured(belief));
				leaves.add(used);
				return;
			}
			if (!plan.isActionStep(i)) {
				run(belief, plan.getPlan(i, belief), used, leaves);
				return;
			}
			String a = plan.getAction(i);
			used = new ArrayList<>(used);
			used.add(a);
			List<Set<List<Boolean>>> outs = medicationResults(belief, a);
			if (i + 1 < plan.size() && !plan.isActionStep(i + 1)) {
				for (Set<List<Boolean>> o : outs)
					run(o, plan.getPlan(i + 1, o), used, leaves);
				return;
			}
			belief = outs.get(0);
		}
	}

	// 11-Planning-And-Acting-In-The-Real-World/ex_15
	@Test
	public void testCh11Ex15() {
		NondeterministicProblem<Set<List<Boolean>>, String> problem = new NondeterministicProblem<>(PATIENT,
				b -> Arrays.asList("Test", "Medicate", "Drink"), Exercises11Test::medicationResults, Exercises11Test::cured);
		Plan<Set<List<Boolean>>, String> plan = new AndOrSearch<Set<List<Boolean>>, String>().search(problem).get();
		Assert.assertEquals("Test", plan.getAction(0));
		List<List<String>> leaves = new ArrayList<>();
		run(PATIENT, plan, new ArrayList<>(), leaves);
		Assert.assertEquals(2, leaves.size());
		// one branch medicates (the disease), the other does not (the dehydration)
		Assert.assertEquals(1, leaves.stream().filter(l -> l.contains("Medicate")).count());
		// as in the community answer: Test, then Medicate (disease) or Drink (dehydration)
		Assert.assertEquals(Arrays.asList(Arrays.asList("Test", "Medicate"), Arrays.asList("Test", "Drink")), leaves);
	}

	// 11-Planning-And-Acting-In-The-Real-World/ex_9
	@Test
	public void testCh11Ex09() {
		// as in the community answer: Flip (when L: ~L, when ~L: L) maps a 1-CNF belief state to a 1-CNF one, with L
		// negated if it is known and the belief state unchanged if it is not
		String flip = "(L1 <=> ~L0) & (M1 <=> M0)";
		String[][] cases = { { "L0 & M0", "~L1 & M1" }, { "~L0 & M0", "L1 & M1" }, { "M0", "M1" }, { "~M0", "~M1" } };
		for (String[] c : cases) {
			Set<String> possible = new HashSet<>(), expected = new HashSet<>();
			for (boolean l : new boolean[] { true, false })
				for (boolean m : new boolean[] { true, false }) {
					String world = (l ? "" : "~") + "L1 & " + (m ? "" : "~") + "M1";
					aima.core.logic.propositional.kb.KnowledgeBase kb = new aima.core.logic.propositional.kb.KnowledgeBase();
					kb.tell(flip);
					kb.tell(c[0]);
					if (!kb.askWithTTEntails("~(" + world + ")"))
						possible.add(world);
					// the world satisfies the expected belief state
					aima.core.logic.propositional.kb.KnowledgeBase w = new aima.core.logic.propositional.kb.KnowledgeBase();
					w.tell(world);
					if (w.askWithTTEntails(c[1]))
						expected.add(world);
				}
			Assert.assertEquals(c[0], expected, possible);
		}
	}
}

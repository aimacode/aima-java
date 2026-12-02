package aima.test.core.unit.logic.propositional.inference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import aima.core.logic.propositional.inference.BranchingHeuristic;
import aima.core.logic.propositional.inference.BranchingHeuristics;
import aima.core.logic.propositional.inference.CDCL;
import aima.core.logic.propositional.inference.DPLL;
import aima.core.logic.propositional.inference.DimacsParser;
import aima.core.logic.propositional.inference.MapColoringSAT;
import aima.core.logic.propositional.inference.OptimizedDPLL;
import aima.core.logic.propositional.inference.OptimizedPLResolution;
import aima.core.logic.propositional.inference.PLResolution;
import aima.core.logic.propositional.inference.RestartStrategies;
import aima.core.logic.propositional.inference.RestartStrategy;
import aima.core.logic.propositional.inference.SATPlan;
import aima.core.logic.propositional.inference.SATSolver;
import aima.core.logic.propositional.inference.TwoWLClauseDatabase;
import aima.core.logic.propositional.inference.WalkSAT;
import aima.core.logic.propositional.kb.KnowledgeBase;
import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.PLParser;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses;
import aima.core.util.datastructure.Pair;
import java.util.function.IntUnaryOperator;

/**
 * The branching heuristics of DPLL, the CDCL solver and SATPlan with the SAT
 * solver as a parameter, ported from aima-python's tests/test_logic.py.
 * 
 * @author Donato Meoli
 */
public class SatSolverTest {

	private static final String UNIQUE = "A & ~B & C & (A | ~D) & (~E | ~D) & (C | ~D) & (~A | ~F) & (E | ~F)"
			+ " & (~D | ~F) & (B | ~C | D) & (A | ~E | F) & (~A | E | D)";

	private final PLParser parser = new PLParser();

	private Set<Clause> cnf(String sentence) {
		return ConvertToConjunctionOfClauses.apply(parser.parse(sentence)).getClauses();
	}

	// expected as "A=true B=false ..."
	private static void assertValues(Model model, String expected) {
		Assert.assertNotNull(model);
		for (String pair : expected.split(" ")) {
			String[] kv = pair.split("=");
			Assert.assertEquals(pair, Boolean.valueOf(kv[1]), model.getValue(new PropositionSymbol(kv[0])));
		}
	}

	private static List<PropositionSymbol> symbols(String... names) {
		List<PropositionSymbol> result = new ArrayList<>();
		for (String n : names)
			result.add(new PropositionSymbol(n));
		return result;
	}

	// the n + 1 pigeons in n holes, in DIMACS: X(p n + h + 1) says pigeon p is
	// in hole h
	private static String pigeonhole(int holes) {
		StringBuilder sb = new StringBuilder("c pigeonhole\np cnf 0 0\n");
		int pigeons = holes + 1;
		for (int p = 0; p < pigeons; p++) {
			for (int h = 0; h < holes; h++)
				sb.append(p * holes + h + 1).append(' ');
			sb.append("0\n");
		}
		for (int h = 0; h < holes; h++)
			for (int p = 0; p < pigeons; p++)
				for (int q = p + 1; q < pigeons; q++)
					sb.append(-(p * holes + h + 1)).append(' ').append(-(q * holes + h + 1)).append(" 0\n");
		return sb.toString();
	}

	//
	// DPLL WITH BRANCHING HEURISTICS
	//

	@Test
	public void testDPLLWithEveryBranchingHeuristicIsCorrect() {
		for (BranchingHeuristic heuristic : BranchingHeuristics.all()) {
			for (DPLL dpll : new DPLL[] { new DPLL(heuristic), new OptimizedDPLL(heuristic) }) {
				Set<Clause> sat = cnf("(A | B | C) & (~A | ~B) & (~B | ~C) & (A | C)");
				Model model = dpll.solve(sat);
				Assert.assertNotNull(heuristic.toString(), model);
				Assert.assertTrue(heuristic.toString(), model.satisfies(sat));
				Assert.assertFalse(dpll.isSatisfiable(parser.parse("P & ~P")));
				assertValues(dpll.solve(cnf(UNIQUE)), "A=true B=false C=true D=true E=false F=false");
				Assert.assertTrue(dpll.isSatisfiable(parser.parse("(A | (B & C)) <=> ((A | B) & (A | C))")));
				Assert.assertNull(dpll.solve(DimacsParser.parse(pigeonhole(2))));
			}
		}
	}

	@Test
	public void testDPLLSatisfiable() {
		// test_dpll_satisfiable of aima-python
		DPLL dpll = new DPLL();
		assertValues(dpll.solve(cnf(UNIQUE)), "A=true B=false C=true D=true E=false F=false");
		assertValues(dpll.solve(cnf("A & B & ~C & D")), "A=true B=true C=false D=true");
		assertValues(dpll.solve(cnf("A <=> B")), "A=true B=true");
		assertValues(dpll.solve(cnf("A & ~B")), "A=true B=false");
		Assert.assertNull(dpll.solve(cnf("P & ~P")));
	}

	@Test
	public void testTheDefaultBranchingRuleIsTheFirstSymbolTriedTrue() {
		Pair<PropositionSymbol, Boolean> choice = BranchingHeuristics.NO_BRANCHING.choose(symbols("B", "A"),
				new ArrayList<>(cnf("(A | B) & (~A | ~B)")));
		Assert.assertEquals(new PropositionSymbol("B"), choice.getFirst());
		Assert.assertTrue(choice.getSecond());
	}

	@Test
	public void testTheLiteralCountingHeuristicsPickTheMostFrequentSymbol() {
		// C occurs in every clause, twice negated
		List<Clause> clauses = new ArrayList<>(cnf("(A | ~C) & (B | ~C) & (C | D)"));
		List<PropositionSymbol> symbols = symbols("A", "B", "C", "D");
		for (BranchingHeuristic h : Arrays.asList(BranchingHeuristics.MOMS, BranchingHeuristics.POSIT,
				BranchingHeuristics.DLCS, BranchingHeuristics.JW, BranchingHeuristics.JW2, BranchingHeuristics.ZM,
				BranchingHeuristics.MOMSF))
			Assert.assertEquals(h.toString(), new PropositionSymbol("C"), h.choose(symbols, clauses).getFirst());
		// the two-sided rules try the more frequent sign first
		Assert.assertFalse(BranchingHeuristics.POSIT.choose(symbols, clauses).getSecond());
		Assert.assertFalse(BranchingHeuristics.DLCS.choose(symbols, clauses).getSecond());
		Assert.assertFalse(BranchingHeuristics.JW2.choose(symbols, clauses).getSecond());
		// DLIS counts the positive literal only: all of them occur once
		Assert.assertEquals(new PropositionSymbol("A"),
				BranchingHeuristics.DLIS.choose(symbols, clauses).getFirst());
	}

	@Test
	public void testTheClausesOfMinimumSizeCountAUnitClauseAsOfSize2() {
		List<Clause> min = BranchingHeuristics.minClauses(new ArrayList<>(cnf("A & (A | B) & (B | C | D)")));
		Assert.assertEquals(1, min.size());
		Assert.assertEquals(2, min.get(0).getNumberLiterals());
	}

	//
	// CDCL
	//

	@Test
	public void testCDCLSatisfiable() {
		// test_cdcl_satisfiable of aima-python
		CDCL cdcl = new CDCL();
		assertValues(cdcl.solve(cnf(UNIQUE)), "A=true B=false C=true D=true E=false F=false");
		assertValues(cdcl.solve(cnf("A & B & ~C & D")), "A=true B=true C=false D=true");
		assertValues(cdcl.solve(cnf("A <=> B")), "A=true B=true");
		assertValues(cdcl.solve(cnf("A & ~B")), "A=true B=false");
		Assert.assertNotNull(cdcl.solve(cnf("(A | (B & C)) <=> ((A | B) & (A | C))")));
		Assert.assertNull(cdcl.solve(cnf("P & ~P")));
		Assert.assertFalse(cdcl.isSatisfiable(parser.parse("P & ~P")));
		Assert.assertTrue(cdcl.isSatisfiable(parser.parse("(A | ~A) & (A | B)")));
	}

	@Test
	public void testCDCLDropsRepeatedLiteralsAndTautologies() {
		// test_cdcl_repeated_literals_and_tautologies of aima-python
		Set<Clause> clauses = new java.util.LinkedHashSet<>();
		PropositionSymbol a = new PropositionSymbol("A");
		PropositionSymbol b = new PropositionSymbol("B");
		clauses.add(new Clause(new Literal(a), new Literal(a), new Literal(b)));
		clauses.add(new Clause(new Literal(a), new Literal(a, false)));
		clauses.add(new Clause(new Literal(b, false)));
		List<Clause> simplified = new ArrayList<>(CDCL.simplifyClauses(clauses));
		Assert.assertEquals(2, simplified.size());
		Assert.assertEquals(new Clause(new Literal(a), new Literal(b)), simplified.get(0));
		Assert.assertEquals(new Clause(new Literal(b, false)), simplified.get(1));

		CDCL cdcl = new CDCL();
		Assert.assertNull(cdcl.solve(cnf("(A | A) & ~A")));
		Model model = cdcl.solve(cnf("A | ~A"));
		assertValues(model, "A=true");
		Assert.assertEquals(Collections.singleton(a), model.getAssignedSymbols());
		model = cdcl.solve(cnf("(A | A | B) & (~A | ~A) & (~B | C | ~B) & (A | ~A | C)"));
		Assert.assertNotNull(model);
		Assert.assertTrue(model.satisfies(cnf("(A | B) & ~A & (~B | C)")));
	}

	@Test
	public void testCDCLWithEveryRestartStrategyIsCorrect() {
		List<RestartStrategy> restarts = Arrays.asList(RestartStrategies.NO_RESTART, RestartStrategies.LUBY,
				RestartStrategies.GLUCOSE,
				// aggressive variants, which do restart on these small problems
				new RestartStrategies.LubyRestart(1), new RestartStrategies.GlucoseRestart(1, 10.0));
		for (RestartStrategy restart : restarts) {
			CDCL cdcl = new CDCL(restart);
			Set<Clause> sat = cnf("(A | B | C) & (~A | ~B) & (~B | ~C) & (A | C) & (D | ~A) & (~D | B)");
			Model model = cdcl.solve(sat);
			Assert.assertNotNull(restart.toString(), model);
			Assert.assertTrue(restart.toString(), model.satisfies(sat));
			Assert.assertNull(cdcl.solve(cnf("P & ~P")));
			// unsatisfiable problems that need conflict analysis
			Assert.assertNull(cdcl.solve(DimacsParser.parse(pigeonhole(3))));
			Assert.assertTrue(cdcl.getConflicts() > 0);
			Assert.assertNull(cdcl.solve(DimacsParser.parse(pigeonhole(4))));
		}
	}

	@Test
	public void testAggressiveRestartsDoRestart() {
		CDCL cdcl = new CDCL(new RestartStrategies.LubyRestart(1));
		Assert.assertNull(cdcl.solve(DimacsParser.parse(pigeonhole(4))));
		Assert.assertTrue(cdcl.getRestarts() > 0);
		CDCL none = new CDCL();
		Assert.assertNull(none.solve(DimacsParser.parse(pigeonhole(4))));
		Assert.assertEquals(0, none.getRestarts());
	}

	@Test
	public void testCDCLColorsTheMaps() {
		CDCL cdcl = new CDCL();
		Set<Clause> australia = MapColoringSAT.australia();
		Model model = cdcl.solve(australia);
		Assert.assertNotNull(model);
		Assert.assertTrue(model.satisfies(australia));
		for (String c : new String[] { "R", "G", "B" })
			Assert.assertFalse(model.isTrue(new PropositionSymbol("SA_" + c))
					&& model.isTrue(new PropositionSymbol("WA_" + c)));
		Set<Clause> france = MapColoringSAT.france();
		Model fm = new CDCL(RestartStrategies.GLUCOSE).solve(france);
		Assert.assertNotNull(fm);
		Assert.assertTrue(fm.satisfies(france));
		// two colors are not enough for the triangle SA, WA, NT
		Assert.assertNull(cdcl.solve(MapColoringSAT.create(Arrays.asList("R", "G"),
				"SA: WA NT Q NSW V; NT: WA Q; NSW: Q V; T: ")));
		Assert.assertNotNull(new DPLL(BranchingHeuristics.JW2).solve(australia));
	}

	@Test
	public void testLubySequence() {
		int[] expected = { 1, 1, 2, 1, 1, 2, 4, 1, 1, 2, 1, 1, 2, 4, 8 };
		for (int i = 0; i < expected.length; i++)
			Assert.assertEquals(expected[i], RestartStrategies.luby(i + 1));
	}

	@Test
	public void testGlucoseRestartsWhenTheRecentLBDIsHigh() {
		RestartStrategy glucose = new RestartStrategies.GlucoseRestart(2, 0.7);
		Assert.assertFalse(glucose.restart(2, 1, Arrays.asList(5), 10));
		Assert.assertTrue(glucose.restart(10, 1, Arrays.asList(5, 5), 20));
		Assert.assertFalse(glucose.restart(10, 1, Arrays.asList(2, 2), 30));
	}

	@Test
	public void testTheDimacsParserReadsClauses() {
		Set<Clause> clauses = DimacsParser.parse("c a comment\np cnf 3 2\n1 -3 0\n2 3 -1 0\n");
		Assert.assertEquals(2, clauses.size());
		Clause first = clauses.iterator().next();
		Assert.assertEquals(2, first.getNumberLiterals());
		Assert.assertTrue(first.getPositiveSymbols().contains(new PropositionSymbol("X1")));
		Assert.assertTrue(first.getNegativeSymbols().contains(new PropositionSymbol("X3")));
	}

	@Test
	public void testTwoWatchedLiteralsFindUnitClausesAndConflicts() {
		// the clause X0 | X1 | X2, with X0 and X1 watched
		TwoWLClauseDatabase db = new TwoWLClauseDatabase(3);
		int a = TwoWLClauseDatabase.literal(0, true);
		int b = TwoWLClauseDatabase.literal(1, true);
		int c = TwoWLClauseDatabase.literal(2, true);
		int ci = db.add(new int[] { a, b, c });
		int[] values = { -1, -1, -1 };
		IntUnaryOperator value = l -> {
			int v = values[TwoWLClauseDatabase.variable(l)];
			return v == -1 ? -1 : (TwoWLClauseDatabase.isPositive(l) ? v : 1 - v);
		};
		List<Integer> assigned = new ArrayList<>();
		TwoWLClauseDatabase.Assigner assign = (l, reason) -> {
			assigned.add(l);
			values[TwoWLClauseDatabase.variable(l)] = TwoWLClauseDatabase.isPositive(l) ? 1 : 0;
		};
		Assert.assertTrue(db.getWatching(a).contains(ci));
		Assert.assertFalse(db.getWatching(c).contains(ci));
		// X0 false: the clause watches X2 instead
		values[0] = 0;
		Assert.assertEquals(-1, db.propagate(a, value, assign));
		Assert.assertFalse(db.getWatching(a).contains(ci));
		Assert.assertTrue(db.getWatching(c).contains(ci));
		Assert.assertTrue(assigned.isEmpty());
		// X2 false too: X1 is forced
		values[2] = 0;
		Assert.assertEquals(-1, db.propagate(c, value, assign));
		Assert.assertEquals(Arrays.asList(b), assigned);
		// and with X1 false the clause is in conflict
		values[1] = 0;
		Assert.assertEquals(ci, db.propagate(b, value, assign));
	}

	//
	// SATPLAN
	//

	@Test
	public void testSATPlanWithEverySolver() {
		// test_SAT_plan of aima-python
		Map<String, Map<String, String>> transition = new LinkedHashMap<>();
		transition.put("A", moves("Left", "A", "Right", "B"));
		transition.put("B", moves("Left", "A", "Right", "C"));
		transition.put("C", moves("Left", "B", "Right", "C"));
		Map<String, Map<String, String>> grid = new LinkedHashMap<>();
		grid.put("00", moves("Right", "01", "Down", "10"));
		grid.put("01", moves("Left", "10", "Down", "11"));
		grid.put("10", moves("Right", "10", "Up", "10", "Left", "10", "Down", "10"));
		grid.put("11", moves("Left", "10", "Up", "01"));
		for (SATSolver solver : new SATSolver[] { new CDCL(), new DPLL(), new OptimizedDPLL(),
				new DPLL(BranchingHeuristics.JW2) }) {
			Assert.assertNull(SATPlan.satPlan("A", transition, "C", 1, solver));
			Assert.assertEquals(Arrays.asList("Right"), SATPlan.satPlan("A", transition, "B", 2, solver));
			Assert.assertEquals(Arrays.asList("Left", "Left"), SATPlan.satPlan("C", transition, "A", 2, solver));
			Assert.assertEquals(Arrays.asList("Right", "Down"), SATPlan.satPlan("00", grid, "11", 4, solver));
		}
	}

	@Test
	public void testSATPlanWithTheGoalAtTheStartAndNoSteps() {
		Map<String, Map<String, String>> transition = new LinkedHashMap<>();
		transition.put("A", moves("Left", "A", "Right", "B"));
		transition.put("B", moves("Left", "A", "Right", "C"));
		transition.put("C", moves("Left", "B", "Right", "C"));
		// 'for t = 0 to T_max' tries t = 0 even with T_max = 0, where a goal
		// that holds at the start gives the empty plan, distinct from failure
		Assert.assertEquals(Collections.emptyList(), SATPlan.satPlan("A", transition, "A", 0, new CDCL()));
		Assert.assertEquals(Collections.emptyList(), SATPlan.satPlan("A", transition, "A", 2, new CDCL()));
		Assert.assertNull(SATPlan.satPlan("A", transition, "B", 0, new CDCL()));
	}

	private static Map<String, String> moves(String... actionsAndStates) {
		Map<String, String> result = new LinkedHashMap<>();
		for (int i = 0; i < actionsAndStates.length; i += 2)
			result.put(actionsAndStates[i], actionsAndStates[i + 1]);
		return result;
	}

	// edge cases

	@Test
	public void testSolversOnTrivialInputs() {
		List<SATSolver> solvers = Arrays.asList(new DPLL(), new OptimizedDPLL(), new CDCL());
		for (SATSolver solver : solvers) {
			// no clause: satisfiable, and since there is no symbol to assign
			// the model is the empty one
			Model empty = solver.solve(new java.util.LinkedHashSet<Clause>());
			Assert.assertNotNull(empty);
			Assert.assertTrue(empty.getAssignedSymbols().isEmpty());
			// the empty clause (a disjunction of no literals) is false
			Assert.assertNull(solver.solve(new java.util.LinkedHashSet<>(Collections.singletonList(new Clause()))));
			// a unit clause and its negation
			PropositionSymbol a = new PropositionSymbol("A");
			Set<Clause> contradiction = new java.util.LinkedHashSet<>(
					Arrays.asList(new Clause(new Literal(a)), new Clause(new Literal(a, false))));
			Assert.assertNull(solver.solve(contradiction));
			// a single unit clause fixes its symbol
			Model m = solver.solve(new java.util.LinkedHashSet<>(Collections.singletonList(new Clause(new Literal(a)))));
			Assert.assertTrue(m.isTrue(a));
		}
	}
	@Test
	public void testEveryBranchingHeuristicOnNoClausesAndOnASingleVariable() {
		PropositionSymbol a = new PropositionSymbol("A");
		for (BranchingHeuristic heuristic : BranchingHeuristics.all()) {
			for (DPLL dpll : new DPLL[] { new DPLL(heuristic), new OptimizedDPLL(heuristic) }) {
				Model empty = dpll.solve(new java.util.LinkedHashSet<Clause>());
				Assert.assertNotNull(heuristic.toString(), empty);
				Assert.assertTrue(heuristic.toString(), empty.getAssignedSymbols().isEmpty());
				Model m = dpll.solve(cnf("A | A"));
				Assert.assertTrue(heuristic.toString(), m.isTrue(a));
				m = dpll.solve(cnf("~A"));
				Assert.assertTrue(heuristic.toString(), m.isFalse(a));
			}
			// with a single symbol left, that symbol is chosen
			Assert.assertEquals(heuristic.toString(), a,
					heuristic.choose(symbols("A"), new ArrayList<>(cnf("A | ~A | A"))).getFirst());
		}
	}

	@Test
	public void testMapColoringOfASingleRegionAndOfNoRegions() {
		// a region without neighbors gets exactly one of the colors
		Set<Clause> single = MapColoringSAT.create(Arrays.asList("R", "G", "B"), "T: ");
		Model model = new CDCL().solve(single);
		Assert.assertNotNull(model);
		int colors = 0;
		for (String c : new String[] { "R", "G", "B" })
			if (model.isTrue(new PropositionSymbol("T_" + c)))
				colors++;
		Assert.assertEquals(1, colors);
		// without regions there is nothing to color: no clauses
		Set<Clause> none = MapColoringSAT.create(Arrays.asList("R", "G", "B"), "");
		Assert.assertTrue(none.isEmpty());
		Assert.assertNotNull(new DPLL().solve(none));
		// and without colors a region cannot be colored
		Assert.assertNull(new DPLL().solve(MapColoringSAT.create(new ArrayList<>(), "T: ")));
	}

	@Test
	public void testTheConstantsTrueAndFalseInsideASentence() {
		// False and A & False are unsatisfiable, the others satisfiable; the
		// constants are no symbols, so a model never assigns them
		PLParser parser = new PLParser();
		String[] unsatisfiable = { "False", "A & False", "~True" };
		String[] satisfiable = { "True", "A | False", "A | True", "~False", "~A | ~False", "A <=> False" };
		for (String text : unsatisfiable) {
			Sentence s = parser.parse(text);
			Set<Clause> clauses = ConvertToConjunctionOfClauses.apply(s).getClauses();
			Assert.assertTrue(text, clauses.stream().anyMatch(Clause::isFalse));
			Assert.assertFalse(text, new DPLL().isSatisfiable(s));
			Assert.assertFalse(text, new OptimizedDPLL().isSatisfiable(s));
			Assert.assertFalse(text, new CDCL().isSatisfiable(s));
			Assert.assertNull(text, new WalkSAT(new Random(0)).walkSAT(clauses, 0.5, 100));
			KnowledgeBase kb = new KnowledgeBase();
			kb.tell(s);
			Assert.assertTrue(text, new PLResolution().isEntailed(kb, PropositionSymbol.FALSE));
			Assert.assertTrue(text, new OptimizedPLResolution().isEntailed(kb, PropositionSymbol.FALSE));
		}
		for (String text : satisfiable) {
			Sentence s = parser.parse(text);
			Set<Clause> clauses = ConvertToConjunctionOfClauses.apply(s).getClauses();
			Assert.assertFalse(text, clauses.stream().anyMatch(Clause::isFalse));
			Assert.assertTrue(text, new DPLL().isSatisfiable(s));
			Assert.assertTrue(text, new OptimizedDPLL().isSatisfiable(s));
			Assert.assertTrue(text, new CDCL().isSatisfiable(s));
			for (Model model : Arrays.asList(new DPLL().solve(clauses), new CDCL().solve(clauses),
					new WalkSAT(new Random(0)).walkSAT(clauses, 0.5, 100))) {
				Assert.assertTrue(text, model.satisfies(clauses));
				Assert.assertNull(text, model.getValue(PropositionSymbol.TRUE));
				Assert.assertNull(text, model.getValue(PropositionSymbol.FALSE));
			}
			KnowledgeBase kb = new KnowledgeBase();
			kb.tell(s);
			Assert.assertFalse(text, new PLResolution().isEntailed(kb, PropositionSymbol.FALSE));
			Assert.assertFalse(text, new OptimizedPLResolution().isEntailed(kb, PropositionSymbol.FALSE));
		}
	}
}

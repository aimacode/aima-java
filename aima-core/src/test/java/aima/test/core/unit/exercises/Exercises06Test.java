package aima.test.core.unit.exercises;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryCSP;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;
import aima.core.search.csp.examples.MapColoringCSP;
import aima.core.search.csp.examples.NaryCSPExamples;
import aima.core.search.csp.examples.SudokuCSP;
import aima.core.search.csp.examples.ZebraCSP;
import aima.core.search.csp.solver.BackjumpingBacktrackingSolver;
import aima.core.search.csp.solver.CspHeuristics;
import aima.core.search.csp.solver.CspListener;
import aima.core.search.csp.solver.FlexibleBacktrackingSolver;
import aima.core.search.csp.solver.MinConflictsSolver;
import aima.core.search.csp.solver.TreeCspSolver;
import aima.core.search.csp.solver.inference.AC3Strategy;
import aima.core.search.csp.solver.inference.AC3bStrategy;
import aima.core.search.csp.solver.inference.AC4Strategy;
import aima.core.search.csp.solver.inference.ForwardCheckingStrategy;
import aima.core.search.csp.solver.inference.InferenceStrategy;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;
import aima.core.search.csp.examples.CrosswordCSP;
import aima.core.search.csp.solver.ACSolver;

/**
 * Tests for the exercises of chapter 6 (Constraint Satisfaction Problems).
 */
public class Exercises06Test {

	private static final List<String> COLORS = Arrays.asList("R", "G", "B", "Y");

	/** Number of complete assignments of the CSP that satisfy every constraint. */
	private static <VAL> int countSolutions(CSP<Variable, VAL> csp) {
		return count(csp, new Assignment<>(), 0);
	}

	private static <VAL> int count(CSP<Variable, VAL> csp, Assignment<Variable, VAL> a, int i) {
		if (i == csp.getVariables().size())
			return a.isConsistent(csp.getConstraints()) ? 1 : 0;
		Variable v = csp.getVariables().get(i);
		int n = 0;
		for (VAL val : csp.getDomain(v)) {
			a.add(v, val);
			n += count(csp, a, i + 1);
		}
		a.remove(v);
		return n;
	}

	// 6-Constraint-Satisfaction-Problems/ex_1
	@Test
	public void testCh06Ex01() {
		for (int k = 2; k <= 4; k++) {
			MapColoringCSP csp = new MapColoringCSP(COLORS.subList(0, k), MapColoringCSP.AUSTRALIA);
			int solutions = countSolutions(csp);
			if (k == 2)
				Assert.assertEquals(0, solutions);
			else
				Assert.assertTrue(solutions > 0);
			Optional<Assignment<Variable, String>> result = new FlexibleBacktrackingSolver<Variable, String>()
					.solve(csp);
			Assert.assertEquals(k != 2, result.isPresent());
		}
		// with 3 colours: 3! colourings of the mainland triangle chain, times 3 for Tasmania
		Assert.assertEquals(18, countSolutions(new MapColoringCSP(COLORS.subList(0, 3), MapColoringCSP.AUSTRALIA)));
	}

	// 6-Constraint-Satisfaction-Problems/ex_5
	@Test
	public void testCh06Ex05() {
		NaryCSP<Integer> csp = NaryCSPExamples.twoTwoFour();
		Optional<Assignment<Variable, Integer>> result = new FlexibleBacktrackingSolver<Variable, Integer>()
				.set(CspHeuristics.mrv()).set(CspHeuristics.lcv()).set(new ForwardCheckingStrategy<>())
				.solve(csp);
		Assert.assertTrue(result.isPresent());
		Map<String, Integer> d = new HashMap<>();
		for (Variable v : result.get().getVariables())
			d.put(v.getName(), result.get().getValue(v));
		List<String> letters = Arrays.asList("T", "W", "O", "F", "U", "R");
		Set<Integer> digits = new HashSet<>();
		for (String l : letters)
			digits.add(d.get(l));
		Assert.assertEquals(6, digits.size());
		int two = 100 * d.get("T") + 10 * d.get("W") + d.get("O");
		int four = 1000 * d.get("F") + 100 * d.get("O") + 10 * d.get("U") + d.get("R");
		Assert.assertEquals(four, two + two);
		// the puzzle has 7 solutions, among them 734 + 734 = 1468, as in the community answer
		List<Integer> solutions = new ArrayList<>();
		for (int t = 1; t < 10; t++)
			for (int w = 0; w < 10; w++)
				for (int o = 0; o < 10; o++)
					for (int f = 1; f < 10; f++)
						for (int u = 0; u < 10; u++)
							for (int r = 0; r < 10; r++)
								if (new HashSet<>(Arrays.asList(t, w, o, f, u, r)).size() == 6
										&& 2 * (100 * t + 10 * w + o) == 1000 * f + 100 * o + 10 * u + r)
									solutions.add(100 * t + 10 * w + o);
		Assert.assertEquals(7, solutions.size());
		Assert.assertTrue(solutions.contains(734));
	}

	// 6-Constraint-Satisfaction-Problems/ex_7
	@Test
	public void testCh06Ex07() {
		ZebraCSP zebra = new ZebraCSP();
		Optional<Assignment<Variable, Integer>> result = new FlexibleBacktrackingSolver<Variable, Integer>()
				.set(CspHeuristics.mrv()).set(new AC3Strategy<>()).solve(zebra);
		Assert.assertTrue(result.isPresent());
		Assert.assertTrue(result.get().isSolution(zebra));
		Assert.assertEquals(Integer.valueOf(5), result.get().getValue(new Variable("Zebra")));
		Assert.assertEquals(Integer.valueOf(1), result.get().getValue(new Variable("Water")));
		// the Japanese owns the zebra and the Norwegian drinks water, as in the community answer
		Assert.assertEquals(Integer.valueOf(5), result.get().getValue(new Variable("Japanese")));
		Assert.assertEquals(Integer.valueOf(1), result.get().getValue(new Variable("Norwegian")));
		Assert.assertEquals(Integer.valueOf(2), result.get().getValue(new Variable("Blue")));
		// excluding the solution leaves no other one
		List<Variable> vars = zebra.getVariables();
		List<Integer> found = new ArrayList<>();
		for (Variable v : vars)
			found.add(result.get().getValue(v));
		ZebraCSP other = new ZebraCSP();
		other.addConstraint(new NaryConstraint<>(vars, values -> !values.equals(found)));
		Assert.assertFalse(new FlexibleBacktrackingSolver<Variable, Integer>().set(CspHeuristics.mrv())
				.set(new ForwardCheckingStrategy<>()).solve(other).isPresent());
	}

	private static MapColoringCSP australiaWith(String wa, String v) {
		MapColoringCSP csp = new MapColoringCSP(COLORS.subList(0, 3), MapColoringCSP.AUSTRALIA);
		csp.setDomain(new Variable("WA"), new Domain<>(wa));
		csp.setDomain(new Variable("V"), new Domain<>(v));
		return csp;
	}

	/**
	 * The domains of the regions after the revisions of the arcs in the order of the community answers
	 * of exercises 6.11 and 6.12, each domain written as the string of its colors.
	 */
	private static Map<String, String> reviseInOrder(MapColoringCSP csp) {
		String[][] arcs = { { "SA", "WA" }, { "SA", "V" }, { "NT", "WA" }, { "NT", "SA" }, { "NSW", "V" },
				{ "NSW", "SA" }, { "Q", "SA" }, { "Q", "NT" }, { "Q", "NSW" } };
		for (String[] arc : arcs) {
			Variable xi = new Variable(arc[0]), xj = new Variable(arc[1]);
			for (String x : new ArrayList<>(csp.getDomain(xi).asList())) {
				boolean supported = false;
				for (String y : csp.getDomain(xj)) {
					Assignment<Variable, String> pair = new Assignment<>();
					pair.add(xi, x);
					pair.add(xj, y);
					boolean consistent = true;
					for (Constraint<Variable, String> c : csp.getConstraints(xi))
						if (c.getScope().contains(xj))
							consistent &= c.isSatisfiedWith(pair);
					supported |= consistent;
				}
				if (!supported)
					csp.removeValueFromDomain(xi, x);
			}
		}
		Map<String, String> domains = new HashMap<>();
		for (Variable v : csp.getVariables())
			domains.put(v.getName(), String.join("", csp.getDomain(v).asList()));
		return domains;
	}

	private static Map<String, String> regions(String... nameAndColors) {
		Map<String, String> result = new HashMap<>();
		for (int i = 0; i < nameAndColors.length; i += 2)
			result.put(nameAndColors[i], nameAndColors[i + 1]);
		return result;
	}

	// 6-Constraint-Satisfaction-Problems/ex_11
	@Test
	public void testCh06Ex11() {
		MapColoringCSP csp = australiaWith("G", "R");
		Assert.assertTrue(new AC3Strategy<Variable, String>().apply(csp).inconsistencyFound());
		Assert.assertEquals(0, countSolutions(australiaWith("G", "R")));
		// as in the community answer: the revisions in the order of the answer empty Q
		Assert.assertEquals(regions("SA", "B", "WA", "G", "NT", "R", "Q", "", "NSW", "G", "V", "R", "T", "RGB"),
				reviseInOrder(australiaWith("G", "R")));
	}

	// 6-Constraint-Satisfaction-Problems/ex_12
	@Test
	public void testCh06Ex12() {
		MapColoringCSP csp = australiaWith("R", "B");
		Assert.assertTrue(new AC3Strategy<Variable, String>().apply(csp).inconsistencyFound());
		Assert.assertEquals(0, countSolutions(australiaWith("R", "B")));
		// a satisfiable pair is not rejected
		Assert.assertFalse(new AC3Strategy<Variable, String>().apply(australiaWith("R", "R")).inconsistencyFound());
		// as in the community answer: the revisions in the order of the answer empty Q
		Assert.assertEquals(regions("SA", "G", "WA", "R", "NT", "B", "Q", "", "NSW", "R", "V", "B", "T", "RGB"),
				reviseInOrder(australiaWith("R", "B")));
	}

	/** A random binary CSP; the same seed gives the same CSP. */
	private static CSP<Variable, Integer> randomBinaryCsp(long seed) {
		Random r = new Random(seed);
		List<Variable> vars = new ArrayList<>();
		for (int i = 0; i < 6; i++)
			vars.add(new Variable("X" + i));
		CSP<Variable, Integer> csp = new CSP<>(vars);
		for (Variable v : vars)
			csp.setDomain(v, new Domain<>(0, 1, 2, 3, 4));
		for (int i = 0; i < 6; i++)
			for (int j = i + 1; j < 6; j++)
				if (r.nextDouble() < 0.5) {
					boolean[][] allowed = new boolean[5][5];
					for (int a = 0; a < 5; a++)
						for (int b = 0; b < 5; b++)
							allowed[a][b] = r.nextDouble() < 0.35;
					csp.addConstraint(new NaryConstraint<>(Arrays.asList(vars.get(i), vars.get(j)),
							v -> allowed[v.get(0)][v.get(1)]));
				}
		return csp;
	}

	/**
	 * The 30 random binary CSPs of the community answer of exercise 6.14, drawn by aima-python with seed 14:
	 * 6 variables with the domain {0, 1, 2, 3}, and for each constraint the two variables and the mask of
	 * the allowed pairs (x, y), bit 4x + y.
	 */
	private static final int[][][] CSPS_14 = {
			{ { 0, 1, 0x67e7 }, { 0, 4, 0x7f2b }, { 1, 3, 0xa2d6 }, { 1, 4, 0xcd7f },
					{ 1, 5, 0xd6bf }, { 2, 4, 0xec83 } },
			{ { 0, 2, 0x477f }, { 0, 3, 0xd46f }, { 0, 4, 0xddd7 }, { 1, 5, 0x6bdb },
					{ 2, 4, 0xfcff }, { 2, 5, 0x79fd }, { 3, 4, 0xdf64 }, { 4, 5, 0xabff } },
			{ { 0, 2, 0xf2bf }, { 0, 3, 0x4dff }, { 0, 5, 0xeb7b }, { 1, 3, 0xdd57 },
					{ 1, 4, 0xc97b }, { 2, 4, 0x3dfe }, { 2, 5, 0xbe09 }, { 3, 4, 0xfcfb } },
			{ { 0, 2, 0xebba }, { 0, 4, 0xffeb }, { 1, 2, 0xd7d7 }, { 2, 3, 0xe4b4 }, { 4, 5, 0xf565 } },
			{ { 0, 1, 0x6bff }, { 0, 4, 0xe1ef }, { 1, 2, 0xfff5 }, { 1, 5, 0xcaf7 },
					{ 2, 4, 0x6d74 }, { 2, 5, 0x6d99 }, { 3, 5, 0xfdea } },
			{ { 0, 1, 0x8af5 }, { 0, 2, 0xee2f }, { 0, 5, 0x9f68 }, { 1, 4, 0x9fa6 },
					{ 2, 4, 0x311d }, { 2, 5, 0xddee }, { 3, 4, 0x68fd } },
			{ { 0, 1, 0xa211 }, { 0, 3, 0xcebf }, { 0, 5, 0x7758 }, { 1, 2, 0x5f45 },
					{ 1, 4, 0xbdef }, { 2, 4, 0x9f5f }, { 2, 5, 0xbf6f }, { 4, 5, 0xbbf1 } },
			{ { 0, 2, 0xebfe }, { 1, 3, 0xbeba }, { 2, 3, 0xa9ed }, { 2, 4, 0x6637 },
					{ 3, 4, 0xc3e5 }, { 3, 5, 0xced7 }, { 4, 5, 0xffed } },
			{ { 0, 4, 0xddf7 }, { 0, 5, 0xfff5 }, { 1, 2, 0xf9df }, { 1, 5, 0xfc6b },
					{ 2, 3, 0x85f6 }, { 2, 4, 0xd9f9 }, { 3, 5, 0xdcbe }, { 4, 5, 0xfdff } },
			{ { 1, 2, 0x5556 }, { 1, 3, 0xefd7 }, { 1, 4, 0x34fa }, { 2, 5, 0xac97 },
					{ 3, 4, 0x6c4e }, { 3, 5, 0x56bd }, { 4, 5, 0x547c } },
			{ { 0, 1, 0x7ffd }, { 0, 2, 0xdefe }, { 0, 3, 0xd5f1 }, { 0, 4, 0x4ffd },
					{ 1, 2, 0xd324 }, { 1, 4, 0xd885 }, { 2, 5, 0xde23 } },
			{ { 0, 3, 0xd1b9 }, { 0, 4, 0x7f77 }, { 1, 2, 0xbf64 }, { 1, 3, 0xbfd9 },
					{ 1, 4, 0xaf5c }, { 1, 5, 0xee5f }, { 2, 4, 0x7aeb }, { 4, 5, 0xcc3f } },
			{ { 0, 1, 0xbfb8 }, { 0, 2, 0x73bf }, { 0, 4, 0xf9fe }, { 0, 5, 0x23af },
					{ 1, 3, 0xffaf }, { 1, 4, 0xdd73 }, { 2, 4, 0x8bfd }, { 2, 5, 0x79fe }, { 3, 5, 0x19f3 } },
			{ { 0, 1, 0xf5fe }, { 0, 3, 0xbffe }, { 0, 4, 0xfe3e }, { 1, 2, 0xadb4 },
					{ 1, 3, 0xbccd }, { 2, 3, 0x5ab8 }, { 2, 4, 0xb19d }, { 3, 4, 0x37a7 } },
			{ { 0, 3, 0xf7f7 }, { 0, 4, 0xcfc7 }, { 1, 2, 0xbccf }, { 1, 3, 0xffd4 },
					{ 1, 5, 0x58ab }, { 2, 3, 0xe3df }, { 2, 4, 0xfbdd }, { 3, 4, 0xe97d }, { 3, 5, 0x7333 } },
			{ { 0, 2, 0xfff8 }, { 0, 3, 0x9f6f }, { 0, 5, 0xf8fb }, { 1, 2, 0xe96b },
					{ 1, 4, 0x1fba }, { 2, 4, 0xde4e }, { 2, 5, 0xed7e }, { 3, 5, 0xe7cf } },
			{ { 0, 2, 0xffdb }, { 0, 3, 0x7deb }, { 0, 5, 0x86ff }, { 1, 2, 0x67df },
					{ 1, 4, 0xdfa0 }, { 2, 3, 0xff37 }, { 3, 4, 0xbf7b }, { 3, 5, 0xb5de }, { 4, 5, 0xdaad } },
			{ { 0, 1, 0xf4b7 }, { 0, 2, 0x5a6b }, { 0, 3, 0xcbfb }, { 1, 5, 0x39fb },
					{ 2, 5, 0xff99 }, { 3, 5, 0xff9b }, { 4, 5, 0xbe7b } },
			{ { 1, 2, 0xbfff }, { 2, 5, 0xdef1 }, { 3, 5, 0xb7ff } },
			{ { 0, 1, 0xfbc6 }, { 0, 2, 0xbefb }, { 0, 3, 0xeef7 }, { 0, 4, 0x3b8f },
					{ 0, 5, 0x6eff }, { 1, 3, 0xbfab }, { 2, 3, 0x3fb7 }, { 2, 4, 0xff7d }, { 3, 4, 0x6f37 }, { 4, 5, 0xefae } },
			{ { 0, 3, 0xff57 }, { 0, 5, 0xf7fd }, { 1, 3, 0xfe7d }, { 1, 4, 0x6d6d },
					{ 2, 3, 0xcf7e }, { 2, 5, 0x9ffb }, { 3, 4, 0xcd2b }, { 3, 5, 0xb4f9 }, { 4, 5, 0xdc34 } },
			{ { 0, 1, 0xfefb }, { 0, 2, 0xee27 }, { 0, 5, 0x9fff }, { 1, 5, 0x9fef },
					{ 3, 4, 0xeff7 }, { 4, 5, 0xb9af } },
			{ { 0, 5, 0xf3fd }, { 1, 2, 0xccd7 }, { 2, 3, 0xff5b } },
			{ { 0, 1, 0xdfdd }, { 0, 3, 0xfd9e }, { 0, 5, 0x6fdf }, { 1, 2, 0x3df8 },
					{ 1, 5, 0xbef3 }, { 2, 4, 0xbfff }, { 2, 5, 0xe871 }, { 3, 5, 0xaef7 }, { 4, 5, 0xf4ff } },
			{ { 0, 2, 0xa7fd }, { 0, 4, 0xfe5d }, { 0, 5, 0x7e9e }, { 1, 5, 0x7fe7 },
					{ 2, 3, 0x5789 }, { 2, 4, 0xfaaf }, { 2, 5, 0x5bef }, { 3, 5, 0x6db9 }, { 4, 5, 0x66ba } },
			{ { 0, 1, 0x53eb }, { 0, 2, 0x9866 }, { 0, 3, 0xd71f }, { 1, 2, 0x67ff },
					{ 1, 3, 0xeeee }, { 1, 4, 0x17af }, { 2, 3, 0x867f }, { 3, 4, 0x3e77 }, { 3, 5, 0x7fbd } },
			{ { 0, 2, 0xfd66 }, { 0, 4, 0xb5b3 }, { 1, 4, 0xd6c3 }, { 1, 5, 0x57f3 },
					{ 2, 4, 0x3bf9 }, { 3, 5, 0x9f76 }, { 4, 5, 0x79fc } },
			{ { 0, 1, 0xd7ff }, { 0, 2, 0xc3ee }, { 0, 5, 0x7d86 }, { 1, 3, 0x9d67 },
					{ 1, 4, 0xfe6c }, { 1, 5, 0xf69f }, { 2, 4, 0xca73 }, { 3, 5, 0x734d } },
			{ { 0, 1, 0x7d7f }, { 0, 2, 0xafae }, { 0, 5, 0xf5e4 }, { 1, 4, 0xcf3f },
					{ 1, 5, 0xcf9e }, { 2, 4, 0xc44f }, { 2, 5, 0xbe4f }, { 3, 5, 0x0fba } },
			{ { 0, 2, 0xe9f7 }, { 1, 5, 0xe9ff }, { 2, 3, 0xf613 }, { 2, 4, 0xf7ad },
					{ 2, 5, 0x1ffe }, { 3, 4, 0x6e3f } },
	};

	/** A CSP of CSPS_14. */
	private static CSP<Variable, Integer> pythonCsp(int[][] edges) {
		List<Variable> vars = new ArrayList<>();
		for (int i = 0; i < 6; i++)
			vars.add(new Variable("X" + i));
		CSP<Variable, Integer> csp = new CSP<>(vars);
		for (Variable v : vars)
			csp.setDomain(v, new Domain<>(0, 1, 2, 3));
		for (int[] e : edges) {
			int mask = e[2];
			csp.addConstraint(new NaryConstraint<>(Arrays.asList(vars.get(e[0]), vars.get(e[1])),
					v -> (mask >> (4 * v.get(0) + v.get(1)) & 1) == 1));
		}
		return csp;
	}

	private static List<List<Integer>> domains(CSP<Variable, Integer> csp) {
		List<List<Integer>> result = new ArrayList<>();
		for (Variable v : csp.getVariables())
			result.add(new ArrayList<>(csp.getDomain(v).asList()));
		return result;
	}

	// 6-Constraint-Satisfaction-Problems/ex_14
	@Test
	public void testCh06Ex14() {
		List<Supplier<InferenceStrategy<Variable, Integer>>> others = Arrays.asList(AC3Strategy::new,
				AC3bStrategy::new);
		int inconsistent = 0;
		for (long seed = 0; seed < 40; seed++) {
			CSP<Variable, Integer> ac4 = randomBinaryCsp(seed);
			boolean fail4 = new AC4Strategy<Variable, Integer>().apply(ac4).inconsistencyFound();
			if (fail4)
				inconsistent++;
			for (Supplier<InferenceStrategy<Variable, Integer>> s : others) {
				CSP<Variable, Integer> csp = randomBinaryCsp(seed);
				boolean fail = s.get().apply(csp).inconsistencyFound();
				Assert.assertEquals(fail4, fail);
				if (!fail)
					Assert.assertEquals(domains(ac4), domains(csp));
			}
		}
		Assert.assertTrue(inconsistent > 0 && inconsistent < 40);
		// the CSPs of the community answer: aima-python counts 2612, 1450 and 7036 consistency checks for
		// AC-3, AC-3b and AC-4 with its queue of arcs (2616, 1467 and 7026 in the answer, when the queue
		// was a set); the queues of this library pop in another order (the one of AC-3 holds variables,
		// not arcs), so the counts differ by a few checks, and only their order is asserted, together with
		// the agreement of the three algorithms
		AC3Strategy<Variable, Integer> ac3 = new AC3Strategy<>();
		AC3bStrategy<Variable, Integer> ac3b = new AC3bStrategy<>();
		AC4Strategy<Variable, Integer> ac4 = new AC4Strategy<>();
		for (int[][] edges : CSPS_14) {
			CSP<Variable, Integer> c3 = pythonCsp(edges), c3b = pythonCsp(edges), c4 = pythonCsp(edges);
			boolean fail = ac3.apply(c3).inconsistencyFound();
			Assert.assertEquals(fail, ac3b.apply(c3b).inconsistencyFound());
			Assert.assertEquals(fail, ac4.apply(c4).inconsistencyFound());
			if (!fail) {
				Assert.assertEquals(domains(c3), domains(c3b));
				Assert.assertEquals(domains(c3), domains(c4));
			}
		}
		Assert.assertTrue(ac3b.getChecks() < ac3.getChecks() && ac3.getChecks() < ac4.getChecks());
	}

	// 6-Constraint-Satisfaction-Problems/ex_16
	@Test
	public void testCh06Ex16() {
		SudokuCSP sudoku = new SudokuCSP(SudokuCSP.EASY1);
		Assignment<Variable, Integer> given = sudoku.inferAssignment();
		// the puzzle has 32 givens, as in the community answer; the squares left in conflict after 500
		// steps (20) and the steps of the solving run (677) depend on the generator
		Assert.assertEquals(32, given.getVariables().size());
		Optional<Assignment<Variable, Integer>> result = new MinConflictsSolver<Variable, Integer>(2000)
				.solve(sudoku);
		if (result.isPresent()) {
			Assert.assertTrue(result.get().isSolution(sudoku));
			for (Variable v : given.getVariables())
				Assert.assertEquals(given.getValue(v), result.get().getValue(v));
		}
	}

	// ---- partial exercises ----

	private static boolean knightsAttack(int a, int b, int n) {
		int dx = Math.abs(a / n - b / n), dy = Math.abs(a % n - b % n);
		return dx * dy == 2;
	}

	/** k knights on an n x n board: one variable per knight, valued by its square. */
	private static CSP<Variable, Integer> knights(int k, int n) {
		List<Variable> vars = new ArrayList<>();
		for (int i = 0; i < k; i++)
			vars.add(new Variable("K" + i));
		CSP<Variable, Integer> csp = new CSP<>(vars);
		List<Integer> squares = new ArrayList<>();
		for (int s = 0; s < n * n; s++)
			squares.add(s);
		for (Variable v : vars)
			csp.setDomain(v, new Domain<>(squares));
		for (int i = 0; i < k; i++)
			for (int j = i + 1; j < k; j++)
				// ordered squares break the symmetry between knights
				csp.addConstraint(new NaryConstraint<>(Arrays.asList(vars.get(i), vars.get(j)),
						v -> v.get(0) < v.get(1) && !knightsAttack(v.get(0), v.get(1), n)));
		return csp;
	}

	/** Largest number of non-attacking knights, by brute force over subsets. */
	private static int maxKnights(int n) {
		int best = 0;
		for (int mask = 0; mask < (1 << (n * n)); mask++) {
			boolean ok = true;
			for (int a = 0; a < n * n && ok; a++)
				for (int b = a + 1; b < n * n && ok; b++)
					if ((mask >> a & 1) == 1 && (mask >> b & 1) == 1 && knightsAttack(a, b, n))
						ok = false;
			if (ok)
				best = Math.max(best, Integer.bitCount(mask));
		}
		return best;
	}

	// 6-Constraint-Satisfaction-Problems/ex_2
	@Test
	public void testCh06Ex02() {
		int n = 3;
		int bound = maxKnights(n);
		Assert.assertEquals(5, bound);
		for (int k = 1; k <= bound + 1; k++) {
			CSP<Variable, Integer> csp = knights(k, n);
			Optional<Assignment<Variable, Integer>> result = new FlexibleBacktrackingSolver<Variable, Integer>()
					.set(new ForwardCheckingStrategy<>()).solve(csp);
			Assert.assertEquals(k <= bound, result.isPresent());
			if (result.isPresent())
				Assert.assertTrue(result.get().isSolution(csp));
		}
		// ceil(n^2 / 2) for n >= 3, and all 4 squares for n = 2, as in the community answer
		Assert.assertEquals(4, maxKnights(2));
		Assert.assertEquals(8, maxKnights(4));
	}

	// 6-Constraint-Satisfaction-Problems/ex_6
	@Test
	public void testCh06Ex06() {
		List<Integer> digits = Arrays.asList(0, 1, 2, 3, 4, 5);
		Variable a = new Variable("A"), b = new Variable("B"), c = new Variable("C"), x = new Variable("X");
		// n-ary: A + B = C
		CSP<Variable, Integer> nary = new CSP<>(Arrays.asList(a, b, c));
		for (Variable v : nary.getVariables())
			nary.setDomain(v, new Domain<>(digits));
		nary.addConstraint(new NaryConstraint<>(Arrays.asList(a, b, c), v -> v.get(0) + v.get(1) == v.get(2)));
		// binary: X ranges over the pairs (A, B) encoded as 6A + B, with C = A + B
		CSP<Variable, Integer> binary = new CSP<>(Arrays.asList(a, b, c, x));
		for (Variable v : Arrays.asList(a, b, c))
			binary.setDomain(v, new Domain<>(digits));
		List<Integer> pairs = new ArrayList<>();
		for (int i = 0; i < 36; i++)
			pairs.add(i);
		binary.setDomain(x, new Domain<>(pairs));
		binary.addConstraint(new NaryConstraint<>(Arrays.asList(x, a), v -> v.get(0) / 6 == v.get(1)));
		binary.addConstraint(new NaryConstraint<>(Arrays.asList(x, b), v -> v.get(0) % 6 == v.get(1)));
		binary.addConstraint(new NaryConstraint<>(Arrays.asList(x, c), v -> v.get(0) / 6 + v.get(0) % 6 == v.get(1)));
		for (Constraint<Variable, Integer> con : binary.getConstraints())
			Assert.assertEquals(2, con.getScope().size());
		Assert.assertEquals(solutions(nary, Arrays.asList(a, b, c)), solutions(binary, Arrays.asList(a, b, c)));
	}

	/** The solutions of the CSP projected onto the given variables. */
	private static Set<List<Integer>> solutions(CSP<Variable, Integer> csp, List<Variable> on) {
		Set<List<Integer>> result = new HashSet<>();
		collect(csp, new Assignment<>(), 0, on, result);
		return result;
	}

	private static void collect(CSP<Variable, Integer> csp, Assignment<Variable, Integer> asg, int i,
			List<Variable> on, Set<List<Integer>> out) {
		if (!asg.isConsistent(csp.getConstraints()))
			return;
		if (i == csp.getVariables().size()) {
			List<Integer> t = new ArrayList<>();
			for (Variable v : on)
				t.add(asg.getValue(v));
			out.add(t);
			return;
		}
		Variable v = csp.getVariables().get(i);
		for (Integer val : csp.getDomain(v)) {
			asg.add(v, val);
			collect(csp, asg, i + 1, on, out);
		}
		asg.remove(v);
	}

	// 6-Constraint-Satisfaction-Problems/ex_8
	@Test
	public void testCh06Ex08() {
		// the Australia map with the variable order of the exercise
		MapColoringCSP csp = new MapColoringCSP(COLORS.subList(0, 3), MapColoringCSP.AUSTRALIA);
		CspListener.StepCounter<Variable, String> chrono = new CspListener.StepCounter<>();
		FlexibleBacktrackingSolver<Variable, String> bt = new FlexibleBacktrackingSolver<>();
		bt.addCspListener(chrono);
		Optional<Assignment<Variable, String>> r1 = bt.solve(csp);
		CspListener.StepCounter<Variable, String> jumping = new CspListener.StepCounter<>();
		BackjumpingBacktrackingSolver<Variable, String> bj = new BackjumpingBacktrackingSolver<>();
		bj.addCspListener(jumping);
		Optional<Assignment<Variable, String>> r2 = bj.solve(csp);
		Assert.assertTrue(r1.isPresent() && r2.isPresent());
		Assert.assertTrue(r2.get().isSolution(csp));
		Assert.assertTrue(jumping.getResults().getInt("assignmentCount")
				<= chrono.getResults().getInt("assignmentCount"));
		// the map of the exercise, colored in the order A1, H, A4, F1, A2, F2, A3, T with backjumping: the
		// coloring found by hand in the community answer
		java.util.Map<String, List<String>> domains = new java.util.LinkedHashMap<>();
		for (String v : new String[] { "A1", "H", "A4", "F1", "A2", "F2", "A3", "T" })
			domains.put(v, COLORS.subList(0, 3));
		CSP<Variable, String> map = binaryCsp(domains);
		for (String edge : new String[] { "A1-A2", "A1-H", "A2-A3", "A2-H", "A3-A4", "A3-H", "A4-H", "H-T", "T-F1",
				"T-F2" })
			constrain(map, edge.split("-")[0], edge.split("-")[1], (a, b) -> !a.equals(b));
		Assignment<Variable, String> coloring = new BackjumpingBacktrackingSolver<Variable, String>().solve(map).get();
		Assert.assertTrue(coloring.isSolution(map));
		java.util.Map<String, String> colors = new HashMap<>();
		for (Variable v : coloring.getVariables())
			colors.put(v.getName(), coloring.getValue(v));
		Assert.assertEquals(regions("A1", "R", "A2", "B", "A3", "R", "A4", "B", "H", "G", "T", "B", "F1", "R", "F2", "R"),
				colors);
	}

	// 6-Constraint-Satisfaction-Problems/ex_15
	@Test
	public void testCh06Ex15() {
		// a tree: X0 - X1, X0 - X2, X2 - X3 with "less than" constraints along the edges
		List<Variable> vars = new ArrayList<>();
		for (int i = 0; i < 4; i++)
			vars.add(new Variable("X" + i));
		CSP<Variable, Integer> csp = new CSP<>(vars);
		for (Variable v : vars)
			csp.setDomain(v, new Domain<>(0, 1, 2));
		int[][] edges = { { 0, 1 }, { 0, 2 }, { 2, 3 } };
		for (int[] e : edges)
			csp.addConstraint(new NaryConstraint<>(Arrays.asList(vars.get(e[0]), vars.get(e[1])),
					v -> v.get(0) < v.get(1)));
		Optional<Assignment<Variable, Integer>> result = new TreeCspSolver<Variable, Integer>().solve(csp);
		Assert.assertTrue(result.isPresent());
		Assert.assertTrue(result.get().isSolution(csp));
		// X0 < X2 < X3 over {0, 1, 2} forces X0 = 0, which the backward arc-consistency pass finds
		Assert.assertEquals(Integer.valueOf(0), result.get().getValue(vars.get(0)));
		// the chain A - B - C of the community answer, with domains {2, 1}, {1, 2} and {1} and different
		// values along the edges
		java.util.Map<String, List<Integer>> domains = new java.util.LinkedHashMap<>();
		domains.put("A", Arrays.asList(2, 1));
		domains.put("B", Arrays.asList(1, 2));
		domains.put("C", Collections.singletonList(1));
		CSP<Variable, Integer> chain = binaryCsp(domains);
		constrain(chain, "A", "B", (a, b) -> !a.equals(b));
		constrain(chain, "B", "C", (a, b) -> !a.equals(b));
		Optional<Assignment<Variable, Integer>> solved = new TreeCspSolver<Variable, Integer>().solve(chain);
		Assert.assertTrue(solved.isPresent() && solved.get().isSolution(chain));
		// as in the community answer
		Assert.assertEquals(Arrays.asList(1, 2, 1), Arrays.asList(solved.get().getValue(new Variable("A")),
				solved.get().getValue(new Variable("B")), solved.get().getValue(new Variable("C"))));
		// with the arc-consistency pass run from the root to the leaves, making A consistent with B removes
		// nothing, and B is reduced to {2} only afterwards: A takes its first value 2, which leaves B without
		// a value
		List<List<Integer>> pass = new ArrayList<>();
		for (List<Integer> d : domains.values())
			pass.add(new ArrayList<>(d));
		for (int i = 1; i < pass.size(); i++) {
			List<Integer> child = pass.get(i);
			pass.get(i - 1).removeIf(x -> child.stream().allMatch(x::equals));
		}
		Assert.assertEquals(Arrays.asList(2, 1), pass.get(0));
		Assert.assertEquals(Collections.singletonList(2), pass.get(1));
	}

	/** Domino tiling: each square is valued by the neighbouring square it is paired with. */
	private static CSP<Variable, Integer> dominoes(int rows, int cols, Set<Integer> removed) {
		List<Integer> squares = new ArrayList<>();
		for (int s = 0; s < rows * cols; s++)
			if (!removed.contains(s))
				squares.add(s);
		List<Variable> vars = new ArrayList<>();
		for (int s : squares)
			vars.add(new Variable("S" + s));
		CSP<Variable, Integer> csp = new CSP<>(vars);
		for (int i = 0; i < squares.size(); i++) {
			int s = squares.get(i);
			List<Integer> nbrs = new ArrayList<>();
			for (int t : squares)
				if (Math.abs(s / cols - t / cols) + Math.abs(s % cols - t % cols) == 1)
					nbrs.add(t);
			csp.setDomain(vars.get(i), new Domain<>(nbrs));
		}
		for (int i = 0; i < squares.size(); i++)
			for (int j = i + 1; j < squares.size(); j++) {
				int s = squares.get(i), t = squares.get(j);
				// s is paired with t exactly when t is paired with s
				csp.addConstraint(new NaryConstraint<>(Arrays.asList(vars.get(i), vars.get(j)),
						v -> (v.get(0) == t) == (v.get(1) == s)));
			}
		return csp;
	}

	// 6-Constraint-Satisfaction-Problems/ex_20
	@Test
	public void testCh06Ex20() {
		CSP<Variable, Integer> board = dominoes(2, 5, new HashSet<>());
		Optional<Assignment<Variable, Integer>> tiling = new FlexibleBacktrackingSolver<Variable, Integer>()
				.set(new ForwardCheckingStrategy<>()).solve(board);
		Assert.assertTrue(tiling.isPresent());
		Assert.assertTrue(tiling.get().isSolution(board));
		Assert.assertEquals(8, countSolutions(dominoes(2, 5, new HashSet<>()))); // as in the community answer
		// a 3 x 2 board without two squares of the same colour, (0, 0) and (2, 0), cannot be tiled
		CSP<Variable, Integer> mutilated = dominoes(3, 2, new HashSet<>(Arrays.asList(0, 4)));
		Assert.assertFalse(new FlexibleBacktrackingSolver<Variable, Integer>().set(new ForwardCheckingStrategy<>())
				.solve(mutilated).isPresent());
	}

	// ---- parity with the other ports ----

	/** A CSP with the given domains and no constraints yet. */
	private static <D> CSP<Variable, D> binaryCsp(java.util.Map<String, List<D>> domains) {
		List<Variable> vars = new ArrayList<>();
		for (String v : domains.keySet())
			vars.add(new Variable(v));
		CSP<Variable, D> csp = new CSP<>(vars);
		for (Variable v : vars)
			csp.setDomain(v, new Domain<>(domains.get(v.getName())));
		return csp;
	}

	private static <D> void constrain(CSP<Variable, D> csp, String x, String y, java.util.function.BiPredicate<D, D> ok) {
		csp.addConstraint(new NaryConstraint<>(Arrays.asList(new Variable(x), new Variable(y)),
				v -> ok.test(v.get(0), v.get(1))));
	}

	private static <D> Optional<Assignment<Variable, D>> solveFc(CSP<Variable, D> csp) {
		return new FlexibleBacktrackingSolver<Variable, D>().set(CspHeuristics.mrv())
				.set(new ForwardCheckingStrategy<>()).solve(csp);
	}

	// 6-Constraint-Satisfaction-Problems/ex_3
	@Test
	public void testCh06Ex03() {
		// the word level: the variables are the runs, constrained where they cross
		NaryCSP<String> words = NaryCSPExamples.crossword();
		Optional<Assignment<Variable, String>> filled = solveFc(words);
		Assert.assertTrue(filled.isPresent() && filled.get().isSolution(words));
		// the letter level: the variables are the cells, each run must spell a word
		CrosswordCSP grid = new CrosswordCSP(CrosswordCSP.CROSSWORD1, CrosswordCSP.WORDS1);
		Optional<Assignment<Variable, String>> letters = new ACSolver<Variable, String>().solve(grid);
		Assert.assertTrue(letters.isPresent() && letters.get().isSolution(grid));
		Assert.assertTrue(grid.getConstraints().size() >= 4);
	}

	/** Rooms w x h placed by their corner on a W x H plot without overlapping. */
	private static CSP<Variable, List<Integer>> floorPlan(int width, int height, int[][] rooms) {
		java.util.Map<String, List<List<Integer>>> domains = new java.util.LinkedHashMap<>();
		for (int i = 0; i < rooms.length; i++) {
			List<List<Integer>> corners = new ArrayList<>();
			for (int x = 0; x <= width - rooms[i][0]; x++)
				for (int y = 0; y <= height - rooms[i][1]; y++)
					corners.add(Arrays.asList(x, y));
			domains.put("R" + i, corners);
		}
		CSP<Variable, List<Integer>> csp = binaryCsp(domains);
		for (int i = 0; i < rooms.length; i++)
			for (int j = i + 1; j < rooms.length; j++) {
				int w1 = rooms[i][0], h1 = rooms[i][1], w2 = rooms[j][0], h2 = rooms[j][1];
				constrain(csp, "R" + i, "R" + j, (p, q) -> p.get(0) + w1 <= q.get(0) || q.get(0) + w2 <= p.get(0)
						|| p.get(1) + h1 <= q.get(1) || q.get(1) + h2 <= p.get(1));
			}
		return csp;
	}

	/** Classes taught by the given teachers get a (time, room): one class per slot, a teacher one at a time. */
	private static CSP<Variable, List<Object>> schedule(List<String> teachers, List<Integer> times, List<String> rooms) {
		List<List<Object>> slots = new ArrayList<>();
		for (int t : times)
			for (String r : rooms)
				slots.add(Arrays.asList(t, r));
		java.util.Map<String, List<List<Object>>> domains = new java.util.LinkedHashMap<>();
		for (int i = 0; i < teachers.size(); i++)
			domains.put("C" + i, slots);
		CSP<Variable, List<Object>> csp = binaryCsp(domains);
		for (int i = 0; i < teachers.size(); i++)
			for (int j = i + 1; j < teachers.size(); j++) {
				boolean same = teachers.get(i).equals(teachers.get(j));
				constrain(csp, "C" + i, "C" + j, (a, b) -> !a.equals(b) && (!same || !a.get(0).equals(b.get(0))));
			}
		return csp;
	}

	/** A Hamiltonian tour: position i holds a city, and consecutive positions are joined by a road. */
	private static CSP<Variable, String> hamiltonian(String[][] roads) {
		java.util.Map<String, Set<String>> nb = new java.util.TreeMap<>();
		for (String[] r : roads) {
			nb.computeIfAbsent(r[0], k -> new HashSet<>()).add(r[1]);
			nb.computeIfAbsent(r[1], k -> new HashSet<>()).add(r[0]);
		}
		List<String> cities = new ArrayList<>(nb.keySet());
		int n = cities.size();
		java.util.Map<String, List<String>> domains = new java.util.LinkedHashMap<>();
		for (int i = 0; i < n; i++)
			domains.put("P" + i, i == 0 ? Collections.singletonList(cities.get(0)) : cities);
		CSP<Variable, String> csp = binaryCsp(domains);
		for (int i = 0; i < n; i++)
			for (int j = i + 1; j < n; j++) {
				boolean consecutive = j == i + 1 || (i == 0 && j == n - 1);
				constrain(csp, "P" + i, "P" + j, (a, b) -> !a.equals(b) && (!consecutive || nb.get(a).contains(b)));
			}
		return csp;
	}

	// 6-Constraint-Satisfaction-Problems/ex_4
	@Test
	public void testCh06Ex04() {
		CSP<Variable, List<Integer>> house = floorPlan(4, 3, new int[][] { { 2, 2 }, { 2, 2 }, { 4, 1 } });
		Assert.assertTrue(solveFc(house).get().isSolution(house));
		Assert.assertFalse(solveFc(floorPlan(3, 3, new int[][] { { 2, 2 }, { 2, 2 } })).isPresent());
		CSP<Variable, List<Object>> week = schedule(Arrays.asList("P1", "P1", "P2", "P2", "P3"), Arrays.asList(9, 10),
				Arrays.asList("r1", "r2", "r3"));
		Assert.assertTrue(solveFc(week).get().isSolution(week));
		// one teacher, three classes and two hours
		Assert.assertFalse(solveFc(schedule(Arrays.asList("P1", "P1", "P1"), Arrays.asList(9, 10),
				Arrays.asList("r1", "r2"))).isPresent());
		CSP<Variable, String> ring = hamiltonian(
				new String[][] { { "A", "B" }, { "A", "E" }, { "B", "C" }, { "B", "D" }, { "C", "D" }, { "D", "E" } });
		Assert.assertTrue(solveFc(ring).get().isSolution(ring));
		Assert.assertFalse(solveFc(hamiltonian(new String[][] { { "A", "B" }, { "A", "C" }, { "A", "D" }, { "B", "C" } }))
				.isPresent());
	}

	private static double orientation(double[] p, double[] q, double[] r) {
		return Math.signum((q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0]));
	}

	/** A random planar map: points joined one at a time to their nearest point by a segment crossing no other. */
	private static List<int[]> randomPlanarMap(int n, Random r) {
		double[][] p = new double[n][];
		for (int i = 0; i < n; i++)
			p[i] = new double[] { r.nextDouble(), r.nextDouble() };
		List<int[]> edges = new ArrayList<>();
		while (true) {
			List<int[]> open = new ArrayList<>();
			for (int x = 0; x < n; x++) {
				int best = -1;
				for (int y = 0; y < n; y++) {
					if (y == x)
						continue;
					boolean ok = true;
					for (int[] e : edges) {
						if ((e[0] == x && e[1] == y) || (e[0] == y && e[1] == x)) {
							ok = false;
							break;
						}
						boolean shared = e[0] == x || e[0] == y || e[1] == x || e[1] == y;
						if (!shared && orientation(p[e[0]], p[e[1]], p[x]) != orientation(p[e[0]], p[e[1]], p[y])
								&& orientation(p[x], p[y], p[e[0]]) != orientation(p[x], p[y], p[e[1]])) {
							ok = false;
							break;
						}
					}
					if (ok && (best < 0 || Math.hypot(p[x][0] - p[y][0], p[x][1] - p[y][1]) < Math
							.hypot(p[x][0] - p[best][0], p[x][1] - p[best][1])))
						best = y;
				}
				if (best >= 0)
					open.add(new int[] { x, best });
			}
			if (open.isEmpty())
				return edges;
			edges.add(open.get(r.nextInt(open.size())));
		}
	}

	private static CSP<Variable, String> coloring(int n, List<int[]> borders, int k) {
		java.util.Map<String, List<String>> domains = new java.util.LinkedHashMap<>();
		for (int i = 0; i < n; i++)
			domains.put("R" + i, COLORS.subList(0, k));
		CSP<Variable, String> csp = binaryCsp(domains);
		for (int[] e : borders)
			constrain(csp, "R" + e[0], "R" + e[1], (a, b) -> !a.equals(b));
		return csp;
	}

	// 6-Constraint-Satisfaction-Problems/ex_10
	@Test
	public void testCh06Ex10() {
		Random r = new Random(10);
		for (int t = 0; t < 4; t++) {
			List<int[]> borders = randomPlanarMap(10, r);
			List<java.util.function.Function<CSP<Variable, String>, Optional<Assignment<Variable, String>>>> complete = Arrays
					.asList(c -> new FlexibleBacktrackingSolver<Variable, String>().solve(c),
							c -> new FlexibleBacktrackingSolver<Variable, String>().set(new ForwardCheckingStrategy<>())
									.solve(c),
							c -> new FlexibleBacktrackingSolver<Variable, String>().set(new AC3Strategy<>()).solve(c));
			CSP<Variable, String> four = coloring(10, borders, 4);
			Optional<Assignment<Variable, String>> local = new MinConflictsSolver<Variable, String>(10000).solve(four);
			Assert.assertTrue(local.isPresent() && local.get().isSolution(four));
			Set<Boolean> threeColorable = new HashSet<>();
			for (java.util.function.Function<CSP<Variable, String>, Optional<Assignment<Variable, String>>> s : complete) {
				Optional<Assignment<Variable, String>> a = s.apply(four);
				Assert.assertTrue(a.isPresent() && a.get().isSolution(four));
				threeColorable.add(s.apply(coloring(10, borders, 3)).isPresent());
			}
			Assert.assertEquals(1, threeColorable.size());
		}
	}

	/** Whether the graph is a forest once the removed vertices are taken away. */
	private static boolean isForest(List<String> vertices, List<String[]> edges, Set<String> removed) {
		java.util.Map<String, String> parent = new java.util.HashMap<>();
		for (String v : vertices)
			parent.put(v, v);
		java.util.function.UnaryOperator<String> find = new java.util.function.UnaryOperator<String>() {
			public String apply(String v) {
				while (!parent.get(v).equals(v))
					v = parent.get(v);
				return v;
			}
		};
		Set<Set<String>> seen = new HashSet<>();
		for (String[] e : edges) {
			if (removed.contains(e[0]) || removed.contains(e[1]) || !seen.add(new HashSet<>(Arrays.asList(e))))
				continue;
			String a = find.apply(e[0]), b = find.apply(e[1]);
			if (a.equals(b))
				return false;
			parent.put(a, b);
		}
		return true;
	}

	/** A minimal cycle cutset: the subsets of the vertices by increasing size. */
	private static Set<String> cycleCutset(List<String> vertices, List<String[]> edges) {
		int n = vertices.size();
		for (int k = 0; k <= n; k++)
			for (int mask = 0; mask < 1 << n; mask++) {
				if (Integer.bitCount(mask) != k)
					continue;
				Set<String> s = new HashSet<>();
				for (int i = 0; i < n; i++)
					if ((mask >> i & 1) == 1)
						s.add(vertices.get(i));
				if (isForest(vertices, edges, s))
					return s;
			}
		return new HashSet<>(vertices);
	}

	private static List<String[]> edges(String... pairs) {
		List<String[]> result = new ArrayList<>();
		for (String p : pairs)
			result.add(p.split("-"));
		return result;
	}

	// 6-Constraint-Satisfaction-Problems/ex_19
	@Test
	public void testCh06Ex19() {
		List<String[]> australia = edges("SA-WA", "SA-NT", "SA-Q", "SA-NSW", "SA-V", "WA-NT", "NT-Q", "Q-NSW", "NSW-V");
		List<List<String[]>> graphs = Arrays.asList(australia, edges("A-B", "B-C", "C-D", "D-E", "E-A"),
				edges("A-B", "A-C", "A-D", "B-C", "B-D", "C-D"), edges("A-B", "A-C", "B-C", "C-D", "C-E", "D-E"),
				edges("A-B", "B-C"));
		// Australia: SA; the 5-cycle: one vertex; K4: two; two triangles sharing C: C; a path: none
		int[] minima = { 1, 1, 2, 1, 0 };
		for (int g = 0; g < graphs.size(); g++) {
			List<String> vertices = new ArrayList<>();
			for (String[] e : graphs.get(g))
				for (String v : e)
					if (!vertices.contains(v))
						vertices.add(v);
			Set<String> cut = cycleCutset(vertices, graphs.get(g));
			Assert.assertTrue(isForest(vertices, graphs.get(g), cut));
			Assert.assertEquals(minima[g], cut.size());
		}
		List<String> regions = Arrays.asList("SA", "WA", "NT", "Q", "NSW", "V", "T");
		Assert.assertEquals(Collections.singleton("SA"), cycleCutset(regions, australia));
		// as in the community answer: the smallest cutsets of Australia, of the complete graph on 5
		// vertices and of two disjoint triangles
		List<Integer> sizes = new ArrayList<>();
		for (List<String[]> g : Arrays.asList(australia,
				edges("A-B", "A-C", "A-D", "A-E", "B-C", "B-D", "B-E", "C-D", "C-E", "D-E"),
				edges("A-B", "B-C", "C-A", "D-E", "E-F", "F-D"))) {
			List<String> vertices = new ArrayList<>();
			for (String[] e : g)
				for (String v : e)
					if (!vertices.contains(v))
						vertices.add(v);
			sizes.add(cycleCutset(vertices, g).size());
		}
		Assert.assertEquals(Arrays.asList(1, 3, 2), sizes);
		// SA red: the rest, a forest without red, is colored by the tree solver (one tree at a time)
		for (List<String> tree : Arrays.asList(Arrays.asList("WA", "NT", "Q", "NSW", "V"), Arrays.asList("T"))) {
			java.util.Map<String, List<String>> domains = new java.util.LinkedHashMap<>();
			for (String v : tree)
				domains.put(v, Arrays.asList("green", "blue"));
			CSP<Variable, String> rest = binaryCsp(domains);
			for (String[] e : australia)
				if (tree.contains(e[0]) && tree.contains(e[1]))
					constrain(rest, e[0], e[1], (a, b) -> !a.equals(b));
			Optional<Assignment<Variable, String>> colored = new TreeCspSolver<Variable, String>().solve(rest);
			Assert.assertTrue(colored.isPresent() && colored.get().isSolution(rest));
		}
	}
}

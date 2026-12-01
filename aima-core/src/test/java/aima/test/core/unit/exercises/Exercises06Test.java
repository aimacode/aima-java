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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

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

	// 6-Constraint-Satisfaction-Problems/ex_11
	@Test
	public void testCh06Ex11() {
		MapColoringCSP csp = australiaWith("G", "R");
		Assert.assertTrue(new AC3Strategy<Variable, String>().apply(csp).inconsistencyFound());
		Assert.assertEquals(0, countSolutions(australiaWith("G", "R")));
	}

	// 6-Constraint-Satisfaction-Problems/ex_12
	@Test
	public void testCh06Ex12() {
		MapColoringCSP csp = australiaWith("R", "B");
		Assert.assertTrue(new AC3Strategy<Variable, String>().apply(csp).inconsistencyFound());
		Assert.assertEquals(0, countSolutions(australiaWith("R", "B")));
		// a satisfiable pair is not rejected
		Assert.assertFalse(new AC3Strategy<Variable, String>().apply(australiaWith("R", "R")).inconsistencyFound());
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
	}

	// 6-Constraint-Satisfaction-Problems/ex_16
	@Test
	public void testCh06Ex16() {
		SudokuCSP sudoku = new SudokuCSP(SudokuCSP.EASY1);
		Assignment<Variable, Integer> given = sudoku.inferAssignment();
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
		// a 3 x 2 board without two squares of the same colour, (0, 0) and (2, 0), cannot be tiled
		CSP<Variable, Integer> mutilated = dominoes(3, 2, new HashSet<>(Arrays.asList(0, 4)));
		Assert.assertFalse(new FlexibleBacktrackingSolver<Variable, Integer>().set(new ForwardCheckingStrategy<>())
				.solve(mutilated).isPresent());
	}
}

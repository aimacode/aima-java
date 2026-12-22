package aima.test.core.unit.exercises;

import aima.core.environment.map.MapFunctions;
import aima.core.environment.map.MoveToAction;
import aima.core.environment.map.SimplifiedRoadMapOfRomania;
import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;
import aima.core.search.csp.solver.CspHeuristics;
import aima.core.search.csp.solver.CspListener;
import aima.core.search.csp.solver.FlexibleBacktrackingSolver;
import aima.core.search.csp.solver.MinConflictsSolver;
import aima.core.search.csp.solver.TreeCspSolver;
import aima.core.search.csp.solver.inference.AC3Strategy;
import aima.core.search.csp.solver.inference.AC4Strategy;
import aima.core.search.csp.solver.inference.ForwardCheckingStrategy;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.uninformed.BreadthFirstSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Tests for the exercises new in the 4th edition, chapter 6 (Constraint Satisfaction
 * Problems).
 */
public class Exercises4e06Test {

	/** A binary constraint given as a condition on (A, a, B, b), as in aima-python. */
	private interface Condition<VAL> {
		boolean test(String A, VAL a, String B, VAL b);
	}

	/**
	 * A CSP with the variables in the given order, their domains, and one binary
	 * constraint for each pair of neighbors.
	 */
	private static <VAL> CSP<Variable, VAL> csp(List<String> variables, Map<String, List<VAL>> domains,
			Map<String, List<String>> neighbors, Condition<VAL> condition) {
		List<Variable> vars = new ArrayList<>();
		for (String v : variables)
			vars.add(new Variable(v));
		CSP<Variable, VAL> csp = new CSP<>(vars);
		for (Variable v : vars)
			csp.setDomain(v, new Domain<>(domains.get(v.getName())));
		Set<Set<String>> done = new HashSet<>();
		for (String A : variables)
			for (String B : neighbors.get(A))
				if (done.add(new HashSet<>(Arrays.asList(A, B))))
					csp.addConstraint(new NaryConstraint<>(Arrays.asList(new Variable(A), new Variable(B)),
							values -> condition.test(A, values.get(0), B, values.get(1))));
		return csp;
	}

	private static Map<String, List<String>> allNeighbors(List<String> variables) {
		Map<String, List<String>> neighbors = new LinkedHashMap<>();
		for (String v : variables) {
			List<String> others = new ArrayList<>(variables);
			others.remove(v);
			neighbors.put(v, others);
		}
		return neighbors;
	}

	private static <VAL> Map<String, VAL> asMap(Assignment<Variable, VAL> a) {
		Map<String, VAL> m = new LinkedHashMap<>();
		for (Variable v : a.getVariables())
			m.put(v.getName(), a.getValue(v));
		return m;
	}

	/** All the complete consistent assignments, in the order of the variables and domains. */
	private static <VAL> List<Map<String, VAL>> solutions(CSP<Variable, VAL> csp) {
		List<Map<String, VAL>> found = new ArrayList<>();
		enumerate(csp, new Assignment<>(), 0, found);
		return found;
	}

	private static <VAL> void enumerate(CSP<Variable, VAL> csp, Assignment<Variable, VAL> a, int i,
			List<Map<String, VAL>> found) {
		if (i == csp.getVariables().size()) {
			if (a.isSolution(csp)) {
				Map<String, VAL> m = new LinkedHashMap<>();
				for (Variable v : csp.getVariables())
					m.put(v.getName(), a.getValue(v));
				found.add(m);
			}
			return;
		}
		Variable v = csp.getVariables().get(i);
		for (VAL value : csp.getDomain(v)) {
			a.add(v, value);
			enumerate(csp, a, i + 1, found);
		}
		a.remove(v);
	}

	/** Whether every value of every variable has a support under every binary constraint. */
	private static <VAL> boolean isArcConsistent(CSP<Variable, VAL> csp) {
		for (Constraint<Variable, VAL> c : csp.getConstraints())
			for (int k = 0; k < 2; k++) {
				Variable X = c.getScope().get(k), Y = c.getScope().get(1 - k);
				for (VAL x : csp.getDomain(X)) {
					boolean supported = false;
					for (VAL y : csp.getDomain(Y)) {
						Assignment<Variable, VAL> a = new Assignment<>();
						a.add(X, x);
						a.add(Y, y);
						supported |= c.isSatisfiedWith(a);
					}
					if (!supported)
						return false;
				}
			}
		return true;
	}

	private static <VAL> Map<String, List<VAL>> domains(CSP<Variable, VAL> csp) {
		Map<String, List<VAL>> m = new HashMap<>();
		for (Variable v : csp.getVariables())
			m.put(v.getName(), csp.getDomain(v).asList());
		return m;
	}

	private static <VAL> Optional<Assignment<Variable, VAL>> backtracking(CSP<Variable, VAL> csp) {
		return new FlexibleBacktrackingSolver<Variable, VAL>().solve(csp);
	}

	private static List<Integer> range(int from, int to) {
		List<Integer> r = new ArrayList<>();
		for (int i = from; i < to; i++)
			r.add(i);
		return r;
	}

	private static Map<String, List<Integer>> sameDomain(List<String> variables, List<Integer> values) {
		Map<String, List<Integer>> m = new HashMap<>();
		for (String v : variables)
			m.put(v, values);
		return m;
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_1
	@Test
	public void testCh4e06Ex01() {
		// 4e/6/MDBS
		List<String> people = Arrays.asList("M", "D", "B", "S", "T", "G");
		Set<Set<String>> adjacent = new HashSet<>(Arrays.asList(new HashSet<>(Arrays.asList("B", "M")),
				new HashSet<>(Arrays.asList("B", "D")), new HashSet<>(Arrays.asList("S", "T"))));
		Condition<Integer> constraint = (A, a, B, b) -> {
			if (a.equals(b))
				return false;
			// the unary constraint, as a constraint
			if (A.equals("G") && a != 1 && a != 6 || B.equals("G") && b != 1 && b != 6)
				return false;
			if (adjacent.contains(new HashSet<>(Arrays.asList(A, B))))
				return Math.abs(a - b) == 1;
			return true;
		};
		CSP<Variable, Integer> csp = csp(people, sameDomain(people, range(1, 7)), allNeighbors(people), constraint);
		Map<String, Integer> solution = asMap(backtracking(csp).get());
		Assert.assertTrue(solutions(csp).contains(solution));
		Assert.assertTrue(solution.get("G") == 1 || solution.get("G") == 6);
		Assert.assertEquals(1, Math.abs(solution.get("S") - solution.get("T")));
		int m = solution.get("M"), d = solution.get("D"), b = solution.get("B");
		Assert.assertTrue(Math.min(m, d) < b && b < Math.max(m, d));
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_2
	@Test
	public void testCh4e06Ex02() {
		// 4e/6/XYAC
		Condition<Integer> constraint = (A, a, B, b) -> {
			int x = A.equals("X") ? a : b, y = A.equals("X") ? b : a;
			return x < y && x + y > 8;
		};
		Map<String, List<Integer>> domains = new HashMap<>();
		domains.put("X", range(1, 7));
		domains.put("Y", Arrays.asList(2, 4, 6));
		Map<String, List<String>> neighbors = allNeighbors(Arrays.asList("X", "Y"));
		CSP<Variable, Integer> csp = csp(Arrays.asList("X", "Y"), domains, neighbors, constraint);
		new AC3Strategy<Variable, Integer>().revise(csp, new Variable("X"), new Variable("Y"));
		// what is left of X is exactly the values with a support in Y, and Y is untouched
		List<Integer> supported = new ArrayList<>();
		for (int x = 1; x < 7; x++)
			for (int y : Arrays.asList(2, 4, 6))
				if (constraint.test("X", x, "Y", y)) {
					supported.add(x);
					break;
				}
		Assert.assertEquals(supported, csp.getDomain(new Variable("X")).asList());
		Assert.assertEquals(Arrays.asList(2, 4, 6), csp.getDomain(new Variable("Y")).asList());
	}

	/**
	 * A random binary CSP: each pair of variables is constrained with probability
	 * density, and each constraint forbids a fraction tightness of the value pairs. The
	 * variables are 0..n-1, in the order given by build.
	 */
	private static class RandomCsp {
		final int n, d;
		final Map<String, List<String>> neighbors = new LinkedHashMap<>();
		final Map<List<String>, Set<List<Integer>>> allowed = new HashMap<>();

		RandomCsp(Random rng, int n, int d, double density, double tightness) {
			this.n = n;
			this.d = d;
			for (int v = 0; v < n; v++)
				neighbors.put(String.valueOf(v), new ArrayList<>());
			for (int a = 0; a < n; a++)
				for (int b = a + 1; b < n; b++)
					if (rng.nextDouble() < density) {
						List<List<Integer>> pairs = new ArrayList<>();
						for (int x = 0; x < d; x++)
							for (int y = 0; y < d; y++)
								pairs.add(Arrays.asList(x, y));
						Collections.shuffle(pairs, rng);
						Set<List<Integer>> ok = new HashSet<>(
								pairs.subList(0, (int) Math.round(pairs.size() * (1 - tightness))));
						Set<List<Integer>> reversed = new HashSet<>();
						for (List<Integer> p : ok)
							reversed.add(Arrays.asList(p.get(1), p.get(0)));
						String A = String.valueOf(a), B = String.valueOf(b);
						allowed.put(Arrays.asList(A, B), ok);
						allowed.put(Arrays.asList(B, A), reversed);
						neighbors.get(A).add(B);
						neighbors.get(B).add(A);
					}
		}

		CSP<Variable, Integer> build(List<String> order) {
			return csp(order, sameDomain(order, range(0, d)), neighbors,
					(A, a, B, b) -> allowed.get(Arrays.asList(A, B)).contains(Arrays.asList(a, b)));
		}

		CSP<Variable, Integer> build() {
			return build(new ArrayList<>(neighbors.keySet()));
		}
	}

	/**
	 * The domains left by AC3 with the variables queued in the CSP's order, null if it
	 * finds the CSP inconsistent (it then stops at once, with domains that depend on
	 * the order).
	 */
	private static Map<String, List<Integer>> ac3Domains(CSP<Variable, Integer> csp) {
		if (new AC3Strategy<Variable, Integer>().apply(csp).inconsistencyFound())
			return null;
		Map<String, List<Integer>> m = new HashMap<>();
		for (Variable v : csp.getVariables()) {
			List<Integer> values = new ArrayList<>(csp.getDomain(v).asList());
			Collections.sort(values);
			m.put(v.getName(), values);
		}
		return m;
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_3
	@Test
	public void testCh4e06Ex03() {
		// 4e/6/CPTF
		Random rng = new Random(3);
		Variable X0 = new Variable("0");
		for (int i = 0; i < 50; i++) {
			RandomCsp random = new RandomCsp(rng, 6, 3, 0.5, 0.4);
			List<String> order = new ArrayList<>(random.neighbors.keySet());
			Map<String, List<Integer>> domains = ac3Domains(random.build(order));
			// (viii) false: any order of the queue gives the same domains, as in the authors' answer
			for (int k = 0; k < 3; k++) {
				Collections.shuffle(order, rng);
				Assert.assertEquals(domains, ac3Domains(random.build(order)));
			}
			// (vi) true: what forward checking removes after X0 = x, arc consistency removes too
			for (int x = 0; x < 3; x++) {
				CSP<Variable, Integer> fc = random.build();
				Assignment<Variable, Integer> assignment = new Assignment<>();
				assignment.add(X0, x);
				new ForwardCheckingStrategy<Variable, Integer>().apply(fc, assignment, X0);
				CSP<Variable, Integer> ac = random.build();
				ac.setDomain(X0, new Domain<>(x));
				if (!new AC3Strategy<Variable, Integer>().apply(ac).inconsistencyFound())
					for (Variable v : ac.getVariables())
						Assert.assertTrue(fc.getDomain(v).asList().containsAll(ac.getDomain(v).asList()));
			}
		}
		// (vii) false: on the chain X - Y - Z with X != Y and Y != Z, after X = 1 arc
		// consistency removes 1 from Z (through Y = {2}), forward checking does not
		Map<String, List<String>> chainNeighbors = new LinkedHashMap<>();
		chainNeighbors.put("X", Arrays.asList("Y"));
		chainNeighbors.put("Y", Arrays.asList("X", "Z"));
		chainNeighbors.put("Z", Arrays.asList("Y"));
		List<String> xyz = Arrays.asList("X", "Y", "Z");
		CSP<Variable, Integer> chain = csp(xyz, sameDomain(xyz, Arrays.asList(1, 2)), chainNeighbors,
				(A, a, B, b) -> !a.equals(b));
		Assignment<Variable, Integer> xIsOne = new Assignment<>();
		xIsOne.add(new Variable("X"), 1);
		new ForwardCheckingStrategy<Variable, Integer>().apply(chain, xIsOne, new Variable("X"));
		Assert.assertEquals(Arrays.asList(1, 2), chain.getDomain(new Variable("Z")).asList());
		// (i) false: so the CSP is not arc consistent after forward checking
		Assert.assertFalse(isArcConsistent(chain));
		chain.setDomain(new Variable("X"), new Domain<>(1));
		new AC3Strategy<Variable, Integer>().apply(chain);
		Assert.assertEquals(Arrays.asList(1), chain.getDomain(new Variable("Z")).asList());
		// (iv) true: two search algorithms can return different solutions
		Map<String, List<String>> colorNeighbors = new LinkedHashMap<>();
		colorNeighbors.put("A", Arrays.asList("B"));
		colorNeighbors.put("B", Arrays.asList("A"));
		colorNeighbors.put("C", new ArrayList<>());
		List<String> abc = Arrays.asList("A", "B", "C");
		CSP<Variable, Integer> colors = csp(abc, sameDomain(abc, Arrays.asList(1, 2, 3)), colorNeighbors,
				(A, a, B, b) -> !a.equals(b));
		Set<Map<String, Integer>> found = new HashSet<>();
		found.add(asMap(backtracking(colors).get()));
		found.add(asMap(new FlexibleBacktrackingSolver<Variable, Integer>().set(CspHeuristics.lcv()).solve(colors)
				.get()));
		for (int i = 0; i < 20; i++)
			found.add(asMap(new MinConflictsSolver<Variable, Integer>(1000).solve(colors).get()));
		Assert.assertTrue(found.size() > 1);
	}

	/**
	 * The 4x4 Futoshiki of the figure: X11 < X12, X13 < X23, X14 < X24, X32 < X22,
	 * X32 < X42, with X34 = 3 and X43 = 2 as unary constraints on the domains.
	 */
	private static CSP<Variable, Integer> futoshiki() {
		List<String> cells = new ArrayList<>();
		for (int i = 1; i <= 4; i++)
			for (int j = 1; j <= 4; j++)
				cells.add("X" + i + j);
		Set<List<String>> less = new HashSet<>(Arrays.asList(Arrays.asList("X11", "X12"),
				Arrays.asList("X13", "X23"), Arrays.asList("X14", "X24"), Arrays.asList("X32", "X22"),
				Arrays.asList("X32", "X42")));
		Map<String, List<String>> neighbors = new LinkedHashMap<>();
		for (String c : cells) {
			List<String> ns = new ArrayList<>();
			for (String d : cells)
				if (!d.equals(c) && (d.charAt(1) == c.charAt(1) || d.charAt(2) == c.charAt(2)))
					ns.add(d);
			neighbors.put(c, ns);
		}
		Map<String, List<Integer>> domains = sameDomain(cells, Arrays.asList(1, 2, 3, 4));
		domains.put("X34", Arrays.asList(3));
		domains.put("X43", Arrays.asList(2));
		return csp(cells, domains, neighbors, (A, a, B, b) -> {
			if ((A.charAt(1) == B.charAt(1) || A.charAt(2) == B.charAt(2)) && a.equals(b))
				return false;
			return !(less.contains(Arrays.asList(A, B)) && a >= b || less.contains(Arrays.asList(B, A)) && b >= a);
		});
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_4
	@Test
	public void testCh4e06Ex04() {
		// 4e/6/FUTO
		CSP<Variable, Integer> csp = futoshiki();
		Assignment<Variable, Integer> solution = new FlexibleBacktrackingSolver<Variable, Integer>()
				.set(CspHeuristics.mrv()).set(new ForwardCheckingStrategy<>()).solve(futoshiki()).get();
		Assert.assertTrue(solution.isSolution(futoshiki()));
		// (b) the two arcs between X14 and X24 alone keep the values AC3 keeps there
		CSP<Variable, Integer> local = futoshiki();
		Variable X14 = new Variable("X14"), X24 = new Variable("X24");
		AC3Strategy<Variable, Integer> ac3 = new AC3Strategy<>();
		for (int i = 0; i < 2; i++) {
			ac3.revise(local, X14, X24);
			ac3.revise(local, X24, X14);
		}
		Assert.assertFalse(new AC3Strategy<Variable, Integer>().apply(csp).inconsistencyFound());
		Assert.assertTrue(isArcConsistent(csp));
		for (Variable v : Arrays.asList(X14, X24))
			Assert.assertTrue(local.getDomain(v).asList().containsAll(csp.getDomain(v).asList()));
		// (c)-(e) arc consistency keeps the solution and agrees with AC4
		for (Variable v : csp.getVariables())
			Assert.assertTrue(csp.getDomain(v).contains(solution.getValue(v)));
		CSP<Variable, Integer> other = futoshiki();
		new AC4Strategy<Variable, Integer>().apply(other);
		for (Variable v : csp.getVariables())
			Assert.assertEquals(new HashSet<>(csp.getDomain(v).asList()), new HashSet<>(other.getDomain(v).asList()));
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_5
	@Test
	public void testCh4e06Ex05() {
		// 4e/6/ABCT
		List<String> abc = Arrays.asList("A", "B", "C");
		Map<String, List<Integer>> twoValues = sameDomain(abc, Arrays.asList(1, 2));
		CSP<Variable, Integer> csp = csp(abc, twoValues, allNeighbors(abc), (A, a, B, b) -> !a.equals(b));
		boolean consistent = !new AC3Strategy<Variable, Integer>().apply(csp).inconsistencyFound();
		CSP<Variable, Integer> other = csp(abc, twoValues, allNeighbors(abc), (A, a, B, b) -> !a.equals(b));
		Assert.assertEquals(consistent, !new AC4Strategy<Variable, Integer>().apply(other).inconsistencyFound());
		for (Variable v : csp.getVariables())
			Assert.assertEquals(new HashSet<>(csp.getDomain(v).asList()), new HashSet<>(other.getDomain(v).asList()));
		Assert.assertEquals(consistent, isArcConsistent(csp));
		CSP<Variable, Integer> fresh = csp(abc, twoValues, allNeighbors(abc), (A, a, B, b) -> !a.equals(b));
		Assert.assertEquals(!solutions(fresh).isEmpty(), backtracking(fresh).isPresent());
		// on another instance, A = 1 makes arc consistency solve the triangle
		Map<String, List<Integer>> domains = new HashMap<>();
		domains.put("A", Arrays.asList(1));
		domains.put("B", Arrays.asList(1, 2, 3));
		domains.put("C", Arrays.asList(2, 3));
		csp = csp(abc, domains, allNeighbors(abc), (A, a, B, b) -> !a.equals(b));
		Assert.assertFalse(new AC3Strategy<Variable, Integer>().apply(csp).inconsistencyFound());
		Map<String, List<Integer>> expected = new HashMap<>();
		expected.put("A", Arrays.asList(1));
		expected.put("B", Arrays.asList(2, 3));
		expected.put("C", Arrays.asList(2, 3));
		Assert.assertEquals(expected, domains(csp));
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_7
	@Test
	public void testCh4e06Ex07() {
		// 4e/6/RCSP
		Random rng = new Random(7);
		double[] ratios = { 0.5, 1, 1.5, 2, 3, 4, 7 };
		int n = 15;
		// the median effort of 20 problems: a sum is dominated by the rare sparse problem
		// with an unsolvable component, on which chronological backtracking thrashes
		long[] work = new long[ratios.length];
		for (int r = 0; r < ratios.length; r++) {
			long[] each = new long[20];
			for (int i = 0; i < 20; i++) {
				CSP<Variable, Integer> csp = new RandomCsp(rng, n, 3, Math.min(1, ratios[r] / ((n - 1) / 2.0)), 0.33)
						.build();
				int[] assigns = { 0 };
				FlexibleBacktrackingSolver<Variable, Integer> solver = new FlexibleBacktrackingSolver<>();
				solver.addCspListener(new CspListener<Variable, Integer>() {
					@Override
					public void stateChanged(CSP<Variable, Integer> c, Assignment<Variable, Integer> a, Variable v) {
						if (v != null)
							assigns[0]++;
					}
				});
				solver.solve(csp);
				each[i] = assigns[0];
			}
			Arrays.sort(each);
			work[r] = each[10];
		}
		long max = Arrays.stream(work).max().getAsLong();
		int peak = 0;
		while (work[peak] != max)
			peak++;
		// the solving effort is low at both ends and peaks in a critical range,
		// as in the authors' answer
		Assert.assertTrue(0 < peak && peak < ratios.length - 1);
		Assert.assertTrue(work[0] < max / 2.0 && work[ratios.length - 1] < max / 2.0);
	}

	/** Unary constraints as domains: B in {P, R}, C != S, D != Q. */
	private static CSP<Variable, String> restaurant() {
		Map<String, List<String>> domains = new HashMap<>();
		domains.put("A", Arrays.asList("P", "Q", "R", "S"));
		domains.put("B", Arrays.asList("P", "R"));
		domains.put("C", Arrays.asList("P", "Q", "R"));
		domains.put("D", Arrays.asList("P", "R", "S"));
		Map<String, List<String>> neighbors = new LinkedHashMap<>();
		neighbors.put("A", Arrays.asList("B", "C"));
		neighbors.put("B", Arrays.asList("A", "C"));
		neighbors.put("C", Arrays.asList("A", "B", "D"));
		neighbors.put("D", Arrays.asList("C"));
		return csp(Arrays.asList("A", "B", "C", "D"), domains, neighbors, (A, a, B, b) -> {
			if (new HashSet<>(Arrays.asList(A, B)).equals(new HashSet<>(Arrays.asList("A", "C"))))
				return a.equals(b);
			return !a.equals(b);
		});
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_8
	@Test
	public void testCh4e06Ex08() {
		// 4e/6/BCTA
		// (b) backtracking in alphabetical order returns the first solution in that order
		Assert.assertEquals(solutions(restaurant()).get(0), asMap(backtracking(restaurant()).get()));
		// (c) forward checking after A = P removes exactly the values that clash with it
		CSP<Variable, String> csp = restaurant();
		Variable A = new Variable("A");
		Assignment<Variable, String> aIsP = new Assignment<>();
		aIsP.add(A, "P");
		Map<String, List<String>> before = domains(csp);
		new ForwardCheckingStrategy<Variable, String>().apply(csp, aIsP, A);
		Set<List<String>> removed = new HashSet<>(), clashing = new HashSet<>();
		for (Variable v : csp.getVariables())
			for (String value : before.get(v.getName()))
				if (!csp.getDomain(v).contains(value))
					removed.add(Arrays.asList(v.getName(), value));
		for (Constraint<Variable, String> c : csp.getConstraints(A)) {
			Variable B = csp.getNeighbor(A, c);
			for (String b : before.get(B.getName())) {
				Assignment<Variable, String> pair = new Assignment<>();
				pair.add(A, "P");
				pair.add(B, b);
				if (!c.isSatisfiedWith(pair))
					clashing.add(Arrays.asList(B.getName(), b));
			}
		}
		Assert.assertEquals(clashing, removed);
		// (d) the conflicts of B are the violated constraints, and min-conflicts takes the fewest
		Assignment<Variable, String> current = new Assignment<>();
		for (String v : Arrays.asList("A", "B", "C", "D"))
			current.add(new Variable(v), "P");
		csp = restaurant();
		Variable B = new Variable("B");
		MinConflictsSolver<Variable, String> minConflicts = new MinConflictsSolver<>(100);
		int fewest = Integer.MAX_VALUE;
		for (String b : csp.getDomain(B)) {
			int violated = 0;
			for (Constraint<Variable, String> c : csp.getConstraints(B)) {
				Assignment<Variable, String> world = current.clone();
				world.add(B, b);
				if (!c.isSatisfiedWith(world))
					violated++;
			}
			Assert.assertEquals(violated, minConflicts.countConflicts(B, b, current, csp));
			fewest = Math.min(fewest, violated);
		}
		String best = minConflicts.getMinConflictValueFor(B, current, csp);
		Assert.assertEquals(fewest, minConflicts.countConflicts(B, best, current, csp));
	}

	/**
	 * Solve a CSP whose graph is a tree once X is removed: for each value of X, keep
	 * the values of its neighbors consistent with it and solve the rest as a tree.
	 */
	private static Map<String, Integer> cutsetConditioning(List<String> variables, Map<String, List<Integer>> domains,
			Map<String, List<String>> neighbors, Condition<Integer> condition, String X) {
		List<String> rest = new ArrayList<>(variables);
		rest.remove(X);
		for (int x : domains.get(X)) {
			Map<String, List<Integer>> restDomains = new HashMap<>();
			Map<String, List<String>> restNeighbors = new LinkedHashMap<>();
			for (String v : rest) {
				List<Integer> values = new ArrayList<>();
				for (int y : domains.get(v))
					if (!neighbors.get(X).contains(v) || condition.test(X, x, v, y))
						values.add(y);
				restDomains.put(v, values);
				List<String> ns = new ArrayList<>(neighbors.get(v));
				ns.remove(X);
				restNeighbors.put(v, ns);
			}
			Optional<Assignment<Variable, Integer>> assignment = new TreeCspSolver<Variable, Integer>()
					.solve(csp(rest, restDomains, restNeighbors, condition));
			if (assignment.isPresent()) {
				Map<String, Integer> result = asMap(assignment.get());
				result.put(X, x);
				return result;
			}
		}
		return null;
	}

	private static Map<String, List<String>> cycle(int n) {
		Map<String, List<String>> neighbors = new LinkedHashMap<>();
		for (int i = 0; i < n; i++)
			neighbors.put(String.valueOf(i),
					Arrays.asList(String.valueOf((i - 1 + n) % n), String.valueOf((i + 1) % n)));
		return neighbors;
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_9
	@Test
	public void testCh4e06Ex09() {
		// 4e/6/CGCS
		Random rng = new Random(9);
		for (int n = 3; n < 9; n++)
			for (int d : new int[] { 2, 3 }) {
				Map<List<String>, Set<List<Integer>>> allowed = new HashMap<>();
				for (int i = 0; i < n; i++) {
					Set<List<Integer>> ok = new HashSet<>(), reversed = new HashSet<>();
					for (int a = 0; a < d; a++)
						for (int b = 0; b < d; b++)
							if (rng.nextDouble() < 0.6) {
								ok.add(Arrays.asList(a, b));
								reversed.add(Arrays.asList(b, a));
							}
					String A = String.valueOf(i), B = String.valueOf((i + 1) % n);
					allowed.put(Arrays.asList(A, B), ok);
					allowed.put(Arrays.asList(B, A), reversed);
				}
				List<String> variables = new ArrayList<>(cycle(n).keySet());
				Map<String, List<Integer>> domains = sameDomain(variables, range(0, d));
				Condition<Integer> condition = (A, a, B, b) -> allowed.get(Arrays.asList(A, B))
						.contains(Arrays.asList(a, b));
				CSP<Variable, Integer> csp = csp(variables, domains, cycle(n), condition);
				Map<String, Integer> result = cutsetConditioning(variables, domains, cycle(n), condition, "0");
				// the same answer as backtracking: a solution exactly when there is one
				Assert.assertEquals(result == null, !backtracking(csp).isPresent());
				if (result != null) {
					Assignment<Variable, Integer> a = new Assignment<>();
					result.forEach((v, x) -> a.add(new Variable(v), x));
					Assert.assertTrue(a.isSolution(csp));
				}
			}
		// the odd cycle with two colors has no solution, the one with three has
		for (int d : new int[] { 2, 3 }) {
			List<String> variables = new ArrayList<>(cycle(5).keySet());
			Map<String, Integer> result = cutsetConditioning(variables, sameDomain(variables, range(0, d)), cycle(5),
					(A, a, B, b) -> !a.equals(b), "0");
			Assert.assertEquals(d == 3, result != null);
		}
	}

	/**
	 * The CSP of the authors' answer with S_{t+1} = Result(S_t, A_t) made binary: Z_t is
	 * the pair (S_t, A_t), Z_0 starts in the initial state and Z_{T-1} reaches a goal;
	 * the plan is the list of the actions, a city to drive to or NoOp.
	 */
	private static List<String> planAsCsp(aima.core.environment.map.Map map, String initial, String goal, int T) {
		java.util.function.BinaryOperator<String> result = (state, action) -> action.equals("NoOp") ? state : action;
		List<String> variables = new ArrayList<>();
		Map<String, List<List<String>>> domains = new HashMap<>();
		Map<String, List<String>> neighbors = new LinkedHashMap<>();
		for (int t = 0; t < T; t++) {
			List<List<String>> pairs = new ArrayList<>();
			for (String s : map.getLocations()) {
				List<String> actions = new ArrayList<>();
				for (MoveToAction a : MapFunctions.createActionsFunction(map).apply(s))
					actions.add(a.getToLocation());
				actions.add("NoOp");
				for (String a : actions)
					if ((t > 0 || s.equals(initial)) && (t < T - 1 || result.apply(s, a).equals(goal)))
						pairs.add(Arrays.asList(s, a));
			}
			variables.add(String.valueOf(t));
			domains.put(String.valueOf(t), pairs);
			List<String> ns = new ArrayList<>();
			for (int u : new int[] { t - 1, t + 1 })
				if (0 <= u && u < T)
					ns.add(String.valueOf(u));
			neighbors.put(String.valueOf(t), ns);
		}
		CSP<Variable, List<String>> csp = csp(variables, domains, neighbors, (A, a, B, b) -> {
			if (Integer.parseInt(A) > Integer.parseInt(B))
				return a.get(0).equals(result.apply(b.get(0), b.get(1)));
			return b.get(0).equals(result.apply(a.get(0), a.get(1)));
		});
		Optional<Assignment<Variable, List<String>>> solution = new FlexibleBacktrackingSolver<Variable, List<String>>()
				.set(new ForwardCheckingStrategy<>()).solve(csp);
		if (!solution.isPresent())
			return null;
		List<String> plan = new ArrayList<>();
		for (String t : variables)
			plan.add(solution.get().getValue(new Variable(t)).get(1));
		return plan;
	}

	// 4e6-Constraint-Satisfaction-Problems/ex_11
	@Test
	public void testCh4e06Ex11() {
		// 4e/6/SPCS
		aima.core.environment.map.Map map = new SimplifiedRoadMapOfRomania();
		String initial = SimplifiedRoadMapOfRomania.ARAD, goal = SimplifiedRoadMapOfRomania.BUCHAREST;
		GeneralProblem<String, MoveToAction> problem = new GeneralProblem<>(initial,
				MapFunctions.createActionsFunction(map), MapFunctions.createResultFunction(),
				Predicate.isEqual(goal));
		int shortest = new BreadthFirstSearch<>(new GraphSearch<String, MoveToAction>()).findActions(problem).get()
				.size();
		for (int T = 1; T < shortest + 2; T++) {
			List<String> plan = planAsCsp(map, initial, goal, T);
			// a plan of T steps (padded with NoOp) exists exactly from the shortest length on,
			// as in the authors' answer
			Assert.assertEquals(T >= shortest, plan != null);
			if (plan != null) {
				String state = initial;
				int moves = 0;
				for (String action : plan)
					if (!action.equals("NoOp")) {
						state = action;
						moves++;
					}
				Assert.assertEquals(goal, state);
				Assert.assertTrue(moves >= shortest);
			}
		}
	}
}

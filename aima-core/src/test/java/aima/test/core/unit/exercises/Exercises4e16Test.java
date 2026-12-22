package aima.test.core.unit.exercises;

import static aima.test.core.unit.exercises.BayesNets.bool;
import static aima.test.core.unit.exercises.BayesNets.close;
import static aima.test.core.unit.exercises.BayesNets.event;
import static aima.test.core.unit.exercises.BayesNets.letters;

import aima.core.probability.DecisionNetwork;
import aima.core.probability.RandomVariable;
import aima.core.probability.InformationGatheringAgent;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import aima.test.core.unit.exercises.BayesNets.Net;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Tests for the exercises new in the 4th edition, chapter 16 (Making Simple Decisions).
 */
public class Exercises4e16Test {

	private static final boolean T = true, F = false;
	private static final boolean[] TF = { T, F };

	/** An information-gathering agent for the tests: only its VPI is used. */
	private static class Agent extends InformationGatheringAgent<List<AssignmentProposition>, Object> {
		Agent(DecisionNetwork decnet, List<RandomVariable> observable, List<AssignmentProposition> evidence) {
			super(decnet, observable, evidence);
		}

		@Override
		protected Object request(RandomVariable var) {
			return var.getName();
		}

		@Override
		protected double getCost(RandomVariable var) {
			return 1;
		}

		@Override
		protected List<AssignmentProposition> integratePercept(List<AssignmentProposition> observedEvidence,
				List<AssignmentProposition> percept) {
			List<AssignmentProposition> result = new ArrayList<>(observedEvidence);
			result.addAll(percept);
			return result;
		}

		@Override
		protected Object toAction(Object decision) {
			return decision;
		}
	}

	private static double vpi(DecisionNetwork decnet, Net net, String name, Map<String, Boolean> evidence) {
		return new Agent(decnet, Arrays.asList(net.var(name)), Arrays.asList(net.evidence(evidence)))
				.getVpi(net.var(name));
	}

	private static double vpi(DecisionNetwork decnet, Net net, String name) {
		return vpi(decnet, net, name, event());
	}

	private static List<AssignmentProposition> e(Net net, Map<String, Boolean> evidence) {
		return Arrays.asList(net.evidence(evidence));
	}

	// 4e16-Making-Simple-Decisions/ex_5
	@Test
	public void testCh4e16Ex05() {
		// 4e/16/188-VALE
		Net net = new Net().add("R", "", 0.1).add("S", "R", 0.7, 0.2);
		RandVar eat = bool("Eat");
		RandomVariable R = net.var("R");
		java.util.function.BiFunction<Boolean, Boolean, Double> payoff = (a, r) -> a ? (r ? -100.0 : 10.0) : 0.0;
		DecisionNetwork cookie = new DecisionNetwork(net.bn(), eat, Arrays.asList(R),
				w -> payoff.apply((Boolean) w.get(eat), (Boolean) w.get(R)), new EnumerationAsk());
		List<AssignmentProposition> none = Collections.emptyList();
		// (a), (b) the expectimax tree: the chance nodes average the leaves with P(R)
		double pr = net.enumeration("R", event());
		double best = Double.NEGATIVE_INFINITY;
		for (boolean a : TF) {
			double eu = cookie.getExpectedUtility(a, none);
			Assert.assertTrue(close(eu, pr * payoff.apply(a, T) + (1 - pr) * payoff.apply(a, F)));
			best = Math.max(best, eu);
		}
		Assert.assertEquals(best, cookie.getMaximumExpectedUtility(none), 0);
		// (c)-(e) the posterior by Bayes' rule, and the VPI from the MEU after each reading
		for (boolean s : TF) {
			double p = net.enumeration("R", event("S", s));
			Map<String, Boolean> world = event("R", T, "S", s);
			double num = net.p("S", s, world) * 0.1;
			double den = net.p("S", s, event("R", T)) * 0.1 + net.p("S", s, event("R", F)) * 0.9;
			Assert.assertTrue(close(p, num / den));
		}
		double ps = net.enumeration("S", event());
		double value = ps * cookie.getMaximumExpectedUtility(e(net, event("S", T)))
				+ (1 - ps) * cookie.getMaximumExpectedUtility(e(net, event("S", F)))
				- cookie.getMaximumExpectedUtility(none);
		Assert.assertTrue(close(vpi(cookie, net, "S"), value) && value >= 0);
		// observing R itself is worth at least as much as smelling
		Assert.assertTrue(vpi(cookie, net, "R") >= vpi(cookie, net, "S"));
	}

	/** The expected cost of digging the sites in order until the treasure is found. */
	private static double expectedCost(List<Integer> order, double[] p, double[] c) {
		double total = 0, left = 1;
		for (int j : order) {
			total += left * c[j];
			left -= p[j];
		}
		return total;
	}

	private static List<List<Integer>> permutations(List<Integer> items) {
		List<List<Integer>> result = new ArrayList<>();
		if (items.isEmpty()) {
			result.add(new ArrayList<>());
			return result;
		}
		for (int i = 0; i < items.size(); i++) {
			List<Integer> rest = new ArrayList<>(items);
			Integer first = rest.remove(i);
			for (List<Integer> p : permutations(rest)) {
				p.add(0, first);
				result.add(p);
			}
		}
		return result;
	}

	// 4e16-Making-Simple-Decisions/ex_6
	@Test
	public void testCh4e16Ex06() {
		// 4e/16/HUNT
		Random rng = new Random(6);
		for (int trial = 0; trial < 30; trial++) {
			int n = 5;
			double[] w = new double[n], p = new double[n], c = new double[n];
			double sum = 0;
			for (int j = 0; j < n; j++)
				sum += w[j] = rng.nextDouble();
			for (int j = 0; j < n; j++)
				p[j] = w[j] / sum;
			for (int j = 0; j < n; j++)
				c[j] = 1 + 9 * rng.nextDouble();
			List<Integer> sites = Arrays.asList(0, 1, 2, 3, 4);
			double best = Double.POSITIVE_INFINITY;
			for (List<Integer> order : permutations(sites))
				best = Math.min(best, expectedCost(order, p, c));
			// the order of the treasure-hunt algorithm, by P(E_j) / C(E_j), is optimal
			List<Integer> ratio = new ArrayList<>(sites);
			ratio.sort((a, b) -> Double.compare(p[b] / c[b], p[a] / c[a]));
			Assert.assertTrue(close(expectedCost(ratio, p, c), best));
		}
	}

	// 4e16-Making-Simple-Decisions/ex_7
	@Test
	public void testCh4e16Ex07() {
		// 4e/16/188-DSEP
		Random rng = new Random(7);
		double[] table = new double[8];
		for (int k = 0; k < 8; k++)
			table[k] = -10 + 20 * rng.nextDouble();
		Net net = new Net().add("A", "", cpt(rng, 0)).add("B", "A", cpt(rng, 1)).add("C", "A", cpt(rng, 1))
				.add("D", "", cpt(rng, 0)).add("E", "A D", cpt(rng, 2));
		RandVar act = bool("Act");
		RandomVariable B = net.var("B"), C = net.var("C");
		// the row of (a, b, c), true first
		DecisionNetwork decnet = new DecisionNetwork(net.bn(), act, Arrays.asList(B, C),
				w -> table[((Boolean) w.get(act) ? 0 : 4) + ((Boolean) w.get(B) ? 0 : 2) + ((Boolean) w.get(C) ? 0 : 1)],
				new EnumerationAsk());
		List<String> parents = letters("BC");
		// the nodes d-separated from the parents of U have VPI 0
		Object[][] cases = { { "D", event() }, { "E", event("A", T) }, { "A", event("B", T, "C", F) } };
		for (Object[] cs : cases) {
			String X = (String) cs[0];
			@SuppressWarnings("unchecked")
			Map<String, Boolean> given = (Map<String, Boolean>) cs[1];
			List<String> rest = new ArrayList<>(parents);
			rest.removeAll(given.keySet());
			Assert.assertTrue(net.dSeparated(Arrays.asList(X), rest, new ArrayList<>(given.keySet())));
			Assert.assertTrue(close(vpi(decnet, net, X, given), 0));
		}
		// (b) with a constant utility every VPI is 0
		DecisionNetwork flat = new DecisionNetwork(net.bn(), act, Arrays.asList(B, C), w -> 0, new EnumerationAsk());
		for (String X : letters("ABCDE"))
			Assert.assertTrue(close(vpi(flat, net, X), 0));
	}

	private static double[] cpt(Random rng, int parents) {
		double[] result = new double[1 << parents];
		for (int i = 0; i < result.length; i++)
			result[i] = 0.1 + 0.8 * rng.nextDouble();
		return result;
	}

	/** An exact fraction, for the expected utilities of the doors. */
	private static final class Frac {
		final long num, den;

		Frac(long num, long den) {
			long g = gcd(Math.abs(num), Math.abs(den));
			this.num = (den < 0 ? -num : num) / g;
			this.den = Math.abs(den) / g;
		}

		static long gcd(long a, long b) {
			return b == 0 ? Math.max(a, 1) : gcd(b, a % b);
		}

		Frac plus(Frac o) {
			return new Frac(num * o.den + o.num * den, den * o.den);
		}

		Frac minus(Frac o) {
			return new Frac(num * o.den - o.num * den, den * o.den);
		}

		Frac times(Frac o) {
			return new Frac(num * o.num, den * o.den);
		}

		int compareTo(Frac o) {
			return Long.compare(num * o.den, o.num * den);
		}

		@Override
		public boolean equals(Object o) {
			return o instanceof Frac && ((Frac) o).num == num && ((Frac) o).den == den;
		}

		@Override
		public int hashCode() {
			return Long.hashCode(num) * 31 + Long.hashCode(den);
		}
	}

	private static List<List<Integer>> combinations(List<Integer> items, int k) {
		List<List<Integer>> result = new ArrayList<>();
		if (k == 0) {
			result.add(new ArrayList<>());
			return result;
		}
		for (int i = 0; i < items.size(); i++)
			for (List<Integer> c : combinations(items.subList(i + 1, items.size()), k - 1)) {
				c.add(0, items.get(i));
				result.add(c);
			}
		return result;
	}

	/**
	 * By enumeration over the door of the car (my first choice is door 0, and Monty opens
	 * k goat doors among the others, uniformly), the expected utilities of keeping and of
	 * switching to a uniformly chosen closed door, with car 1000 and goat 10.
	 */
	private static Frac[] monty(int n, int k) {
		Frac keep = new Frac(0, 1), switching = new Frac(0, 1);
		for (int car = 0; car < n; car++) {
			List<Integer> goats = new ArrayList<>();
			for (int d = 1; d < n; d++)
				if (d != car)
					goats.add(d);
			List<List<Integer>> opened = combinations(goats, k);
			for (List<Integer> doors : opened) {
				Frac weight = new Frac(1, (long) n * opened.size());
				List<Integer> closed = new ArrayList<>();
				for (int d = 1; d < n; d++)
					if (!doors.contains(d))
						closed.add(d);
				keep = keep.plus(weight.times(new Frac(car == 0 ? 1000 : 10, 1)));
				for (int d : closed)
					switching = switching.plus(weight.times(new Frac(d == car ? 1000 : 10, closed.size())));
			}
		}
		return new Frac[] { keep, switching };
	}

	/** The expected utility of opening d more doors and keeping the best one seen. */
	private static Frac secondDoors(int n, int d) {
		Frac total = new Frac(0, 1);
		for (int car = 0; car < n; car++)
			total = total.plus(new Frac(car <= d ? 1000 : 10, n));
		return total;
	}

	// 4e16-Making-Simple-Decisions/ex_9
	@Test
	public void testCh4e16Ex09() {
		// 4e/16/188-MONT
		int n = 6, k = 2;
		Frac noOffer = new Frac(0, 1);
		for (int car = 0; car < n; car++)
			noOffer = noOffer.plus(new Frac(car == 0 ? 1000 : 10, n));
		Frac[] ks = monty(n, k);
		Frac keep = ks[0], switching = ks[1];
		// (b) keeping is worth what it was worth without the offer, and switching more
		Assert.assertEquals(noOffer, keep);
		Assert.assertTrue(switching.compareTo(keep) > 0);
		// (c) the value of the information is that of the best action after it
		Frac bestAfter = switching.compareTo(keep) > 0 ? switching : keep;
		Assert.assertTrue(bestAfter.minus(noOffer).num > 0);
		// (d), (e) each door opened adds the same value, so its total grows linearly in d
		List<Frac> gains = new ArrayList<>();
		for (int d = 1; d < n; d++)
			gains.add(secondDoors(n, d).minus(secondDoors(n, d - 1)));
		Assert.assertEquals(1, new java.util.HashSet<>(gains).size());
		// and the largest d worth its price d^3 is the one where the cube passes the value
		double gain = gains.get(0).num / (double) gains.get(0).den;
		int largest = 0;
		for (int d = 0; d < n; d++)
			if (d * gain >= Math.pow(d, 3))
				largest = d;
		for (int d = largest + 1; d < n; d++)
			Assert.assertTrue(d * gain < Math.pow(d, 3));
		Assert.assertEquals(gains.get(0), secondDoors(n, 1).minus(noOffer));
	}
}

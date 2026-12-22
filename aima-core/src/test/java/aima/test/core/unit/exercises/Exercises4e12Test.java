package aima.test.core.unit.exercises;

import static aima.test.core.unit.exercises.BayesNets.bool;
import static aima.test.core.unit.exercises.BayesNets.close;
import static aima.test.core.unit.exercises.BayesNets.event;
import static aima.test.core.unit.exercises.BayesNets.events;
import static aima.test.core.unit.exercises.BayesNets.letters;
import static aima.test.core.unit.exercises.BayesNets.randomJoint;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.domain.FiniteIntegerDomain;
import aima.core.probability.full.FullJointDistribution;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import aima.test.core.unit.exercises.BayesNets.Joint;
import aima.test.core.unit.exercises.BayesNets.Net;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.ToDoubleFunction;

/**
 * Tests for the exercises new in the 4th edition, chapter 12 (Quantifying Uncertainty).
 */
public class Exercises4e12Test {

	private static final double DELTA = 1e-12;

	/** A net with the given (variable, parents) and CPTs drawn uniformly in [0.1, 0.9]. */
	private static Joint randomNetJoint(Random rng, String... spec) {
		Net net = new Net();
		for (int i = 0; i < spec.length; i += 2) {
			List<String> parents = BayesNets.names(spec[i + 1]);
			double[] cpt = new double[1 << parents.size()];
			for (int k = 0; k < cpt.length; k++)
				cpt[k] = 0.1 + 0.8 * rng.nextDouble();
			net.add(spec[i], parents, cpt);
		}
		return net.joint();
	}

	/** P(names = e) as a function of the complete event e. */
	private static ToDoubleFunction<Map<String, Boolean>> p(Joint P, String names) {
		return e -> P.prob(restrict(e, names));
	}

	/** P(names = e | given = e) as a function of the complete event e. */
	private static ToDoubleFunction<Map<String, Boolean>> c(Joint P, String names, String given) {
		return e -> P.cond(restrict(e, names), restrict(e, given));
	}

	@SafeVarargs
	private static ToDoubleFunction<Map<String, Boolean>> times(ToDoubleFunction<Map<String, Boolean>>... fs) {
		return e -> {
			double p = 1;
			for (ToDoubleFunction<Map<String, Boolean>> f : fs)
				p *= f.applyAsDouble(e);
			return p;
		};
	}

	private static Map<String, Boolean> restrict(Map<String, Boolean> e, String names) {
		Map<String, Boolean> r = new java.util.LinkedHashMap<>();
		for (String n : letters(names))
			r.put(n, e.get(n));
		return r;
	}

	private static double[] booleanTable(double tt, double tf, double ft, double ff) {
		return new double[] { tt, tf, ft, ff };
	}

	// 4e12-Quantifying-Uncertainty/ex_4
	@Test
	public void testCh4e12Ex04() {
		// 4e/12/UXYI
		RandVar X = bool("X"), Y = bool("Y");
		List<FullJointDistribution> found = new ArrayList<>();
		for (int k = 0; k < 21; k++) {
			double a = k / 100.0, b = 0.2 - a; // the table sums to 1
			FullJointDistribution P = new FullJointDistribution(booleanTable(0.6, 0.2, a, b), X, Y);
			if (P.isIndependent(X, Y))
				found.add(P);
		}
		Assert.assertEquals(1, found.size());
		FullJointDistribution P = found.get(0);
		Assert.assertEquals(1, P.enumerateJoint(), DELTA);
		Assert.assertEquals(P.enumerateJointAsk(X).getValues()[0],
				P.enumerateJointAsk(X, new AssignmentProposition(Y, true)).getValues()[0], DELTA);
	}

	// 4e12-Quantifying-Uncertainty/ex_5
	@Test
	public void testCh4e12Ex05() {
		// 4e/12/UXYS
		double g11 = 1 / 4.0, g12 = 1 / 16.0, g21 = 1 / 6.0, g22 = 1 / 24.0;
		double x3 = 1 / 6.0;
		double ratio = g11 / g21; // P(X=1) / P(X=2)
		double x2 = (1 - x3) / (ratio + 1);
		double[] PX = { ratio * x2, x2, x3 };
		double[] PY = { g11 / PX[0], g12 / PX[0], 0 };
		PY[2] = 1 - PY[0] - PY[1];
		// as in the authors' answer
		Assert.assertArrayEquals(new double[] { 1 / 2.0, 1 / 3.0, 1 / 6.0 }, PX, DELTA);
		Assert.assertArrayEquals(new double[] { 1 / 2.0, 1 / 8.0, 3 / 8.0 }, PY, DELTA);
		RandVar X = new RandVar("X", new FiniteIntegerDomain(1, 2, 3)), Y = new RandVar("Y",
				new FiniteIntegerDomain(1, 2, 3));
		double[] table = new double[9];
		for (int x = 0; x < 3; x++)
			for (int y = 0; y < 3; y++)
				table[3 * x + y] = PX[x] * PY[y];
		FullJointDistribution P = new FullJointDistribution(table, X, Y);
		Assert.assertEquals(g11, P.getValue(1, 1), DELTA);
		Assert.assertEquals(g12, P.getValue(1, 2), DELTA);
		Assert.assertEquals(g21, P.getValue(2, 1), DELTA);
		Assert.assertEquals(g22, P.getValue(2, 2), DELTA);
		Assert.assertTrue(P.isIndependent(X, Y));
		Assert.assertArrayEquals(new double[] { 3 / 16.0, 1 / 8.0, 1 / 12.0, 1 / 48.0, 1 / 16.0 },
				new double[] { P.getValue(1, 3), P.getValue(2, 3), P.getValue(3, 1), P.getValue(3, 2),
						P.getValue(3, 3) },
				DELTA);
	}

	/** Whether the 2 x 2 slice over B, C with cells (00, 01, 10, 11) is positive and independent. */
	private static boolean independentSlice(double c00, double c01, double c10, double c11) {
		RandVar B = bool("B"), C = bool("C");
		// the value 1 is true
		FullJointDistribution S = new FullJointDistribution(booleanTable(c11, c10, c01, c00), B, C);
		return c00 > 0 && c01 > 0 && c10 > 0 && c11 > 0 && S.isIndependent(B, C);
	}

	// 4e12-Quantifying-Uncertainty/ex_6
	@Test
	public void testCh4e12Ex06() {
		// 4e/12/UAIB
		// (a) A and B independent, the table summing to 1 (the value 1 is true)
		RandVar A = bool("A"), B = bool("B");
		List<FullJointDistribution> found = new ArrayList<>();
		for (int k = 0; k <= 100; k++) {
			double x = k / 100.0, y = 0.6 - x;
			FullJointDistribution P = new FullJointDistribution(booleanTable(y, x, 0.3, 0.1), A, B);
			if (y >= -DELTA && P.isIndependent(A, B))
				found.add(P);
		}
		Assert.assertEquals(1, found.size());
		Assert.assertEquals(1, found.get(0).enumerateJoint(), DELTA);
		// (b) B and C independent given A, the table summing to 1: x fixes the slice A = 0,
		// and then y (with z = what is left) the slice A = 1
		double k000 = 0.01, k001 = 0.02, k010 = 0.03, k100 = 0.01, k101 = 0.1;
		List<Double> xs = new ArrayList<>();
		for (int k = 0; k <= 100; k++)
			if (independentSlice(k000, k001, k010, k / 100.0))
				xs.add(k / 100.0);
		Assert.assertEquals(1, xs.size());
		double left = 1 - (k000 + k001 + k010 + k100 + k101) - xs.get(0);
		List<Double> ys = new ArrayList<>();
		for (int k = 0; k <= 100; k++)
			if (independentSlice(k100, k101, k / 100.0, left - k / 100.0))
				ys.add(k / 100.0);
		Assert.assertEquals(1, ys.size());
		double[] cells = { k000, k001, k010, xs.get(0), k100, k101, ys.get(0), left - ys.get(0) };
		// the cell of (a, b, c), the value 1 being true
		Joint P = new Joint(letters("ABC"),
				e -> cells[(e.get("A") ? 4 : 0) + (e.get("B") ? 2 : 0) + (e.get("C") ? 1 : 0)]);
		Assert.assertEquals(1, P.sum(), DELTA);
		Assert.assertTrue(P.independent("B", "C", "A"));
	}

	// 4e12-Quantifying-Uncertainty/ex_7
	@Test
	public void testCh4e12Ex07() {
		// 4e/12/UTAB
		Net chain = new Net().add("A", "", 0.8).add("B", "A", 0.9, 0.6).add("C", "B", 0.8, 0.8).add("D", "C", 0.25,
				0.5);
		Joint P = chain.joint();
		// (a), (b) the chain rule and the sum over A, by enumeration, match the joint
		Assert.assertTrue(close(P.prob(event("A", true, "B", false)),
				chain.enumeration("A", event()) * (1 - chain.enumeration("B", event("A", true)))));
		Assert.assertTrue(close(P.prob(event("B", true)), chain.enumeration("B", event())));
		// (d) with the independences of the chain, the joint is the product of the CPTs
		Map<String, Boolean> e = event("A", true, "B", false, "C", true, "D", true);
		Assert.assertTrue(close(P.prob(e), chain.p("A", true, e) * chain.p("B", false, e) * chain.p("C", true, e)
				* chain.p("D", true, e)));
		for (Map<String, Boolean> ev : Arrays.asList(event(), event("D", true), event("A", true, "D", false)))
			Assert.assertTrue(close(chain.enumeration("C", ev), chain.elimination("C", ev)));
	}

	// 4e12-Quantifying-Uncertainty/ex_8
	@Test
	public void testCh4e12Ex08() {
		// 4e/12/UTFA
		Random rng = new Random(8);
		Joint P = randomJoint(letters("ABC"), rng);
		ToDoubleFunction<Map<String, Boolean>> ABC = p(P, "ABC");
		Map<String, ToDoubleFunction<Map<String, Boolean>>[]> identities = new java.util.LinkedHashMap<>();
		identities.put("i", pair(p(P, "AB"), times(p(P, "A"), p(P, "B"))));
		identities.put("ii", pair(c(P, "A", "B"), times(p(P, "A"), p(P, "B"))));
		identities.put("iii",
				pair(p(P, "AB"), e -> p(P, "A").applyAsDouble(e) * p(P, "B").applyAsDouble(e)
						- c(P, "A", "B").applyAsDouble(e)));
		identities.put("iv", pair(ABC, times(c(P, "A", "BC"), c(P, "B", "C"), p(P, "C"))));
		identities.put("v", pair(ABC, times(c(P, "C", "AB"), p(P, "A"), p(P, "B"))));
		identities.put("vi", pair(ABC, times(c(P, "A", "B"), c(P, "B", "C"), p(P, "C"))));
		identities.put("vii", pair(ABC, times(c(P, "A", "BC"), c(P, "B", "AC"), c(P, "C", "AB"))));
		identities.put("viii", pair(ABC, times(c(P, "CB", "A"), p(P, "A"))));
		identities.put("ix", pair(ABC, times(c(P, "C", "AB"), p(P, "AB"))));
		identities.put("x", pair(p(P, "AB"), e -> {
			double s = 0;
			for (boolean v : new boolean[] { true, false })
				s += P.cond(event("A", e.get("A")), event("B", e.get("B"), "C", v))
						* P.cond(event("B", e.get("B")), event("C", v)) * P.prob(event("C", v));
			return s;
		}));
		List<String> holding = new ArrayList<>();
		identities.forEach((k, lr) -> {
			if (P.holds(lr[0], lr[1]))
				holding.add(k);
		});
		// as in the authors' answer
		Assert.assertEquals(Arrays.asList("iv", "viii", "ix", "x"), holding);
		// (vii): the product is P(A,B,C)^3 / (P(A,B) P(A,C) P(B,C)); the authors' answer
		// writes 3 P(A,B,C) in the numerator
		Assert.assertTrue(P.holds(identities.get("vii")[1], e -> Math.pow(ABC.applyAsDouble(e), 3)
				/ (p(P, "AB").applyAsDouble(e) * p(P, "AC").applyAsDouble(e) * p(P, "BC").applyAsDouble(e))));
		// (xi) true, as in the authors' answer; (xii) and (xiii) are true as well (the authors'
		// answer says false): Y independent of (X, Z), or all three independent, gives
		// X independent of Y given Z
		List<String> XYZ = letters("XYZ");
		Assert.assertTrue(randomJoint(XYZ, rng, letters("XZ"), letters("YZ")).independent("X", "Y", "Z"));
		Assert.assertTrue(randomJoint(XYZ, rng, letters("XZ"), letters("Y")).independent("X", "Y", "Z"));
		Assert.assertTrue(randomJoint(XYZ, rng, letters("X"), letters("Y"), letters("Z")).independent("X", "Y", "Z"));
		Assert.assertFalse(randomJoint(XYZ, rng).independent("X", "Y", "Z"));
	}

	@SuppressWarnings("unchecked")
	private static ToDoubleFunction<Map<String, Boolean>>[] pair(ToDoubleFunction<Map<String, Boolean>> l,
			ToDoubleFunction<Map<String, Boolean>> r) {
		return new ToDoubleFunction[] { l, r };
	}

	// 4e12-Quantifying-Uncertainty/ex_9
	@Test
	public void testCh4e12Ex09() {
		// 4e/12/UABC
		Random rng = new Random(9);
		// the distributions of (a), (b) and (e) built from factors satisfy their assumptions,
		// which isIndependent recognizes, and a generic joint does not
		Joint a = randomJoint(letters("ABC"), rng, letters("A"), letters("BC"));
		Assert.assertTrue(a.independent("A", "B", "C"));
		Assert.assertTrue(a.independent("A", "C", ""));
		Joint b = randomJoint(letters("ABC"), rng, letters("AC"), letters("BC"));
		Assert.assertTrue(b.independent("A", "B", "C"));
		Joint generic = randomJoint(letters("ABC"), rng);
		Assert.assertFalse(generic.independent("A", "B", "C"));
		Assert.assertFalse(generic.independent("A", "B", ""));
		// every conditional distribution of the generic joint sums to 1 over its own variable
		for (Map<String, Boolean> given : events(letters("BC")))
			Assert.assertTrue(close(generic.cond(event("A", true), given) + generic.cond(event("A", false), given), 1));
	}

	// 4e12-Quantifying-Uncertainty/ex_10
	@Test
	public void testCh4e12Ex10() {
		// 4e/12/UEQV
		Random rng = new Random(10);
		Joint P = randomJoint(letters("ABC"), rng);
		// (b) P(B | A, C) from P(A), P(B | A), P(C | A, B), as in the authors' answer
		ToDoubleFunction<Map<String, Boolean>> b = e -> {
			double num = 0, den = 0;
			for (boolean v : new boolean[] { true, false }) {
				double term = P.prob(event("A", e.get("A"))) * P.cond(event("B", v), event("A", e.get("A")))
						* P.cond(event("C", e.get("C")), event("A", e.get("A"), "B", v));
				den += term;
				if (v == e.get("B"))
					num = term;
			}
			return num / den;
		};
		Assert.assertTrue(P.holds(c(P, "B", "AC"), b));
		// (c) with A and B independent, P(C) = sum_a P(a | B) P(C | a), as in the authors' answer
		Joint Q = randomNetJoint(rng, "A", "", "B", "", "C", "A B");
		Assert.assertTrue(Q.holds(p(Q, "C"), e -> {
			double s = 0;
			for (boolean v : new boolean[] { true, false })
				s += Q.cond(event("A", v), event("B", e.get("B"))) * Q.cond(event("C", e.get("C")), event("A", v));
			return s;
		}));
	}

	// 4e12-Quantifying-Uncertainty/ex_11
	@Test
	public void testCh4e12Ex11() {
		// 4e/12/USRV
		Random rng = new Random(11);
		// distributions with the independences of a chain, a fork and a collider: isIndependent
		// tells which of them hold, and none holds on a generic joint
		Joint chain = randomJoint(letters("ABC"), rng, letters("AB"), letters("BC"));
		Joint collider = randomNetJoint(rng, "A", "", "C", "", "B", "A C");
		Joint generic = randomJoint(letters("ABC"), rng);
		Assert.assertTrue(chain.independent("A", "C", "B"));
		Assert.assertFalse(chain.independent("A", "C", ""));
		Assert.assertTrue(collider.independent("A", "C", ""));
		Assert.assertFalse(collider.independent("A", "C", "B"));
		Assert.assertFalse(generic.independent("A", "C", "B"));
		Assert.assertFalse(generic.independent("A", "C", ""));
	}

	// 4e12-Quantifying-Uncertainty/ex_12
	@Test
	public void testCh4e12Ex12() {
		// 4e/12/USPT
		Random rng = new Random(12);
		Joint P = randomJoint(letters("ABCD"), rng);
		boolean[] tf = { true, false };
		// (i) P(b | D), (ii) P(A), (iii) P(A | D), as in the authors' answer
		Assert.assertTrue(P.holds(e -> {
			double s = 0;
			for (boolean a : tf)
				s += P.cond(event("A", a), event("D", e.get("D")))
						* P.cond(event("B", e.get("B")), event("A", a, "D", e.get("D")));
			return s;
		}, c(P, "B", "D")));
		Assert.assertTrue(P.holds(e -> {
			double s = 0;
			for (boolean b : tf)
				for (boolean c : tf)
					for (boolean d : tf)
						s += P.prob(event("A", e.get("A"))) * P.cond(event("B", b), event("A", e.get("A")))
								* P.cond(event("C", c), event("A", e.get("A"), "B", b))
								* P.cond(event("D", d), event("A", e.get("A"), "B", b, "C", c));
			return s;
		}, p(P, "A")));
		Assert.assertTrue(P.holds(e -> {
			double num = 0, den = 0;
			for (boolean a : tf) {
				double n = 0;
				for (boolean b : tf)
					n += P.cond(event("A", a), event("B", b, "D", e.get("D")))
							* P.cond(event("B", b), event("D", e.get("D"))) * P.prob(event("D", e.get("D")));
				den += n;
				if (a == e.get("A"))
					num = n;
			}
			return num / den;
		}, c(P, "A", "D")));
	}

	// 4e12-Quantifying-Uncertainty/ex_13
	@Test
	public void testCh4e12Ex13() {
		// 4e/12/UFPM
		// (a) Friendly -> Night
		Net net = new Net().add("Friendly", "", 0.75).add("Night", "Friendly", 1 - 0.9, 1.0);
		double posterior = net.enumeration("Friendly", event("Night", true));
		Assert.assertTrue(close(posterior, net.elimination("Friendly", event("Night", true))));
		Assert.assertTrue(posterior > 0 && posterior < 1);
		// (b) Attic -> Fuzzy: the P(fuzzy | basement) that gives P(fuzzy) = 0.8, by search
		List<Net> found = new ArrayList<>();
		for (int k = 0; k <= 100; k++) {
			Net n = new Net().add("Attic", "", 0.5).add("Fuzzy", "Attic", 1.0, k / 100.0);
			if (close(n.enumeration("Fuzzy", event()), 0.8))
				found.add(n);
		}
		Assert.assertEquals(1, found.size());
		Assert.assertTrue(close(found.get(0).enumeration("Fuzzy", event("Attic", true)), 1));
	}

	// 4e12-Quantifying-Uncertainty/ex_14
	@Test
	public void testCh4e12Ex14() {
		// 4e/12/UBRV2
		double x = (3 / 4.0 - 1 * 1 / 2.0) / (1 / 2.0);
		Assert.assertEquals(0.5, x, DELTA); // as in the authors' answer
		Net net = new Net().add("A", "", 0.5).add("B", "A", 1.0, x);
		Assert.assertTrue(close(net.enumeration("B", event()), 0.75));
	}

	// 4e12-Quantifying-Uncertainty/ex_15
	@Test
	public void testCh4e12Ex15() {
		// 4e/12/UHHT
		double[] heads = { 0.5, 0.25, 0.75 };
		RandVar coin = new RandVar("Coin", new FiniteIntegerDomain(1, 2, 3));
		FiniteNode coinNode = new FullCPTNode(coin, new double[] { 1 / 3.0, 1 / 3.0, 1 / 3.0 });
		RandVar[] flips = new RandVar[3];
		for (int i = 0; i < 3; i++) {
			flips[i] = new RandVar("Flip" + (i + 1), new ArbitraryTokenDomain("H", "T"));
			double[] cpt = new double[6];
			for (int c = 0; c < 3; c++) {
				cpt[2 * c] = heads[c];
				cpt[2 * c + 1] = 1 - heads[c];
			}
			new FullCPTNode(flips[i], cpt, coinNode);
		}
		BayesNet net = new BayesNet(coinNode);
		AssignmentProposition[] evidence = { new AssignmentProposition(flips[0], "H"),
				new AssignmentProposition(flips[1], "H"), new AssignmentProposition(flips[2], "T") };
		RandomVariable[] query = { coin };
		// as in the authors' answer
		Assert.assertTrue(close(new EnumerationAsk().ask(query, evidence, net).getValues()[2], 9 / 20.0));
		Assert.assertTrue(close(new EliminationAsk().ask(query, evidence, net).getValues()[2], 9 / 20.0));
	}

	// 4e12-Quantifying-Uncertainty/ex_17
	@Test
	public void testCh4e12Ex17() {
		// 4e/12/FISH
		RandVar F = bool("F"), W = bool("W"), R = bool("R");
		RandVar C = new RandVar("C", new ArbitraryTokenDomain("none", "some", "lots"));
		FiniteNode f = new FullCPTNode(F, new double[] { 0.1, 0.9 });
		new FullCPTNode(W, new double[] { 0.2, 0.8, 0.5, 0.5 }, f);
		new FullCPTNode(C, new double[] { 0.3, 0.4, 0.3, 0.7, 0.2, 0.1 }, f);
		new FullCPTNode(R, new double[] { 0.1, 0.9, 0.4, 0.6 }, f);
		BayesNet net = new BayesNet(f);
		EnumerationAsk enumeration = new EnumerationAsk();
		ToDoubleFunction<Object[]> goodDay = rcw -> enumeration.ask(new RandomVariable[] { F },
				new AssignmentProposition[] { new AssignmentProposition(R, rcw[0]),
						new AssignmentProposition(C, rcw[1]), new AssignmentProposition(W, rcw[2]) },
				net).getValues()[0];
		// (i) and (ii) as in the authors' answer, which rounds them to .005 and .4
		Assert.assertEquals(0.0047, round4(goodDay.applyAsDouble(new Object[] { true, "none", true })), 0);
		Assert.assertEquals(0.4444, round4(goodDay.applyAsDouble(new Object[] { false, "lots", false })), 0);
		// (iii) the authors' answer gives .04, taking P(R = true | F = false) = .9 for .4
		Assert.assertEquals(0.0816, round4(goodDay.applyAsDouble(new Object[] { true, "some", false })), 0);
		// (b) P(R) and P(R | C, W) as sums over F, as in the authors' answer
		double[] pf = { 0.1, 0.9 }, pr = { 0.1, 0.4 }, pc = { 0.4, 0.2 }, pw = { 0.8, 0.5 }; // pw: P(W = false | F)
		Assert.assertTrue(close(
				enumeration.ask(new RandomVariable[] { R }, new AssignmentProposition[0], net).getValues()[0],
				pr[0] * pf[0] + pr[1] * pf[1]));
		double num = 0, den = 0;
		for (int i = 0; i < 2; i++) {
			num += pf[i] * pr[i] * pc[i] * pw[i];
			den += pf[i] * pc[i] * pw[i];
		}
		Assert.assertTrue(close(enumeration.ask(new RandomVariable[] { R }, new AssignmentProposition[] {
				new AssignmentProposition(C, "some"), new AssignmentProposition(W, false) }, net).getValues()[0],
				num / den));
	}

	private static double round4(double x) {
		return Math.round(x * 1e4) / 1e4;
	}
}

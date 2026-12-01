package aima.test.core.unit.exercises;

import aima.core.probability.DecisionNetwork;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Tests for the exercises of chapter 16 (Making Simple Decisions).
 */
public class Exercises16Test {

	private static final double DELTA = 1e-9;

	private static RandVar bool(String name) {
		return new RandVar(name, new BooleanDomain());
	}

	private static AssignmentProposition is(RandomVariable rv, Object value) {
		return new AssignmentProposition(rv, value);
	}

	private static double askTrue(BayesianNetwork bn, RandomVariable x, AssignmentProposition... e) {
		return new EnumerationAsk().ask(new RandomVariable[] { x }, e, bn).getValues()[0];
	}

	private static void candy() {
		RandVar flavor = bool("Strawberry"), round = bool("Round"), red = bool("Red");
		double ps = 0.75, roundS = 0.7, roundA = 0.1, redS = 0.7, redA = 0.1;
		FiniteNode f = new FullCPTNode(flavor, new double[] { ps, 1 - ps });
		new FullCPTNode(round, new double[] { roundS, 1 - roundS, roundA, 1 - roundA }, f);
		new FullCPTNode(red, new double[] { redS, 1 - redS, redA, 1 - redA }, f);
		BayesianNetwork bn = new BayesNet(f);
		Assert.assertEquals(ps * redS + (1 - ps) * redA, askTrue(bn, red), DELTA);
		double yes = ps * roundS * redS, no = (1 - ps) * roundA * redA;
		Assert.assertEquals(yes / (yes + no), askTrue(bn, flavor, is(round, true), is(red, true)), DELTA);
		// the shape tells nothing about the wrapper once the flavor is known
		Assert.assertEquals(askTrue(bn, red, is(flavor, true)),
				askTrue(bn, red, is(flavor, true), is(round, false)), DELTA);
	}

	// 16-Making-Simple-Decisions/ex_6
	@Test
	public void testCh16Ex06() {
		candy();
	}

	// 16-Making-Simple-Decisions/ex_7
	@Test
	public void testCh16Ex07() {
		candy();
	}

	private static final RandVar B = bool("Buy"), M = bool("Mastered"), P = bool("Pass");

	/** The textbook decision of exercise 21: buying is a node of the network. */
	private static DecisionNetwork textbook() {
		FiniteNode b = new FullCPTNode(B, new double[] { 0.5, 0.5 });
		FiniteNode m = new FullCPTNode(M, new double[] { 0.9, 0.1, 0.7, 0.3 }, b);
		new FullCPTNode(P, new double[] { 0.9, 0.1, 0.5, 0.5, 0.8, 0.2, 0.3, 0.7 }, b, m);
		return new DecisionNetwork(new BayesNet(b), B, Collections.singletonList(P),
				w -> ((Boolean) w.get(B) ? -100 : 0) + ((Boolean) w.get(P) ? 2000 : 0), new EnumerationAsk());
	}

	// 16-Making-Simple-Decisions/ex_20
	@Test
	public void testCh16Ex20() {
		DecisionNetwork dn = textbook();
		List<AssignmentProposition> none = new ArrayList<>();
		Object best = dn.getBestAction(none);
		for (Object a : dn.getActions())
			Assert.assertTrue(dn.getExpectedUtility(best, none) >= dn.getExpectedUtility(a, none));
		// VPI of the chance variables that can be observed before deciding
		DecisionNetwork car = car();
		for (RandomVariable v : Arrays.asList(TEST, GOOD))
			for (List<AssignmentProposition> e : Arrays.asList(none, Collections.singletonList(is(TEST, false))))
				Assert.assertTrue(car.getValueOfPerfectInformation(v, e) >= -DELTA);
		Assert.assertTrue(car.getValueOfPerfectInformation(GOOD, none) >= car.getValueOfPerfectInformation(TEST, none));
	}

	// 16-Making-Simple-Decisions/ex_21
	@Test
	public void testCh16Ex21() {
		DecisionNetwork dn = textbook();
		List<AssignmentProposition> none = new ArrayList<>();
		double buy = -100 + 2000 * (0.9 * 0.9 + 0.1 * 0.5);
		double notBuy = 2000 * (0.7 * 0.8 + 0.3 * 0.3);
		Assert.assertEquals(buy, dn.getExpectedUtility(true, none), 1e-6);
		Assert.assertEquals(notBuy, dn.getExpectedUtility(false, none), 1e-6);
		Assert.assertEquals(buy > notBuy, dn.getBestAction(none));
	}

	private static final RandVar GOOD = bool("Good"), TEST = bool("PassTest"), BUY = bool("BuyC1");

	private static DecisionNetwork car() {
		FiniteNode q = new FullCPTNode(GOOD, new double[] { 0.7, 0.3 });
		new FullCPTNode(TEST, new double[] { 0.8, 0.2, 0.35, 0.65 }, q);
		return new DecisionNetwork(new BayesNet(q), BUY, Collections.singletonList(GOOD),
				w -> (Boolean) w.get(BUY) ? ((Boolean) w.get(GOOD) ? 500 : -200) : 0, new EliminationAsk());
	}

	// 16-Making-Simple-Decisions/ex_23
	@Test
	public void testCh16Ex23() {
		DecisionNetwork dn = car();
		BayesianNetwork bn = dn.getNetwork();
		double pass = 0.7 * 0.8 + 0.3 * 0.35;
		double goodIfPass = 0.7 * 0.8 / pass, goodIfFail = 0.7 * 0.2 / (1 - pass);
		Assert.assertEquals(goodIfPass, askTrue(bn, GOOD, is(TEST, true)), DELTA);
		Assert.assertEquals(goodIfFail, askTrue(bn, GOOD, is(TEST, false)), DELTA);
		List<AssignmentProposition> none = new ArrayList<>();
		double meu = Math.max(0, 0.7 * 500 + 0.3 * -200);
		Assert.assertEquals(meu, dn.getMaximumExpectedUtility(none), DELTA);
		double withTest = pass * Math.max(0, goodIfPass * 500 - (1 - goodIfPass) * 200)
				+ (1 - pass) * Math.max(0, goodIfFail * 500 - (1 - goodIfFail) * 200);
		Assert.assertEquals(withTest - meu, dn.getValueOfPerfectInformation(TEST, none), 1e-6);
	}

	// ---- parity with the other ports ----

	private static final RandVar AIR_TRAFFIC = bool("AirTraffic"), LITIGATION = bool("Litigation"),
			CONSTRUCTION = bool("Construction"), NOISE = bool("Noise"), DEATHS = bool("Deaths"), COST = bool("Cost");
	private static final String[] SITES = { "A", "B", "C" };

	/** The probabilities by name: the roots, and for each site P(high | parents) of its outcomes. */
	private static java.util.Map<String, Double> baseParams() {
		java.util.Map<String, Double> p = new java.util.TreeMap<>();
		Object[] kv = { "AirTraffic", 0.5, "Litigation", 0.3, "Construction", 0.4, "A.Noise.T", 0.9, "A.Noise.F", 0.6,
				"A.Deaths.T", 0.02, "A.Deaths.F", 0.01, "A.Cost.TT", 0.5, "A.Cost.TF", 0.3, "A.Cost.FT", 0.4, "A.Cost.FF",
				0.1, "B.Noise.T", 0.5, "B.Noise.F", 0.2, "B.Deaths.T", 0.03, "B.Deaths.F", 0.02, "B.Cost.TT", 0.7,
				"B.Cost.TF", 0.5, "B.Cost.FT", 0.6, "B.Cost.FF", 0.3, "C.Noise.T", 0.3, "C.Noise.F", 0.1, "C.Deaths.T",
				0.05, "C.Deaths.F", 0.03, "C.Cost.TT", 0.9, "C.Cost.TF", 0.7, "C.Cost.FT", 0.8, "C.Cost.FF", 0.5 };
		for (int i = 0; i < kv.length; i += 2)
			p.put((String) kv[i], (Double) kv[i + 1]);
		return p;
	}

	private static BayesianNetwork airport(java.util.Map<String, Double> p, String site) {
		FiniteNode air = new FullCPTNode(AIR_TRAFFIC, new double[] { p.get("AirTraffic"), 1 - p.get("AirTraffic") });
		FiniteNode lit = new FullCPTNode(LITIGATION, new double[] { p.get("Litigation"), 1 - p.get("Litigation") });
		FiniteNode con = new FullCPTNode(CONSTRUCTION, new double[] { p.get("Construction"), 1 - p.get("Construction") });
		for (RandVar v : new RandVar[] { NOISE, DEATHS }) {
			double t = p.get(site + "." + v.getName() + ".T"), f = p.get(site + "." + v.getName() + ".F");
			new FullCPTNode(v, new double[] { t, 1 - t, f, 1 - f }, air);
		}
		double[] cost = new double[8];
		String[] rows = { "TT", "TF", "FT", "FF" };
		for (int i = 0; i < 4; i++) {
			cost[2 * i] = p.get(site + ".Cost." + rows[i]);
			cost[2 * i + 1] = 1 - cost[2 * i];
		}
		new FullCPTNode(COST, cost, lit, con);
		return new BayesNet(air, lit, con);
	}

	/** The expected utility of the site, in the outcome-utility form. */
	private static double siteEU(java.util.Map<String, Double> p, double[] w, String site, AssignmentProposition... e) {
		double[] joint = new EnumerationAsk().ask(new RandomVariable[] { NOISE, DEATHS, COST }, e, airport(p, site))
				.getValues();
		double eu = 0;
		for (int i = 0; i < 8; i++)
			eu -= joint[i] * (w[0] * ((i & 4) == 0 ? 1 : 0) + w[1] * ((i & 2) == 0 ? 1 : 0) + w[2] * ((i & 1) == 0 ? 1 : 0));
		return eu;
	}

	private static String bestSite(java.util.Map<String, Double> p, double[] w, AssignmentProposition... e) {
		String best = SITES[0];
		for (String s : SITES)
			if (siteEU(p, w, s, e) > siteEU(p, w, best, e))
				best = s;
		return best;
	}

	private static final double[] WEIGHTS = { 10, 200, 40 };

	// 16-Making-Simple-Decisions/ex_18
	@Test
	public void testCh16Ex18() {
		java.util.Map<String, Double> p = baseParams();
		// the action-utility form: U(site, roots) with the outcomes summed out given the roots
		RandomVariable[] roots = { AIR_TRAFFIC, LITIGATION, CONSTRUCTION };
		double[] rootJoint = new EnumerationAsk().ask(roots, new AssignmentProposition[0], airport(p, "A")).getValues();
		String best = null;
		double bestEU = Double.NEGATIVE_INFINITY;
		for (String s : SITES) {
			double eu = 0;
			for (int i = 0; i < 8; i++) {
				AssignmentProposition[] ev = { is(AIR_TRAFFIC, (i & 4) == 0), is(LITIGATION, (i & 2) == 0),
						is(CONSTRUCTION, (i & 1) == 0) };
				eu += rootJoint[i] * siteEU(p, WEIGHTS, s, ev);
			}
			Assert.assertEquals(siteEU(p, WEIGHTS, s), eu, 1e-9);
			if (eu > bestEU) {
				bestEU = eu;
				best = s;
			}
		}
		Assert.assertEquals(bestSite(p, WEIGHTS), best);
	}

	// 16-Making-Simple-Decisions/ex_19
	@Test
	public void testCh16Ex19() {
		java.util.Map<String, Double> base = baseParams();
		String best = bestSite(base, WEIGHTS);
		double eu0 = siteEU(base, WEIGHTS, best);
		String top = null;
		double topChange = 0;
		for (String k : base.keySet()) {
			java.util.Map<String, Double> p1 = new java.util.TreeMap<>(base), p2 = new java.util.TreeMap<>(base);
			p1.put(k, base.get(k) + 0.01);
			p2.put(k, base.get(k) + 0.02);
			double d1 = siteEU(p1, WEIGHTS, best) - eu0, d2 = siteEU(p2, WEIGHTS, best) - eu0;
			// the expected utility is linear in every entry
			Assert.assertEquals(2 * d1, d2, 1e-9);
			// and does not depend on the entries of the other sites
			if (!k.startsWith(best + ".") && k.contains("."))
				Assert.assertEquals(0, d1, 1e-12);
			if (Math.abs(d1) > Math.abs(topChange)) {
				topChange = d1;
				top = k;
			}
		}
		Assert.assertTrue(Math.abs(topChange) > 0);
		Assert.assertTrue(top, Arrays.asList("AirTraffic", best + ".Deaths.T", best + ".Deaths.F").contains(top));
	}

	// 16-Making-Simple-Decisions/ex_22
	@Test
	public void testCh16Ex22() {
		java.util.Map<String, Double> p = baseParams();
		Assert.assertEquals(-(10 * 0.75 + 200 * 0.015 + 40 * 0.268), siteEU(p, WEIGHTS, "A"), 1e-9);
		Assert.assertEquals("A", bestSite(p, WEIGHTS));
		// noise three times heavier
		Assert.assertEquals("B", bestSite(p, new double[] { 30, 200, 40 }));
		for (RandVar x : new RandVar[] { AIR_TRAFFIC, LITIGATION, CONSTRUCTION }) {
			double px = new EnumerationAsk().ask(new RandomVariable[] { x }, new AssignmentProposition[0], airport(p, "A"))
					.getValues()[0];
			double meu = 0, without = Double.NEGATIVE_INFINITY;
			for (String s : SITES)
				without = Math.max(without, siteEU(p, WEIGHTS, s));
			for (boolean v : new boolean[] { true, false }) {
				double best = Double.NEGATIVE_INFINITY;
				for (String s : SITES)
					best = Math.max(best, siteEU(p, WEIGHTS, s, is(x, v)));
				meu += (v ? px : 1 - px) * best;
			}
			Assert.assertTrue(meu - without >= -1e-12);
		}
	}

	/** The value of observing the variables before deciding; the decision is a root and U depends on it and on the outcome. */
	private static double vpiSet(BayesianNetwork bn, RandVar decision, RandVar outcome, double[][] utility,
			List<RandVar> observed, List<AssignmentProposition> e) {
		java.util.function.Function<List<AssignmentProposition>, Double> meu = ev -> {
			double best = Double.NEGATIVE_INFINITY;
			for (boolean a : new boolean[] { true, false }) {
				List<AssignmentProposition> with = new ArrayList<>(ev);
				with.add(is(decision, a));
				double[] po = new EnumerationAsk().ask(new RandomVariable[] { outcome },
						with.toArray(new AssignmentProposition[0]), bn).getValues();
				best = Math.max(best, po[0] * utility[a ? 1 : 0][1] + po[1] * utility[a ? 1 : 0][0]);
			}
			return best;
		};
		if (observed.isEmpty())
			return 0;
		double[] joint = new EnumerationAsk().ask(observed.toArray(new RandomVariable[0]),
				e.toArray(new AssignmentProposition[0]), bn).getValues();
		double v = 0;
		for (int i = 0; i < joint.length; i++) {
			if (joint[i] == 0)
				continue;
			List<AssignmentProposition> ev = new ArrayList<>(e);
			for (int k = 0; k < observed.size(); k++)
				ev.add(is(observed.get(k), (i >> (observed.size() - 1 - k) & 1) == 0));
			v += joint[i] * meu.apply(ev);
		}
		return v - meu.apply(e);
	}

	// 16-Making-Simple-Decisions/ex_24
	@Test
	public void testCh16Ex24() {
		Random r = new Random(1624);
		RandVar d = bool("D"), s = bool("S"), x = bool("X"), y = bool("Y"), o = bool("O");
		java.util.function.DoubleSupplier rnd = () -> Math.round(r.nextDouble() * 98 + 1) / 100.0;
		List<AssignmentProposition> none = new ArrayList<>();
		for (int t = 0; t < 10; t++) {
			FiniteNode nd = new FullCPTNode(d, new double[] { 0.5, 0.5 });
			double ps = rnd.getAsDouble();
			FiniteNode ns = new FullCPTNode(s, new double[] { ps, 1 - ps });
			for (RandVar v : new RandVar[] { x, y }) {
				double a = rnd.getAsDouble(), b = rnd.getAsDouble();
				new FullCPTNode(v, new double[] { a, 1 - a, b, 1 - b }, ns);
			}
			double[] po = new double[8];
			for (int i = 0; i < 4; i++) {
				po[2 * i] = rnd.getAsDouble();
				po[2 * i + 1] = 1 - po[2 * i];
			}
			new FullCPTNode(o, po, nd, ns);
			BayesianNetwork bn = new BayesNet(nd, ns);
			// utility[action][outcome], false first
			double[][] u = { { rnd.getAsDouble() * 10, rnd.getAsDouble() * 10 }, { rnd.getAsDouble() * 10, rnd.getAsDouble() * 10 } };
			double vx = vpiSet(bn, d, o, u, Arrays.asList(x), none), vy = vpiSet(bn, d, o, u, Arrays.asList(y), none);
			double vxy = vpiSet(bn, d, o, u, Arrays.asList(x, y), none), vyx = vpiSet(bn, d, o, u, Arrays.asList(y, x), none);
			Assert.assertTrue(vx >= -1e-12 && vy >= -1e-12 && vxy >= -1e-12);
			Assert.assertEquals(vxy, vyx, 1e-9);
			double[] px = new EnumerationAsk().ask(new RandomVariable[] { x }, new AssignmentProposition[0], bn).getValues();
			double[] py = new EnumerationAsk().ask(new RandomVariable[] { y }, new AssignmentProposition[0], bn).getValues();
			double yAfterX = 0, xAfterY = 0;
			for (int i = 0; i < 2; i++) {
				yAfterX += px[i] * vpiSet(bn, d, o, u, Arrays.asList(y), Arrays.asList(is(x, i == 0)));
				xAfterY += py[i] * vpiSet(bn, d, o, u, Arrays.asList(x), Arrays.asList(is(y, i == 0)));
			}
			Assert.assertEquals(vx + yAfterX, vy + xAfterY, 1e-9);
		}
		// guessing Z = X xor Y: X alone is worth nothing, X after Y everything that is left
		RandVar z = bool("Z");
		FiniteNode nd = new FullCPTNode(d, new double[] { 0.5, 0.5 });
		FiniteNode nx = new FullCPTNode(x, new double[] { 0.5, 0.5 }), ny = new FullCPTNode(y, new double[] { 0.5, 0.5 });
		new FullCPTNode(z, new double[] { 0, 1, 1, 0, 1, 0, 0, 1 }, nx, ny);
		BayesianNetwork xor = new BayesNet(nd, nx, ny);
		double[][] guess = { { 1, 0 }, { 0, 1 } };
		double alone = vpiSet(xor, d, z, guess, Arrays.asList(x), none);
		double afterY = vpiSet(xor, d, z, guess, Arrays.asList(x, y), none) - vpiSet(xor, d, z, guess, Arrays.asList(y), none);
		Assert.assertEquals(0, alone, 1e-12);
		Assert.assertEquals(0.5, afterY, 1e-12);
	}
}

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

	private static final RandVar FLAVOR = bool("Strawberry"), ROUND = bool("Round"), RED = bool("Red");

	private static BayesianNetwork candy(double ps, double roundS, double redS, double roundA, double redA) {
		RandVar flavor = FLAVOR, round = ROUND, red = RED;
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
		return bn;
	}

	// 16-Making-Simple-Decisions/ex_6
	@Test
	public void testCh16Ex06() {
		BayesianNetwork bn = candy(0.75, 0.7, 0.7, 0.1, 0.1);
		// as in the community answer
		Assert.assertEquals(0.55, askTrue(bn, RED), DELTA);
		Assert.assertEquals(0.37 / 0.55, askTrue(bn, RED, is(ROUND, true)), DELTA);
		Assert.assertEquals(0.3675 / 0.37, askTrue(bn, FLAVOR, is(ROUND, true), is(RED, true)), DELTA);
		Assert.assertEquals(0.993, 0.3675 / 0.37, 5e-4);
		// the wrapped candies are worth, on average, what the unopened box is worth
		double strawRed = askTrue(bn, FLAVOR, is(RED, true)), strawBrown = askTrue(bn, FLAVOR, is(RED, false));
		Assert.assertEquals(0.525 / 0.55, strawRed, DELTA);
		Assert.assertEquals(0.5, strawBrown, DELTA);
		Assert.assertEquals(0.75, 0.55 * strawRed + 0.45 * strawBrown, DELTA);
	}

	// 16-Making-Simple-Decisions/ex_7
	@Test
	public void testCh16Ex07() {
		BayesianNetwork bn = candy(0.7, 0.8, 0.8, 0.1, 0.1);
		// as in the community answer
		double red = askTrue(bn, RED);
		Assert.assertEquals(0.59, red, DELTA);
		Assert.assertEquals(0.448 / 0.451, askTrue(bn, FLAVOR, is(ROUND, true), is(RED, true)), DELTA);
		Assert.assertEquals(0.9933, 0.448 / 0.451, 5e-5);
		// a wrapped candy has the same expected value as the unopened box, for any s and a
		double s = 3, a = -1;
		double strawRed = askTrue(bn, FLAVOR, is(RED, true)), strawBrown = askTrue(bn, FLAVOR, is(RED, false));
		Assert.assertEquals(0.56 / 0.59, strawRed, DELTA);
		Assert.assertEquals(0.14 / 0.41, strawBrown, DELTA);
		double wrapped = red * (strawRed * s + (1 - strawRed) * a) + (1 - red) * (strawBrown * s + (1 - strawBrown) * a);
		Assert.assertEquals(0.7 * s + 0.3 * a, wrapped, DELTA);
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
		// as in the community answer: drill for oil (30 if there is oil, -20 if not) or pass, with
		// P(oil) = 0.4 and a survey that says yes with probability 0.9 on oil and 0.2 without it
		RandVar oil = bool("Oil"), survey = bool("Survey"), drill = bool("Drill");
		FiniteNode nOil = new FullCPTNode(oil, new double[] { 0.4, 0.6 });
		new FullCPTNode(survey, new double[] { 0.9, 0.1, 0.2, 0.8 }, nOil);
		DecisionNetwork wildcat = new DecisionNetwork(new BayesNet(nOil), drill, Collections.singletonList(oil),
				w -> (Boolean) w.get(drill) ? ((Boolean) w.get(oil) ? 30 : -20) : 0, new EnumerationAsk());
		Assert.assertEquals(0, wildcat.getExpectedUtility(true, none), 1e-12);
		Assert.assertEquals(0, wildcat.getExpectedUtility(false, none), 0);
		Assert.assertEquals(8.4, wildcat.getValueOfPerfectInformation(survey, none), 1e-9);
		Assert.assertEquals(12, wildcat.getValueOfPerfectInformation(oil, none), 1e-9);
		Assert.assertEquals(true, wildcat.getBestAction(Collections.singletonList(is(survey, true))));
		Assert.assertEquals(false, wildcat.getBestAction(Collections.singletonList(is(survey, false))));
		Assert.assertEquals(0.75, askTrue(wildcat.getNetwork(), oil, is(survey, true)), DELTA);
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
		// as in the community answer
		Assert.assertEquals(1620, dn.getExpectedUtility(true, none), 1e-9);
		Assert.assertEquals(1300, dn.getExpectedUtility(false, none), 1e-9);
		Assert.assertEquals(0.86, askTrue(dn.getNetwork(), P, is(B, true)), DELTA);
		Assert.assertEquals(0.65, askTrue(dn.getNetwork(), P, is(B, false)), DELTA);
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
		// as in the community answer
		Assert.assertEquals(0.665, pass, DELTA);
		Assert.assertEquals(0.8421, goodIfPass, 5e-5);
		Assert.assertEquals(0.4179, goodIfFail, 5e-5);
		Assert.assertEquals(259 / 0.665, dn.getExpectedUtility(true, Collections.singletonList(is(TEST, true))), 1e-9);
		Assert.assertEquals(31 / 0.335, dn.getExpectedUtility(true, Collections.singletonList(is(TEST, false))), 1e-9);
		Assert.assertEquals(389.47, 259 / 0.665, 0.005);
		Assert.assertEquals(92.54, 31 / 0.335, 0.005);
		Assert.assertEquals(true, dn.getBestAction(Collections.singletonList(is(TEST, true))));
		Assert.assertEquals(true, dn.getBestAction(Collections.singletonList(is(TEST, false))));
		Assert.assertEquals(0, dn.getValueOfPerfectInformation(TEST, none), 1e-9);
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
		// as in the community answer
		double[][][] cases = { { { -2704, -2744.5, -3020 }, { 37, 50.85, 0 } },
				{ { -2419, -2668.5, -3010.5 }, { 0, 0, 0 } }, { { -3844, -3048.5, -3058 }, { 46, 39.15, 104.4 } } };
		for (int c = 0; c < 3; c++) {
			AirportAnswer answer = new AirportAnswer();
			if (c == 1)
				answer.noiseScale = 0.5;
			if (c == 2)
				answer.noiseWeight = 30;
			for (int s = 0; s < 3; s++)
				Assert.assertEquals(cases[c][0][s], answer.eu(s, w -> true), 1e-9);
			for (int index = 0; index < 3; index++)
				Assert.assertEquals(cases[c][1][index], answer.vpi(index), 1e-9);
		}
		AirportAnswer answer = new AirportAnswer();
		Assert.assertEquals(-3680, answer.utility(0, 300, true, true), 1e-9);
		Assert.assertEquals(-3100, answer.eu(0, w -> w[0] == 300), 1e-9);
		Assert.assertEquals(-2915, answer.eu(1, w -> w[0] == 300), 1e-9);
		// the traffic coefficients a = 15 r + 0.1 n of the table
		double[] coefficients = { 3.6, 1.55, 1.0 };
		for (int s = 0; s < 3; s++)
			Assert.assertEquals(-100 * coefficients[s],
					answer.utility(s, 200, false, false) - answer.utility(s, 100, false, false), 1e-9);
	}

	/**
	 * The model of the community answer of exercise 16.22: AirTraffic in {100, 200, 300} thousand
	 * flights, P(Litigation = major) = 0.3, P(Construction = difficult) = 0.2, P(Deaths = 150 | site,
	 * traffic) = r[site] traffic / 100, Noise = n[site] traffic / 100 (thousand residents), and
	 * U = -(Cost + 10 Deaths + 10 Noise) in millions of dollars, with the Deaths node summed out.
	 * A world is {traffic, litigation, construction} with 1 for true.
	 */
	private static class AirportAnswer {
		double[] traffic = { 100, 200, 300 }, pTraffic = { 0.3, 0.5, 0.2 };
		double pLitigation = 0.3, pConstruction = 0.2, noiseWeight = 10, noiseScale = 1;
		java.util.Map<String, Double> pDeaths = new java.util.HashMap<>();
		final double[] base = { 1800, 2300, 2600 }, litigation = { 600, 300, 100 }, construction = { 200, 300, 1000 },
				r = { 0.04, 0.05, 0.06 }, n = { 30, 8, 1 };

		double utility(int site, double t, boolean lit, boolean con) {
			double deaths = 150 * pDeaths.getOrDefault(site + ":" + t, r[site] * t / 100);
			double noise = noiseScale * n[site] * t / 100;
			return -(base[site] + (lit ? litigation[site] : 0) + (con ? construction[site] : 0) + 10 * deaths
					+ noiseWeight * noise);
		}

		/** The worlds {traffic, litigation, construction, probability}. */
		List<double[]> worlds() {
			List<double[]> worlds = new ArrayList<>();
			for (int k = 0; k < traffic.length; k++)
				for (int lit = 1; lit >= 0; lit--)
					for (int con = 1; con >= 0; con--)
						worlds.add(new double[] { traffic[k], lit, con, pTraffic[k]
								* (lit == 1 ? pLitigation : 1 - pLitigation) * (con == 1 ? pConstruction : 1 - pConstruction) });
			return worlds;
		}

		double eu(int site, java.util.function.Predicate<double[]> given) {
			double sum = 0, mass = 0;
			for (double[] w : worlds())
				if (given.test(w)) {
					sum += w[3] * utility(site, w[0], w[1] == 1, w[2] == 1);
					mass += w[3];
				}
			return sum / mass;
		}

		double meu(java.util.function.Predicate<double[]> given) {
			double best = Double.NEGATIVE_INFINITY;
			for (int s = 0; s < 3; s++)
				best = Math.max(best, eu(s, given));
			return best;
		}

		int best() {
			int best = 0;
			for (int s = 1; s < 3; s++)
				if (eu(s, w -> true) > eu(best, w -> true))
					best = s;
			return best;
		}

		/** The VPI of the chance node at position index (0 traffic, 1 litigation, 2 construction). */
		double vpi(int index) {
			java.util.TreeSet<Double> values = new java.util.TreeSet<>();
			for (double[] w : worlds())
				values.add(w[index]);
			double value = 0;
			for (double x : values) {
				double px = 0;
				for (double[] w : worlds())
					if (w[index] == x)
						px += w[3];
				value += px * meu(w -> w[index] == x);
			}
			return value - meu(w -> true);
		}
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
		// as in the community answer: derivatives of MEU = EU(S1) with respect to the CPT entries
		double h = 1e-6, meu = new AirportAnswer().meu(w -> true);
		Assert.assertEquals(-2704, meu, 1e-9);
		java.util.function.Function<java.util.function.Consumer<AirportAnswer>, Double> slope = change -> {
			AirportAnswer answer = new AirportAnswer();
			change.accept(answer);
			return (answer.meu(w -> true) - meu) / h;
		};
		Assert.assertEquals(-600, slope.apply(a -> a.pLitigation += h), 600e-5);
		Assert.assertEquals(-200, slope.apply(a -> a.pConstruction += h), 200e-5);
		Assert.assertEquals(-720, slope.apply(a -> a.pTraffic = new double[] { 0.3 - h, 0.5, 0.2 + h }), 720e-5);
		Assert.assertEquals(-360, slope.apply(a -> a.pTraffic = new double[] { 0.3 - h, 0.5 + h, 0.2 }), 360e-5);
		Assert.assertEquals(-360, slope.apply(a -> a.pTraffic = new double[] { 0.3, 0.5 - h, 0.2 + h }), 360e-5);
		double[][] deaths = { { 100, -450 }, { 200, -750 }, { 300, -300 } };
		for (double[] td : deaths) {
			double t = td[0];
			Assert.assertEquals(td[1], slope.apply(a -> a.pDeaths.put(0 + ":" + t, 0.04 * t / 100 + h)), Math.abs(td[1]) * 1e-5);
			Assert.assertEquals(0, slope.apply(a -> a.pDeaths.put(1 + ":" + t, 0.05 * t / 100 + h)), 1e-6);
		}
		// how far each entry must move before S2 becomes the best site
		java.util.function.Function<java.util.function.Consumer<AirportAnswer>, Integer> bestAfter = change -> {
			AirportAnswer answer = new AirportAnswer();
			change.accept(answer);
			return answer.best();
		};
		Assert.assertEquals(0, (int) bestAfter.apply(a -> a.pLitigation = 0.434));
		Assert.assertEquals(1, (int) bestAfter.apply(a -> a.pLitigation = 0.436));
		Assert.assertEquals(0, (int) bestAfter.apply(a -> a.pDeaths.put(0 + ":" + 200.0, 0.134)));
		Assert.assertEquals(1, (int) bestAfter.apply(a -> a.pDeaths.put(0 + ":" + 200.0, 0.135)));
		Assert.assertEquals(0, (int) bestAfter.apply(a -> a.pTraffic = new double[] { 0.202, 0.5, 0.298 }));
		Assert.assertEquals(1, (int) bestAfter.apply(a -> a.pTraffic = new double[] { 0.2, 0.5, 0.3 }));
		for (double pc : new double[] { 0, 0.5, 1 })
			Assert.assertEquals(0, (int) bestAfter.apply(a -> a.pConstruction = pc));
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
	private static double meuOf(BayesianNetwork bn, RandVar decision, RandVar outcome, double[][] utility,
			List<AssignmentProposition> ev) {
		double best = Double.NEGATIVE_INFINITY;
		for (boolean a : new boolean[] { true, false }) {
			List<AssignmentProposition> with = new ArrayList<>(ev);
			with.add(is(decision, a));
			double[] po = new EnumerationAsk().ask(new RandomVariable[] { outcome },
					with.toArray(new AssignmentProposition[0]), bn).getValues();
			best = Math.max(best, po[0] * utility[a ? 1 : 0][1] + po[1] * utility[a ? 1 : 0][0]);
		}
		return best;
	}

	private static double vpiSet(BayesianNetwork bn, RandVar decision, RandVar outcome, double[][] utility,
			List<RandVar> observed, List<AssignmentProposition> e) {
		java.util.function.Function<List<AssignmentProposition>, Double> meu = ev -> meuOf(bn, decision, outcome,
				utility, ev);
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
		// as in the community answer
		Assert.assertEquals(0.5, meuOf(xor, d, z, guess, none), 1e-12);
		Assert.assertEquals(0.5, meuOf(xor, d, z, guess, Collections.singletonList(is(x, true))), 1e-12);
		Assert.assertEquals(0, vpiSet(xor, d, z, guess, Arrays.asList(y), none), 1e-12);
		Assert.assertEquals(0.5, vpiSet(xor, d, z, guess, Arrays.asList(x, y), none), 1e-12);
	}

	// ---- the numerical answers ----

	/** The standard normal density. */
	private static double pdf(double x) {
		return Math.exp(-x * x / 2) / Math.sqrt(2 * Math.PI);
	}

	/** The expected maximum of k independent standard normal variables, by the trapezoidal rule on [-12, 12]. */
	private static double expectedMaxNormal(int k) {
		double h = 1e-3, cdf = 0, sum = 0;
		for (double x = -12; x < 12; x += h) {
			double next = cdf + h * (pdf(x) + pdf(x + h)) / 2;
			sum += h * (x * k * pdf(x) * Math.pow(cdf, k - 1) + (x + h) * k * pdf(x + h) * Math.pow(next, k - 1)) / 2;
			cdf = next;
		}
		return sum;
	}

	/** A root of f in [lo, hi], where f changes sign, by bisection. */
	private static double root(java.util.function.DoubleUnaryOperator f, double lo, double hi) {
		boolean negativeAtLo = f.applyAsDouble(lo) < 0;
		for (int i = 0; i < 200; i++) {
			double mid = (lo + hi) / 2;
			if (f.applyAsDouble(mid) < 0 == negativeAtLo)
				lo = mid;
			else
				hi = mid;
		}
		return (lo + hi) / 2;
	}

	private static double log2(double x) {
		return Math.log(x) / Math.log(2);
	}

	// 16-Making-Simple-Decisions/ex_1
	@Test
	public void testCh16Ex01() {
		// at most 5 of 20 calibrated quartile intervals hit
		double p = 0, binomial = 1;
		for (int k = 0; k <= 5; k++) {
			p += binomial;
			binomial = binomial * (20 - k) / (k + 1);
		}
		p /= 1 << 20;
		// as in the community answer
		Assert.assertEquals(0.02, p, 0.005);
		Assert.assertEquals(2.2, Math.sqrt(20 * 0.5 * 0.5), 0.05);
	}

	// 16-Making-Simple-Decisions/ex_2
	@Test
	public void testCh16Ex02() {
		double e4 = expectedMaxNormal(4), e10 = expectedMaxNormal(10);
		// as in the community answer
		Assert.assertEquals(1.03, e4, 0.005);
		Assert.assertEquals(1.54, e10, 0.005);
		Assert.assertEquals(0.51, e10 - e4, 0.005);
	}

	// 16-Making-Simple-Decisions/ex_3
	@Test
	public void testCh16Ex03() {
		double e5 = expectedMaxNormal(5), e11 = expectedMaxNormal(11);
		// as in the community answer
		Assert.assertEquals(1.16, e5, 0.005);
		Assert.assertEquals(1.59, e11, 0.005);
		Assert.assertEquals(0.42, e11 - e5, 0.005);
	}

	// 16-Making-Simple-Decisions/ex_4
	@Test
	public void testCh16Ex04() {
		double a = 3, b = 1, eu = 0;
		for (int n = 1; n < 200; n++)
			eu += Math.pow(2, -n) * (a * n + b);
		// as in the community answer
		Assert.assertEquals(2 * a + b, eu, 1e-9);
		Assert.assertEquals(a * log2(4) + b, eu, 1e-9);
		// the most one with k pays to play, U = log2 of the money
		double[][] table = { { 1, 2.82 }, { 10, 4.97 }, { 100, 7.79 }, { 1000, 10.95 }, { 10000, 14.24 },
				{ 1e6, 20.87 }, { 1e9, 30.84 } };
		for (double[] row : table) {
			double k = row[0];
			double price = root(c -> {
				double g = 0;
				for (int n = 1; n < 200; n++)
					g += Math.pow(2, -n) * log2(k - c + Math.pow(2, n));
				return g - log2(k);
			}, 0, k + 1.999);
			// as in the community answer
			Assert.assertEquals(row[1], price, 0.005);
		}
	}

	// 16-Making-Simple-Decisions/ex_10
	@Test
	public void testCh16Ex10() {
		double emv = 10.0 / 50 + 1_000_000.0 / 2_000_000 - 1;
		// as in the community answer
		Assert.assertEquals(-0.3, emv, 1e-12);
		// EU(buy) = (1/50) 10 U1 + U_M / 2e6 > U1 if and only if U_M > 1.6e6 U1 (with U1 = U(S_k+1) = 1)
		java.util.function.DoubleUnaryOperator euBuy = million -> 10.0 / 50 + million / 2_000_000;
		// as in the community answer
		Assert.assertEquals(1, euBuy.applyAsDouble(1_600_000), 1e-12);
		Assert.assertTrue(euBuy.applyAsDouble(1_600_001) > 1 && 1 > euBuy.applyAsDouble(1_000_000));
	}

	// 16-Making-Simple-Decisions/ex_11
	@Test
	public void testCh16Ex11() {
		double m2 = 10000;
		java.util.function.DoubleBinaryOperator u = (x, r) -> (1 - Math.exp(-x / r)) / (1 - Math.exp(-m2 / r));
		// the certainty equivalent 3000 of [0.5, 10000; 0.5, 0]
		double r = root(rr -> u.applyAsDouble(3000, rr) - 0.5, 100, 1e6);
		// as in the community answer
		Assert.assertEquals(5550, r, 5);
		double[][] table = { { 500, 0.10 }, { 1000, 0.20 }, { 2000, 0.36 }, { 3000, 0.50 }, { 5000, 0.71 },
				{ 7500, 0.89 } };
		for (double[] row : table)
			// as in the community answer
			Assert.assertEquals(row[1], u.applyAsDouble(row[0], r), 0.005);
	}

	/** U(sure), EU([p, prize; 1 - p, 0]) and the certainty equivalent for U(x) = -exp(-x / R). */
	private static double[] exponentialUtilityLottery(double r, double sure, double p, double prize) {
		java.util.function.DoubleUnaryOperator u = x -> -Math.exp(-x / r);
		double eu = p * u.applyAsDouble(prize) + (1 - p) * u.applyAsDouble(0);
		return new double[] { u.applyAsDouble(sure), eu, -r * Math.log(-eu) };
	}

	/** The R at which 100 for sure is worth [0.5, 500; 0.5, 0] with U(x) = -exp(-x / R). */
	private static double indifferenceR() {
		return root(r -> -Math.exp(-100 / r) + 0.5 * Math.exp(-500 / r) + 0.5, 10, 10000);
	}

	// 16-Making-Simple-Decisions/ex_14
	@Test
	public void testCh16Ex14() {
		double[] l = exponentialUtilityLottery(500, 500, 0.6, 5000);
		// as in the community answer
		Assert.assertEquals(-0.3679, l[0], 5e-5);
		Assert.assertEquals(-0.4000, l[1], 5e-5);
		Assert.assertTrue(l[0] > l[1]);
		Assert.assertEquals(458, l[2], 0.5);
		double r = indifferenceR();
		Assert.assertEquals(152.38, r, 0.005);
		Assert.assertEquals(0.5188, Math.exp(-100 / r), 5e-5);
	}

	// 16-Making-Simple-Decisions/ex_15
	@Test
	public void testCh16Ex15() {
		double[] l = exponentialUtilityLottery(400, 400, 0.6, 5000);
		// as in the community answer
		Assert.assertEquals(-0.3679, l[0], 5e-5);
		Assert.assertEquals(-0.4000, l[1], 5e-5);
		Assert.assertTrue(l[0] > l[1]);
		Assert.assertEquals(367, l[2], 0.5);
		Assert.assertEquals(152, indifferenceR(), 0.5);
	}

	// 16-Making-Simple-Decisions/ex_16
	@Test
	public void testCh16Ex16() {
		double[][] game1 = { { 0.5, 100 }, { 0.5, 0 } }, game2 = { { 0.25, 100 }, { 0.5, 50 }, { 0.25, 0 } };
		java.util.function.BiFunction<double[][], java.util.function.DoubleUnaryOperator, Double> eu = (g, u) -> {
			double s = 0;
			for (double[] px : g)
				s += px[0] * u.applyAsDouble(px[1]);
			return s;
		};
		double mean1 = eu.apply(game1, x -> x), mean2 = eu.apply(game2, x -> x);
		// as in the community answer
		Assert.assertEquals(50, mean1, 0);
		Assert.assertEquals(50, mean2, 0);
		Assert.assertEquals(2500, eu.apply(game1, x -> (x - mean1) * (x - mean1)), 0);
		Assert.assertEquals(1250, eu.apply(game2, x -> (x - mean2) * (x - mean2)), 0);
		// risk averse: game 2 preferred; risk seeking: game 1 preferred
		for (java.util.function.DoubleUnaryOperator u : Arrays.<java.util.function.DoubleUnaryOperator>asList(Math::sqrt,
				x -> Math.log(1 + x)))
			Assert.assertTrue(eu.apply(game2, u) > eu.apply(game1, u));
		Assert.assertTrue(eu.apply(game2, x -> x * x) < eu.apply(game1, x -> x * x));
	}

	// 16-Making-Simple-Decisions/ex_17
	@Test
	public void testCh16Ex17() {
		// V(x) = 4 x0 + g(x1, x2) with g(0, 0) = 0, g(0, 1) = 1, g(1, 1) = 2, g(1, 0) = 3
		int[][] g = { { 0, 1 }, { 3, 2 } };
		java.util.function.ToIntFunction<int[]> v = x -> 4 * x[0] + g[x[1]][x[2]];
		List<int[]> outcomes = new ArrayList<>();
		for (int i = 0; i < 8; i++)
			outcomes.add(new int[] { i >> 2 & 1, i >> 1 & 1, i & 1 });
		outcomes.sort(java.util.Comparator.comparingInt(v));
		// as in the community answer
		Assert.assertArrayEquals(new int[][] { { 0, 0, 0 }, { 0, 0, 1 }, { 0, 1, 1 }, { 0, 1, 0 }, { 1, 0, 0 },
				{ 1, 0, 1 }, { 1, 1, 1 }, { 1, 1, 0 } }, outcomes.toArray(new int[0][]));
		// is the order of the outcomes that differ only on the pair the same for every value of the third?
		java.util.function.BiPredicate<Integer, Integer> independent = (i, j) -> {
			int k = 3 - i - j;
			List<List<Integer>> orders = new ArrayList<>();
			for (int z = 0; z < 2; z++) {
				List<Integer> pairs = new ArrayList<>(Arrays.asList(0, 1, 2, 3));
				final int third = z;
				pairs.sort(java.util.Comparator.comparingInt(ab -> {
					int[] x = new int[3];
					x[i] = ab >> 1;
					x[j] = ab & 1;
					x[k] = third;
					return v.applyAsInt(x);
				}));
				orders.add(pairs);
			}
			return orders.get(0).equals(orders.get(1));
		};
		// as in the community answer
		Assert.assertTrue(independent.test(0, 1) && independent.test(1, 2));
		Assert.assertFalse(independent.test(0, 2));
	}
}

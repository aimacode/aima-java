package aima.test.core.unit.exercises;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.domain.FiniteIntegerDomain;
import aima.core.probability.example.BayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import org.junit.Assert;
import org.junit.Test;

import java.util.Random;

/**
 * Tests for the exercises of chapter 14 (Probabilistic Reasoning).
 */
public class Exercises14Test {

	private static final double DELTA = 1e-9;

	private static RandVar bool(String name) {
		return new RandVar(name, new BooleanDomain());
	}

	private static AssignmentProposition is(RandomVariable rv, Object value) {
		return new AssignmentProposition(rv, value);
	}

	/** The posterior with enumeration, checked against elimination. */
	private static double[] ask(BayesianNetwork bn, RandomVariable x, AssignmentProposition... e) {
		CategoricalDistribution enumeration = new EnumerationAsk().ask(new RandomVariable[] { x }, e, bn);
		CategoricalDistribution elimination = new EliminationAsk().ask(new RandomVariable[] { x }, e, bn);
		Assert.assertArrayEquals(enumeration.getValues(), elimination.getValues(), DELTA);
		return enumeration.getValues();
	}

	private static void coins() {
		double[] heads = { 0.2, 0.6, 0.8 };
		RandVar coin = new RandVar("Coin", new ArbitraryTokenDomain("a", "b", "c"));
		FiniteNode root = new FullCPTNode(coin, new double[] { 1.0 / 3, 1.0 / 3, 1.0 / 3 });
		RandVar[] flips = new RandVar[3];
		for (int i = 0; i < 3; i++) {
			flips[i] = bool("X" + (i + 1));
			new FullCPTNode(flips[i], new double[] { heads[0], 1 - heads[0], heads[1], 1 - heads[1], heads[2],
					1 - heads[2] }, root);
		}
		double[] post = ask(new BayesNet(root), coin, is(flips[0], true), is(flips[1], true), is(flips[2], false));
		double[] likelihood = new double[3];
		double z = 0;
		for (int c = 0; c < 3; c++) {
			likelihood[c] = heads[c] * heads[c] * (1 - heads[c]);
			z += likelihood[c];
		}
		int argmaxPost = 0, argmaxLik = 0;
		for (int c = 0; c < 3; c++) {
			Assert.assertEquals(likelihood[c] / z, post[c], DELTA);
			if (post[c] > post[argmaxPost])
				argmaxPost = c;
			if (likelihood[c] > likelihood[argmaxLik])
				argmaxLik = c;
		}
		Assert.assertEquals(argmaxLik, argmaxPost);
		Assert.assertEquals(1, argmaxPost); // coin b
	}

	// 14-Probabilistic-Reasoning/ex_1
	@Test
	public void testCh14Ex01() {
		coins();
	}

	// 14-Probabilistic-Reasoning/ex_2
	@Test
	public void testCh14Ex02() {
		coins();
	}

	// 14-Probabilistic-Reasoning/ex_3
	@Test
	public void testCh14Ex03() {
		Random r = new Random(3);
		for (int trial = 0; trial < 10; trial++) {
			RandVar x = bool("X"), y = bool("Y"), z = bool("Z");
			double px = r.nextDouble(), y1 = r.nextDouble(), y2 = r.nextDouble(), z1 = r.nextDouble(),
					z2 = r.nextDouble();
			FiniteNode nx = new FullCPTNode(x, new double[] { px, 1 - px });
			FiniteNode ny = new FullCPTNode(y, new double[] { y1, 1 - y1, y2, 1 - y2 }, nx);
			new FullCPTNode(z, new double[] { z1, 1 - z1, z2, 1 - z2 }, ny);
			BayesianNetwork bn = new BayesNet(nx);
			Assert.assertEquals(z1, ask(bn, z, is(y, true))[0], DELTA);
			Assert.assertEquals(z2, ask(bn, z, is(y, false))[0], DELTA);
		}
	}

	// 14-Probabilistic-Reasoning/ex_5
	@Test
	public void testCh14Ex05() {
		BayesianNetwork bn = BayesNetExampleFactory.constructBurglaryAlarmNetwork();
		double prior = ask(bn, ExampleRV.BURGLARY_RV)[0];
		Assert.assertEquals(0.001, prior, DELTA);
		Assert.assertEquals(prior, ask(bn, ExampleRV.BURGLARY_RV, is(ExampleRV.EARTHQUAKE_RV, true))[0], DELTA);
		double givenAlarm = ask(bn, ExampleRV.BURGLARY_RV, is(ExampleRV.ALARM_RV, true))[0];
		double givenBoth = ask(bn, ExampleRV.BURGLARY_RV, is(ExampleRV.ALARM_RV, true),
				is(ExampleRV.EARTHQUAKE_RV, true))[0];
		Assert.assertTrue(givenBoth < givenAlarm - 0.01); // explaining away
	}

	// 14-Probabilistic-Reasoning/ex_15
	@Test
	public void testCh14Ex15() {
		double e = 0.1, f = 0.05;
		RandVar n = new RandVar("N", new FiniteIntegerDomain(1, 2, 3));
		FiniteNode root = new FullCPTNode(n, new double[] { 1.0 / 3, 1.0 / 3, 1.0 / 3 });
		RandVar m1 = new RandVar("M1", new FiniteIntegerDomain(0, 1, 2, 3, 4));
		RandVar m2 = new RandVar("M2", new FiniteIntegerDomain(0, 1, 2, 3, 4));
		double[] cpt = telescopeCpt(e, f);
		new FullCPTNode(m1, cpt, root);
		new FullCPTNode(m2, cpt, root);
		BayesianNetwork bn = new BayesNet(root);
		double[] post = ask(bn, n, is(m1, 2), is(m2, 2));
		double sum = 0;
		double[] expected = new double[3];
		for (int i = 0; i < 3; i++) {
			expected[i] = cpt[i * 5 + 2] * cpt[i * 5 + 2];
			sum += expected[i];
		}
		for (int i = 0; i < 3; i++)
			Assert.assertEquals(expected[i] / sum, post[i], DELTA);
	}

	/**
	 * P(M | N): out of focus (probability f) the telescope sees nothing,
	 * otherwise it counts N, or one star more or fewer with probability e each.
	 */
	private static double[] telescopeCpt(double e, double f) {
		double[] cpt = new double[15];
		for (int nIdx = 0; nIdx < 3; nIdx++) {
			int stars = nIdx + 1;
			cpt[nIdx * 5] += f;
			cpt[nIdx * 5 + stars] += (1 - f) * (1 - 2 * e);
			cpt[nIdx * 5 + stars - 1] += (1 - f) * e;
			cpt[nIdx * 5 + stars + 1] += (1 - f) * e;
		}
		return cpt;
	}

	private static double[][] politics() {
		// B, M, I | B, M, G | B, I, M, J | G
		return new double[][] { { 0.9, 0.1 }, { 0.1, 0.9 },
				{ 0.9, 0.1, 0.5, 0.5, 0.5, 0.5, 0.1, 0.9 },
				{ 0.9, 0.1, 0.8, 0.2, 0, 1, 0, 1, 0.2, 0.8, 0.1, 0.9, 0, 1, 0, 1 },
				{ 0.9, 0.1, 0, 1 } };
	}

	private static void politicsNetwork() {
		RandVar b = bool("B"), m = bool("M"), i = bool("I"), g = bool("G"), j = bool("J");
		double[][] cpt = politics();
		FiniteNode nb = new FullCPTNode(b, cpt[0]);
		FiniteNode nm = new FullCPTNode(m, cpt[1]);
		FiniteNode ni = new FullCPTNode(i, cpt[2], nb, nm);
		FiniteNode ng = new FullCPTNode(g, cpt[3], nb, ni, nm);
		new FullCPTNode(j, cpt[4], ng);
		BayesianNetwork bn = new BayesNet(nb, nm);
		// P(b, i, ~m, g, j) as a product of CPT entries ...
		double product = cpt[0][0] * cpt[1][1] * cpt[2][2] * cpt[3][2] * cpt[4][0];
		// ... equals the joint entry from inference: P(j | b, i, ~m, g) P(g | b, i, ~m) P(b, i, ~m)
		CategoricalDistribution joint = new EnumerationAsk().ask(new RandomVariable[] { b, i, m, g, j },
				new AssignmentProposition[0], bn);
		Assert.assertEquals(product, joint.getValues()[0b00100], DELTA);
		// P(J | b, i, m) agrees between enumeration and elimination
		double pj = ask(bn, j, is(b, true), is(i, true), is(m, true))[0];
		Assert.assertEquals(cpt[3][0] * cpt[4][0], pj, DELTA);
	}

	// 14-Probabilistic-Reasoning/ex_16
	@Test
	public void testCh14Ex16() {
		politicsNetwork();
	}

	// 14-Probabilistic-Reasoning/ex_17
	@Test
	public void testCh14Ex17() {
		politicsNetwork();
	}

	// 14-Probabilistic-Reasoning/ex_18
	@Test
	public void testCh14Ex18() {
		BayesianNetwork bn = BayesNetExampleFactory.constructBurglaryAlarmNetwork();
		double[] p = ask(bn, ExampleRV.BURGLARY_RV, is(ExampleRV.JOHN_CALLS_RV, true),
				is(ExampleRV.MARY_CALLS_RV, true));
		Assert.assertEquals(0.284, p[0], 0.001);
	}

	// 14-Probabilistic-Reasoning/ex_21
	@Test
	public void testCh14Ex21() {
		BayesianNetwork bn = BayesNetExampleFactory.constructCloudySprinklerRainWetGrassNetwork();
		RandomVariable c = ExampleRV.CLOUDY_RV, s = ExampleRV.SPRINKLER_RV, r = ExampleRV.RAIN_RV,
				w = ExampleRV.WET_GRASS_RV;
		boolean[] tf = { true, false };
		// states (Cloudy, Rain) indexed 2*c + r with true = 0
		double[][] q = new double[4][4];
		for (int ci = 0; ci < 2; ci++)
			for (int ri = 0; ri < 2; ri++) {
				int from = 2 * ci + ri;
				// resample Cloudy given its Markov blanket {Sprinkler, Rain}
				double[] pc = ask(bn, c, is(s, true), is(r, tf[ri]));
				// resample Rain given its Markov blanket {Cloudy, Sprinkler, WetGrass}
				double[] pr = ask(bn, r, is(c, tf[ci]), is(s, true), is(w, true));
				for (int k = 0; k < 2; k++) {
					q[from][2 * k + ri] += 0.5 * pc[k];
					q[from][2 * ci + k] += 0.5 * pr[k];
				}
			}
		for (double[] row : q) {
			double sum = 0;
			for (double x : row)
				sum += x;
			Assert.assertEquals(1.0, sum, DELTA);
		}
		double[] pi = { 0.25, 0.25, 0.25, 0.25 };
		for (int it = 0; it < 2000; it++) {
			double[] next = new double[4];
			for (int a = 0; a < 4; a++)
				for (int b2 = 0; b2 < 4; b2++)
					next[b2] += pi[a] * q[a][b2];
			pi = next;
		}
		double rain = pi[0] + pi[2];
		Assert.assertEquals(ask(bn, r, is(s, true), is(w, true))[0], rain, 1e-9);
	}

	// ---- partial exercises ----

	// 14-Probabilistic-Reasoning/ex_6
	@Test
	public void testCh14Ex06() {
		BayesianNetwork bn = BayesNetExampleFactory.constructBurglaryAlarmNetwork();
		// the Markov blanket of Burglary is {Earthquake, Alarm}
		for (boolean e : new boolean[] { true, false })
			for (boolean a : new boolean[] { true, false }) {
				double without = ask(bn, ExampleRV.JOHN_CALLS_RV, is(ExampleRV.EARTHQUAKE_RV, e),
						is(ExampleRV.ALARM_RV, a))[0];
				for (boolean b : new boolean[] { true, false })
					Assert.assertEquals(without, ask(bn, ExampleRV.JOHN_CALLS_RV, is(ExampleRV.EARTHQUAKE_RV, e),
							is(ExampleRV.ALARM_RV, a), is(ExampleRV.BURGLARY_RV, b))[0], DELTA);
			}
	}

	// 14-Probabilistic-Reasoning/ex_14
	@Test
	public void testCh14Ex14() {
		double[] cpt = telescopeCpt(0.1, 0.05);
		for (int n = 0; n < 3; n++) {
			double sum = 0;
			for (int m = 0; m < 5; m++)
				sum += cpt[n * 5 + m];
			Assert.assertEquals(1.0, sum, DELTA);
		}
		// M1 = 1 and M2 = 3 together are impossible unless N = 2 (a miscount each way)
		for (int n = 0; n < 3; n++)
			Assert.assertEquals(n == 1, cpt[n * 5 + 1] * cpt[n * 5 + 3] > 0);
	}
}

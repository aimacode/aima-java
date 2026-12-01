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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import aima.core.probability.bayes.approx.GibbsAsk;
import aima.core.util.JavaRandomizer;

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

	// ---- parity with the other ports ----

	/** A boolean node whose P(true | parents) is given for each row of the parents (first parent slowest, true first). */
	private static FiniteNode node(RandVar v, java.util.function.ToDoubleFunction<boolean[]> pTrue, FiniteNode... parents) {
		int k = parents.length;
		double[] values = new double[2 << k];
		for (int row = 0; row < 1 << k; row++) {
			boolean[] vs = new boolean[k];
			for (int i = 0; i < k; i++)
				vs[i] = (row >> (k - 1 - i) & 1) == 0;
			double p = pTrue.applyAsDouble(vs);
			values[2 * row] = p;
			values[2 * row + 1] = 1 - p;
		}
		return new FullCPTNode(v, values, parents);
	}

	private static FiniteNode root(RandVar v, double p) {
		return new FullCPTNode(v, new double[] { p, 1 - p });
	}

	private static int parameters(BayesianNetwork bn) {
		int n = 0;
		for (RandomVariable v : bn.getVariablesInTopologicalOrder())
			n += ((FiniteNode) bn.getNode(v)).getCPT().getFactorFor().getValues().length;
		return n;
	}

	/** The full joint of the boolean variables (first slowest, true first). */
	private static double[] joint(BayesianNetwork bn, RandomVariable... vars) {
		return new EnumerationAsk().ask(vars, new AssignmentProposition[0], bn).getValues();
	}

	// 14-Probabilistic-Reasoning/ex_4
	@Test
	public void testCh14Ex04() {
		Random r = new Random(144);
		for (int t = 0; t < 5; t++) {
			RandVar u = bool("U"), v = bool("V"), w = bool("W"), x = bool("X"), y = bool("Y");
			double pu = 0.05 + 0.9 * r.nextDouble(), pv = 0.05 + 0.9 * r.nextDouble(), pw = 0.05 + 0.9 * r.nextDouble();
			double[] px = new double[4], py = new double[8];
			for (int i = 0; i < 4; i++)
				px[i] = 0.05 + 0.9 * r.nextDouble();
			for (int i = 0; i < 8; i++)
				py[i] = 0.05 + 0.9 * r.nextDouble();
			java.util.function.ToDoubleFunction<boolean[]> pxTrue = b -> px[(b[0] ? 0 : 2) + (b[1] ? 0 : 1)];
			java.util.function.ToDoubleFunction<boolean[]> pyTrue = b -> py[(b[0] ? 0 : 4) + (b[1] ? 0 : 2) + (b[2] ? 0 : 1)];
			FiniteNode nu = root(u, pu), nv = root(v, pv), nw = root(w, pw);
			FiniteNode nx = node(x, pxTrue, nu, nv);
			node(y, pyTrue, nx, nv, nw);
			BayesianNetwork net = new BayesNet(nu, nv, nw);
			// reverse X -> Y: P(Y | U, V, W) = sum_x P(Y | x, V, W) P(x | U, V), and P(X | U, V, W, Y) by Bayes' rule
			java.util.function.BiFunction<Boolean, boolean[], Double> pX = (xv, b) -> xv ? pxTrue.applyAsDouble(b)
					: 1 - pxTrue.applyAsDouble(b);
			java.util.function.BiFunction<Boolean, boolean[], Double> pY = (yv, b) -> yv ? pyTrue.applyAsDouble(b)
					: 1 - pyTrue.applyAsDouble(b);
			FiniteNode ru = root(u, pu), rv = root(v, pv), rw = root(w, pw);
			FiniteNode ry = node(y, b -> {
				double s = 0;
				for (boolean xv : new boolean[] { true, false })
					s += pY.apply(true, new boolean[] { xv, b[1], b[2] }) * pX.apply(xv, new boolean[] { b[0], b[1] });
				return s;
			}, ru, rv, rw);
			node(x, b -> {
				double num = pY.apply(b[3], new boolean[] { true, b[1], b[2] }) * pX.apply(true, new boolean[] { b[0], b[1] });
				double den = 0;
				for (boolean xv : new boolean[] { true, false })
					den += pY.apply(b[3], new boolean[] { xv, b[1], b[2] }) * pX.apply(xv, new boolean[] { b[0], b[1] });
				return num / den;
			}, ru, rv, rw, ry);
			BayesianNetwork reversed = new BayesNet(ru, rv, rw);
			Assert.assertArrayEquals(joint(net, u, v, w, x, y), joint(reversed, u, v, w, x, y), 1e-12);
			// the reversal does not reduce the number of parameters
			Assert.assertTrue(parameters(reversed) >= parameters(net));
		}
	}

	// 14-Probabilistic-Reasoning/ex_7
	@Test
	public void testCh14Ex07() {
		double m = 0.05;
		for (double q : new double[] { 0.1, 0.3, 0.5, 0.9 }) {
			RandVar gf = bool("Gf"), gm = bool("Gm"), gc = bool("Gc");
			FiniteNode f = root(gf, q), mo = root(gm, q);
			node(gc, b -> 0.5 * (b[0] ? 1 - m : m) + 0.5 * (b[1] ? 1 - m : m), f, mo);
			double map = q * q * (1 - m) + 2 * q * (1 - q) * 0.5 + (1 - q) * (1 - q) * m;
			Assert.assertEquals(map, ask(new BayesNet(f, mo), gc)[0], 1e-12);
		}
		// the equilibrium of the map
		double q = 0.5;
		Assert.assertEquals(0.5, q * q * (1 - m) + 2 * q * (1 - q) * 0.5 + (1 - q) * (1 - q) * m, 1e-12);
	}

	// 14-Probabilistic-Reasoning/ex_10
	@Test
	public void testCh14Ex10() {
		String[] names = { "Cold", "Flu", "Malaria" };
		double[] inhibit = { 0.6, 0.2, 0.1 }, priors = { 0.3, 0.1, 0.02 };
		RandVar[] causes = new RandVar[3];
		for (int i = 0; i < 3; i++)
			causes[i] = bool(names[i]);
		RandVar fever = bool("Fever");
		FiniteNode[] noisyRoots = new FiniteNode[3];
		for (int i = 0; i < 3; i++)
			noisyRoots[i] = root(causes[i], priors[i]);
		node(fever, b -> {
			double off = 1;
			for (int i = 0; i < 3; i++)
				off *= b[i] ? inhibit[i] : 1;
			return 1 - off;
		}, noisyRoots);
		BayesianNetwork noisy = new BayesNet(noisyRoots);
		// the deterministic version: Z_i = cause_i and not inhibited_i, Fever = Z_1 or Z_2 or Z_3
		FiniteNode[] roots = new FiniteNode[6];
		FiniteNode[] effects = new FiniteNode[3];
		for (int i = 0; i < 3; i++) {
			roots[i] = root(causes[i], priors[i]);
			roots[3 + i] = root(bool("I" + names[i]), inhibit[i]);
			effects[i] = node(bool("Z" + names[i]), b -> b[0] && !b[1] ? 1 : 0, roots[i], roots[3 + i]);
		}
		node(fever, b -> b[0] || b[1] || b[2] ? 1 : 0, effects);
		BayesianNetwork det = new BayesNet(roots);
		for (boolean f : new boolean[] { true, false })
			for (int q = 0; q < 3; q++)
				for (int e = -1; e < 4; e++) {
					List<AssignmentProposition> ev = new ArrayList<>(Arrays.asList(is(fever, f)));
					if (e >= 0) {
						int k = 0;
						for (int o = 0; o < 3; o++)
							if (o != q)
								ev.add(is(causes[o], (e >> k++ & 1) == 0));
					}
					AssignmentProposition[] evidence = ev.toArray(new AssignmentProposition[0]);
					Assert.assertEquals(ask(noisy, causes[q], evidence)[0], ask(det, causes[q], evidence)[0], 1e-12);
				}
	}

	// 14-Probabilistic-Reasoning/ex_11
	@Test
	public void testCh14Ex11() {
		double mu1 = 1, s1 = 2, a = 0.5, b = -1, s2 = 1;
		Random r = new Random(1411);
		int n = 40000;
		double[] xs = new double[n], ys = new double[n];
		for (int i = 0; i < n; i++) {
			xs[i] = mu1 + s1 * r.nextGaussian();
			ys[i] = a * xs[i] + b + s2 * r.nextGaussian();
		}
		Assert.assertEquals(s1 * s1, cov(xs, xs), 0.15);
		Assert.assertEquals(a * s1 * s1, cov(xs, ys), 0.1);
		Assert.assertEquals(a * a * s1 * s1 + s2 * s2, cov(ys, ys), 0.1);
	}

	private static double cov(double[] p, double[] q) {
		double mp = Arrays.stream(p).average().getAsDouble(), mq = Arrays.stream(q).average().getAsDouble(), s = 0;
		for (int i = 0; i < p.length; i++)
			s += (p[i] - mp) * (q[i] - mq);
		return s / (p.length - 1);
	}

	// 14-Probabilistic-Reasoning/ex_13
	@Test
	public void testCh14Ex13() {
		double x = 0.95, y = 0.4;
		RandVar t = bool("T"), fg = bool("FG"), fa = bool("FA"), g = bool("G"), alarm = bool("A");
		FiniteNode nt = root(t, 0.1), nfa = root(fa, 0.02);
		FiniteNode nfg = node(fg, v -> v[0] ? 0.3 : 0.05, nt);
		// the gauge reads high correctly with probability x, or y when it is faulty
		FiniteNode ng = node(g, v -> v[0] ? (v[1] ? y : x) : 1 - (v[1] ? y : x), nt, nfg);
		node(alarm, v -> !v[1] && v[0] ? 1 : 0, ng, nfa);
		BayesianNetwork net = new BayesNet(nt, nfa);
		double p = ask(net, t, is(alarm, true), is(fa, false), is(fg, false))[0];
		double high = 0.1 * (1 - 0.3) * x, normal = 0.9 * (1 - 0.05) * (1 - x);
		Assert.assertEquals(high / (high + normal), p, 1e-12);
	}

	// 14-Probabilistic-Reasoning/ex_19
	@Test
	public void testCh14Ex19() {
		String[][][] instances = { { { "A", "B", "~C" }, { "~A", "C", "D" }, { "B", "~D", "C" } },
				{ { "A", "A", "A" }, { "~A", "~A", "~A" }, { "B", "C", "D" } },
				{ { "A", "B", "C" }, { "~A", "~B", "C" }, { "A", "~B", "~C" }, { "~A", "B", "~C" } } };
		for (String[][] clauses : instances) {
			java.util.TreeSet<String> symbolSet = new java.util.TreeSet<>();
			for (String[] c : clauses)
				for (String l : c)
					symbolSet.add(l.replace("~", ""));
			List<String> symbols = new ArrayList<>(symbolSet);
			java.util.Map<String, FiniteNode> roots = new java.util.LinkedHashMap<>();
			for (String s : symbols)
				roots.put(s, root(bool(s), 0.5));
			FiniteNode[] clauseNodes = new FiniteNode[clauses.length];
			for (int j = 0; j < clauses.length; j++) {
				String[] clause = clauses[j];
				List<String> vars = new ArrayList<>(new java.util.LinkedHashSet<>(
						Arrays.stream(clause).map(l -> l.replace("~", "")).collect(java.util.stream.Collectors.toList())));
				clauseNodes[j] = node(bool("C" + j), b -> {
					for (String l : clause)
						if (b[vars.indexOf(l.replace("~", ""))] != l.startsWith("~"))
							return 1;
					return 0;
				}, vars.stream().map(roots::get).toArray(FiniteNode[]::new));
			}
			RandVar sat = bool("S");
			node(sat, b -> {
				for (boolean v : b)
					if (!v)
						return 0;
				return 1;
			}, clauseNodes);
			double ps = ask(new BayesNet(roots.values().toArray(new FiniteNode[0])), sat)[0];
			int models = 0;
			for (int mask = 0; mask < 1 << symbols.size(); mask++) {
				boolean all = true;
				for (String[] c : clauses) {
					boolean any = false;
					for (String l : c)
						any |= ((mask >> symbols.indexOf(l.replace("~", "")) & 1) == 1) != l.startsWith("~");
					all &= any;
				}
				models += all ? 1 : 0;
			}
			Assert.assertEquals(models, ps * Math.pow(2, symbols.size()), 1e-9);
		}
	}

	// 14-Probabilistic-Reasoning/ex_20
	@Test
	public void testCh14Ex20() {
		double[] p = { 0.1, 0.25, 0.05, 0.4, 0.2 };
		int n = p.length;
		Random r = new Random(1420);
		double[] cdf = new double[n];
		for (int i = 0; i < n; i++)
			cdf[i] = (i > 0 ? cdf[i - 1] : 0) + p[i];
		// the alias table of Vose
		double[] prob = new double[n];
		int[] alias = new int[n];
		java.util.ArrayDeque<Integer> small = new java.util.ArrayDeque<>(), large = new java.util.ArrayDeque<>();
		double[] scaled = new double[n];
		for (int i = 0; i < n; i++) {
			scaled[i] = p[i] * n;
			(scaled[i] < 1 ? small : large).add(i);
		}
		while (!small.isEmpty() && !large.isEmpty()) {
			int s = small.poll(), l = large.poll();
			prob[s] = scaled[s];
			alias[s] = l;
			scaled[l] -= 1 - scaled[s];
			(scaled[l] < 1 ? small : large).add(l);
		}
		for (int i : large)
			prob[i] = 1;
		for (int i : small)
			prob[i] = 1;
		for (int method = 0; method < 2; method++) {
			int[] counts = new int[n];
			for (int t = 0; t < 40000; t++) {
				int k;
				if (method == 0) {
					double u = r.nextDouble();
					k = n - 1;
					for (int i = 0; i < n; i++)
						if (cdf[i] > u) {
							k = i;
							break;
						}
				} else {
					int i = r.nextInt(n);
					k = r.nextDouble() < prob[i] ? i : alias[i];
				}
				counts[k]++;
			}
			for (int i = 0; i < n; i++)
				Assert.assertEquals(p[i], counts[i] / 40000.0, 0.015);
		}
	}

	// 14-Probabilistic-Reasoning/ex_24
	@Test
	public void testCh14Ex24() {
		ArbitraryTokenDomain quality = new ArbitraryTokenDomain("0", "1", "2", "3");
		ArbitraryTokenDomain outcome = new ArbitraryTokenDomain("win", "draw", "loss");
		RandVar qa = new RandVar("QA", quality), qb = new RandVar("QB", quality), qc = new RandVar("QC", quality);
		RandVar ab = new RandVar("AB", outcome), ac = new RandVar("AC", outcome), bc = new RandVar("BC", outcome);
		double[] table = new double[4 * 4 * 3];
		for (int x = 0; x < 4; x++)
			for (int y = 0; y < 4; y++) {
				double pw = 0.3 + 0.1 * (x - y), pl = 0.3 - 0.1 * (x - y);
				table[(x * 4 + y) * 3] = pw;
				table[(x * 4 + y) * 3 + 1] = 1 - pw - pl;
				table[(x * 4 + y) * 3 + 2] = pl;
			}
		double[] prior = { 0.25, 0.25, 0.25, 0.25 };
		FiniteNode na = new FullCPTNode(qa, prior), nb = new FullCPTNode(qb, prior), nc = new FullCPTNode(qc, prior);
		new FullCPTNode(ab, table, na, nb);
		new FullCPTNode(ac, table, na, nc);
		new FullCPTNode(bc, table, nb, nc);
		BayesianNetwork net = new BayesNet(na, nb, nc);
		AssignmentProposition[] e = { is(ab, "win"), is(ac, "draw") };
		double[] exact = ask(net, bc, e);
		Assert.assertEquals(1.0, Arrays.stream(exact).sum(), 1e-12);
		Assert.assertTrue(exact[2] > exact[0]); // B loses more likely than wins
		double[] gibbs = new GibbsAsk(new JavaRandomizer(new Random(24))).gibbsAsk(new RandomVariable[] { bc }, e, net, 20000)
				.getValues();
		for (int i = 0; i < 3; i++)
			Assert.assertEquals(exact[i], gibbs[i], 0.03);
	}
}

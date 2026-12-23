package aima.test.core.unit.exercises;

import static aima.test.core.unit.exercises.BayesNets.event;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.DataSetSpecification;
import aima.core.learning.framework.Example;
import aima.core.learning.learners.NaiveBayesLearner;
import aima.core.probability.util.CountingProbDist;
import aima.test.core.unit.exercises.BayesNets.Net;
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
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tests for the exercises new in the 4th edition, chapter 20 (Learning Probabilistic
 * Models).
 */
public class Exercises4e20Test {

	private static final boolean T = true, F = false;

	private static boolean close(double x, double y, double tol) {
		return Math.abs(x - y) <= tol;
	}

	private static boolean close(double x, double y) {
		return close(x, y, 1e-9);
	}

	private static CountingProbDist<Integer> counter(double smoothing, int... values) {
		CountingProbDist<Integer> dist = new CountingProbDist<>(null, smoothing);
		for (int v : values)
			dist.smoothFor(v);
		return dist;
	}

	/**
	 * P(Y = values[0] | x) of the naive Bayes model counted on examples (features first,
	 * class last), as NaiveBayesLearner counts it.
	 */
	private static double naiveBayesPosterior(List<int[]> examples, int[] x, double smoothing) {
		int[] values = { 1, -1 };
		CountingProbDist<Integer> classes = counter(smoothing, values);
		Map<String, CountingProbDist<Integer>> dists = new HashMap<>();
		for (int v : values)
			for (int i = 0; i < x.length; i++)
				dists.put(v + "," + i, counter(smoothing, values));
		for (int[] e : examples) {
			int y = e[e.length - 1];
			classes.add(y);
			for (int i = 0; i < e.length - 1; i++)
				dists.get(y + "," + i).add(e[i]);
		}
		double[] score = new double[2];
		for (int k = 0; k < 2; k++) {
			score[k] = classes.probability(values[k]);
			for (int i = 0; i < x.length; i++)
				score[k] *= dists.get(values[k] + "," + i).probability(x[i]);
		}
		return score[0] / (score[0] + score[1]);
	}

	/** A data set of string attributes a0, a1, ..., the last one the target. */
	private static DataSet dataSet(List<String[]> rows, List<String[]> values) {
		DataSetSpecification spec = new DataSetSpecification();
		for (int i = 0; i < values.size(); i++)
			spec.defineStringAttribute("a" + i, values.get(i));
		spec.setTarget("a" + (values.size() - 1));
		DataSet ds = new DataSet(spec);
		for (String[] r : rows)
			ds.add(example(r, spec));
		return ds;
	}

	private static Example example(String[] row, DataSetSpecification spec) {
		return DataSetFactory.exampleFromString(String.join(",", row), spec, ",");
	}

	private static String[] strings(int[] e) {
		String[] s = new String[e.length];
		for (int i = 0; i < e.length; i++)
			s[i] = String.valueOf(e[i]);
		return s;
	}

	private static int[] doubled(int[] e, int K) {
		int[] d = new int[2 * K + 1];
		for (int i = 0; i < K; i++)
			d[i] = d[K + i] = e[i];
		d[2 * K] = e[K];
		return d;
	}

	private static int accuracy(List<int[]> train, List<int[]> test, boolean twice, int K) {
		List<String[]> rows = new ArrayList<>(), tests = new ArrayList<>();
		for (int[] e : train)
			rows.add(strings(twice ? doubled(e, K) : e));
		for (int[] e : test)
			tests.add(strings(twice ? doubled(e, K) : e));
		List<String[]> values = new ArrayList<>();
		for (int i = 0; i < rows.get(0).length; i++)
			values.add(new String[] { "1", "-1" });
		DataSet ds = dataSet(rows, values);
		NaiveBayesLearner h = new NaiveBayesLearner(1);
		h.train(ds);
		int right = 0;
		for (String[] e : tests)
			if (h.predict(example(e, ds.specification)).equals(e[e.length - 1]))
				right++;
		return right;
	}

	// 4e20-Learning-Probabilistic-Models/ex_1
	@Test
	public void testCh4e20Ex01() {
		// 4e/20/MISC.A
		Random rng = new Random(1);
		int K = 2;
		java.util.function.Supplier<int[]> example = () -> {
			int y = rng.nextDouble() < 0.7 ? 1 : -1;
			int[] e = new int[K + 1];
			for (int i = 0; i < K; i++)
				e[i] = rng.nextDouble() < 0.65 ? y : -y;
			e[K] = y;
			return e;
		};
		Map<String, Boolean> verdicts = new LinkedHashMap<>();
		verdicts.put("i", F);
		verdicts.put("ii", F);
		verdicts.put("iv", F);
		verdicts.put("v", F);
		verdicts.put("vi", T);
		for (int trial = 0; trial < 200; trial++) {
			List<int[]> train = new ArrayList<>(), test = new ArrayList<>();
			for (int k = 0; k < 12; k++)
				train.add(example.get());
			for (int k = 0; k < 30; k++)
				test.add(example.get());
			int original = accuracy(train, test, false, K), twice = accuracy(train, test, true, K);
			verdicts.put("i", verdicts.get("i") | original > twice);
			verdicts.put("ii", verdicts.get("ii") | twice > original);
			List<int[]> doubledTrain = new ArrayList<>();
			for (int[] d : train)
				doubledTrain.add(doubled(d, K));
			for (int[] e : train) {
				int[] x = Arrays.copyOf(e, K);
				double p = naiveBayesPosterior(train, x, 1);
				double q = naiveBayesPosterior(doubledTrain, Arrays.copyOf(doubled(e, K), 2 * K), 1);
				verdicts.put("iv", verdicts.get("iv") | Math.abs(p - 0.5) > Math.abs(q - 0.5) + 1e-9);
				verdicts.put("v", verdicts.get("v") | Math.abs(q - 0.5) > Math.abs(p - 0.5) + 1e-9);
				verdicts.put("vi", verdicts.get("vi") & close(p, q));
			}
		}
		// (i), (v) true and (vi) false, as in the authors' answer; (iii) is false since (i)
		// is true. But (ii) and (iv) are true as well, while the authors' answer says false:
		// doubling the features doubles their log-likelihood ratio and not the log prior
		// odds, so when the prior and the features disagree the doubled features can turn a
		// wrong prediction of the prior into a right one, and the posterior of the original
		// features, nearer to the prior, can be the more extreme
		Map<String, Boolean> expected = new LinkedHashMap<>();
		expected.put("i", T);
		expected.put("ii", T);
		expected.put("iv", T);
		expected.put("v", T);
		expected.put("vi", F);
		Assert.assertEquals(expected, verdicts);
	}

	// 4e20-Learning-Probabilistic-Models/ex_2
	@Test
	public void testCh4e20Ex02() {
		// 4e/20/MISC.F
		int[] F1 = { 0, 0, 1, 0, 1, 1, 1, 1 };
		int[] Y = { 0, 0, 0, 1, 1, 0, 0, 1 };
		// the estimate of CountingProbDist on the examples with Y = 0 is their frequency
		List<Integer> given = new ArrayList<>();
		int both = 0, zeros = 0;
		for (int i = 0; i < Y.length; i++)
			if (Y[i] == 0) {
				given.add(F1[i]);
				zeros++;
				if (F1[i] == 1)
					both++;
			}
		CountingProbDist<Integer> dist = new CountingProbDist<>(given);
		Assert.assertTrue(close(dist.probability(1), both / (double) zeros));
		Assert.assertTrue(close(dist.probability(0) + dist.probability(1), 1));
	}

	// 4e20-Learning-Probabilistic-Models/ex_3
	@Test
	public void testCh4e20Ex03() {
		// 4e/20/NBSP
		int hours = 24, words = 2, senders = 3;
		Object[][] examples = { { 3, "yes", "S", "spam" }, { 14, "no", "K", "ham" }, { 15, "no", "K", "ham" } };
		// (a) the free parameters: 1 for the class, (24 - 1) * 2, (2 - 1) * 2 and (3 - 1) * 2
		Assert.assertEquals(53, 1 + (hours - 1) * 2 + (words - 1) * 2 + (senders - 1) * 2);
		// (b) the maximum-likelihood estimates, as in the authors' answer
		List<Object> classes = new ArrayList<>();
		for (Object[] e : examples)
			classes.add(e[3]);
		CountingProbDist<Object> prior = new CountingProbDist<>(classes);
		Assert.assertTrue(close(prior.probability("spam"), 1 / 3.0));
		Assert.assertTrue(close(given(examples, "spam", 0).probability(3), 1));
		Assert.assertTrue(close(given(examples, "ham", 0).probability(14), 1 / 2.0));
		Assert.assertTrue(close(given(examples, "ham", 0).probability(15), 1 / 2.0));
		Assert.assertTrue(close(given(examples, "spam", 1).probability("yes"), 1));
		Assert.assertTrue(close(given(examples, "spam", 2).probability("S"), 1));
		Assert.assertTrue(close(given(examples, "ham", 2).probability("K"), 1));
		// (c) both classes give (H = 3, W = no, E = U) the likelihood 0
		Object[] x = { 3, "no", "U" };
		for (String c : new String[] { "spam", "ham" }) {
			double p = prior.probability(c);
			for (int i = 0; i < 3; i++)
				p *= given(examples, c, i).probability(x[i]);
			Assert.assertEquals(0, p, 0);
		}
	}

	private static CountingProbDist<Object> given(Object[][] examples, String c, int i) {
		List<Object> values = new ArrayList<>();
		for (Object[] e : examples)
			if (e[3].equals(c))
				values.add(e[i]);
		return new CountingProbDist<>(values);
	}

	private static final String[][] STOP = { { "g", "r", "w" }, { "g", "r", "w" }, { "g", "r", "w" },
			{ "r", "g", "w" }, { "r", "g", "w" }, { "r", "g", "w" }, { "r", "r", "b" } };

	/** The frequency of the event among the days where the condition holds. */
	private static double frequency(java.util.function.Predicate<String[]> event,
			java.util.function.Predicate<String[]> given) {
		int chosen = 0, hits = 0;
		for (String[] d : STOP)
			if (given.test(d)) {
				chosen++;
				if (event.test(d))
					hits++;
			}
		return hits / (double) chosen;
	}

	// 4e20-Learning-Probabilistic-Models/ex_4
	@Test
	public void testCh4e20Ex04() {
		// 4e/20/STOP
		double pw = frequency(d -> d[2].equals("w"), d -> true);
		Map<String, Double> s1 = new HashMap<>(), s2 = new HashMap<>();
		for (String w : new String[] { "w", "b" }) {
			s1.put(w, frequency(d -> d[0].equals("r"), d -> d[2].equals(w)));
			s2.put(w, frequency(d -> d[1].equals("r"), d -> d[2].equals(w)));
		}
		// (a) the counts are those of the naive Bayes learner
		DataSet ds = dataSet(Arrays.asList(STOP),
				Arrays.asList(new String[] { "g", "r" }, new String[] { "g", "r" }, new String[] { "w", "b" }));
		NaiveBayesLearner h = new NaiveBayesLearner(0);
		h.train(ds);
		Assert.assertEquals("w", h.predict(example(new String[] { "g", "r", "w" }, ds.specification)));
		// (b) the posterior of the naive Bayes net, by enumeration, is Bayes' rule on the counts
		Net net = new Net().add("W", "", pw).add("S1", "W", s1.get("w"), s1.get("b")).add("S2", "W", s2.get("w"),
				s2.get("b"));
		double broken = 1 - net.enumeration("W", event("S1", T, "S2", T));
		double bayes = (1 - pw) * s1.get("b") * s2.get("b")
				/ ((1 - pw) * s1.get("b") * s2.get("b") + pw * s1.get("w") * s2.get("w"));
		Assert.assertTrue(close(broken, bayes));
		// (c) the full model gives the frequency among the days with both lights red, which
		// differs from the naive Bayes posterior: the lights are not independent given W
		double full = frequency(d -> d[2].equals("b"), d -> d[0].equals("r") && d[1].equals("r"));
		Assert.assertFalse(close(full, broken));
	}

	// 4e20-Learning-Probabilistic-Models/ex_6
	@Test
	public void testCh4e20Ex06() {
		// 4e/20/BOWS
		Map<String, Double> spam = new HashMap<>(), ham = new HashMap<>();
		String[] vocabulary = { "note", "to", "self", "become", "perfect" };
		double[] ps = { 1 / 6.0, 1 / 8.0, 1 / 4.0, 1 / 4.0, 1 / 8.0 }, ph = { 1 / 8.0, 1 / 3.0, 1 / 4.0,
				1 / 12.0, 1 / 12.0 };
		for (int i = 0; i < vocabulary.length; i++) {
			spam.put(vocabulary[i], ps[i]);
			ham.put(vocabulary[i], ph[i]);
		}
		List<String> email = Arrays.asList("perfect", "note");
		// (a) the threshold, by bisection, is where the two scores are equal
		double low = 0, high = 1;
		for (int k = 0; k < 60; k++) {
			double middle = (low + high) / 2, s = middle, h = 1 - middle;
			for (String w : email) {
				s *= spam.get(w);
				h *= ham.get(w);
			}
			if (s > h)
				high = middle;
			else
				low = middle;
		}
		Assert.assertTrue(close(high * spam.get("perfect") * spam.get("note"),
				(1 - high) * ham.get("perfect") * ham.get("note"), 1e-12));
		// (b) the word estimates of CountingProbDist are the word frequencies in each class
		String[][] training = { { "dear sir i write to you in hope of recovering my gold watch", "spam" },
				{ "hey lunch at 12", "ham" }, { "fine watch it tomorrow night", "ham" } };
		Map<String, CountingProbDist<String>> words = new HashMap<>();
		for (String c : new String[] { "spam", "ham" }) {
			List<String> tokens = new ArrayList<>();
			for (String[] t : training)
				if (t[1].equals(c))
					tokens.addAll(Arrays.asList(t[0].split(" ")));
			CountingProbDist<String> dist = new CountingProbDist<>(tokens);
			words.put(c, dist);
			for (String w : new HashSet<>(tokens))
				Assert.assertTrue(close(dist.probability(w), Collections.frequency(tokens, w) / (double) tokens.size()));
		}
		Assert.assertEquals(0, words.get("ham").probability("gauntlet"), 0);
		List<String> labels = new ArrayList<>();
		for (String[] t : training)
			labels.add(t[1]);
		CountingProbDist<String> classes = new CountingProbDist<>(labels);
		Assert.assertTrue(close(classes.probability("ham") + classes.probability("spam"), 1));
	}

	private static Net hierarchical(double p1, double p2, double q0, double q1, double r) {
		return new Net().add("Z", "", r).add("Y1", "Z", q1, q0).add("Y2", "Z", q1, q0).add("X11", "Y1", p1, 1 - p1)
				.add("X21", "Y1", p2, 1 - p2).add("X12", "Y2", p1, 1 - p1).add("X22", "Y2", p2, 1 - p2);
	}

	// 4e20-Learning-Probabilistic-Models/ex_8
	@Test
	public void testCh4e20Ex08() {
		// 4e/20/HNBM
		Map<String, int[]> rows = new LinkedHashMap<>();
		rows.put("X11", new int[] { 0, 1, 1, 0, 1, 0, 1, 1, 1, 0 });
		rows.put("X21", new int[] { 0, 0, 0, 1, 1, 1, 0, 1, 0, 0 });
		rows.put("X12", new int[] { 0, 0, 0, 0, 0, 0, 1, 0, 0, 0 });
		rows.put("X22", new int[] { 0, 0, 0, 0, 0, 1, 0, 0, 0, 0 });
		rows.put("Y1", new int[] { 0, 0, 0, 0, 1, 1, 1, 1, 1, 0 });
		rows.put("Y2", new int[] { 0, 0, 0, 1, 1, 1, 1, 1, 0, 0 });
		rows.put("Z", new int[] { 0, 0, 0, 0, 1, 1, 1, 1, 0, 0 });
		List<Map<String, Integer>> samples = new ArrayList<>();
		for (int k = 0; k < 10; k++) {
			Map<String, Integer> s = new LinkedHashMap<>();
			for (Map.Entry<String, int[]> r : rows.entrySet())
				s.put(r.getKey(), r.getValue()[k]);
			samples.add(s);
		}
		// (a) the counts maximize the likelihood: no move on a grid around them does better
		int n = samples.size(), z1 = 0, a1 = 0, a2 = 0, y0 = 0, y1 = 0;
		for (Map<String, Integer> s : samples) {
			a1 += (s.get("X11").equals(s.get("Y1")) ? 1 : 0) + (s.get("X12").equals(s.get("Y2")) ? 1 : 0);
			a2 += (s.get("X21").equals(s.get("Y1")) ? 1 : 0) + (s.get("X22").equals(s.get("Y2")) ? 1 : 0);
			if (s.get("Z") == 1) {
				z1++;
				y1 += s.get("Y1") + s.get("Y2");
			} else
				y0 += s.get("Y1") + s.get("Y2");
		}
		double[] best = { a1 / (2.0 * n), a2 / (2.0 * n), y0 / (2.0 * (n - z1)), y1 / (2.0 * z1), z1 / (double) n };
		double top = likelihood(samples, best);
		for (int i = 0; i < 5; i++)
			for (double step : new double[] { -0.02, 0.02 }) {
				double[] moved = best.clone();
				moved[i] = Math.min(Math.max(moved[i] + step, 1e-6), 1 - 1e-6);
				Assert.assertTrue(likelihood(samples, moved) <= top + 1e-9);
			}
		// (b) the posterior of Y2 depends on p1 and p2 through the evidence on X^2
		Set<Double> posteriors = new TreeSet<>();
		for (double[] ab : new double[][] { { 0.6, 0.8 }, { 0.6, 0.9 }, { 0.7, 0.7 } })
			posteriors.add(Math.round(hierarchical(ab[0], ab[1], 0.3, 0.9, 0.4)
					.enumeration("Y2", event("X12", T, "X22", T, "Y1", T)) * 1e9) / 1e9);
		Assert.assertEquals(3, posteriors.size());
	}

	private static double likelihood(List<Map<String, Integer>> samples, double[] params) {
		Net net = hierarchical(params[0], params[1], params[2], params[3], params[4]);
		double total = 0;
		for (Map<String, Integer> s : samples) {
			Map<String, Boolean> e = new HashMap<>();
			s.forEach((k, v) -> e.put(k, v == 1));
			for (String v : s.keySet())
				total += Math.log(Math.max(net.p(v, e.get(v), e), 1e-300));
		}
		return total;
	}

	/** The class of largest joint probability under the naive Bayes model of the question. */
	private static int classify(double lam, double p, int x1, int x2) {
		double[] joint = new double[2];
		for (int y = 0; y < 2; y++)
			joint[y] = (y == 0 ? lam : 1 - lam) * (x1 == y ? p : 1 - p) * (x2 == y ? p : 1 - p);
		return joint[1] > joint[0] ? 1 : 0;
	}

	// 4e20-Learning-Probabilistic-Models/ex_11
	@Test
	public void testCh4e20Ex11() {
		// 4e/20/NBLP
		Random rng = new Random(11);
		for (int trial = 0; trial < 20; trial++) {
			// the counts n[x1][x2][y]
			int[][][] n = new int[2][2][2];
			int total = 0;
			for (int x1 = 0; x1 < 2; x1++)
				for (int x2 = 0; x2 < 2; x2++)
					for (int y = 0; y < 2; y++)
						total += n[x1][x2][y] = rng.nextInt(10);
			// the counting estimates of M2, where each feature has its own parameter
			int y0 = 0, m1 = 0, m2 = 0;
			for (int x1 = 0; x1 < 2; x1++)
				for (int x2 = 0; x2 < 2; x2++)
					for (int y = 0; y < 2; y++) {
						if (y == 0)
							y0 += n[x1][x2][y];
						if (x1 == y)
							m1 += n[x1][x2][y];
						if (x2 == y)
							m2 += n[x1][x2][y];
					}
			double lam = y0 / (double) total, p1 = m1 / (double) total, p2 = m2 / (double) total;
			if (!(0 < lam && lam < 1 && 0 < p1 && p1 < 1 && 0 < p2 && p2 < 1))
				continue;
			double top = logLikelihood(n, lam, p1, p2);
			for (int k = 1; k < 200; k++) {
				double q = k / 200.0;
				// they maximize the likelihood of M2, one parameter at a time
				Assert.assertTrue(logLikelihood(n, q, p1, p2) <= top + 1e-9);
				Assert.assertTrue(logLikelihood(n, lam, q, p2) <= top + 1e-9);
				Assert.assertTrue(logLikelihood(n, lam, p1, q) <= top + 1e-9);
				// (c) and its likelihood is at least that of M1, the case p1 = p2, at every p
				Assert.assertTrue(logLikelihood(n, lam, q, q) <= top + 1e-9);
			}
		}
		// (b) the class of largest joint probability is the sign of the log odds of naive Bayes
		double[][] parameters = { { 3 / 4.0, 5 / 8.0 }, { 3 / 5.0, 3 / 7.0 } };
		for (double[] lp : parameters)
			for (int x1 = 0; x1 < 2; x1++)
				for (int x2 = 0; x2 < 2; x2++)
					Assert.assertEquals(logOdds(lp[0], lp[1], x1, x2) >= 0 ? 0 : 1, classify(lp[0], lp[1], x1, x2));
	}

	/** log P(Y = 0 | x1, x2) - log P(Y = 1 | x1, x2). */
	private static double logOdds(double lam, double p, int x1, int x2) {
		double w = Math.log(p / (1 - p));
		return Math.log(lam / (1 - lam)) + (x1 == 0 ? w : -w) + (x2 == 0 ? w : -w);
	}

	private static double logLikelihood(int[][][] n, double lam, double p1, double p2) {
		double total = 0;
		for (int x1 = 0; x1 < 2; x1++)
			for (int x2 = 0; x2 < 2; x2++)
				for (int y = 0; y < 2; y++) {
					double py = y == 0 ? lam : 1 - lam;
					total += n[x1][x2][y] * (Math.log(py) + Math.log(x1 == y ? p1 : 1 - p1)
							+ Math.log(x2 == y ? p2 : 1 - p2));
				}
		return total;
	}
}

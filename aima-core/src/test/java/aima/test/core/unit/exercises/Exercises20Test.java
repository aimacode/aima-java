package aima.test.core.unit.exercises;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.DataSetSpecification;
import aima.core.learning.framework.Example;
import aima.core.learning.learners.NaiveBayesLearner;
import aima.core.learning.numeric.LinearRegression;
import aima.core.learning.unsupervised.NaiveBayesEM;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Tests for the exercises of chapter 20 (Learning Probabilistic Models).
 */
public class Exercises20Test {

	// 20-Learning-Probabilistic-Models/ex_6
	@Test
	public void testCh20Ex06() {
		Random r = new Random(6);
		List<double[]> xs = new ArrayList<>();
		List<Double> ys = new ArrayList<>();
		for (int j = 0; j < 200; j++) {
			double x1 = r.nextDouble() * 2 - 1, x2 = r.nextDouble() * 2 - 1;
			xs.add(new double[] { x1, x2 });
			ys.add(0.5 + 2 * x1 - 3 * x2 + 0.1 * r.nextGaussian());
		}
		LinearRegression lr = new LinearRegression(0.5, 5000, new Random(0));
		lr.train(xs, ys);
		double[] w = normalEquations(xs, ys);
		double[] learned = lr.getWeights();
		// the library puts the dummy input first or last: compare as predictions
		for (double[] x : new double[][] { { 0, 0 }, { 1, 0 }, { 0, 1 }, { -0.3, 0.7 } })
			Assert.assertEquals(w[0] + w[1] * x[0] + w[2] * x[1], lr.predict(x), 1e-4);
		Assert.assertEquals(3, learned.length);
		// as in the community answer: the closed forms of theta_1 and theta_2, here with one input
		List<double[]> line = new ArrayList<>();
		List<Double> ts = new ArrayList<>();
		double sx = 0, sy = 0, sxy = 0, sxx = 0;
		for (int j = 0; j < 60; j++) {
			double x = r.nextDouble(), t = 2 + 3 * x + 0.1 * r.nextGaussian();
			line.add(new double[] { x });
			ts.add(t);
			sx += x;
			sy += t;
			sxy += x * t;
			sxx += x * x;
		}
		double theta1 = (60 * sxy - sx * sy) / (60 * sxx - sx * sx), theta0 = (sy - theta1 * sx) / 60;
		LinearRegression simple = new LinearRegression(0.5, 5000, new Random(0));
		simple.train(line, ts);
		for (double x : new double[] { 0, 0.5, 1 })
			Assert.assertEquals(theta0 + theta1 * x, simple.predict(new double[] { x }), 1e-4);
	}

	/** Least squares with the intercept first, by solving the 3 x 3 normal equations. */
	private static double[] normalEquations(List<double[]> xs, List<Double> ys) {
		double[][] a = new double[3][4];
		for (int j = 0; j < xs.size(); j++) {
			double[] x = { 1, xs.get(j)[0], xs.get(j)[1] };
			for (int p = 0; p < 3; p++) {
				for (int q = 0; q < 3; q++)
					a[p][q] += x[p] * x[q];
				a[p][3] += x[p] * ys.get(j);
			}
		}
		for (int c = 0; c < 3; c++) {
			int pivot = c;
			for (int row = c + 1; row < 3; row++)
				if (Math.abs(a[row][c]) > Math.abs(a[pivot][c]))
					pivot = row;
			double[] t = a[c];
			a[c] = a[pivot];
			a[pivot] = t;
			for (int row = 0; row < 3; row++)
				if (row != c) {
					double f = a[row][c] / a[c][c];
					for (int k = c; k < 4; k++)
						a[row][k] -= f * a[c][k];
				}
		}
		return new double[] { a[0][3] / a[0][0], a[1][3] / a[1][1], a[2][3] / a[2][2] };
	}

	// 20-Learning-Probabilistic-Models/ex_10
	@Test
	public void testCh20Ex10() {
		DataSetSpecification spec = new DataSetSpecification();
		spec.defineStringAttribute("x1", new String[] { "0", "1" });
		spec.defineStringAttribute("x2", new String[] { "0", "1" });
		spec.defineStringAttribute("y", new String[] { "0", "1" });
		spec.setTarget("y");
		DataSet ds = new DataSet(spec);
		for (String row : new String[] { "0,0,0", "0,1,1", "1,0,1", "1,1,0" })
			ds.add(DataSetFactory.exampleFromString(row, spec, ","));
		NaiveBayesLearner nb = new NaiveBayesLearner();
		nb.train(ds);
		for (Example e : ds) {
			double yes = nb.classProbability("1", e), no = nb.classProbability("0", e);
			// every conditional count is 1 of 2, so both classes score alike
			Assert.assertEquals(0.5, yes / (yes + no), 1e-12);
			// as in the community answer: the learner breaks the tie with the first class, 0
			Assert.assertEquals("0", nb.predict(e));
		}
		// as in the community answer: pi = alpha_i = beta_i = 1/2, by the maximum-likelihood counts
		int[][] rows = { { 0, 0, 0 }, { 0, 1, 1 }, { 1, 0, 1 }, { 1, 1, 0 } };
		for (int i = 0; i < 2; i++) {
			double positive = 0, negative = 0;
			for (int[] row : rows)
				if (row[2] == 1)
					positive += row[i];
				else
					negative += row[i];
			Assert.assertEquals(0.5, positive / 2, 0);
			Assert.assertEquals(0.5, negative / 2, 0);
		}
	}

	/** Log-likelihood of the data under a naive Bayes mixture. */
	private static double logLikelihood(NaiveBayesEM em, List<boolean[]> data) {
		double ll = 0;
		double[] w = em.getWeights();
		double[][] theta = em.getProbabilities();
		for (boolean[] x : data) {
			double p = 0;
			for (int i = 0; i < w.length; i++) {
				double q = w[i];
				for (int f = 0; f < x.length; f++)
					q *= x[f] ? theta[i][f] : 1 - theta[i][f];
				p += q;
			}
			ll += Math.log(p);
		}
		return ll;
	}

	// 20-Learning-Probabilistic-Models/ex_11
	@Test
	public void testCh20Ex11() {
		// candies (flavor cherry, wrapper red, hole) drawn from two bags
		Random r = new Random(11);
		List<boolean[]> data = new ArrayList<>();
		for (int j = 0; j < 500; j++) {
			boolean bag1 = r.nextDouble() < 0.6;
			double[] p = bag1 ? new double[] { 0.8, 0.8, 0.8 } : new double[] { 0.3, 0.3, 0.3 };
			data.add(new boolean[] { r.nextDouble() < p[0], r.nextDouble() < p[1], r.nextDouble() < p[2] });
		}
		double previous = Double.NEGATIVE_INFINITY;
		for (int iterations = 1; iterations <= 12; iterations++) {
			// the same seed gives the same start, so this follows one run of EM
			NaiveBayesEM em = new NaiveBayesEM(2, 0, iterations, new Random(5));
			em.fit(data);
			double ll = logLikelihood(em, data);
			Assert.assertTrue(ll >= previous - 1e-9);
			previous = ll;
			double sum = 0;
			for (double w : em.getWeights())
				sum += w;
			Assert.assertEquals(1.0, sum, 1e-9);
		}
		// as in the community answer, on the 1000 candies of the exercise (cherry, red, holes)
		int[][] counts = { { 1, 1, 1, 273 }, { 1, 1, 0, 93 }, { 1, 0, 1, 104 }, { 1, 0, 0, 90 }, { 0, 1, 1, 79 },
				{ 0, 1, 0, 100 }, { 0, 0, 1, 94 }, { 0, 0, 0, 167 } };
		List<boolean[]> candies = new ArrayList<>();
		for (int[] c : counts)
			for (int k = 0; k < c[3]; k++)
				candies.add(new boolean[] { c[0] == 1, c[1] == 1, c[2] == 1 });
		// c. the bags stay identical, the prior stays where it started, log likelihood -2063.16
		NaiveBayesEM em = new NaiveBayesEM(2, 1e-4, 20, new Random(0));
		em.fit(candies, new double[] { 0.6, 0.4 }, new double[][] { { 0.3, 0.3, 0.3 }, { 0.3, 0.3, 0.3 } });
		Assert.assertArrayEquals(new double[] { 0.6, 0.4 }, em.getWeights(), 1e-9);
		for (double[] row : em.getProbabilities())
			Assert.assertArrayEquals(new double[] { 0.56, 0.545, 0.55 }, row, 1e-9);
		Assert.assertEquals(-2063.16, logLikelihood(em, candies), 0.01);
		// b. the first iteration from the starting point of Equation (20.10), as in the chapter
		double[][] start = { { 0.6, 0.6, 0.6 }, { 0.4, 0.4, 0.4 } };
		em = new NaiveBayesEM(2, 0, 1, new Random(0));
		em.fit(candies, new double[] { 0.6, 0.4 }, start);
		Assert.assertEquals(0.6124, em.getWeights()[0], 1e-4);
		Assert.assertArrayEquals(new double[] { 0.6684, 0.6483, 0.6558 }, em.getProbabilities()[0], 1e-4);
		Assert.assertArrayEquals(new double[] { 0.3887, 0.3817, 0.3827 }, em.getProbabilities()[1], 1e-4);
		java.util.TreeSet<Double> responsibilities = new java.util.TreeSet<>();
		for (double[] row : em.getResponsibilities())
			responsibilities.add(Math.round(row[0] * 10000) / 10000.0);
		Assert.assertEquals(java.util.Arrays.asList(0.3077, 0.5, 0.6923, 0.8351), new ArrayList<>(responsibilities));
		em = new NaiveBayesEM(2, 0, 1000, new Random(0));
		em.fit(candies, new double[] { 0.6, 0.4 }, start);
		Assert.assertEquals(-1979.36, logLikelihood(em, candies), 0.01);
		// a. with flavor and wrapper only, different starts reach different parameters with the log
		// likelihood of the empirical distribution, -1344.5451
		List<boolean[]> two = new ArrayList<>();
		for (boolean[] c : candies)
			two.add(new boolean[] { c[0], c[1] });
		double empirical = 0;
		for (int cell = 0; cell < 4; cell++) {
			double n = 0;
			for (int[] c : counts)
				if (c[0] == (cell >> 1) && c[1] == (cell & 1))
					n += c[3];
			empirical += n * Math.log(n / 1000);
		}
		Assert.assertEquals(-1344.5451, empirical, 1e-4);
		double[][][] reached = new double[2][][];
		for (int s = 0; s < 2; s++) {
			em = new NaiveBayesEM(2, 1e-12, 5000, new Random(1 + 2 * s));
			em.fit(two);
			Assert.assertEquals(empirical, logLikelihood(em, two), 1e-6);
			reached[s] = em.getProbabilities();
		}
		double gap = 0;
		for (int i = 0; i < 2; i++)
			for (int f = 0; f < 2; f++)
				gap = Math.max(gap, Math.abs(reached[0][i][f] - reached[1][i][f]));
		Assert.assertTrue(gap > 0.01);
	}

	// ---- parity with the other ports ----

	private static final double[] LIMES = { 0, 0.25, 0.5, 0.75, 1 }, PRIORS = { 0.1, 0.2, 0.4, 0.2, 0.1 };

	/** The posterior of the candy hypotheses after the data (true for lime). */
	private static double[] candyPosterior(List<Boolean> data) {
		double[] post = PRIORS.clone();
		for (boolean lime : data) {
			double sum = 0;
			for (int i = 0; i < post.length; i++) {
				post[i] *= lime ? LIMES[i] : 1 - LIMES[i];
				sum += post[i];
			}
			for (int i = 0; i < post.length; i++)
				post[i] /= sum;
		}
		return post;
	}

	private static double nextLime(double[] post) {
		double p = 0;
		for (int i = 0; i < post.length; i++)
			p += post[i] * LIMES[i];
		return p;
	}

	private static List<Boolean> candies(Random r, double lime) {
		List<Boolean> data = new ArrayList<>();
		for (int k = 0; k < 100; k++)
			data.add(r.nextDouble() < lime);
		return data;
	}

	// 20-Learning-Probabilistic-Models/ex_1
	@Test
	public void testCh20Ex01() {
		Random r = new Random(201);
		for (int i = 0; i < LIMES.length; i++) {
			double[] post = candyPosterior(candies(r, LIMES[i]));
			Assert.assertTrue(post[i] > 0.9);
			Assert.assertEquals(1, java.util.Arrays.stream(post).sum(), 1e-9);
			Assert.assertEquals(LIMES[i], nextLime(post), 0.05);
		}
		// as in the community answer: the all-cherry data of h1 give deterministic curves
		double[][] table = { { 1, 0.2, 0.3, 0.4, 0.1, 0.0, 0.35 }, { 2, 0.3077, 0.3462, 0.3077, 0.0385, 0.0, 0.2692 },
				{ 3, 0.4211, 0.3553, 0.2105, 0.0132, 0.0, 0.2039 }, { 5, 0.6244, 0.2963, 0.0780, 0.0012, 0.0, 0.1140 },
				{ 10, 0.8956, 0.1009, 0.0035, 0.0, 0.0, 0.0270 }, { 20, 0.9937, 0.0063, 0.0, 0.0, 0.0, 0.0016 } };
		for (double[] row : table) {
			int n = (int) row[0];
			double[] post = candyPosterior(java.util.Collections.nCopies(n, false));
			Assert.assertArrayEquals(java.util.Arrays.copyOfRange(row, 1, 6), post, 1e-4);
			Assert.assertEquals(row[6], nextLime(post), 1e-4);
			Assert.assertEquals(0.1 / (0.1 + 0.2 * Math.pow(0.75, n) + 0.4 * Math.pow(0.5, n) + 0.2 * Math.pow(0.25, n)),
					post[0], 1e-12);
		}
	}

	private static int argmax(double[] v) {
		int best = 0;
		for (int i = 1; i < v.length; i++)
			if (v[i] > v[best])
				best = i;
		return best;
	}

	// 20-Learning-Probabilistic-Models/ex_2
	@Test
	public void testCh20Ex02() {
		Random r = new Random(202);
		for (int i = 0; i < LIMES.length; i++) {
			List<Boolean> data = candies(r, LIMES[i]);
			double[] post = candyPosterior(data);
			int map = argmax(post);
			long nl = data.stream().filter(b -> b).count();
			double[] logLikelihood = new double[LIMES.length];
			for (int h = 0; h < LIMES.length; h++)
				logLikelihood[h] = (nl > 0 ? nl * Math.log(LIMES[h]) : 0)
						+ (data.size() - nl > 0 ? (data.size() - nl) * Math.log(1 - LIMES[h]) : 0);
			int ml = argmax(logLikelihood);
			Assert.assertEquals(i, map);
			Assert.assertEquals(i, ml);
			Assert.assertEquals(nextLime(post), LIMES[map], 0.05);
			Assert.assertEquals(nextLime(post), LIMES[ml], 0.05);
		}
		// as in the community answer: on the all-cherry data h_ML = h1 from the first candy, while h_MAP is
		// h3, h2 and then h1, predicting lime with probability 0.5, 0.25, 0, 0
		int[] map = new int[4], ml = new int[4];
		for (int n = 1; n <= 4; n++) {
			map[n - 1] = argmax(candyPosterior(java.util.Collections.nCopies(n, false)));
			double[] likelihood = new double[LIMES.length];
			for (int h = 0; h < LIMES.length; h++)
				likelihood[h] = Math.pow(1 - LIMES[h], n);
			ml[n - 1] = argmax(likelihood);
		}
		Assert.assertArrayEquals(new int[] { 2, 1, 0, 0 }, map);
		Assert.assertArrayEquals(new double[] { 0.5, 0.25, 0, 0 },
				java.util.Arrays.stream(map).mapToDouble(h -> LIMES[h]).toArray(), 0);
		Assert.assertArrayEquals(new int[] { 0, 0, 0, 0 }, ml);
	}

	private static double errorRate(aima.core.learning.framework.Learner learner, DataSet ds) {
		int[] result = learner.test(ds);
		return (double) result[1] / (result[0] + result[1]);
	}

	// 20-Learning-Probabilistic-Models/ex_5
	@Test
	public void testCh20Ex05() throws Exception {
		DataSet restaurant = DataSetFactory.getRestaurantDataSet();
		NaiveBayesLearner single = new NaiveBayesLearner();
		single.train(restaurant);
		Random r = new Random(205);
		List<aima.core.learning.framework.Learner> ensemble = new ArrayList<>();
		for (int k = 0; k < 5; k++)
			ensemble.add(new aima.core.learning.learners.ReplicatedWeightedLearner(new NaiveBayesLearner(), r));
		aima.core.learning.learners.AdaBoostLearner boosted = new aima.core.learning.learners.AdaBoostLearner(ensemble,
				restaurant);
		boosted.train(restaurant);
		Assert.assertTrue(errorRate(single, restaurant) < 0.5);
		Assert.assertTrue(errorRate(boosted, restaurant) < 0.5);
		Assert.assertTrue(errorRate(boosted, restaurant) <= errorRate(single, restaurant));
		// as in the community answer: plain naive Bayes with the maximum-likelihood estimates gets 10 of 12
		// (it misses x4 and x12), and 7 of 12 in leave-one-out, 4 of them ties at probability 0 that go to Yes,
		// the first class; with K = 5 boosting fits all 12 training examples
		NaiveBayesLearner counting = new NaiveBayesLearner(0);
		counting.train(restaurant);
		List<Integer> missed = new ArrayList<>();
		for (int i = 0; i < restaurant.size(); i++)
			if (!counting.predict(restaurant.getExample(i)).equals(restaurant.getExample(i).targetValue()))
				missed.add(i + 1);
		Assert.assertEquals(java.util.Arrays.asList(4, 12), missed);
		Assert.assertEquals(2.0 / 12, errorRate(counting, restaurant), 1e-12);
		int heldOut = 0;
		List<Integer> ties = new ArrayList<>();
		for (int i = 0; i < restaurant.size(); i++) {
			DataSet rest = restaurant.emptyDataSet();
			for (int j = 0; j < restaurant.size(); j++)
				if (j != i)
					rest.add(restaurant.getExample(j));
			// some value of the example is never seen with either class among the other 11 examples
			Example e = restaurant.getExample(i);
			boolean tie = true;
			for (String c : restaurant.getPossibleAttributeValues(restaurant.getTargetAttributeName())) {
				boolean unseen = false;
				for (String a : restaurant.getNonTargetAttributes())
					unseen |= rest.examples.stream().noneMatch(o -> o.targetValue().equals(c)
							&& o.getAttributeValueAsString(a).equals(e.getAttributeValueAsString(a)));
				tie &= unseen;
			}
			if (tie)
				ties.add(i + 1);
			NaiveBayesLearner learner = new NaiveBayesLearner(0);
			learner.train(rest);
			heldOut += learner.predict(restaurant.getExample(i)).equals(restaurant.getExample(i).targetValue()) ? 1 : 0;
		}
		Assert.assertEquals(7, heldOut);
		Assert.assertEquals(java.util.Arrays.asList(1, 3, 5, 6), ties);
		Assert.assertEquals("Yes", restaurant.getPossibleAttributeValues(restaurant.getTargetAttributeName()).get(0));
		List<aima.core.learning.framework.Learner> counted = new ArrayList<>();
		for (int k = 0; k < 5; k++)
			counted.add(new aima.core.learning.learners.ReplicatedWeightedLearner(new NaiveBayesLearner(0), r));
		aima.core.learning.learners.AdaBoostLearner boostedCounting = new aima.core.learning.learners.AdaBoostLearner(
				counted, restaurant);
		boostedCounting.train(restaurant);
		Assert.assertEquals(0, errorRate(boostedCounting, restaurant), 0);
	}

	// 20-Learning-Probabilistic-Models/ex_3
	@Test
	public void testCh20Ex03() {
		// as in the community answer: sell the bag unopened up to 16 candies, otherwise unwrap until the
		// first lime
		for (int n : new int[] { 10, 16 })
			Assert.assertEquals(2.5 * n, bagValue(n), 1e-9);
		for (int n : new int[] { 17, 20, 40 })
			Assert.assertEquals(2.6 * n - 1.63, bagValue(n), 0.01);
		Assert.assertEquals(50.37, bagValue(20), 0.005);
	}

	/**
	 * The expected utility to Ann of the optimal stopping policy for a bag of n candies of exercise 20.3:
	 * a cherry is worth 2 to her and 1 to Bob, a lime 1 to her and 4 to Bob, who buys the rest of the bag
	 * at its expected value to him.
	 */
	private static double bagValue(int n) {
		java.util.Map<Long, Double> memo = new java.util.HashMap<>();
		return bagValue(n, 0, 0, memo);
	}

	private static double bagValue(int n, int cherries, int limes, java.util.Map<Long, Double> memo) {
		int left = n - cherries - limes;
		if (left == 0)
			return 0;
		long key = (long) cherries * 1000 + limes;
		Double known = memo.get(key);
		if (known != null)
			return known;
		double[] post = new double[LIMES.length];
		double z = 0;
		for (int h = 0; h < LIMES.length; h++) {
			post[h] = PRIORS[h] * Math.pow(LIMES[h], limes) * Math.pow(1 - LIMES[h], cherries);
			z += post[h];
		}
		double pLime = 0;
		for (int h = 0; h < LIMES.length; h++)
			pLime += post[h] / z * LIMES[h];
		double sell = left * (1 + 3 * pLime), unwrap = 0;
		if (pLime > 0)
			unwrap += pLime * (1 + bagValue(n, cherries, limes + 1, memo));
		if (pLime < 1)
			unwrap += (1 - pLime) * (2 + bagValue(n, cherries + 1, limes, memo));
		double value = Math.max(sell, unwrap);
		memo.put(key, value);
		return value;
	}

	/** The gamma function, by the Lanczos approximation (g = 7) and the reflection formula below 1/2. */
	private static double gamma(double x) {
		if (x < 0.5)
			return Math.PI / (Math.sin(Math.PI * x) * gamma(1 - x));
		double[] c = { 0.99999999999980993, 676.5203681218851, -1259.1392167224028, 771.32342877765313,
				-176.61502916214059, 12.507343278686905, -0.13857109526572012, 9.9843695780195716e-6,
				1.5056327351493116e-7 };
		x -= 1;
		double a = c[0], t = x + 7.5;
		for (int i = 1; i < 9; i++)
			a += c[i] / (x + i);
		return Math.sqrt(2 * Math.PI) * Math.pow(t, x + 0.5) * Math.exp(-t) * a;
	}

	/** The integral of the bounded function on [0, top] by Simpson's rule. */
	private static double simpson(java.util.function.DoubleUnaryOperator f, double top) {
		int n = 20000;
		double h = top / n, sum = f.applyAsDouble(0) + f.applyAsDouble(top);
		for (int i = 1; i < n; i++)
			sum += (i % 2 == 1 ? 4 : 2) * f.applyAsDouble(i * h);
		return sum * h / 3;
	}

	/**
	 * The integral of t^(p-1) (1-t)^(q-1) on [0, 1/2], with t = s^(1/p) when p < 1, which takes the
	 * singularity at 0 away.
	 */
	private static double halfBeta(double p, double q) {
		if (p < 1)
			return simpson(s -> Math.pow(1 - Math.pow(s, 1 / p), q - 1) / p, Math.pow(0.5, p));
		return simpson(t -> Math.pow(t, p - 1) * Math.pow(1 - t, q - 1), 0.5);
	}

	/** The integral of t^(p-1) (1-t)^(q-1) on [0, 1], as the halves on [0, 1/2] and, with 1 - t, on [1/2, 1]. */
	private static double betaIntegral(double p, double q) {
		return halfBeta(p, q) + halfBeta(q, p);
	}

	// 20-Learning-Probabilistic-Models/ex_8
	@Test
	public void testCh20Ex08() {
		for (double[] ab : new double[][] { { 1, 1 }, { 2, 3 }, { 0.5, 0.7 }, { 4.5, 2 }, { 7, 7 } }) {
			double a = ab[0], b = ab[1], beta = betaIntegral(a, b);
			// part (a)
			Assert.assertEquals(gamma(a) * gamma(b) / gamma(a + b), beta, 1e-6 * beta);
			// part (b)
			Assert.assertEquals(a / (a + b), betaIntegral(a + 1, b) / beta, 1e-6);
		}
		// part (c): the interior mode (a - 1) / (a + b - 2)
		for (double[] ab : new double[][] { { 2, 3 }, { 4.5, 2 }, { 7, 7 } }) {
			double a = ab[0], b = ab[1], best = 0, bestDensity = -1;
			for (int i = 0; i <= 100000; i++) {
				double t = 1e-6 + i * (1 - 2e-6) / 100000, density = Math.pow(t, a - 1) * Math.pow(1 - t, b - 1);
				if (density > bestDensity) {
					bestDensity = density;
					best = t;
				}
			}
			// as in the community answer
			Assert.assertEquals((a - 1) / (a + b - 2), best, 1e-4);
		}
		// part (d)
		double eps = 1e-3;
		// as in the community answer
		Assert.assertEquals(eps / 2, gamma(2 * eps) / Math.pow(gamma(eps), 2), 0.01 * eps / 2);
		// the posterior mean after one head
		Assert.assertTrue((1 + eps) / (1 + 2 * eps) > 0.99);
	}
}

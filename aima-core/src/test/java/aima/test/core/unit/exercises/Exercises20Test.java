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
	}
}

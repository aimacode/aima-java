package aima.test.core.unit.learning.unsupervised;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.unsupervised.GaussianMixtureEM;
import aima.core.learning.unsupervised.NaiveBayesEM;

/**
 * @author Donato Meoli
 */
public class ExpectationMaximizationTest {

	@Test
	public void testGaussianMixtureEMSeparatesTwoBlobs() {
		// as test_gaussian_mixture_em of aima-python: two 2-D Gaussian blobs
		// around (0, 0) and (10, 10)
		Random r = new Random(42);
		List<double[]> data = new ArrayList<>();
		for (int i = 0; i < 100; i++) {
			data.add(new double[] { r.nextGaussian(), r.nextGaussian() });
		}
		for (int i = 0; i < 100; i++) {
			data.add(new double[] { 10 + r.nextGaussian(), 10 + r.nextGaussian() });
		}
		GaussianMixtureEM em = new GaussianMixtureEM(2, new Random(7));
		em.fit(data);
		double[][] means = em.getMeans();
		Arrays.sort(means, Comparator.comparingDouble(m -> m[0]));
		Assert.assertEquals(0, means[0][0], 0.5);
		Assert.assertEquals(0, means[0][1], 0.5);
		Assert.assertEquals(10, means[1][0], 0.5);
		Assert.assertEquals(10, means[1][1], 0.5);
		double[] weights = em.getWeights();
		Assert.assertEquals(1, weights[0] + weights[1], 1e-9);
		for (double w : weights) {
			Assert.assertEquals(0.5, w, 0.1);
		}
		double[][] resp = em.getResponsibilities();
		Assert.assertNotEquals(label(resp[0]), label(resp[199]));
		for (int j = 0; j < 100; j++) {
			Assert.assertEquals(label(resp[0]), label(resp[j]));
			Assert.assertEquals(label(resp[199]), label(resp[100 + j]));
		}
		Assert.assertEquals(2, em.getCovariances()[0].getRowDimension());
		Assert.assertTrue(em.getLogLikelihood() < 0);
	}

	private static int label(double[] p) {
		return p[0] > p[1] ? 0 : 1;
	}

	@Test
	public void testNaiveBayesEMRecoversTheBagsOfCandy() {
		// as test_naive_bayes_em of aima-python: bag 1 has each of the three
		// features with probability 0.8, bag 2 with 0.3, and the bag is hidden
		Random r = new Random(42);
		List<boolean[]> candies = new ArrayList<>();
		for (double p : new double[] { 0.8, 0.3 }) {
			for (int i = 0; i < 1000; i++) {
				candies.add(new boolean[] { r.nextDouble() < p, r.nextDouble() < p, r.nextDouble() < p });
			}
		}
		NaiveBayesEM em = new NaiveBayesEM(2, new Random(7));
		em.fit(candies);
		double[][] components = em.getProbabilities();
		Arrays.sort(components, Comparator.comparingDouble(t -> Arrays.stream(t).sum()));
		for (double t : components[0]) {
			Assert.assertEquals(0.3, t, 0.1);
		}
		for (double t : components[1]) {
			Assert.assertEquals(0.8, t, 0.1);
		}
		double[] weights = em.getWeights();
		Assert.assertEquals(1, weights[0] + weights[1], 1e-9);
		for (double w : weights) {
			Assert.assertEquals(0.5, w, 0.1);
		}
		Assert.assertEquals(2000, em.getResponsibilities().length);
	}

	// edge cases

	@Test
	public void testOneComponent() {
		List<double[]> X = Arrays.asList(new double[] { 1, 2 }, new double[] { 3, 4 }, new double[] { 5, 0 });
		GaussianMixtureEM em = new GaussianMixtureEM(1, new Random(1));
		em.fit(X);
		Assert.assertEquals(1.0, em.getWeights()[0], 1e-9);
		Assert.assertEquals(3.0, em.getMeans()[0][0], 1e-9);
		Assert.assertEquals(2.0, em.getMeans()[0][1], 1e-9);
		NaiveBayesEM nb = new NaiveBayesEM(1, new Random(1));
		nb.fit(Arrays.asList(new boolean[] { true, false }, new boolean[] { true, true }));
		Assert.assertEquals(1.0, nb.getWeights()[0], 1e-9);
		Assert.assertEquals(1.0, nb.getProbabilities()[0][0], 1e-9);
		Assert.assertEquals(0.5, nb.getProbabilities()[0][1], 1e-9);
	}
	@Test
	public void testNoIterationsKeepTheInitialParameters() {
		// the uniform weights, the initial means (the first is a random
		// example) and the covariance of the whole data set
		List<double[]> X = Arrays.asList(new double[] { 0, 0 }, new double[] { 2, 0 }, new double[] { 0, 4 },
				new double[] { 2, 4 });
		GaussianMixtureEM em = new GaussianMixtureEM(2, 1e-4, 0, new Random(1));
		em.fit(X);
		Assert.assertArrayEquals(new double[] { 0.5, 0.5 }, em.getWeights(), 0);
		Assert.assertArrayEquals(X.get(new Random(1).nextInt(4)), em.getMeans()[0], 0);
		for (int i = 0; i < 2; i++) {
			Assert.assertEquals(4.0 / 3, em.getCovariances()[i].get(0, 0), 1e-12);
			Assert.assertEquals(16.0 / 3, em.getCovariances()[i].get(1, 1), 1e-12);
			Assert.assertEquals(0, em.getCovariances()[i].get(0, 1), 1e-12);
		}
		// the uniform weights and the random initial probabilities
		NaiveBayesEM nb = new NaiveBayesEM(2, 1e-4, 0, new Random(2));
		nb.fit(Arrays.asList(new boolean[] { true, false }, new boolean[] { false, true }));
		Assert.assertArrayEquals(new double[] { 0.5, 0.5 }, nb.getWeights(), 0);
		Random random = new Random(2);
		for (double[] theta : nb.getProbabilities())
			for (double p : theta)
				Assert.assertEquals(0.25 + 0.5 * random.nextDouble(), p, 0);
	}
}

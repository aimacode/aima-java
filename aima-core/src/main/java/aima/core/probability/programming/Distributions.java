package aima.core.probability.programming;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Chapter 15.<br>
 * <br>
 * The random choices of the generative programs of chapter 15, each drawn from
 * an explicit java.util.Random so that a run can be repeated.
 *
 * @author Donato Meoli
 */
public final class Distributions {

	private Distributions() {
	}

	/**
	 * @return a sample of the uniform distribution on [low, high).
	 */
	public static double uniformReal(double low, double high, Random rng) {
		return low + (high - low) * rng.nextDouble();
	}

	/**
	 * @return true with probability p.
	 */
	public static boolean bool(double p, Random rng) {
		return rng.nextDouble() < p;
	}

	/**
	 * @return a sample of the normal distribution with the given mean and
	 *         standard deviation.
	 */
	public static double normal(double mean, double stdDev, Random rng) {
		return mean + stdDev * rng.nextGaussian();
	}

	/**
	 * @return a sample of the Poisson distribution with mean lambda (by
	 *         counting the arrivals of a Poisson process in a unit of time,
	 *         which needs about lambda draws).
	 */
	public static int poisson(double lambda, Random rng) {
		if (lambda <= 0) {
			return 0;
		}
		int k = 0;
		double t = 0;
		while (true) {
			t += exponential(lambda, rng);
			if (t > 1.0) {
				return k;
			}
			k++;
		}
	}

	/**
	 * @return a sample of the exponential distribution with the given rate.
	 */
	public static double exponential(double rate, Random rng) {
		return -Math.log(1.0 - rng.nextDouble()) / rate;
	}

	/**
	 * @return a sample of the Laplace distribution with location mu and scale
	 *         b.
	 */
	public static double laplace(double mu, double b, Random rng) {
		double u = rng.nextDouble() - 0.5;
		return mu - b * Math.signum(u) * Math.log(1.0 - 2.0 * Math.abs(u));
	}

	/**
	 * The order-of-magnitude distribution OM(a, b) of Section 15.2: a discrete
	 * log-normal whose values are about 10<sup>a</sup>, give or take b orders
	 * of magnitude.
	 */
	public static int om(double a, double b, Random rng) {
		return (int) Math.round(Math.pow(10, normal(a, b, rng)));
	}

	/**
	 * @return an element of the list chosen uniformly.
	 */
	public static <T> T uniformChoice(List<T> values, Random rng) {
		return values.get(rng.nextInt(values.size()));
	}

	/**
	 * @return a value drawn from the categorical distribution, whose keys are
	 *         visited in their natural order so that the draw does not depend
	 *         on the order of the map.
	 * @throws IllegalArgumentException
	 *             if the distribution has no value to draw.
	 */
	public static <T extends Comparable<? super T>> T categorical(Map<T, Double> probs, Random rng) {
		if (probs.isEmpty()) {
			throw new IllegalArgumentException("A categorical distribution needs at least one value.");
		}
		List<T> keys = new ArrayList<>(probs.keySet());
		Collections.sort(keys);
		double total = 0;
		for (T k : keys) {
			total += probs.get(k);
		}
		double choice = rng.nextDouble() * total;
		double cumulative = 0;
		for (T k : keys) {
			cumulative += probs.get(k);
			if (choice < cumulative) {
				return k;
			}
		}
		return keys.get(keys.size() - 1);
	}

	/**
	 * @return a sample of the multivariate normal distribution with the given
	 *         mean and covariance matrix (by the Cholesky factorization of the
	 *         covariance).
	 */
	public static double[] multivariateNormal(double[] mean, double[][] covariance, Random rng) {
		int n = mean.length;
		double[][] L = new double[n][n];
		for (int i = 0; i < n; i++) {
			for (int j = 0; j <= i; j++) {
				double sum = covariance[i][j];
				for (int k = 0; k < j; k++) {
					sum -= L[i][k] * L[j][k];
				}
				if (i == j) {
					L[i][i] = Math.sqrt(Math.max(sum, 0.0));
				} else {
					L[i][j] = L[j][j] > 0 ? sum / L[j][j] : 0.0;
				}
			}
		}
		double[] z = new double[n];
		for (int i = 0; i < n; i++) {
			z[i] = rng.nextGaussian();
		}
		double[] x = new double[n];
		for (int i = 0; i < n; i++) {
			x[i] = mean[i];
			for (int k = 0; k <= i; k++) {
				x[i] += L[i][k] * z[k];
			}
		}
		return x;
	}

	/**
	 * @return the product of the matrix and the vector.
	 */
	public static double[] times(double[][] m, double[] v) {
		double[] r = new double[m.length];
		for (int i = 0; i < r.length; i++) {
			for (int j = 0; j < v.length; j++) {
				r[i] += m[i][j] * v[j];
			}
		}
		return r;
	}
}

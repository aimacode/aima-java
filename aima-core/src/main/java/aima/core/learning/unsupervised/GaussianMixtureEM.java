package aima.core.learning.unsupervised;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import aima.core.util.math.Matrix;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 20.3.1 (3rd
 * Edition: Section 20.3.1).<br>
 * <br>
 * Unsupervised clustering with the expectation-maximization algorithm, fitting
 * a mixture of k Gaussians to a set of points. Each iteration computes, in the
 * E-step, the responsibilities p<sub>ij</sub> = P(C = i | x<sub>j</sub>)
 * &prop; P(x<sub>j</sub> | C = i) P(C = i), and in the M-step the weight, mean
 * and covariance of each component as the statistics of the data weighted by
 * them; it stops when the log likelihood of the data improves by less than
 * epsilon. The components start with equal weights, the covariance of the
 * whole data and the means at k data points chosen far apart (the first at
 * random, each next one the point farthest from those chosen); a small
 * multiple of the identity is added to the covariances to avoid the degenerate
 * maximum of zero variance.
 *
 * @author Donato Meoli
 */
public class GaussianMixtureEM {

	private final int k;
	private final double epsilon;
	private final int maxIterations;
	private final Random random;

	private double[] weights;
	private double[][] means;
	private Matrix[] covariances;
	private double[][] responsibilities;
	private double logLikelihood;

	public GaussianMixtureEM(int k, Random random) {
		this(k, 1e-4, 100, random);
	}

	public GaussianMixtureEM(int k, double epsilon, int maxIterations, Random random) {
		this.k = k;
		this.epsilon = epsilon;
		this.maxIterations = maxIterations;
		this.random = random;
	}

	public void fit(List<double[]> X) {
		int n = X.size();
		int d = X.get(0).length;
		weights = new double[k];
		Arrays.fill(weights, 1.0 / k);
		means = initialMeans(X);
		double[] ones = new double[n];
		Arrays.fill(ones, 1.0);
		Matrix all = covariance(X, ones, mean(X), n - 1);
		covariances = new Matrix[k];
		for (int i = 0; i < k; i++) {
			covariances[i] = all.copy();
		}
		responsibilities = new double[n][k];
		double previous = Double.NEGATIVE_INFINITY;
		for (int iteration = 0; iteration < maxIterations; iteration++) {
			// E-step: p_ij = alpha P(x_j | C = i) P(C = i)
			logLikelihood = 0;
			for (int j = 0; j < n; j++) {
				double sum = 0;
				for (int i = 0; i < k; i++) {
					responsibilities[j][i] = weights[i] * density(X.get(j), means[i], covariances[i]);
					sum += responsibilities[j][i];
				}
				for (int i = 0; i < k; i++) {
					responsibilities[j][i] /= sum;
				}
				logLikelihood += Math.log(sum);
			}
			// M-step: each component refitted to the weighted data
			for (int i = 0; i < k; i++) {
				double[] r = new double[n];
				double count = 0;
				for (int j = 0; j < n; j++) {
					r[j] = responsibilities[j][i];
					count += r[j];
				}
				weights[i] = count / n;
				double[] m = new double[d];
				for (int j = 0; j < n; j++) {
					for (int f = 0; f < d; f++) {
						m[f] += r[j] * X.get(j)[f];
					}
				}
				for (int f = 0; f < d; f++) {
					m[f] /= count;
				}
				means[i] = m;
				covariances[i] = covariance(X, r, m, count).plus(Matrix.identity(d, d).times(1e-6));
			}
			if (Math.abs(logLikelihood - previous) < epsilon) {
				break;
			}
			previous = logLikelihood;
		}
	}

	public double[] getWeights() {
		return weights.clone();
	}

	public double[][] getMeans() {
		double[][] copy = new double[k][];
		for (int i = 0; i < k; i++) {
			copy[i] = means[i].clone();
		}
		return copy;
	}

	public Matrix[] getCovariances() {
		Matrix[] copy = new Matrix[k];
		for (int i = 0; i < k; i++) {
			copy[i] = covariances[i].copy();
		}
		return copy;
	}

	/**
	 * @return for each point, P(C = i | x) for each component i.
	 */
	public double[][] getResponsibilities() {
		double[][] copy = new double[responsibilities.length][];
		for (int j = 0; j < copy.length; j++) {
			copy[j] = responsibilities[j].clone();
		}
		return copy;
	}

	/**
	 * @return the log likelihood of the data at the last E-step.
	 */
	public double getLogLikelihood() {
		return logLikelihood;
	}

	/**
	 * @return the density of N(mean, cov) at x.
	 */
	public static double density(double[] x, double[] mean, Matrix cov) {
		int d = x.length;
		double[] diff = new double[d];
		for (int f = 0; f < d; f++) {
			diff[f] = x[f] - mean[f];
		}
		Matrix column = new Matrix(diff, d);
		double q = column.transpose().times(cov.inverse()).times(column).get(0, 0);
		return Math.exp(-0.5 * q) / Math.sqrt(Math.pow(2 * Math.PI, d) * cov.det());
	}

	private double[][] initialMeans(List<double[]> X) {
		List<double[]> chosen = new ArrayList<>();
		chosen.add(X.get(random.nextInt(X.size())));
		while (chosen.size() < k) {
			double[] farthest = null;
			double farthestDistance = Double.NEGATIVE_INFINITY;
			for (double[] x : X) {
				double nearest = Double.POSITIVE_INFINITY;
				for (double[] c : chosen) {
					nearest = Math.min(nearest, squaredDistance(x, c));
				}
				if (nearest > farthestDistance) {
					farthest = x;
					farthestDistance = nearest;
				}
			}
			chosen.add(farthest);
		}
		double[][] initial = new double[k][];
		for (int i = 0; i < k; i++) {
			initial[i] = chosen.get(i).clone();
		}
		return initial;
	}

	private static double squaredDistance(double[] a, double[] b) {
		double s = 0;
		for (int i = 0; i < a.length; i++) {
			s += (a[i] - b[i]) * (a[i] - b[i]);
		}
		return s;
	}

	private static double[] mean(List<double[]> X) {
		int d = X.get(0).length;
		double[] m = new double[d];
		for (double[] x : X) {
			for (int f = 0; f < d; f++) {
				m[f] += x[f] / X.size();
			}
		}
		return m;
	}

	// the sum of the outer products of the deviations of the points from m,
	// weighted by r and divided by the divisor (n - 1 with all the weights 1
	// for the sample covariance)
	private static Matrix covariance(List<double[]> X, double[] r, double[] m, double divisor) {
		int d = X.get(0).length;
		Matrix c = new Matrix(d, d);
		for (int a = 0; a < d; a++) {
			for (int b = 0; b < d; b++) {
				double s = 0;
				for (int j = 0; j < X.size(); j++) {
					s += r[j] * (X.get(j)[a] - m[a]) * (X.get(j)[b] - m[b]);
				}
				c.set(a, b, s / divisor);
			}
		}
		return c;
	}

	@Override
	public String toString() {
		return "GaussianMixtureEM(k = " + k + ")";
	}
}

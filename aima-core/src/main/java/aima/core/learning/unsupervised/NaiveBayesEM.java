package aima.core.learning.unsupervised;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 20.3.2 (3rd
 * Edition: Section 20.3.2).<br>
 * <br>
 * Expectation-maximization for a Bayesian network with a hidden variable: a
 * naive Bayes model whose k-valued class is not observed, as the bags of candy
 * of the book, whose binary features (flavor, wrapper, hole) are independent
 * given the bag. The E-step computes P(class = i | x<sub>j</sub>) &prop;
 * P(class = i) &Pi;<sub>f</sub> P(x<sub>jf</sub> | class = i), the M-step the
 * priors and the probabilities &theta;<sub>if</sub> = P(x<sub>f</sub> = 1 |
 * class = i) as expected counts. The probabilities start at random values in
 * [0.25, 0.75], as a symmetric start is a fixed point of EM.
 *
 * @author Donato Meoli
 */
public class NaiveBayesEM {

	private final int k;
	private final double epsilon;
	private final int maxIterations;
	private final Random random;

	private double[] weights;
	private double[][] theta;
	private double[][] responsibilities;

	public NaiveBayesEM(int k, Random random) {
		this(k, 1e-4, 100, random);
	}

	public NaiveBayesEM(int k, double epsilon, int maxIterations, Random random) {
		this.k = k;
		this.epsilon = epsilon;
		this.maxIterations = maxIterations;
		this.random = random;
	}

	/**
	 * Fits the mixture starting from uniform priors and random conditional
	 * probabilities in [0.25, 0.75).
	 */
	public void fit(List<boolean[]> X) {
		int d = X.get(0).length;
		double[] start = new double[k];
		Arrays.fill(start, 1.0 / k);
		double[][] probabilities = new double[k][d];
		for (int i = 0; i < k; i++) {
			for (int f = 0; f < d; f++) {
				probabilities[i][f] = 0.25 + 0.5 * random.nextDouble();
			}
		}
		fit(X, start, probabilities);
	}

	/**
	 * Fits the mixture starting from the given priors of the components and
	 * conditional probabilities of the attributes (a row per component).
	 */
	public void fit(List<boolean[]> X, double[] startWeights, double[][] startProbabilities) {
		int n = X.size();
		int d = X.get(0).length;
		weights = startWeights.clone();
		theta = new double[k][];
		for (int i = 0; i < k; i++) {
			theta[i] = startProbabilities[i].clone();
		}
		responsibilities = new double[n][k];
		double previous = Double.NEGATIVE_INFINITY;
		for (int iteration = 0; iteration < maxIterations; iteration++) {
			// E-step
			double logLikelihood = 0;
			for (int j = 0; j < n; j++) {
				double sum = 0;
				for (int i = 0; i < k; i++) {
					double p = weights[i];
					for (int f = 0; f < d; f++) {
						p *= X.get(j)[f] ? theta[i][f] : 1 - theta[i][f];
					}
					responsibilities[j][i] = p;
					sum += p;
				}
				for (int i = 0; i < k; i++) {
					responsibilities[j][i] /= sum;
				}
				logLikelihood += Math.log(sum);
			}
			// M-step: priors and conditional probabilities from the expected
			// counts
			for (int i = 0; i < k; i++) {
				double count = 0;
				double[] ones = new double[d];
				for (int j = 0; j < n; j++) {
					count += responsibilities[j][i];
					for (int f = 0; f < d; f++) {
						if (X.get(j)[f]) {
							ones[f] += responsibilities[j][i];
						}
					}
				}
				weights[i] = count / n;
				for (int f = 0; f < d; f++) {
					// inside (0, 1), to avoid 0/0 in the next E-step
					theta[i][f] = Math.min(1 - 1e-9, Math.max(1e-9, ones[f] / count));
				}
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

	/**
	 * @return the matrix of P(feature f = 1 | class i), one row for each
	 *         class.
	 */
	public double[][] getProbabilities() {
		double[][] copy = new double[k][];
		for (int i = 0; i < k; i++) {
			copy[i] = theta[i].clone();
		}
		return copy;
	}

	public double[][] getResponsibilities() {
		double[][] copy = new double[responsibilities.length][];
		for (int j = 0; j < copy.length; j++) {
			copy[j] = responsibilities[j].clone();
		}
		return copy;
	}

	@Override
	public String toString() {
		return "NaiveBayesEM(k = " + k + ")";
	}
}

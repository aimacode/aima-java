package aima.core.learning.numeric;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 20.2.4 (3rd
 * Edition: Section 20.2.4).<br>
 * <br>
 * The naive Bayes model with continuous attributes, each a Gaussian given the
 * class whose mean and standard deviation (the sample one) are those of the
 * training examples of the class: the class predicted is argmax<sub>c</sub>
 * P(c) &Pi;<sub>i</sub> N(x<sub>i</sub>; &mu;<sub>c,i</sub>,
 * &sigma;<sub>c,i</sub>), with P(c) the frequency of the class
 * (NaiveBayesContinuous of aima-python).
 *
 * @author Donato Meoli
 */
public class GaussianNaiveBayesLearner implements NumericLearner {

	private List<String> classes;
	private double[] priors;
	private double[][] means;
	private double[][] deviations;

	@Override
	public void train(NumericDataSet ds) {
		classes = ds.getClasses();
		int d = ds.inputSize();
		priors = new double[classes.size()];
		means = new double[classes.size()][d];
		deviations = new double[classes.size()][d];
		for (int c = 0; c < classes.size(); c++) {
			List<double[]> xs = new ArrayList<>();
			for (int j = 0; j < ds.size(); j++) {
				if (ds.getTarget(j).equals(classes.get(c))) {
					xs.add(ds.getInput(j));
				}
			}
			priors[c] = (double) xs.size() / ds.size();
			for (int i = 0; i < d; i++) {
				double mean = 0;
				for (double[] x : xs) {
					mean += x[i];
				}
				mean /= xs.size();
				double sq = 0;
				for (double[] x : xs) {
					sq += (x[i] - mean) * (x[i] - mean);
				}
				means[c][i] = mean;
				deviations[c][i] = Math.sqrt(sq / (xs.size() - 1));
			}
		}
	}

	public double getMean(String c, int attribute) {
		return means[classes.indexOf(c)][attribute];
	}

	public double getDeviation(String c, int attribute) {
		return deviations[classes.indexOf(c)][attribute];
	}

	@Override
	public String predict(double[] x) {
		int best = 0;
		double bestP = Double.NEGATIVE_INFINITY;
		for (int c = 0; c < classes.size(); c++) {
			double p = priors[c];
			for (int i = 0; i < x.length; i++) {
				p *= gaussian(means[c][i], deviations[c][i], x[i]);
			}
			if (p > bestP) {
				best = c;
				bestP = p;
			}
		}
		return classes.get(best);
	}

	/**
	 * @return the density of N(mean, deviation<sup>2</sup>) at x.
	 */
	public static double gaussian(double mean, double deviation, double x) {
		double z = (x - mean) / deviation;
		return 1 / (Math.sqrt(2 * Math.PI) * deviation) * Math.exp(-0.5 * z * z);
	}

	@Override
	public String toString() {
		return "GaussianNaiveBayesLearner(" + (classes == null ? "" : String.join(", ", classes)) + ")";
	}
}

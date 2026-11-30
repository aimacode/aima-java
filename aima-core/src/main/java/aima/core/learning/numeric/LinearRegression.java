package aima.core.learning.numeric;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.6 (3rd
 * Edition: Section 18.6).<br>
 * <br>
 * Linear regression h<sub>w</sub>(x) = w &middot; x, with the dummy input
 * x<sub>0</sub> = 1, learned by batch gradient descent on the squared loss:
 * at each epoch every weight moves by &alpha; &Sigma;<sub>j</sub>
 * (y<sub>j</sub> - h<sub>w</sub>(x<sub>j</sub>)) x<sub>j,i</sub> / N. The
 * weights start at random values in [-0.5, 0.5].
 *
 * @author Donato Meoli
 */
public class LinearRegression {

	protected final double learningRate;
	protected final int epochs;
	protected final Random random;
	protected double[] w;

	public LinearRegression() {
		this(0.01, 100, new Random(0));
	}

	public LinearRegression(double learningRate, int epochs, Random random) {
		this.learningRate = learningRate;
		this.epochs = epochs;
		this.random = random;
	}

	/**
	 * Learns the weights from the inputs and their targets.
	 */
	public void train(List<double[]> X, List<Double> y) {
		int n = X.get(0).length + 1;
		w = new double[n];
		for (int i = 0; i < n; i++) {
			w[i] = random.nextDouble() - 0.5;
		}
		for (int epoch = 0; epoch < epochs; epoch++) {
			double[] gradient = new double[n];
			for (int j = 0; j < X.size(); j++) {
				double[] x = withDummy(X.get(j));
				double factor = update(y.get(j), hypothesis(x));
				for (int i = 0; i < n; i++) {
					gradient[i] += factor * x[i];
				}
			}
			for (int i = 0; i < n; i++) {
				w[i] += learningRate * gradient[i] / X.size();
			}
		}
	}

	/**
	 * Learns the weights from a data set whose targets are numbers.
	 */
	public void train(NumericDataSet ds) {
		List<double[]> X = new ArrayList<>();
		List<Double> y = new ArrayList<>();
		for (int j = 0; j < ds.size(); j++) {
			X.add(ds.getInput(j));
			y.add(ds.getTargetValue(j));
		}
		train(X, y);
	}

	public double predict(double[] x) {
		return hypothesis(withDummy(x));
	}

	public double[] getWeights() {
		return w.clone();
	}

	/**
	 * @return the factor of x in the update of the weights, the error.
	 */
	protected double update(double y, double h) {
		return y - h;
	}

	protected double hypothesis(double[] x) {
		double sum = 0;
		for (int i = 0; i < w.length; i++) {
			sum += w[i] * x[i];
		}
		return sum;
	}

	protected static double[] withDummy(double[] x) {
		double[] withOne = new double[x.length + 1];
		withOne[0] = 1;
		System.arraycopy(x, 0, withOne, 1, x.length);
		return withOne;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + "(" + (w == null ? "" : Arrays.toString(w)) + ")";
	}
}

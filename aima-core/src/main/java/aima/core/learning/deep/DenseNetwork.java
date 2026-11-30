package aima.core.learning.deep;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.4.1.<br>
 * <br>
 * A feedforward network of dense layers, with back-propagation over the
 * computation graph: for a batch of examples it returns the gradient of the
 * squared error loss with respect to every weight, summed over the examples,
 * propagating from the output layer the vector &part;L / &part;out times
 * g'(in), and to the previous layer that vector times the weights.
 *
 * @author Donato Meoli
 */
public class DenseNetwork {

	/**
	 * The gradients, indexed [layer][unit][input] as the weights, and the sum
	 * of the mean squared errors of the examples.
	 */
	public static class Gradients {
		private final double[][][] gradients;
		private final double loss;

		public Gradients(double[][][] gradients, double loss) {
			this.gradients = gradients;
			this.loss = loss;
		}

		public double[][][] get() {
			return gradients;
		}

		public double getLoss() {
			return loss;
		}
	}

	private final List<DenseLayer> layers;

	public DenseNetwork(List<DenseLayer> layers) {
		this.layers = new ArrayList<>(layers);
	}

	public List<DenseLayer> getLayers() {
		return layers;
	}

	public double[] forward(double[] x) {
		double[] a = x;
		for (DenseLayer layer : layers) {
			a = layer.forward(a);
		}
		return a;
	}

	/**
	 * @return the gradients of the loss &frac12; &Sigma; (out - t)<sup>2</sup>
	 *         of the examples, summed over them, and their mean squared error.
	 */
	public Gradients backPropagation(List<double[]> inputs, List<double[]> targets) {
		double[][][] gradients = zeros();
		double loss = 0;
		for (int e = 0; e < inputs.size(); e++) {
			double[] output = forward(inputs.get(e));
			double[] t = targets.get(e);
			double[] previous = new double[output.length];
			double squared = 0;
			for (int i = 0; i < output.length; i++) {
				previous[i] = output[i] - t[i];
				squared += previous[i] * previous[i];
			}
			loss += squared / output.length;
			for (int l = layers.size() - 1; l >= 0; l--) {
				DenseLayer layer = layers.get(l);
				double[] field = layer.getInducedField();
				double[] ins = layer.getInputs();
				double[][] w = layer.getWeights();
				double[] delta = new double[field.length];
				for (int j = 0; j < field.length; j++) {
					delta[j] = previous[j] * layer.getActivation().deriv(field[j]);
				}
				previous = new double[ins.length];
				for (int j = 0; j < delta.length; j++) {
					for (int i = 0; i < ins.length; i++) {
						previous[i] += delta[j] * w[j][i];
						gradients[l][j][i] += delta[j] * ins[i];
					}
					gradients[l][j][ins.length] += delta[j];
				}
			}
		}
		return new Gradients(gradients, loss);
	}

	/**
	 * @return an array of zeros of the shape of the weights.
	 */
	public double[][][] zeros() {
		double[][][] z = new double[layers.size()][][];
		for (int l = 0; l < layers.size(); l++) {
			double[][] w = layers.get(l).getWeights();
			z[l] = new double[w.length][w[0].length];
		}
		return z;
	}

	@Override
	public String toString() {
		return "DenseNetwork(" + layers + ")";
	}
}

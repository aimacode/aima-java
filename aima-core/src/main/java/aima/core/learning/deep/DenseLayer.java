package aima.core.learning.deep;

import java.util.Random;

import aima.core.learning.neural.ActivationFunction;
import aima.core.learning.neural.LogSigActivationFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1 (3rd
 * Edition: Section 18.7).<br>
 * <br>
 * A dense (fully connected) layer of a network seen as a computation graph:
 * each unit j computes g(in<sub>j</sub>), with in<sub>j</sub> = w<sub>j</sub>
 * &middot; x + b<sub>j</sub>, from the outputs x of the previous layer. It
 * keeps its last inputs, induced fields and outputs, which back-propagation
 * needs; the weights start at random values in [-0.5, 0.5], the last weight of
 * each unit being the bias.
 *
 * @author Donato Meoli
 */
public class DenseLayer {

	private final double[][] weights;
	private final ActivationFunction activation;
	private double[] inputs;
	private double[] inducedField;
	private double[] outputs;

	public DenseLayer(int inSize, int outSize, Random random) {
		this(inSize, outSize, new LogSigActivationFunction(), random);
	}

	public DenseLayer(int inSize, int outSize, ActivationFunction activation, Random random) {
		this.activation = activation;
		weights = new double[outSize][inSize + 1];
		for (int j = 0; j < outSize; j++) {
			for (int i = 0; i <= inSize; i++) {
				weights[j][i] = random.nextDouble() - 0.5;
			}
		}
	}

	public double[] forward(double[] x) {
		inputs = x;
		inducedField = new double[weights.length];
		outputs = new double[weights.length];
		for (int j = 0; j < weights.length; j++) {
			double sum = weights[j][x.length];
			for (int i = 0; i < x.length; i++) {
				sum += weights[j][i] * x[i];
			}
			inducedField[j] = sum;
			outputs[j] = activation.activation(sum);
		}
		return outputs;
	}

	/**
	 * @return the weights, indexed [unit][input], the last input being the
	 *         bias; they are not copied, so that an optimizer can update them.
	 */
	public double[][] getWeights() {
		return weights;
	}

	public ActivationFunction getActivation() {
		return activation;
	}

	public double[] getInputs() {
		return inputs;
	}

	public double[] getInducedField() {
		return inducedField;
	}

	public double[] getOutputs() {
		return outputs;
	}

	public int inputSize() {
		return weights[0].length - 1;
	}

	public int outputSize() {
		return weights.length;
	}

	@Override
	public String toString() {
		return "DenseLayer(" + inputSize() + " -> " + outputSize() + ", " + activation.getClass().getSimpleName()
				+ ")";
	}
}

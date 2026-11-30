package aima.core.learning.deep;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import aima.core.learning.neural.ActivationFunction;
import aima.core.learning.neural.LogSigActivationFunction;
import aima.core.learning.numeric.NumericDataSet;
import aima.core.learning.numeric.NumericLearner;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1.<br>
 * <br>
 * A classifier made of dense layers (none hidden for the perceptron), with one
 * output unit for each class, trained by an optimizer on the one-hot targets;
 * the class predicted is that of the largest output. The units use the
 * logistic function, unless another activation is given.
 *
 * @author Donato Meoli
 */
public class DenseNetworkLearner implements NumericLearner {

	private final int[] hiddenLayerSizes;
	private final ActivationFunction activation;
	private final Optimizer optimizer;
	private final Random random;
	private DenseNetwork net;
	private List<String> classes;
	private List<Double> losses = new ArrayList<>();

	public DenseNetworkLearner(int[] hiddenLayerSizes, Optimizer optimizer, Random random) {
		this(hiddenLayerSizes, new LogSigActivationFunction(), optimizer, random);
	}

	public DenseNetworkLearner(int[] hiddenLayerSizes, ActivationFunction activation, Optimizer optimizer,
			Random random) {
		this.hiddenLayerSizes = hiddenLayerSizes.clone();
		this.activation = activation;
		this.optimizer = optimizer;
		this.random = random;
	}

	@Override
	public void train(NumericDataSet ds) {
		classes = ds.getClasses();
		List<DenseLayer> layers = new ArrayList<>();
		int inSize = ds.inputSize();
		for (int h : hiddenLayerSizes) {
			layers.add(new DenseLayer(inSize, h, activation, random));
			inSize = h;
		}
		layers.add(new DenseLayer(inSize, classes.size(), activation, random));
		net = new DenseNetwork(layers);
		List<double[]> inputs = new ArrayList<>();
		List<double[]> targets = new ArrayList<>();
		for (int j = 0; j < ds.size(); j++) {
			inputs.add(ds.getInput(j));
			double[] t = new double[classes.size()];
			t[classes.indexOf(ds.getTarget(j))] = 1;
			targets.add(t);
		}
		losses = optimizer.train(net, inputs, targets);
	}

	@Override
	public String predict(double[] x) {
		double[] output = outputs(x);
		int best = 0;
		for (int j = 1; j < output.length; j++) {
			if (output[j] > output[best]) {
				best = j;
			}
		}
		return classes.get(best);
	}

	/**
	 * @return the activations of the output units for the input.
	 */
	public double[] outputs(double[] x) {
		return net.forward(x).clone();
	}

	public DenseNetwork getNetwork() {
		return net;
	}

	/**
	 * @return the loss of each epoch of the training.
	 */
	public List<Double> getLosses() {
		return new ArrayList<>(losses);
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + "(" + Arrays.toString(hiddenLayerSizes) + ")";
	}
}

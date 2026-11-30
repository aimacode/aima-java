package aima.core.learning.deep;

import aima.core.learning.neural.LogSigActivationFunction;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.7.1.<br>
 * <br>
 * An autoencoder: a network of two parts, an encoder that maps an input x to a
 * smaller representation z and a decoder that maps z back to an
 * approximation of x, trained without labels to reproduce its inputs, i.e.,
 * with the inputs as targets (AutoencoderLearner of aima-python, without its
 * deep learning framework). Here encoder and decoder are one dense sigmoid
 * layer each.
 *
 * @author Donato Meoli
 */
public class Autoencoder {

	private final DenseNetwork net;

	/**
	 * @param inputSize the size of the inputs.
	 * @param codeSize  the size of the representation z, usually smaller.
	 */
	public Autoencoder(int inputSize, int codeSize, Random random) {
		net = new DenseNetwork(Arrays.asList(
				new DenseLayer(inputSize, codeSize, new LogSigActivationFunction(), random),
				new DenseLayer(codeSize, inputSize, new LogSigActivationFunction(), random)));
	}

	/**
	 * Trains the network to reproduce the inputs.
	 *
	 * @return the loss of each epoch.
	 */
	public List<Double> train(List<double[]> inputs, Optimizer optimizer) {
		return optimizer.train(net, inputs, inputs);
	}

	/** The representation z of an input. */
	public double[] encode(double[] x) {
		return net.getLayers().get(0).forward(x).clone();
	}

	/** The reconstruction of an input from its representation. */
	public double[] decode(double[] z) {
		return net.getLayers().get(1).forward(z).clone();
	}

	/** decode(encode(x)). */
	public double[] reconstruct(double[] x) {
		return net.forward(x).clone();
	}

	public DenseNetwork getNetwork() {
		return net;
	}
}

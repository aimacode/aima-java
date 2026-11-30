package aima.core.learning.deep;

import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.6.2.<br>
 * <br>
 * Minibatch stochastic gradient descent: w &larr; w - &alpha;
 * &nabla;<sub>w</sub> L, with the gradient of each batch of examples.
 *
 * @author Donato Meoli
 */
public class StochasticGradientDescent extends Optimizer {

	public StochasticGradientDescent() {
		this(0.01, 1000, 1, new Random(0));
	}

	public StochasticGradientDescent(double learningRate, int epochs, int batchSize, Random random) {
		super(learningRate, epochs, batchSize, random);
	}

	@Override
	protected void step(DenseNetwork net, double[][][] gradients) {
		for (int l = 0; l < gradients.length; l++) {
			double[][] w = net.getLayers().get(l).getWeights();
			for (int j = 0; j < w.length; j++) {
				for (int i = 0; i < w[j].length; i++) {
					w[j][i] -= learningRate * gradients[l][j][i];
				}
			}
		}
	}
}

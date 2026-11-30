package aima.core.learning.deep;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.6.2 and
 * Section 21.4.<br>
 * <br>
 * An optimizer of the weights of a network: for a number of epochs, the
 * examples are shuffled and split into batches, and the weights are moved
 * against the gradient of each batch.
 *
 * @author Donato Meoli
 */
public abstract class Optimizer {

	protected final double learningRate;
	protected final int epochs;
	protected final int batchSize;
	protected final Random random;

	protected Optimizer(double learningRate, int epochs, int batchSize, Random random) {
		this.learningRate = learningRate;
		this.epochs = epochs;
		this.batchSize = batchSize;
		this.random = random;
	}

	/**
	 * @return the loss of each epoch.
	 */
	public List<Double> train(DenseNetwork net, List<double[]> inputs, List<double[]> targets) {
		reset(net);
		List<Double> losses = new ArrayList<>();
		int[] order = new int[inputs.size()];
		for (int i = 0; i < order.length; i++) {
			order[i] = i;
		}
		for (int epoch = 0; epoch < epochs; epoch++) {
			for (int i = order.length - 1; i > 0; i--) {
				int j = random.nextInt(i + 1);
				int tmp = order[i];
				order[i] = order[j];
				order[j] = tmp;
			}
			double total = 0;
			for (int b = 0; b < order.length; b += batchSize) {
				List<double[]> x = new ArrayList<>();
				List<double[]> t = new ArrayList<>();
				for (int k = b; k < Math.min(b + batchSize, order.length); k++) {
					x.add(inputs.get(order[k]));
					t.add(targets.get(order[k]));
				}
				DenseNetwork.Gradients g = net.backPropagation(x, t);
				total += g.getLoss();
				step(net, g.get());
			}
			losses.add(total);
		}
		return losses;
	}

	/**
	 * Prepares the state of the optimizer for a new training of the network.
	 */
	protected void reset(DenseNetwork net) {
	}

	/**
	 * Updates the weights of the network with the gradients of a batch.
	 */
	protected abstract void step(DenseNetwork net, double[][][] gradients);
}

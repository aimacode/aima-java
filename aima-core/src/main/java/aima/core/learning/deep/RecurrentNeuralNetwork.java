package aima.core.learning.deep;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.6.<br>
 * <br>
 * A simple (Elman) recurrent network for classifying sequences: the hidden
 * state is z<sub>t</sub> = tanh(W<sub>x</sub> x<sub>t</sub> +
 * W<sub>z</sub> z<sub>t-1</sub> + b<sub>z</sub>), with z<sub>0</sub> = 0, and
 * the outputs after the last element of the sequence are y =
 * &sigma;(W<sub>y</sub> z<sub>T</sub> + b<sub>y</sub>). It is trained by
 * stochastic gradient descent on the cross-entropy loss, with the gradient
 * computed by back-propagation through time (the network unrolled over the
 * sequence, with the weights shared by all the time steps). It plays the role
 * of SimpleRNNLearner of aima-python, without its deep learning framework.
 *
 * @author Donato Meoli
 */
public class RecurrentNeuralNetwork {

	private final double[][] wx; // hidden x input
	private final double[][] wz; // hidden x hidden
	private final double[] bz;
	private final double[][] wy; // output x hidden
	private final double[] by;
	private final double learningRate;
	private final double clip;

	public RecurrentNeuralNetwork(int inputSize, int hiddenSize, int outputSize, double learningRate,
			Random random) {
		this.learningRate = learningRate;
		this.clip = 5.0;
		wx = randomMatrix(hiddenSize, inputSize, random);
		wz = randomMatrix(hiddenSize, hiddenSize, random);
		bz = new double[hiddenSize];
		wy = randomMatrix(outputSize, hiddenSize, random);
		by = new double[outputSize];
	}

	private static double[][] randomMatrix(int rows, int columns, Random random) {
		double scale = 1.0 / Math.sqrt(columns);
		double[][] m = new double[rows][columns];
		for (int i = 0; i < rows; i++)
			for (int j = 0; j < columns; j++)
				m[i][j] = (2 * random.nextDouble() - 1) * scale;
		return m;
	}

	/** The hidden states z<sub>0</sub> ... z<sub>T</sub> of a sequence. */
	private List<double[]> hiddenStates(List<double[]> sequence) {
		List<double[]> z = new ArrayList<>();
		z.add(new double[bz.length]);
		for (double[] x : sequence) {
			double[] previous = z.get(z.size() - 1);
			double[] next = new double[bz.length];
			for (int i = 0; i < bz.length; i++) {
				double sum = bz[i];
				for (int j = 0; j < x.length; j++)
					sum += wx[i][j] * x[j];
				for (int j = 0; j < previous.length; j++)
					sum += wz[i][j] * previous[j];
				next[i] = Math.tanh(sum);
			}
			z.add(next);
		}
		return z;
	}

	private double[] outputs(double[] z) {
		double[] y = new double[by.length];
		for (int k = 0; k < y.length; k++) {
			double sum = by[k];
			for (int i = 0; i < z.length; i++)
				sum += wy[k][i] * z[i];
			y[k] = 1 / (1 + Math.exp(-sum));
		}
		return y;
	}

	/** The outputs of the network after reading the whole sequence. */
	public double[] forward(List<double[]> sequence) {
		List<double[]> z = hiddenStates(sequence);
		return outputs(z.get(z.size() - 1));
	}

	/**
	 * One step of stochastic gradient descent on one sequence, with
	 * back-propagation through time.
	 *
	 * @return the cross-entropy loss before the step.
	 */
	public double trainStep(List<double[]> sequence, double[] target) {
		List<double[]> z = hiddenStates(sequence);
		int T = sequence.size();
		double[] zT = z.get(T);
		double[] y = outputs(zT);
		double loss = 0;
		// with sigmoid outputs and cross-entropy, dL/d(output field) = y - t
		double[] dy = new double[y.length];
		for (int k = 0; k < y.length; k++) {
			dy[k] = y[k] - target[k];
			loss -= target[k] * Math.log(Math.max(y[k], 1e-12))
					+ (1 - target[k]) * Math.log(Math.max(1 - y[k], 1e-12));
		}
		double[][] gwx = new double[wx.length][wx[0].length];
		double[][] gwz = new double[wz.length][wz[0].length];
		double[] gbz = new double[bz.length];
		double[][] gwy = new double[wy.length][wy[0].length];
		double[] gby = dy.clone();
		double[] dz = new double[bz.length];
		for (int k = 0; k < dy.length; k++)
			for (int i = 0; i < zT.length; i++) {
				gwy[k][i] = dy[k] * zT[i];
				dz[i] += wy[k][i] * dy[k];
			}
		// back through time
		for (int t = T; t >= 1; t--) {
			double[] zt = z.get(t);
			double[] zPrevious = z.get(t - 1);
			double[] x = sequence.get(t - 1);
			double[] dField = new double[zt.length];
			for (int i = 0; i < zt.length; i++)
				dField[i] = dz[i] * (1 - zt[i] * zt[i]);
			double[] dzPrevious = new double[zt.length];
			for (int i = 0; i < zt.length; i++) {
				gbz[i] += dField[i];
				for (int j = 0; j < x.length; j++)
					gwx[i][j] += dField[i] * x[j];
				for (int j = 0; j < zPrevious.length; j++) {
					gwz[i][j] += dField[i] * zPrevious[j];
					dzPrevious[j] += wz[i][j] * dField[i];
				}
			}
			dz = dzPrevious;
		}
		update(wx, gwx);
		update(wz, gwz);
		update(wy, gwy);
		update(bz, gbz);
		update(by, gby);
		return loss;
	}

	private void update(double[][] w, double[][] g) {
		for (int i = 0; i < w.length; i++)
			update(w[i], g[i]);
	}

	private void update(double[] w, double[] g) {
		for (int i = 0; i < w.length; i++)
			w[i] -= learningRate * Math.max(-clip, Math.min(clip, g[i]));
	}

	/**
	 * Trains the network for the given number of epochs, visiting the
	 * sequences in a random order in each epoch.
	 *
	 * @return the total loss of each epoch.
	 */
	public List<Double> train(List<List<double[]>> sequences, List<double[]> targets, int epochs, Random random) {
		List<Double> losses = new ArrayList<>();
		int[] order = new int[sequences.size()];
		for (int i = 0; i < order.length; i++)
			order[i] = i;
		for (int epoch = 0; epoch < epochs; epoch++) {
			for (int i = order.length - 1; i > 0; i--) {
				int j = random.nextInt(i + 1);
				int tmp = order[i];
				order[i] = order[j];
				order[j] = tmp;
			}
			double total = 0;
			for (int i : order)
				total += trainStep(sequences.get(i), targets.get(i));
			losses.add(total);
		}
		return losses;
	}
}

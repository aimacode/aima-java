package aima.test.core.unit.learning.deep;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.deep.Adam;
import aima.core.learning.deep.Autoencoder;
import aima.core.learning.deep.BatchNormalizationLayer;
import aima.core.learning.deep.ConvLayer1D;
import aima.core.learning.deep.DenseLayer;
import aima.core.learning.deep.DenseNetwork;
import aima.core.learning.deep.DenseNetworkLearner;
import aima.core.learning.deep.MaxPoolingLayer1D;
import aima.core.learning.deep.RecurrentNeuralNetwork;
import aima.core.learning.deep.SoftMax;
import aima.core.learning.deep.StochasticGradientDescent;
import aima.core.learning.neural.LogSigActivationFunction;
import aima.core.learning.neural.TanhActivationFunction;
import aima.core.learning.numeric.NumericDataSet;
import aima.test.core.unit.learning.numeric.NumericLearnersTest;

/**
 * @author Donato Meoli
 */
public class DeepLearningTest {

	@Test
	public void testNeuralNetworkWithGradientDescentAndAdam() {
		// as test_neural_net of aima-python
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		DenseNetworkLearner sgd = new DenseNetworkLearner(new int[] { 4 },
				new StochasticGradientDescent(0.15, 100, 10, new Random(1)), new Random(2));
		sgd.train(iris);
		Assert.assertTrue(NumericLearnersTest.grade(sgd) > 0.7);
		Assert.assertTrue(iris.errorRatio(sgd) < 0.15);
		List<Double> losses = sgd.getLosses();
		Assert.assertEquals(100, losses.size());
		Assert.assertTrue(losses.get(losses.size() - 1) < losses.get(0));

		DenseNetworkLearner adam = new DenseNetworkLearner(new int[] { 4 }, new Adam(0.01, 200, 10, new Random(1)),
				new Random(2));
		adam.train(iris);
		Assert.assertTrue(NumericLearnersTest.grade(adam) > 0.7);
		Assert.assertTrue(iris.errorRatio(adam) < 0.15);
	}

	@Test
	public void testPerceptron() {
		// as test_perceptron of aima-python
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		DenseNetworkLearner sgd = new DenseNetworkLearner(new int[0],
				new StochasticGradientDescent(0.1, 200, 10, new Random(1)), new Random(2));
		sgd.train(iris);
		Assert.assertTrue(iris.errorRatio(sgd) < 0.2);

		DenseNetworkLearner adam = new DenseNetworkLearner(new int[0], new Adam(0.01, 100, 10, new Random(1)),
				new Random(2));
		adam.train(iris);
		Assert.assertTrue(iris.errorRatio(adam) < 0.2);
	}

	@Test
	public void testBackPropagationMatchesTheNumericalGradient() {
		DenseNetwork net = new DenseNetwork(Arrays.asList(
				new DenseLayer(2, 3, new TanhActivationFunction(), new Random(1)),
				new DenseLayer(3, 2, new LogSigActivationFunction(), new Random(2))));
		List<double[]> x = Collections.singletonList(new double[] { 0.3, -0.7 });
		List<double[]> t = Collections.singletonList(new double[] { 1.0, 0.0 });
		DenseNetwork.Gradients g = net.backPropagation(x, t);
		double h = 1e-6;
		for (int l = 0; l < 2; l++) {
			double[][] w = net.getLayers().get(l).getWeights();
			for (int j = 0; j < w.length; j++) {
				for (int i = 0; i < w[j].length; i++) {
					double saved = w[j][i];
					w[j][i] = saved + h;
					double plus = halfSquaredError(net, x.get(0));
					w[j][i] = saved - h;
					double minus = halfSquaredError(net, x.get(0));
					w[j][i] = saved;
					// the gradient is that of the half sum of the squared
					// errors
					Assert.assertEquals((plus - minus) / (2 * h), g.get()[l][j][i], 1e-6);
				}
			}
		}
		Assert.assertTrue(g.getLoss() > 0);
	}

	private static double halfSquaredError(DenseNetwork net, double[] x) {
		double[] o = net.forward(x);
		return 0.5 * ((o[0] - 1) * (o[0] - 1) + o[1] * o[1]);
	}

	@Test
	public void testSoftMax() {
		double[] p = SoftMax.forward(new double[] { 1.0, 2.0, 3.0 });
		Assert.assertEquals(1, p[0] + p[1] + p[2], 1e-12);
		Assert.assertEquals(Math.exp(1) / (Math.exp(1) + Math.exp(2) + Math.exp(3)), p[0], 1e-12);
	}

	@Test
	public void testConvolutionPoolingAndNormalization() {
		// equation (21.8) with zero padding, on symmetric kernels
		Assert.assertArrayEquals(new double[] { 3, 6, 9, 12, 9 },
				ConvLayer1D.convolve(new double[] { 1, 2, 3, 4, 5 }, new double[] { 1, 1, 1 }), 1e-9);
		Assert.assertArrayEquals(new double[] { 2, 4, 6 },
				ConvLayer1D.convolve(new double[] { 1, 2, 3 }, new double[] { 0, 2, 0 }), 1e-9);
		double[] kernel = ConvLayer1D.gaussianKernel(3, 0.1);
		Assert.assertEquals(1 / Math.sqrt(2 * Math.PI) / 0.1, kernel[1], 1e-9);
		double[][] conv = new ConvLayer1D(2).forward(new double[][] { { 1, 2, 3 }, { 0, 1, 0 } });
		Assert.assertEquals(2, conv.length);
		Assert.assertEquals(2 * kernel[1], conv[0][1], 1e-6);

		double[][] pooled = new MaxPoolingLayer1D(2).forward(new double[][] { { 1, 3, 2, 5 } });
		Assert.assertArrayEquals(new double[] { 3, 3, 5 }, pooled[0], 0);

		Assert.assertArrayEquals(new double[] { -1, 0, 1 },
				new BatchNormalizationLayer(1, 0, 0).forward(new double[] { 1, 2, 3 }), 1e-9);
		Assert.assertArrayEquals(new double[] { 3, 5, 7 },
				new BatchNormalizationLayer(2, 5, 0).forward(new double[] { 1, 2, 3 }), 1e-9);
	}

	private static int argmax(double[] v) {
		int best = 0;
		for (int i = 1; i < v.length; i++)
			if (v[i] > v[best])
				best = i;
		return best;
	}

	@Test
	public void testRecurrentNeuralNetworkRemembersTheFirstElement() {
		// all the 32 binary sequences of length 5, labeled by their first bit:
		// the label must be carried through 4 time steps
		List<List<double[]>> sequences = new ArrayList<>();
		List<double[]> targets = new ArrayList<>();
		for (int n = 0; n < 32; n++) {
			List<double[]> sequence = new ArrayList<>();
			for (int t = 4; t >= 0; t--)
				sequence.add(new double[] { (n >> t) & 1 });
			sequences.add(sequence);
			targets.add(new double[] { (n >> 4) & 1 });
		}
		RecurrentNeuralNetwork rnn = new RecurrentNeuralNetwork(1, 4, 1, 0.1, new Random(0));
		List<Double> losses = rnn.train(sequences, targets, 300, new Random(1));
		Assert.assertTrue(losses.get(losses.size() - 1) < losses.get(0) / 10);
		for (int n = 0; n < 32; n++)
			Assert.assertEquals(targets.get(n)[0], Math.round(rnn.forward(sequences.get(n))[0]), 0);
	}

	@Test
	public void testRecurrentNeuralNetworkGradient() {
		// a small step against the gradient computed by back-propagation
		// through time lowers the loss
		RecurrentNeuralNetwork rnn = new RecurrentNeuralNetwork(2, 3, 1, 1e-3, new Random(3));
		List<double[]> sequence = Arrays.asList(new double[] { 1, 0 }, new double[] { 0, 1 }, new double[] { 1, 1 });
		double[] target = { 1 };
		double before = rnn.trainStep(sequence, target);
		double after = rnn.trainStep(sequence, target);
		Assert.assertTrue(after < before);
	}

	@Test
	public void testAutoencoderOfOneHotVectors() {
		// the 8-3-8 encoder: 8 one-hot vectors through 3 hidden units
		List<double[]> inputs = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			double[] x = new double[8];
			x[i] = 1;
			inputs.add(x);
		}
		Autoencoder autoencoder = new Autoencoder(8, 3, new Random(0));
		List<Double> losses = autoencoder.train(inputs, new Adam(0.05, 2000, 8, new Random(1)));
		Assert.assertTrue(losses.get(losses.size() - 1) < losses.get(0) / 10);
		for (int i = 0; i < 8; i++) {
			double[] x = inputs.get(i);
			Assert.assertEquals(3, autoencoder.encode(x).length);
			Assert.assertEquals(i, argmax(autoencoder.reconstruct(x)));
			Assert.assertArrayEquals(autoencoder.reconstruct(x), autoencoder.decode(autoencoder.encode(x)), 1e-12);
		}
	}
	// edge cases

	private static double[][][] copy(DenseNetwork net) {
		double[][][] w = new double[net.getLayers().size()][][];
		for (int l = 0; l < w.length; l++) {
			double[][] layer = net.getLayers().get(l).getWeights();
			w[l] = new double[layer.length][];
			for (int j = 0; j < layer.length; j++)
				w[l][j] = layer[j].clone();
		}
		return w;
	}

	private static void assertWeights(double[][][] expected, DenseNetwork net) {
		for (int l = 0; l < expected.length; l++)
			for (int j = 0; j < expected[l].length; j++)
				Assert.assertArrayEquals(expected[l][j], net.getLayers().get(l).getWeights()[j], 0);
	}

	@Test
	public void testNetworkWithoutLayersIsTheIdentity() {
		DenseNetwork net = new DenseNetwork(Collections.emptyList());
		Assert.assertArrayEquals(new double[] { 0.3, -2 }, net.forward(new double[] { 0.3, -2 }), 0);
		// and back-propagation on no examples gives no loss
		DenseNetwork one = new DenseNetwork(Collections.singletonList(new DenseLayer(2, 1, new Random(0))));
		Assert.assertEquals(0, one.backPropagation(new ArrayList<>(), new ArrayList<>()).getLoss(), 0);
	}

	@Test
	public void testDenseLayersWithZeroWeights() {
		// with all the weights 0 every unit has in = 0, hence g(0) = 1/2, and
		// no error reaches the units of the hidden layer
		DenseNetwork net = new DenseNetwork(Arrays.asList(new DenseLayer(2, 3, new Random(0)),
				new DenseLayer(3, 2, new Random(1))));
		for (DenseLayer layer : net.getLayers())
			for (double[] w : layer.getWeights())
				Arrays.fill(w, 0);
		Assert.assertArrayEquals(new double[] { 0.5, 0.5 }, net.forward(new double[] { 7, -3 }), 0);
		double[][][] g = net.backPropagation(Collections.singletonList(new double[] { 7, -3 }),
				Collections.singletonList(new double[] { 1, 0 })).get();
		for (double[] unit : g[0])
			Assert.assertArrayEquals(new double[3], unit, 0);
		// the output units still learn: -1/2 g'(0) = -1/8 for the target 1
		Assert.assertEquals(-0.125, g[1][0][3], 1e-12);
		Assert.assertEquals(0.125, g[1][1][3], 1e-12);
	}

	@Test
	public void testZeroEpochsChangeNothing() {
		List<double[]> inputs = Collections.singletonList(new double[] { 1, 0 });
		List<double[]> targets = Collections.singletonList(new double[] { 1 });
		for (boolean adam : new boolean[] { false, true }) {
			DenseNetwork net = new DenseNetwork(Arrays.asList(new DenseLayer(2, 2, new Random(0)),
					new DenseLayer(2, 1, new Random(1))));
			double[][][] before = copy(net);
			List<Double> losses = adam ? new Adam(0.1, 0, 1, new Random(2)).train(net, inputs, targets)
					: new StochasticGradientDescent(0.1, 0, 1, new Random(2)).train(net, inputs, targets);
			Assert.assertTrue(losses.isEmpty());
			assertWeights(before, net);
		}
		// back-propagation of 0 epochs only draws the weights
		Random random = new Random(5);
		DenseNetworkLearner learner = new DenseNetworkLearner(new int[] { 2 }, new LogSigActivationFunction(),
				new StochasticGradientDescent(0.1, 0, 1, new Random(6)), new Random(5));
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 0, 1 }, "a");
		ds.add(new double[] { 1, 0 }, "b");
		learner.train(ds);
		Assert.assertTrue(learner.getLosses().isEmpty());
		for (DenseLayer layer : learner.getNetwork().getLayers())
			for (double[] unit : layer.getWeights())
				for (double w : unit)
					Assert.assertEquals(random.nextDouble() - 0.5, w, 0);
		// the autoencoder too
		Autoencoder autoencoder = new Autoencoder(4, 2, new Random(7));
		double[][][] before = copy(autoencoder.getNetwork());
		Assert.assertTrue(autoencoder.train(Collections.singletonList(new double[] { 1, 0, 0, 1 }),
				new Adam(0.1, 0, 1, new Random(8))).isEmpty());
		assertWeights(before, autoencoder.getNetwork());
	}

	@Test
	public void testTrainingOnASingleExample() {
		// gradient descent and Adam fit a single example, and the loss of
		// every epoch is that of the one example
		double[] x = { 1, -1 };
		double[] t = { 0.9, 0.1 };
		for (boolean adam : new boolean[] { false, true }) {
			DenseNetwork net = new DenseNetwork(Arrays.asList(new DenseLayer(2, 3, new Random(0)),
					new DenseLayer(3, 2, new Random(1))));
			List<Double> losses = adam
					? new Adam(0.05, 500, 4, new Random(2)).train(net, Collections.singletonList(x),
							Collections.singletonList(t))
					: new StochasticGradientDescent(1, 2000, 4, new Random(2)).train(net,
							Collections.singletonList(x), Collections.singletonList(t));
			Assert.assertTrue(losses.get(losses.size() - 1) < losses.get(0) / 10);
			Assert.assertArrayEquals(t, net.forward(x), 0.05);
		}
		// a learner trained on a single example predicts its class anywhere
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 2, 3 }, "only");
		DenseNetworkLearner learner = new DenseNetworkLearner(new int[] { 2 },
				new StochasticGradientDescent(0.5, 50, 1, new Random(0)), new Random(1));
		learner.train(ds);
		Assert.assertEquals(1, learner.outputs(new double[] { 2, 3 }).length);
		Assert.assertEquals("only", learner.predict(new double[] { -40, 7 }));
		// the autoencoder reconstructs a single input
		Autoencoder autoencoder = new Autoencoder(4, 2, new Random(3));
		double[] input = { 1, 0, 0, 1 };
		List<Double> losses = autoencoder.train(Collections.singletonList(input), new Adam(0.05, 1000, 1, new Random(4)));
		Assert.assertTrue(losses.get(losses.size() - 1) < losses.get(0) / 10);
		Assert.assertArrayEquals(input, autoencoder.reconstruct(input), 0.1);
	}

	@Test
	public void testConvolutionAndPoolingEdgeCases() {
		// a kernel of one element scales the input, a pooling window of one is
		// the identity
		Assert.assertArrayEquals(new double[] { 3, 6, 9 },
				ConvLayer1D.convolve(new double[] { 1, 2, 3 }, new double[] { 3 }), 1e-12);
		Assert.assertArrayEquals(new double[] { 1, 3, 2 },
				new MaxPoolingLayer1D(1).forward(new double[][] { { 1, 3, 2 } })[0], 0);
		// a kernel longer than the input: equation (21.8) with zero padding
		// still gives one value for each input
		Assert.assertArrayEquals(new double[] { 4 },
				ConvLayer1D.convolve(new double[] { 2 }, new double[] { 1, 2, 3 }), 1e-12);
		Assert.assertArrayEquals(new double[] { 26, 20, 14 },
				ConvLayer1D.convolve(new double[] { 1, 2, 3 }, new double[] { 1, 2, 3, 4, 5 }), 1e-12);
		// a pooling window longer than the input gives nothing
		Assert.assertEquals(0, new MaxPoolingLayer1D(4).forward(new double[][] { { 1, 3, 2 } })[0].length);
		// batch normalization of a constant input: every value is the shift beta
		Assert.assertArrayEquals(new double[] { 5, 5, 5 },
				new BatchNormalizationLayer(2, 5, 0.001).forward(new double[] { 4, 4, 4 }), 1e-12);
		// and a constant input stays constant through a convolution away from
		// the borders
		double[] smoothed = ConvLayer1D.convolve(new double[] { 2, 2, 2, 2, 2 }, new double[] { 0.25, 0.5, 0.25 });
		Assert.assertArrayEquals(new double[] { 2, 2, 2 }, Arrays.copyOfRange(smoothed, 1, 4), 1e-12);
	}

	@Test
	public void testConvolutionWithAnAsymmetricKernel() {
		// z_i = sum_j k_j x_{j+i-(l+1)/2} (equation 21.8): the kernel is not
		// flipped
		Assert.assertArrayEquals(new double[] { -2, -2, -2, 3 },
				ConvLayer1D.convolve(new double[] { 1, 2, 3, 4 }, new double[] { 1, 0, -1 }), 1e-12);
		// an even kernel covers one element more to the right of x_i than to
		// the left
		Assert.assertArrayEquals(new double[] { -1, -1, -1, 4 },
				ConvLayer1D.convolve(new double[] { 1, 2, 3, 4 }, new double[] { 1, -1 }), 1e-12);
		double[][] out = new ConvLayer1D(new double[][] { { 1, 0, -1 } }).forward(new double[][] { { 1, 2, 3, 4 } });
		Assert.assertArrayEquals(new double[] { -2, -2, -2, 3 }, out[0], 1e-12);
	}

	@Test
	public void testRecurrentNeuralNetworkOnShortSequences() {
		// on the empty sequence the hidden state stays z0 = 0, and the output
		// is g(b_y) = g(0) = 1/2
		RecurrentNeuralNetwork rnn = new RecurrentNeuralNetwork(1, 3, 2, 0.5, new Random(0));
		Assert.assertArrayEquals(new double[] { 0.5, 0.5 }, rnn.forward(new ArrayList<>()), 0);
		// a sequence of a single element is learned as a feed-forward network
		List<List<double[]>> sequences = Arrays.asList(Collections.singletonList(new double[] { 0 }),
				Collections.singletonList(new double[] { 1 }));
		List<double[]> targets = Arrays.asList(new double[] { 1, 0 }, new double[] { 0, 1 });
		List<Double> losses = rnn.train(sequences, targets, 500, new Random(1));
		Assert.assertTrue(losses.get(losses.size() - 1) < losses.get(0) / 10);
		Assert.assertEquals(0, argmax(rnn.forward(sequences.get(0))));
		Assert.assertEquals(1, argmax(rnn.forward(sequences.get(1))));
	}
}

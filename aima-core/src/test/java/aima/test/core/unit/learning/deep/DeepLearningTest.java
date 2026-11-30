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
		// the convolution of numpy in the "same" mode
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
}

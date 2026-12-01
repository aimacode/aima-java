package aima.test.core.unit.learning.neural;

import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.deep.DenseLayer;
import aima.core.learning.neural.ELUActivationFunction;
import aima.core.learning.neural.LeakyReLUActivationFunction;
import aima.core.learning.neural.LogSigActivationFunction;
import aima.core.learning.neural.NeuralNetworkLearner;
import aima.core.learning.neural.PerceptronLearner;
import aima.core.learning.neural.ReLUActivationFunction;
import aima.core.learning.neural.SoftPlusActivationFunction;
import aima.core.learning.neural.TanhActivationFunction;
import aima.core.learning.numeric.NumericDataSet;
import aima.test.core.unit.learning.numeric.NumericLearnersTest;

/**
 * @author Donato Meoli
 */
public class NeuralNetworkLearnerTest {

	@Test
	public void testNeuralNetworkByBackPropagation() {
		// as test_neural_network_learner of aima-python
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		NeuralNetworkLearner nn = new NeuralNetworkLearner(new int[] { 5 }, 0.15, 75, new LogSigActivationFunction(),
				new Random(1));
		nn.train(iris);
		Assert.assertTrue(NumericLearnersTest.grade(nn) >= 1.0 / 3);
		Assert.assertTrue(iris.errorRatio(nn) < 0.21);
		Assert.assertEquals(3, nn.outputs(iris.getInput(0)).length);
		Assert.assertEquals(75, nn.getLosses().size());
	}

	@Test
	public void testNeuralNetworkWithTwoHiddenLayers() {
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		NeuralNetworkLearner nn = new NeuralNetworkLearner(new int[] { 6, 4 }, 0.1, 150,
				new TanhActivationFunction(), new Random(1));
		nn.train(iris);
		Assert.assertTrue(iris.errorRatio(nn) < 0.21);
	}

	@Test
	public void testPerceptron() {
		// as test_perceptron of aima-python
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		PerceptronLearner perceptron = new PerceptronLearner(0.1, 100, new Random(1));
		perceptron.train(iris);
		Assert.assertTrue(NumericLearnersTest.grade(perceptron) > 0.5);
		Assert.assertTrue(iris.errorRatio(perceptron) < 0.4);
	}

	@Test
	public void testActivationFunctions() {
		Assert.assertEquals(0, new ReLUActivationFunction().activation(-3), 1e-12);
		Assert.assertEquals(2, new ReLUActivationFunction().activation(2), 1e-12);
		Assert.assertEquals(1, new ReLUActivationFunction().deriv(2), 1e-12);
		Assert.assertEquals(0, new ReLUActivationFunction().deriv(-2), 1e-12);
		Assert.assertEquals(Math.tanh(0.5), new TanhActivationFunction().activation(0.5), 1e-12);
		Assert.assertEquals(1, new TanhActivationFunction().deriv(0), 1e-12);
		Assert.assertEquals(-0.02, new LeakyReLUActivationFunction(0.01).activation(-2), 1e-12);
		Assert.assertEquals(0.01, new LeakyReLUActivationFunction(0.01).deriv(-2), 1e-12);
		Assert.assertEquals(0.01 * (Math.exp(-1) - 1), new ELUActivationFunction(0.01).activation(-1), 1e-12);
		Assert.assertEquals(0.01 * Math.exp(-1), new ELUActivationFunction(0.01).deriv(-1), 1e-12);
		Assert.assertEquals(Math.log(2), new SoftPlusActivationFunction().activation(0), 1e-12);
		// the derivative of the softplus is the logistic function
		Assert.assertEquals(new LogSigActivationFunction().activation(1.5), new SoftPlusActivationFunction().deriv(1.5),
				1e-12);
		Assert.assertEquals(new ELUActivationFunction(0.1), new ELUActivationFunction(0.1));
		Assert.assertNotEquals(new ELUActivationFunction(0.1), new ELUActivationFunction(0.2));
		// every derivative is the numerical one
		double h = 1e-6;
		for (double x : new double[] { -1.3, 0.7 }) {
			for (aima.core.learning.neural.ActivationFunction g : new aima.core.learning.neural.ActivationFunction[] {
					new ReLUActivationFunction(), new TanhActivationFunction(), new SoftPlusActivationFunction(),
					new ELUActivationFunction(0.3), new LeakyReLUActivationFunction(0.2) }) {
				Assert.assertEquals((g.activation(x + h) - g.activation(x - h)) / (2 * h), g.deriv(x), 1e-6);
			}
		}
	}
	// edge cases

	@Test
	public void testBackPropagationWithZeroEpochsOnlyDrawsTheWeights() {
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 0, 1 }, "a");
		ds.add(new double[] { 1, 0 }, "b");
		NeuralNetworkLearner nn = new NeuralNetworkLearner(new int[] { 3 }, 0.5, 0, new LogSigActivationFunction(),
				new Random(4));
		nn.train(ds);
		Assert.assertTrue(nn.getLosses().isEmpty());
		Random random = new Random(4);
		for (DenseLayer layer : nn.getNetwork().getLayers())
			for (double[] unit : layer.getWeights())
				for (double w : unit)
					Assert.assertEquals(random.nextDouble() - 0.5, w, 0);
	}

	@Test
	public void testBackPropagationOnASingleExample() {
		// a single class, hence a single output unit, which approaches 1
		NumericDataSet one = new NumericDataSet();
		one.add(new double[] { 1, 2 }, "a");
		NeuralNetworkLearner nn = new NeuralNetworkLearner(new int[] { 3 }, 0.5, 1000, new LogSigActivationFunction(),
				new Random(0));
		nn.train(one);
		Assert.assertEquals(1000, nn.getLosses().size());
		Assert.assertTrue(nn.getLosses().get(999) < nn.getLosses().get(0) / 10);
		Assert.assertEquals(1, nn.outputs(new double[] { 1, 2 }).length);
		Assert.assertTrue(nn.outputs(new double[] { 1, 2 })[0] > 0.9);
		Assert.assertEquals("a", nn.predict(new double[] { -5, 5 }));
	}
}

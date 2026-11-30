package aima.core.learning.neural;

import java.util.Random;

import aima.core.learning.deep.DenseNetworkLearner;
import aima.core.learning.deep.StochasticGradientDescent;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1 (3rd
 * Edition: Figure 18.24).<br>
 * <br>
 *
 * <pre>
 * function BACK-PROP-LEARNING(examples, network) returns a neural network
 *   inputs: examples, a set of examples, each with input vector x and output vector y
 *           network, a multilayer network with L layers, weights w<sub>i,j</sub>, activation function g
 *   local variables: &Delta;, a vector of errors, indexed by network node
 *
 *   repeat
 *      for each weight w<sub>i,j</sub> in network do
 *          w<sub>i,j</sub> &larr; a small random number
 *      for each example (x, y) in examples do
 *          /* Propagate the inputs forward to compute the outputs &#42;/
 *          for each node i in the input layer do
 *              a<sub>i</sub> &larr; x<sub>i</sub>
 *          for l = 2 to L do
 *              for each node j in layer l do
 *                  in<sub>j</sub> &larr; &Sigma;<sub>i</sub> w<sub>i,j</sub> a<sub>i</sub>
 *                  a<sub>j</sub> &larr; g(in<sub>j</sub>)
 *          /* Propagate deltas backward from output layer to input layer &#42;/
 *          for each node j in the output layer do
 *              &Delta;[j] &larr; g'(in<sub>j</sub>) &times; (y<sub>j</sub> - a<sub>j</sub>)
 *          for l = L - 1 to 1 do
 *              for each node i in layer l do
 *                  &Delta;[i] &larr; g'(in<sub>i</sub>) &Sigma;<sub>j</sub> w<sub>i,j</sub> &Delta;[j]
 *          /* Update every weight in network using deltas &#42;/
 *          for each weight w<sub>i,j</sub> in network do
 *              w<sub>i,j</sub> &larr; w<sub>i,j</sub> + &alpha; &times; a<sub>i</sub> &times; &Delta;[j]
 *   until some stopping criterion is satisfied
 *   return network
 * </pre>
 *
 * Figure 18.24 (3rd Edition) The back-propagation algorithm for learning in
 * multilayer networks.<br>
 * <br>
 * Unlike {@link FeedForwardNeuralNetwork}, which has one hidden layer, the
 * network has any number of hidden layers (NeuralNetLearner of aima-python),
 * one output unit for each class (the target is the one-hot vector of the
 * class) and a bias in each unit. The weights start at random values in [-0.5,
 * 0.5] and the stopping criterion is a number of epochs, each a pass over the
 * examples in random order, updating the weights after each example: it is
 * the {@link DenseNetworkLearner} of Chapter 21 trained by stochastic gradient
 * descent with batches of one example. The class predicted is that of the
 * output unit of largest activation.
 *
 * @author Donato Meoli
 */
public class NeuralNetworkLearner extends DenseNetworkLearner {

	public NeuralNetworkLearner(int[] hiddenLayerSizes) {
		this(hiddenLayerSizes, 0.01, 100, new LogSigActivationFunction(), new Random(0));
	}

	public NeuralNetworkLearner(int[] hiddenLayerSizes, double learningRate, int epochs,
			ActivationFunction activation, Random random) {
		super(hiddenLayerSizes, activation, new StochasticGradientDescent(learningRate, epochs, 1, random), random);
	}
}

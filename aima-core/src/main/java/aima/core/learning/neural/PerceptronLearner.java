package aima.core.learning.neural;

import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.6.3 (3rd
 * Edition: Section 18.7.2).<br>
 * <br>
 * A perceptron network, i.e., a network with no hidden layers: one sigmoid
 * unit for each class, connected to the inputs, trained with the gradient
 * update of back-propagation (PerceptronLearner of aima-python). Unlike
 * {@link Perceptron}, it learns from a numeric data set with the classes as
 * targets.
 *
 * @author Donato Meoli
 */
public class PerceptronLearner extends NeuralNetworkLearner {

	public PerceptronLearner() {
		this(0.01, 100, new Random(0));
	}

	public PerceptronLearner(double learningRate, int epochs, Random random) {
		super(new int[0], learningRate, epochs, new LogSigActivationFunction(), random);
	}
}

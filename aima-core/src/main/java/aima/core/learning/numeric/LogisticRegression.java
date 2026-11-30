package aima.core.learning.numeric;

import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.6.5 (3rd
 * Edition: Section 18.6.4).<br>
 * <br>
 * Logistic regression h<sub>w</sub>(x) = 1 / (1 + e<sup>-w &middot; x</sup>),
 * learned by batch gradient descent with the update w<sub>i</sub> &larr;
 * w<sub>i</sub> + &alpha; (y - h<sub>w</sub>(x)) h<sub>w</sub>(x) (1 -
 * h<sub>w</sub>(x)) x<sub>i</sub>.
 *
 * @author Donato Meoli
 */
public class LogisticRegression extends LinearRegression {

	public LogisticRegression() {
		super();
	}

	public LogisticRegression(double learningRate, int epochs, Random random) {
		super(learningRate, epochs, random);
	}

	@Override
	protected double update(double y, double h) {
		return (y - h) * h * (1 - h);
	}

	@Override
	protected double hypothesis(double[] x) {
		return 1 / (1 + Math.exp(-super.hypothesis(x)));
	}
}

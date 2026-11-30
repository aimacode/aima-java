package aima.core.learning.numeric;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Chapter 19 (3rd
 * Edition: Chapter 18).<br>
 * <br>
 * A learner of a numeric data set, which predicts the target of an input
 * vector.
 *
 * @author Donato Meoli
 */
public interface NumericLearner {

	void train(NumericDataSet ds);

	String predict(double[] x);
}

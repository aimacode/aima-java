package aima.core.learning.framework;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.8.3 (3rd
 * Edition: Section 18.10).<br>
 * <br>
 * A learner that takes into account the weights of the examples, as ADABOOST
 * needs: an example of weight 2 counts as two examples of weight 1.
 *
 * @author Donato Meoli
 */
public interface WeightedLearner extends Learner {

	/**
	 * Induces a hypothesis from the examples, the example j counting with the
	 * weight w[j].
	 */
	void train(DataSet ds, double[] w);
}

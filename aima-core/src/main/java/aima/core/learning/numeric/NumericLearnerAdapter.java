package aima.core.learning.numeric;

import java.util.List;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Chapter 19 (3rd
 * Edition: Chapter 18).<br>
 * <br>
 * A numeric learner seen as a {@link Learner} of the learning framework, on the
 * data sets whose input attributes are numeric: the examples are turned into
 * input vectors by {@link NumericDataSet#fromDataSet(DataSet)}, so that the
 * numeric learners can be used where the framework expects a learner, e.g.,
 * in an ensemble or in ADABOOST.
 *
 * @author Donato Meoli
 */
public class NumericLearnerAdapter implements Learner {

	private final NumericLearner learner;
	private List<String> attributes;

	public NumericLearnerAdapter(NumericLearner learner) {
		this.learner = learner;
	}

	@Override
	public void train(DataSet ds) {
		attributes = ds.getNonTargetAttributes();
		learner.train(NumericDataSet.fromDataSet(ds));
	}

	@Override
	public String predict(Example e) {
		return learner.predict(NumericDataSet.toInput(e, attributes));
	}

	@Override
	public int[] test(DataSet ds) {
		int[] results = new int[] { 0, 0 };
		for (Example e : ds.examples) {
			if (e.targetValue().equals(predict(e))) {
				results[0]++;
			} else {
				results[1]++;
			}
		}
		return results;
	}

	public NumericLearner getLearner() {
		return learner;
	}

	@Override
	public String toString() {
		return "NumericLearnerAdapter(" + learner + ")";
	}
}

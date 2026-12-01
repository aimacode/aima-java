package aima.test.core.unit.learning.learners;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.learning.inductive.DecisionTree;
import aima.core.learning.learners.AdaBoostLearner;
import aima.core.learning.learners.StumpLearner;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 * 
 */
public class EnsembleLearningTest {

	private static final String YES = "Yes";

	@Test
	public void testAdaBoostEnablesCollectionOfStumpsToClassifyDataSetAccurately()
			throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		List<DecisionTree> stumps = DecisionTree.getStumpsFor(ds, YES, "No");
		List<Learner> learners = new ArrayList<Learner>();
		for (Object stump : stumps) {
			DecisionTree sl = (DecisionTree) stump;
			StumpLearner stumpLearner = new StumpLearner(sl, "No");
			learners.add(stumpLearner);
		}
		AdaBoostLearner learner = new AdaBoostLearner(learners, ds);
		learner.train(ds);
		int[] result = learner.test(ds);
		Assert.assertEquals(12, result[0]);
		Assert.assertEquals(0, result[1]);
	}

	/** A hypothesis that always predicts the same value. */
	private static Learner constant(String value) {
		return new Learner() {
			public void train(DataSet ds) {
			}

			public String predict(Example e) {
				return value;
			}

			public int[] test(DataSet ds) {
				return new int[] { 0, 0 };
			}
		};
	}

	@Test
	public void testWeightedMajority() throws Exception {
		Example e = DataSetFactory.getRestaurantDataSet().getExample(0);
		Learner yes = constant(YES), no1 = constant("No"), no2 = constant("No");
		List<Learner> learners = Arrays.asList(yes, no1, no2);
		List<String> values = Arrays.asList(YES, "No");
		Map<Learner, Double> weights = new HashMap<>();
		// the two votes for No weigh 0.4 + 0.5 > 0.8
		weights.put(yes, 0.8);
		weights.put(no1, 0.4);
		weights.put(no2, 0.5);
		Assert.assertEquals("No", AdaBoostLearner.weightedMajority(learners, weights, values, e));
		// a heavier single vote wins over the majority
		weights.put(yes, 1.0);
		Assert.assertEquals(YES, AdaBoostLearner.weightedMajority(learners, weights, values, e));
		// in case of ties the first target value wins
		weights.put(yes, 0.9);
		Assert.assertEquals(YES, AdaBoostLearner.weightedMajority(learners, weights, values, e));
	}
}

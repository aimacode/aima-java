package aima.test.core.unit.learning.learners;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.learning.learners.DecisionTreeLearner;
import aima.core.learning.learners.EnsembleLearner;
import aima.core.learning.learners.MajorityLearner;
import aima.core.learning.learners.RandomForestLearner;
import aima.core.learning.learners.ReplicatedWeightedLearner;

/**
 * @author Donato Meoli
 */
public class EnsembleLearnerTest {

	private static List<Character> chars(String s) {
		List<Character> list = new ArrayList<>();
		for (char c : s.toCharArray()) {
			list.add(c);
		}
		return list;
	}

	@Test
	public void testWeightedModeAndReplicate() {
		Assert.assertEquals(Character.valueOf('b'),
				EnsembleLearner.weightedMode(chars("abbaa"), Arrays.asList(1.0, 2.0, 3.0, 1.0, 2.0)));
		Assert.assertEquals(chars("ABBC"), ReplicatedWeightedLearner.weightedReplicate(chars("ABC"),
				Arrays.asList(1.0, 2.0, 1.0), 4, new Random(0)));
		List<Character> sample = ReplicatedWeightedLearner.weightedReplicate(chars("ABC"),
				Arrays.asList(1.0, 1.0, 1.0), 4, new Random(0));
		Assert.assertEquals(4, sample.size());
		Assert.assertEquals(3, new HashSet<>(sample).size());
		Assert.assertEquals("a", EnsembleLearner.vote(Arrays.asList("a", "b", "b", "a")));
	}

	@Test
	public void testEnsemble() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		List<Learner> learners = Arrays.asList(new DecisionTreeLearner(), new DecisionTreeLearner(),
				new MajorityLearner());
		EnsembleLearner ensemble = new EnsembleLearner(learners);
		ensemble.train(ds);
		Assert.assertArrayEquals(new int[] { 12, 0 }, ensemble.test(ds));
		Assert.assertEquals(3, ensemble.getLearners().size());
	}

	@Test
	public void testReplicatedWeightedLearner() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		// with uniform weights every example is replicated once
		ReplicatedWeightedLearner learner = new ReplicatedWeightedLearner(new DecisionTreeLearner(), new Random(0));
		double[] w = new double[ds.size()];
		Arrays.fill(w, 1.0 / ds.size());
		learner.train(ds, w);
		Assert.assertArrayEquals(new int[] { 12, 0 }, learner.test(ds));
	}

	@Test
	public void testRandomForest() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		RandomForestLearner forest = new RandomForestLearner(5, 0.7, new Random(3));
		forest.train(ds);
		Assert.assertEquals(5, forest.getTrees().size());
		for (Example e : ds.examples) {
			Assert.assertTrue(Arrays.asList("Yes", "No").contains(forest.predict(e)));
		}
		int[] results = forest.test(ds);
		Assert.assertEquals(12, results[0] + results[1]);
		Assert.assertTrue(results[0] >= 4);
	}
}

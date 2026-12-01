package aima.test.core.unit.learning.learners;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.learners.NaiveBayesLearner;
import aima.core.learning.learners.SimpleNaiveBayes;
import aima.core.probability.util.CountingProbDist;
import aima.core.util.datastructure.Pair;

/**
 * @author Donato Meoli
 */
public class NaiveBayesLearnerTest {

	@Test
	public void testNaiveBayesOnTheRestaurantExamples() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		NaiveBayesLearner nb = new NaiveBayesLearner();
		nb.train(ds);
		// the predictions of aima-python, wrong on x4 and x12
		String[] expected = { "Yes", "No", "Yes", "No", "No", "Yes", "No", "Yes", "No", "No", "No", "No" };
		for (int i = 0; i < expected.length; i++) {
			Assert.assertEquals(expected[i], nb.predict(ds.getExample(i)));
		}
		Assert.assertArrayEquals(new int[] { 10, 2 }, nb.test(ds));
		// P(Yes) prod P(x_i | Yes) for x1, with add-one smoothing; it is 4 / 5
		// of the 0.0002260561342592593 of aima-python, as in restaurant.csv of
		// aima-java x4 has Raining = Yes, so P(Raining = No | Yes) = 4 / 8
		// instead of 5 / 8
		Assert.assertEquals(0.0002260561342592593 * 4 / 5, nb.classProbability("Yes", ds.getExample(0)), 1e-15);
	}

	private static CountingProbDist<Character> dist(int a, int b, int c) {
		List<Character> observations = new ArrayList<>();
		for (int i = 0; i < a; i++) {
			observations.add('a');
		}
		for (int i = 0; i < b; i++) {
			observations.add('b');
		}
		for (int i = 0; i < c; i++) {
			observations.add('c');
		}
		return new CountingProbDist<>(observations);
	}

	private static List<Character> chars(String s) {
		List<Character> list = new ArrayList<>();
		for (char c : s.toCharArray()) {
			list.add(c);
		}
		return list;
	}

	@Test
	public void testSimpleNaiveBayes() {
		// as test_naive_bayes of aima-python
		LinkedHashMap<String, Pair<Double, CountingProbDist<Character>>> classes = new LinkedHashMap<>();
		classes.put("First", new Pair<>(0.5, dist(50, 30, 15)));
		classes.put("Second", new Pair<>(0.3, dist(30, 45, 20)));
		classes.put("Third", new Pair<>(0.2, dist(20, 20, 35)));
		SimpleNaiveBayes<Character> nb = new SimpleNaiveBayes<>(classes);
		Assert.assertEquals("First", nb.predict(chars("aab")));
		Assert.assertEquals("Second", nb.predict(chars("bb")));
		Assert.assertEquals("Third", nb.predict(chars("ccbcc")));
	}

	// edge cases

	@Test
	public void testSingleExampleAndSingleClass() throws Exception {
		DataSet all = DataSetFactory.getRestaurantDataSet();
		DataSet one = all.emptyDataSet();
		one.add(all.getExample(0));
		NaiveBayesLearner nb = new NaiveBayesLearner();
		nb.train(one);
		// only the class of the example has a positive probability
		Assert.assertEquals(all.getExample(0).targetValue(), nb.predict(all.getExample(5)));
	}
}

package aima.test.core.unit.learning.numeric;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.numeric.GaussianNaiveBayesLearner;
import aima.core.learning.numeric.NumericDataSet;

/**
 * @author Donato Meoli
 */
public class GaussianNaiveBayesLearnerTest {

	@Test
	public void testGaussianNaiveBayesOnIris() {
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		GaussianNaiveBayesLearner nb = new GaussianNaiveBayesLearner();
		nb.train(iris);
		// the means and deviations of test_means_and_deviation of aima-python
		Assert.assertEquals(5.006, nb.getMean("setosa", 0), 1e-3);
		Assert.assertEquals(5.936, nb.getMean("versicolor", 0), 1e-3);
		Assert.assertEquals(6.588, nb.getMean("virginica", 0), 1e-3);
		Assert.assertEquals(0.352, nb.getDeviation("setosa", 0), 1e-3);
		Assert.assertEquals(0.516, nb.getDeviation("versicolor", 0), 1e-3);
		Assert.assertEquals(0.636, nb.getDeviation("virginica", 0), 1e-3);
		Assert.assertEquals("setosa", nb.predict(new double[] { 5, 3, 1, 0.1 }));
		Assert.assertEquals("versicolor", nb.predict(new double[] { 6, 5, 3, 1.5 }));
		Assert.assertEquals("virginica", nb.predict(new double[] { 7, 3, 6.5, 2 }));
		Assert.assertEquals(0.04, iris.errorRatio(nb), 1e-9);
		Assert.assertEquals(1 / Math.sqrt(2 * Math.PI), GaussianNaiveBayesLearner.gaussian(0, 1, 0), 1e-12);
	}

	// edge cases

	@Test
	public void testSingleClass() {
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 1, 2 }, "x");
		ds.add(new double[] { 2, 3 }, "x");
		GaussianNaiveBayesLearner nb = new GaussianNaiveBayesLearner();
		nb.train(ds);
		Assert.assertEquals("x", nb.predict(new double[] { 100, -100 }));
		Assert.assertEquals(1.5, nb.getMean("x", 0), 1e-12);
	}
	@Test
	public void testSingleExample() {
		// the mean of each attribute is the example itself, and its class is
		// predicted everywhere
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 4, -1 }, "only");
		GaussianNaiveBayesLearner nb = new GaussianNaiveBayesLearner();
		nb.train(ds);
		Assert.assertEquals(4, nb.getMean("only", 0), 0);
		Assert.assertEquals(-1, nb.getMean("only", 1), 0);
		Assert.assertEquals("only", nb.predict(new double[] { 4, -1 }));
		Assert.assertEquals("only", nb.predict(new double[] { 50, 50 }));
	}
}

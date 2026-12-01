package aima.test.core.unit.learning.numeric;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.learning.learners.AdaBoostLearner;
import aima.core.learning.learners.ReplicatedWeightedLearner;
import aima.core.learning.neural.PerceptronLearner;
import aima.core.learning.numeric.Kernel;
import aima.core.learning.numeric.KNearestNeighborsLearner;
import aima.core.learning.numeric.LinearRegression;
import aima.core.learning.numeric.LogisticRegression;
import aima.core.learning.numeric.MultiClassLearner;
import aima.core.learning.numeric.NumericDataSet;
import aima.core.learning.numeric.NumericLearner;
import aima.core.learning.numeric.NumericLearnerAdapter;
import aima.core.learning.numeric.SVC;
import aima.core.learning.numeric.SVR;
import aima.core.learning.numeric.SyntheticDataSets;

/**
 * @author Donato Meoli
 */
public class NumericLearnersTest {

	static final double[][] IRIS_TESTS_X = { { 5.0, 3.1, 0.9, 0.1 }, { 5.1, 3.5, 1.0, 0.0 }, { 4.9, 3.3, 1.1, 0.1 },
			{ 6.0, 3.0, 4.0, 1.1 }, { 6.1, 2.2, 3.5, 1.0 }, { 5.9, 2.5, 3.3, 1.1 }, { 7.5, 4.1, 6.2, 2.3 },
			{ 7.3, 4.0, 6.1, 2.4 }, { 7.0, 3.3, 6.1, 2.5 } };
	static final String[] IRIS_TESTS_Y = { "setosa", "setosa", "setosa", "versicolor", "versicolor", "versicolor",
			"virginica", "virginica", "virginica" };

	/**
	 * @return the fraction of the iris tests of aima-python that the learner
	 *         gets right (GRADE-LEARNER of aima-python).
	 */
	public static double grade(NumericLearner learner) {
		int right = 0;
		for (int i = 0; i < IRIS_TESTS_X.length; i++) {
			if (learner.predict(IRIS_TESTS_X[i]).equals(IRIS_TESTS_Y[i])) {
				right++;
			}
		}
		return (double) right / IRIS_TESTS_X.length;
	}

	@Test
	public void testIrisDataSet() {
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		Assert.assertEquals(150, iris.size());
		Assert.assertEquals(4, iris.inputSize());
		Assert.assertArrayEquals(new double[] { 5.1, 3.5, 1.4, 0.2 }, iris.getInput(0), 0);
		Assert.assertEquals("setosa", iris.getTarget(0));
		Assert.assertEquals(Arrays.asList("setosa", "versicolor", "virginica"), iris.getClasses());
		Assert.assertEquals(iris, NumericDataSet.getIrisDataSet());
		Assert.assertEquals(iris.hashCode(), NumericDataSet.getIrisDataSet().hashCode());
		Assert.assertEquals(2, iris.subset(0, 149).size());
		NumericDataSet parsed = NumericDataSet.parseCsv(Arrays.asList("5.1,3.5,1.4,0.2,setosa", "", "1,2,3,4,x"));
		Assert.assertEquals(2, parsed.size());
		Assert.assertEquals(iris.subset(0).getInput(0)[2], parsed.getInput(0)[2], 0);
	}

	@Test
	public void testKNearestNeighbors() {
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		KNearestNeighborsLearner knn = new KNearestNeighborsLearner(3);
		knn.train(iris);
		Assert.assertEquals("setosa", knn.predict(new double[] { 5, 3, 1, 0.1 }));
		Assert.assertEquals("virginica", knn.predict(new double[] { 7.5, 4, 6, 2 }));
		Assert.assertEquals(1.0, grade(knn), 0);
		Assert.assertTrue(iris.errorRatio(knn) < 0.1);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testKNearestNeighborsNeedsANeighbor() {
		new KNearestNeighborsLearner(0);
	}

	@Test
	public void testLinearRegressionByGradientDescent() {
		List<double[]> X = new ArrayList<>();
		List<Double> y = new ArrayList<>();
		for (int i = 0; i <= 10; i++) {
			X.add(new double[] { i / 10.0 });
			y.add(2 * i / 10.0 + 1);
		}
		LinearRegression h = new LinearRegression(0.5, 2000, new Random(1));
		h.train(X, y);
		Assert.assertEquals(1, h.getWeights()[0], 1e-6);
		Assert.assertEquals(2, h.getWeights()[1], 1e-6);
		Assert.assertEquals(2, h.predict(new double[] { 0.5 }), 1e-6);
		double[] predicted = new double[X.size()];
		double[] truth = new double[X.size()];
		for (int i = 0; i < X.size(); i++) {
			predicted[i] = h.predict(X.get(i));
			truth[i] = y.get(i);
		}
		Assert.assertEquals(1, NumericDataSet.r2Score(predicted, truth), 1e-9);

		// on iris, with the classes as numbers, it gives a number
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		List<String> classes = iris.getClasses();
		NumericDataSet numbered = new NumericDataSet();
		for (int i = 0; i < iris.size(); i++) {
			numbered.add(iris.getInput(i), Integer.toString(classes.indexOf(iris.getTarget(i))));
		}
		LinearRegression linear = new LinearRegression();
		linear.train(numbered);
		Assert.assertFalse(Double.isNaN(linear.predict(iris.getInput(0))));
		LogisticRegression logistic = new LogisticRegression();
		logistic.train(numbered);
		Assert.assertFalse(Double.isNaN(logistic.predict(iris.getInput(0))));
	}

	@Test
	public void testLogisticRegressionSeparatesTheClasses() {
		List<double[]> X = new ArrayList<>();
		for (double v : new double[] { -2, -1.5, -1, -0.5, 0.5, 1, 1.5, 2 }) {
			X.add(new double[] { v });
		}
		List<Double> y = Arrays.asList(0.0, 0.0, 0.0, 0.0, 1.0, 1.0, 1.0, 1.0);
		LogisticRegression h = new LogisticRegression(1, 1000, new Random(1));
		h.train(X, y);
		Assert.assertTrue(h.predict(new double[] { -1.0 }) < 0.05);
		Assert.assertTrue(h.predict(new double[] { 1.0 }) > 0.95);
		double middle = h.predict(new double[] { 0.0 });
		Assert.assertTrue(middle > 0.45 && middle < 0.55);
	}

	@Test
	public void testSupportVectorMachines() {
		NumericDataSet iris = NumericDataSet.getIrisDataSet();
		MultiClassLearner ovr = new MultiClassLearner(new SVC());
		ovr.train(iris);
		Assert.assertEquals(1.0, grade(ovr), 0);
		Assert.assertTrue(iris.errorRatio(ovr) < 0.1);
		MultiClassLearner ovo = new MultiClassLearner(new SVC(), false);
		ovo.train(iris);
		Assert.assertEquals(1.0, grade(ovo), 0);

		// xor with the Gaussian kernel
		List<double[]> X = Arrays.asList(new double[] { 0, 0 }, new double[] { 1, 1 }, new double[] { 0, 1 },
				new double[] { 1, 0 });
		List<Double> y = Arrays.asList(-1.0, -1.0, 1.0, 1.0);
		SVC xor = new SVC(Kernel.rbf(1), 10).fit(X, y);
		for (int j = 0; j < 4; j++) {
			Assert.assertEquals(y.get(j), xor.predict(X.get(j)), 0);
		}
		Assert.assertEquals(4, xor.getSupportVectors().size());
	}

	@Test
	public void testSupportVectorRegression() {
		// the flattest line within 0.1 of y = 2x + 1 on [0, 1]
		List<double[]> X = new ArrayList<>();
		List<Double> y = new ArrayList<>();
		for (int i = 0; i <= 10; i++) {
			X.add(new double[] { i / 10.0 });
			y.add(2 * i / 10.0 + 1);
		}
		SVR svr = new SVR(Kernel.linear(), 10, 0.1).fit(X, y);
		Assert.assertEquals(1.1, svr.predict(new double[] { 0.0 }), 1e-6);
		Assert.assertEquals(2.9, svr.predict(new double[] { 1.0 }), 1e-6);
		Assert.assertEquals(9, Kernel.polynomial(2, 1).apply(new double[] { 1, 1 }, new double[] { 1, 1 }), 1e-12);
		Assert.assertEquals(Math.exp(-2), Kernel.rbf(1).apply(new double[] { 0, 0 }, new double[] { 1, 1 }), 1e-12);
	}

	@Test
	public void testSyntheticDataSets() {
		Random random = new Random(0);
		NumericDataSet majority = SyntheticDataSets.majority(7, 100, random);
		Assert.assertEquals(100, majority.size());
		Assert.assertEquals(7, majority.inputSize());
		for (int j = 0; j < majority.size(); j++) {
			double ones = Arrays.stream(majority.getInput(j)).sum();
			Assert.assertEquals(ones > 3.5 ? "1" : "0", majority.getTarget(j));
		}
		NumericDataSet xor = SyntheticDataSets.xor(50, random);
		for (int j = 0; j < xor.size(); j++) {
			double[] x = xor.getInput(j);
			Assert.assertEquals(x[0] != x[1] ? "1" : "0", xor.getTarget(j));
		}
		NumericDataSet continuous = SyntheticDataSets.continuousXor(50, random);
		for (int j = 0; j < continuous.size(); j++) {
			double[] x = continuous.getInput(j);
			Assert.assertTrue(x[0] >= 0 && x[0] < 2 && x[1] >= 0 && x[1] < 2);
		}
		// k-NN learns the continuous xor from enough examples
		KNearestNeighborsLearner knn = new KNearestNeighborsLearner(1);
		knn.train(SyntheticDataSets.continuousXor(400, random));
		Assert.assertTrue(continuous.errorRatio(knn) < 0.15);

		DataSet restaurant = SyntheticDataSets.syntheticRestaurant(20, random);
		Assert.assertEquals(20, restaurant.size());
		for (Example e : restaurant.examples) {
			Assert.assertEquals(SyntheticDataSets.waitingDecisionTree().predict(e), e.targetValue());
		}
	}

	@Test
	public void testAccuracyScore() {
		Assert.assertEquals(0.75, NumericDataSet.accuracyScore(Arrays.asList("a", "b", "a", "a"),
				Arrays.asList("a", "b", "b", "a")), 1e-12);
	}

	@Test
	public void testAdaBoostOfWeightedPerceptrons() throws Exception {
		// as test_ada_boost of aima-python: ADABOOST of 5 perceptrons, each
		// learning from the examples replicated by their weights
		DataSet iris = DataSetFactory.getIrisDataSet();
		List<Learner> learners = new ArrayList<>();
		for (int k = 0; k < 5; k++) {
			learners.add(new ReplicatedWeightedLearner(
					new NumericLearnerAdapter(new PerceptronLearner(0.01, 100, new Random(k))), new Random(k)));
		}
		AdaBoostLearner ada = new AdaBoostLearner(learners, iris);
		ada.train(iris);
		int[] results = ada.test(iris);
		Assert.assertEquals(150, results[0] + results[1]);
		Assert.assertTrue(results[1] / 150.0 < 0.25);
		NumericLearner asNumeric = new NumericLearner() {
			@Override
			public void train(NumericDataSet ds) {
			}

			@Override
			public String predict(double[] x) {
				return ada.predict(example(x));
			}
		};
		Assert.assertTrue(grade(asNumeric) > 2.0 / 3);
	}

	private static Example example(double[] x) {
		StringBuilder line = new StringBuilder();
		for (double v : x) {
			line.append(v).append(',');
		}
		line.append("setosa");
		return DataSetFactory.exampleFromString(line.toString(), DataSetFactory.createIrisDataSetSpec(), ",");
	}

	// edge cases

	@Test
	public void testOneNearestNeighborRepeatsTheTrainingSet() {
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 0, 0 }, "a");
		ds.add(new double[] { 1, 1 }, "b");
		ds.add(new double[] { 5, 5 }, "c");
		KNearestNeighborsLearner knn = new KNearestNeighborsLearner(1);
		knn.train(ds);
		for (int i = 0; i < ds.size(); i++)
			Assert.assertEquals(ds.getTarget(i), knn.predict(ds.getInput(i)));
	}

	@Test
	public void testSingleTrainingExample() {
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 2, 3 }, "only");
		KNearestNeighborsLearner knn = new KNearestNeighborsLearner(1);
		knn.train(ds);
		Assert.assertEquals("only", knn.predict(new double[] { -7, 40 }));
	}

	@Test
	public void testLinearRegressionOnAConstant() {
		List<double[]> X = Arrays.asList(new double[] { 0 }, new double[] { 1 }, new double[] { 2 });
		List<Double> y = Arrays.asList(4.0, 4.0, 4.0);
		LinearRegression h = new LinearRegression(0.5, 3000, new Random(2));
		h.train(X, y);
		Assert.assertEquals(4.0, h.predict(new double[] { 10 }), 1e-3);
	}
	@Test
	public void testRegressionOfASingleExample() {
		// gradient descent fits the single example exactly
		List<double[]> X = Collections.singletonList(new double[] { 2 });
		LinearRegression linear = new LinearRegression(0.1, 2000, new Random(0));
		linear.train(X, Collections.singletonList(5.0));
		Assert.assertEquals(5.0, linear.predict(new double[] { 2 }), 1e-6);
		LogisticRegression logistic = new LogisticRegression(1, 2000, new Random(0));
		logistic.train(X, Collections.singletonList(1.0));
		Assert.assertTrue(logistic.predict(new double[] { 2 }) > 0.95);
	}

	@Test
	public void testRegressionAfterZeroEpochsKeepsTheInitialWeights() {
		List<double[]> X = Arrays.asList(new double[] { 0, 1 }, new double[] { 1, 0 });
		List<Double> y = Arrays.asList(1.0, 0.0);
		for (LinearRegression h : new LinearRegression[] { new LinearRegression(0.1, 0, new Random(4)),
				new LogisticRegression(0.1, 0, new Random(4)) }) {
			h.train(X, y);
			Random random = new Random(4);
			for (double w : h.getWeights())
				Assert.assertEquals(random.nextDouble() - 0.5, w, 0);
		}
	}

	@Test
	public void testKNearestNeighborsTies() {
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 1 }, "b");
		ds.add(new double[] { -1 }, "a");
		ds.add(new double[] { 3 }, "a");
		ds.add(new double[] { 4 }, "c");
		// the two nearest of 0 are at the same distance: the tie is broken by
		// the order of the data set, so the 1-nearest neighbor is "b"
		Assert.assertEquals("b", predict(new KNearestNeighborsLearner(1), ds, 0));
		// one vote each: the class of the nearest neighbor wins
		Assert.assertEquals("b", predict(new KNearestNeighborsLearner(2), ds, 0));
		// two votes against one
		Assert.assertEquals("a", predict(new KNearestNeighborsLearner(3), ds, 0));
		// a k larger than the data set uses all the examples
		Assert.assertEquals("a", predict(new KNearestNeighborsLearner(10), ds, 0));
	}

	private static String predict(KNearestNeighborsLearner knn, NumericDataSet ds, double x) {
		knn.train(ds);
		return knn.predict(new double[] { x });
	}

	@Test
	public void testSupportVectorMachineOfTwoPoints() {
		// the maximum-margin separator of (0, 0) and (2, 0) is x1 = 1, i.e.,
		// w = (1, 0) and b = -1, with both points as support vectors
		List<double[]> X = Arrays.asList(new double[] { 0, 0 }, new double[] { 2, 0 });
		SVC svc = new SVC(Kernel.linear(), 10).fit(X, Arrays.asList(-1.0, 1.0));
		Assert.assertEquals(2, svc.getSupportVectors().size());
		Assert.assertEquals(-1, svc.getIntercept(), 1e-6);
		Assert.assertEquals(-1, svc.predictScore(new double[] { 0, 5 }), 1e-6);
		Assert.assertEquals(1, svc.predictScore(new double[] { 2, -5 }), 1e-6);
		Assert.assertEquals(0, svc.predictScore(new double[] { 1, 3 }), 1e-6);
		// a single example has no separator to find: it is no support vector,
		// and its class is predicted everywhere
		SVC one = new SVC().fit(Collections.singletonList(new double[] { 1, 1 }), Collections.singletonList(1.0));
		Assert.assertTrue(one.getSupportVectors().isEmpty());
		Assert.assertEquals(1, one.predict(new double[] { -30, 4 }), 0);
	}

	@Test
	public void testSupportVectorRegressionEdgeCases() {
		// a single example: the flattest function in its tube is a constant
		// within epsilon of its target
		SVR one = new SVR(Kernel.linear(), 10, 0.1).fit(Collections.singletonList(new double[] { 1 }),
				Collections.singletonList(3.0));
		for (double x : new double[] { -5, 1, 8 })
			Assert.assertEquals(3, one.predict(new double[] { x }), 0.1 + 1e-6);
		// all the targets already lie in the tube of the flat function 0: no
		// support vector is needed, and 0 is predicted
		List<double[]> X = Arrays.asList(new double[] { 0 }, new double[] { 1 }, new double[] { 2 });
		SVR flat = new SVR(Kernel.linear(), 10, 0.5).fit(X, Arrays.asList(0.2, -0.1, 0.3));
		Assert.assertTrue(flat.getSupportVectors().isEmpty());
		for (double[] x : X)
			Assert.assertEquals(0, flat.predict(x), 0.5);
	}

	@Test
	public void testPerceptronEdgeCases() {
		// after 0 epochs the weights are the initial draws
		NumericDataSet ds = new NumericDataSet();
		ds.add(new double[] { 0, 1 }, "a");
		ds.add(new double[] { 1, 0 }, "b");
		PerceptronLearner untrained = new PerceptronLearner(0.1, 0, new Random(3));
		untrained.train(ds);
		Random random = new Random(3);
		for (double[] unit : untrained.getNetwork().getLayers().get(0).getWeights())
			for (double w : unit)
				Assert.assertEquals(random.nextDouble() - 0.5, w, 0);
		// a single class: one output unit, whose class is always predicted
		NumericDataSet single = new NumericDataSet();
		single.add(new double[] { 0, 1 }, "a");
		single.add(new double[] { 5, 2 }, "a");
		PerceptronLearner perceptron = new PerceptronLearner(0.1, 10, new Random(0));
		perceptron.train(single);
		Assert.assertEquals(1, perceptron.outputs(new double[] { 1, 1 }).length);
		Assert.assertEquals("a", perceptron.predict(new double[] { -9, 9 }));
		// a single example of two inputs is fitted: its output unit approaches 1
		NumericDataSet example = new NumericDataSet();
		example.add(new double[] { 1, 2 }, "a");
		PerceptronLearner fitted = new PerceptronLearner(1, 500, new Random(0));
		fitted.train(example);
		Assert.assertTrue(fitted.outputs(new double[] { 1, 2 })[0] > 0.95);
	}
}

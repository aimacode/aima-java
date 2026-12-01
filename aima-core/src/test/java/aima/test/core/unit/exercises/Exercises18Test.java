package aima.test.core.unit.exercises;

import aima.core.gametheory.NormalFormGame;
import aima.core.learning.deep.DenseLayer;
import aima.core.learning.deep.DenseNetwork;
import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.DataSetSpecification;
import aima.core.learning.framework.Example;
import aima.core.learning.inductive.DLTestFactory;
import aima.core.learning.learners.DecisionListLearner;
import aima.core.learning.learners.DecisionTreeLearner;
import aima.core.learning.learners.MajorityLearner;
import aima.core.learning.neural.HardLimitActivationFunction;
import aima.core.learning.neural.LogSigActivationFunction;
import aima.core.learning.neural.NeuralNetworkLearner;
import aima.core.learning.numeric.Kernel;
import aima.core.learning.numeric.NumericDataSet;
import aima.core.learning.numeric.SVC;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Tests for the exercises of chapter 18 (Learning from Examples).
 */
public class Exercises18Test {

	/** A data set of binary attributes A1..An and the target y, from rows of 0/1 values. */
	private static DataSet binaryDataSet(int[][] rows) {
		int n = rows[0].length - 1;
		DataSetSpecification spec = new DataSetSpecification();
		for (int i = 1; i <= n; i++)
			spec.defineStringAttribute("A" + i, new String[] { "0", "1" });
		spec.defineStringAttribute("y", new String[] { "0", "1" });
		spec.setTarget("y");
		DataSet ds = new DataSet(spec);
		for (int[] row : rows) {
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < row.length; i++)
				sb.append(i > 0 ? "," : "").append(row[i]);
			ds.add(DataSetFactory.exampleFromString(sb.toString(), spec, ","));
		}
		return ds;
	}

	private static double entropy(double p) {
		return p <= 0 || p >= 1 ? 0 : -(p * Math.log(p) + (1 - p) * Math.log(1 - p)) / Math.log(2);
	}

	/** Information gain of attribute i (0-based) on the rows, computed directly. */
	private static double gain(int[][] rows, int i) {
		int n = rows.length, y = rows[0].length - 1;
		double pos = 0;
		for (int[] r : rows)
			pos += r[y];
		double remainder = 0;
		for (int v = 0; v <= 1; v++) {
			double count = 0, p = 0;
			for (int[] r : rows)
				if (r[i] == v) {
					count++;
					p += r[y];
				}
			if (count > 0)
				remainder += count / n * entropy(p / count);
		}
		return entropy(pos / n) - remainder;
	}

	// 18-Learning-From-Examples/ex_8
	@Test
	public void testCh18Ex08() {
		int[][] rows = { { 1, 0, 0, 0 }, { 1, 0, 1, 0 }, { 0, 1, 0, 0 }, { 1, 1, 1, 1 }, { 1, 1, 0, 1 } };
		DataSet ds = binaryDataSet(rows);
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), learner.predict(e));
		int best = 0;
		for (int i = 1; i < 3; i++)
			if (gain(rows, i) > gain(rows, best))
				best = i;
		Assert.assertEquals("A" + (best + 1), learner.getDecisionTree().getAttributeName());
		for (int i = 0; i < 3; i++)
			Assert.assertEquals(gain(rows, i), ds.calculateGainFor("A" + (i + 1)), 1e-9);
	}

	// 18-Learning-From-Examples/ex_14
	@Test
	public void testCh18Ex14() {
		int[][] rows = new int[200][];
		for (int i = 0; i < 200; i++)
			rows[i] = new int[] { i % 2, i < 100 ? 1 : 0 };
		DataSet all = binaryDataSet(rows);
		int correct = 0;
		for (int k = 0; k < all.size(); k++) {
			DataSet train = all.emptyDataSet();
			for (int i = 0; i < all.size(); i++)
				if (i != k)
					train.add(all.getExample(i));
			Example held = all.getExample(k);
			MajorityLearner plurality = new MajorityLearner();
			plurality.train(train);
			if (plurality.predict(held).equals(held.targetValue()))
				correct++;
		}
		// the held-out class is always the minority of the other 199 examples
		Assert.assertEquals(0, correct);
	}

	// 18-Learning-From-Examples/ex_16
	@Test
	public void testCh18Ex16() {
		int[][] rows = { { 1, 0, 0, 0, 1 }, { 1, 0, 1, 1, 1 }, { 0, 1, 0, 0, 1 }, { 0, 1, 1, 0, 0 },
				{ 1, 1, 0, 1, 1 }, { 0, 1, 0, 1, 0 }, { 0, 0, 1, 1, 1 }, { 0, 0, 1, 0, 0 } };
		DataSet ds = binaryDataSet(rows);
		DecisionListLearner learner = new DecisionListLearner("1", "0", new DLTestFactory());
		learner.train(ds);
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), learner.predict(e));
	}

	// 18-Learning-From-Examples/ex_22
	@Test
	public void testCh18Ex22() {
		double[][] xs = { { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } };
		List<double[]> mapped = new ArrayList<>();
		List<Double> labels = new ArrayList<>();
		for (double[] x : xs) {
			mapped.add(new double[] { x[0], x[0] * x[1] });
			labels.add(x[0] * x[1] > 0 ? -1.0 : 1.0); // XOR of the signs
		}
		SVC svc = new SVC(Kernel.linear(), 1000).fit(mapped, labels);
		for (int j = 0; j < 4; j++)
			Assert.assertEquals(labels.get(j), svc.predict(mapped.get(j)), 0.0);
		// the weights of the linear separator, read off the score
		double b = svc.predictScore(new double[] { 0, 0 });
		double w1 = svc.predictScore(new double[] { 1, 0 }) - b, w2 = svc.predictScore(new double[] { 0, 1 }) - b;
		double norm = Math.hypot(w1, w2);
		double margin = 1 / norm;
		for (double[] sv : svc.getSupportVectors())
			Assert.assertEquals(margin, Math.abs(svc.predictScore(sv)) / norm, 1e-3);
		for (double[] x : mapped)
			Assert.assertTrue(Math.abs(svc.predictScore(x)) / norm >= margin - 1e-3);
		Assert.assertEquals(1.0, margin, 1e-3);
	}

	/** A dense layer with the given weights, the bias last. */
	private static DenseLayer layer(double[][] weights, aima.core.learning.neural.ActivationFunction g) {
		DenseLayer l = new DenseLayer(weights[0].length - 1, weights.length, g, new Random(0));
		for (int j = 0; j < weights.length; j++)
			System.arraycopy(weights[j], 0, l.getWeights()[j], 0, weights[j].length);
		return l;
	}

	// 18-Learning-From-Examples/ex_24
	@Test
	public void testCh18Ex24() {
		HardLimitActivationFunction step = new HardLimitActivationFunction();
		// OR and AND hidden units, then OR and not AND
		DenseNetwork xor = new DenseNetwork(Arrays.asList(layer(new double[][] { { 1, 1, -0.5 }, { 1, 1, -1.5 } }, step),
				layer(new double[][] { { 1, -1, -0.5 } }, step)));
		NumericDataSet data = new NumericDataSet();
		for (int a = 0; a <= 1; a++)
			for (int b = 0; b <= 1; b++) {
				double[] x = { a, b };
				Assert.assertEquals(a ^ b, xor.forward(x)[0], 0.0);
				data.add(x, String.valueOf(a ^ b));
			}
		NeuralNetworkLearner learner = new NeuralNetworkLearner(new int[] { 4 }, 0.5, 4000,
				new LogSigActivationFunction(), new Random(1));
		learner.train(data);
		for (int i = 0; i < 4; i++)
			Assert.assertEquals(data.getTarget(i), learner.predict(data.getInput(i)));
	}

	// 18-Learning-From-Examples/ex_25
	@Test
	public void testCh18Ex25() {
		// the hard-threshold perceptron rule on 4-input parity, from weights 0.1
		double[] w = { 0.1, 0.1, 0.1, 0.1, 0.1 }; // the last one is the bias
		boolean everPerfect = false;
		for (int epoch = 0; epoch < 200; epoch++) {
			int correct = 0;
			for (int m = 0; m < 16; m++) {
				double[] x = { m & 1, (m >> 1) & 1, (m >> 2) & 1, (m >> 3) & 1, 1 };
				int y = Integer.bitCount(m) % 2;
				double in = 0;
				for (int i = 0; i < 5; i++)
					in += w[i] * x[i];
				int out = in >= 0 ? 1 : 0;
				if (out == y)
					correct++;
				for (int i = 0; i < 5; i++)
					w[i] += 0.1 * (y - out) * x[i];
			}
			everPerfect |= correct == 16;
		}
		Assert.assertFalse(everPerfect);
		// indeed no linear separator exists
		Assert.assertFalse(linearlySeparable(parityRows()));
	}

	private static int[][] parityRows() {
		int[][] rows = new int[16][];
		for (int m = 0; m < 16; m++)
			rows[m] = new int[] { m & 1, (m >> 1) & 1, (m >> 2) & 1, (m >> 3) & 1, Integer.bitCount(m) % 2 };
		return rows;
	}

	/**
	 * Linear separability by linear programming: with w = u - v and the bias
	 * c = p - q, all of them in [0, 100], maximize d subject to
	 * d - (2y - 1)(w . x + c) <= 0 for every row and d <= 1; the rows are
	 * separable exactly when the optimum d is positive.
	 */
	private static boolean linearlySeparable(int[][] rows) {
		int n = rows[0].length - 1;
		int vars = 2 * (n + 1) + 1; // u and p, v and q, d
		int m = rows.length + 1 + 2 * (n + 1);
		double[][] a = new double[m][vars];
		double[] b = new double[m];
		for (int r = 0; r < rows.length; r++) {
			double s = 2 * rows[r][n] - 1;
			for (int i = 0; i <= n; i++) {
				double xi = i < n ? rows[r][i] : 1;
				a[r][i] = -s * xi;
				a[r][n + 1 + i] = s * xi;
			}
			a[r][vars - 1] = 1;
		}
		a[rows.length][vars - 1] = 1;
		b[rows.length] = 1;
		for (int i = 0; i < 2 * (n + 1); i++) {
			a[rows.length + 1 + i][i] = 1;
			b[rows.length + 1 + i] = 100;
		}
		double[] c = new double[vars];
		c[vars - 1] = 1;
		return NormalFormGame.simplex(a, b, c).getValue() > 1e-9;
	}

	// 18-Learning-From-Examples/ex_27
	@Test
	public void testCh18Ex27() {
		int[][] cols = { { 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0 }, { 0, 0, 0, 1, 1, 0, 0, 1, 1, 0, 1, 0, 1, 1 },
				{ 1, 1, 1, 0, 1, 0, 0, 1, 1, 0, 0, 0, 1, 1 }, { 0, 1, 0, 0, 1, 0, 0, 1, 0, 1, 1, 1, 0, 1 },
				{ 0, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 0, 1, 0 }, { 0, 0, 0, 1, 0, 1, 0, 1, 1, 0, 1, 1, 1, 0 },
				{ 1, 1, 1, 1, 1, 1, 0, 1, 0, 0, 0, 0, 0, 0 } };
		int[][] rows = new int[14][7];
		for (int r = 0; r < 14; r++)
			for (int c = 0; c < 7; c++)
				rows[r][c] = cols[c][r];
		DataSet ds = binaryDataSet(rows);
		DecisionTreeLearner tree = new DecisionTreeLearner();
		tree.train(ds);
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), tree.predict(e));
		// the perceptron rule reaches training accuracy 1 exactly when a separator exists
		boolean separable = linearlySeparable(rows);
		double[] w = new double[7];
		boolean perfect = false;
		for (int epoch = 0; epoch < 2000 && !perfect; epoch++) {
			int correct = 0;
			for (int[] row : rows) {
				double in = w[6];
				for (int i = 0; i < 6; i++)
					in += w[i] * row[i];
				int out = in >= 0 ? 1 : 0;
				if (out == row[6])
					correct++;
				for (int i = 0; i < 6; i++)
					w[i] += 0.1 * (row[6] - out) * row[i];
				w[6] += 0.1 * (row[6] - out);
			}
			perfect = correct == 14;
		}
		Assert.assertEquals(separable, perfect);
		Assert.assertTrue(linearlySeparable(new int[][] { { 0, 0, 0 }, { 0, 1, 1 }, { 1, 0, 1 }, { 1, 1, 1 } }));
	}

	// 18-Learning-From-Examples/ex_30
	@Test
	public void testCh18Ex30() {
		double[][] w1 = { { 0.5, -0.3, 0.1 }, { -0.2, 0.8, -0.4 } };
		double[][] w2 = { { 1.0, -1.5, 0.3 } };
		LogSigActivationFunction g = new LogSigActivationFunction();
		DenseNetwork net = new DenseNetwork(Arrays.asList(layer(w1, g), layer(w2, g)));
		double[] x = { 0.7, -1.2 };
		double[] hidden = new double[2];
		for (int j = 0; j < 2; j++)
			hidden[j] = 1 / (1 + Math.exp(-(w1[j][0] * x[0] + w1[j][1] * x[1] + w1[j][2])));
		double out = 1 / (1 + Math.exp(-(w2[0][0] * hidden[0] + w2[0][1] * hidden[1] + w2[0][2])));
		Assert.assertEquals(out, net.forward(x)[0], 1e-12);
	}

	// 18-Learning-From-Examples/ex_31
	@Test
	public void testCh18Ex31() {
		NumericDataSet data = new NumericDataSet();
		for (int i = 0; i < 100; i++)
			data.add(new double[] { 1.0, 0.5 }, i < 80 ? "1" : "0");
		NeuralNetworkLearner learner = new NeuralNetworkLearner(new int[] { 2 }, 0.05, 300,
				new LogSigActivationFunction(), new Random(31));
		learner.train(data);
		int one = data.getClasses().indexOf("1");
		Assert.assertEquals(0.8, learner.outputs(new double[] { 1.0, 0.5 })[one], 0.05);
	}

	/** The restaurant data with each attribute mapped to the index of its value. */
	private static NumericDataSet numericRestaurant() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		List<String> attributes = ds.getNonTargetAttributes();
		NumericDataSet nds = new NumericDataSet();
		for (Example e : ds) {
			double[] x = new double[attributes.size()];
			for (int i = 0; i < x.length; i++) {
				List<String> values = ds.getPossibleAttributeValues(attributes.get(i));
				x[i] = values.indexOf(e.getAttributeValueAsString(attributes.get(i))) / (double) (values.size() - 1);
			}
			nds.add(x, e.targetValue());
		}
		return nds;
	}

	// 18-Learning-From-Examples/ex_32
	@Test
	public void testCh18Ex32() throws Exception {
		NumericDataSet data = numericRestaurant();
		int[] sizes = { 1, 2, 4, 8 };
		double[] errors = new double[sizes.length];
		int k = 4;
		for (int s = 0; s < sizes.length; s++)
			for (int fold = 0; fold < k; fold++) {
				List<Integer> train = new ArrayList<>(), test = new ArrayList<>();
				for (int i = 0; i < data.size(); i++)
					(i % k == fold ? test : train).add(i);
				NeuralNetworkLearner learner = new NeuralNetworkLearner(new int[] { sizes[s] }, 0.3, 300,
						new LogSigActivationFunction(), new Random(32 + s));
				learner.train(data.subset(train.stream().mapToInt(Integer::intValue).toArray()));
				errors[s] += data.subset(test.stream().mapToInt(Integer::intValue).toArray()).errorRatio(learner) / k;
			}
		int best = 0;
		for (int s = 1; s < sizes.length; s++)
			if (errors[s] < errors[best])
				best = s;
		for (double e : errors) {
			Assert.assertTrue(e >= 0 && e <= 1);
			Assert.assertTrue(errors[best] <= e);
		}
	}

	// ---- partial exercises ----

	// 18-Learning-From-Examples/ex_10
	@Test
	public void testCh18Ex10() {
		int[][] rows = new int[8][];
		for (int m = 0; m < 8; m++)
			rows[m] = new int[] { m & 1, (m >> 1) & 1, (m >> 2) & 1, Integer.bitCount(m) % 2 };
		DataSet ds = binaryDataSet(rows);
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), learner.predict(e));
		// every attribute has zero gain on parity
		for (int i = 0; i < 3; i++)
			Assert.assertEquals(0.0, gain(rows, i), 1e-12);
	}

	// 18-Learning-From-Examples/ex_23
	@Test
	public void testCh18Ex23() {
		int kHyp = 5;
		double eps = 0.2;
		// the majority is wrong when at least 3 of the 5 are wrong
		double tail = 0;
		for (int j = 3; j <= kHyp; j++)
			tail += binomial(kHyp, j) * Math.pow(eps, j) * Math.pow(1 - eps, kHyp - j);
		Random r = new Random(23);
		int wrong = 0, trials = 100000;
		for (int t = 0; t < trials; t++) {
			int errors = 0;
			for (int h = 0; h < kHyp; h++)
				if (r.nextDouble() < eps)
					errors++;
			if (errors >= 3)
				wrong++;
		}
		Assert.assertEquals(tail, wrong / (double) trials, 0.005);
	}

	private static double binomial(int n, int k) {
		double c = 1;
		for (int i = 1; i <= k; i++)
			c = c * (n - k + i) / i;
		return c;
	}

	// 18-Learning-From-Examples/ex_33
	@Test
	public void testCh18Ex33() {
		int[][] points = { { 0, 0 }, { 1, 0 }, { 0, 1 } };
		for (int labels = 0; labels < 8; labels++) {
			int[][] rows = new int[3][];
			for (int i = 0; i < 3; i++)
				rows[i] = new int[] { points[i][0], points[i][1], (labels >> i) & 1 };
			Assert.assertTrue(linearlySeparable(rows));
		}
		Assert.assertFalse(linearlySeparable(new int[][] { { 0, 0, 0 }, { 0, 1, 1 }, { 1, 0, 1 }, { 1, 1, 0 } }));
	}
}

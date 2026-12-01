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
import aima.core.learning.inductive.DecisionTree;
import java.util.Collections;
import java.util.HashMap;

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

	// ---- parity with the other ports ----

	private static int leaves(DecisionTree tree) {
		if (tree.getAttributeValues().isEmpty())
			return 1;
		int n = 0;
		for (String v : tree.getAttributeValues())
			n += leaves(tree.getSubtree(v));
		return n;
	}

	private static int depth(DecisionTree tree) {
		int d = 0;
		for (String v : tree.getAttributeValues())
			d = Math.max(d, 1 + depth(tree.getSubtree(v)));
		return d;
	}

	/** The fewest leaves of a tree consistent with the rows, trying every attribute that splits them. */
	private static int minimalLeaves(List<int[]> rows, List<Integer> attrs) {
		int y = rows.get(0).length - 1;
		if (rows.stream().mapToInt(r -> r[y]).distinct().count() <= 1)
			return 1;
		int best = Integer.MAX_VALUE;
		for (int a : attrs) {
			if (rows.stream().mapToInt(r -> r[a]).distinct().count() <= 1)
				continue;
			List<Integer> rest = new ArrayList<>(attrs);
			rest.remove(Integer.valueOf(a));
			int n = 0;
			for (int v = 0; v <= 1; v++) {
				int value = v;
				List<int[]> part = new ArrayList<>();
				for (int[] r : rows)
					if (r[a] == value)
						part.add(r);
				if (!part.isEmpty())
					n += minimalLeaves(part, rest);
			}
			best = Math.min(best, n);
		}
		return best == Integer.MAX_VALUE ? 1 : best;
	}

	// 18-Learning-From-Examples/ex_9
	@Test
	public void testCh18Ex09() {
		int[][] rows = { { 0, 1, 0, 0, 1 }, { 1, 1, 0, 0, 1 }, { 1, 1, 1, 0, 0 }, { 1, 1, 0, 1, 0 } };
		DataSet ds = binaryDataSet(rows);
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), learner.predict(e));
		// the greedy tree is larger than the smallest consistent one
		Assert.assertTrue(leaves(learner.getDecisionTree()) > minimalLeaves(Arrays.asList(rows), Arrays.asList(0, 1, 2, 3)));
	}

	/** Chi-squared deviation of the split on the attribute, against the class proportions of the rows. */
	private static double deviation(List<int[]> rows, int attr) {
		int y = rows.get(0).length - 1;
		double d = 0;
		for (int v = 0; v <= 1; v++) {
			int value = v;
			List<int[]> part = new ArrayList<>();
			for (int[] r : rows)
				if (r[attr] == value)
					part.add(r);
			for (int c = 0; c <= 1; c++) {
				int cls = c;
				double total = rows.stream().filter(r -> r[y] == cls).count();
				double expected = total * part.size() / rows.size();
				if (expected > 0) {
					double observed = part.stream().filter(r -> r[y] == cls).count();
					d += (observed - expected) * (observed - expected) / expected;
				}
			}
		}
		return d;
	}

	/** A tree with chi-squared pruning, as nested lists: [attr, sub0, sub1] or [class]; top down or bottom up. */
	private static List<Object> chi2Tree(List<int[]> rows, List<Integer> attrs, boolean topDown) {
		int y = rows.get(0).length - 1;
		long ones = rows.stream().filter(r -> r[y] == 1).count();
		List<Object> majority = Arrays.asList(ones * 2 > rows.size() ? 1 : 0);
		if (ones == 0 || ones == rows.size() || attrs.isEmpty())
			return majority;
		int best = attrs.get(0);
		double bestGain = Double.NEGATIVE_INFINITY;
		for (int a : attrs) {
			double g = gain(rows.toArray(new int[0][]), a);
			if (g > bestGain) {
				bestGain = g;
				best = a;
			}
		}
		if (topDown && deviation(rows, best) < 3.841)
			return majority;
		List<Integer> rest = new ArrayList<>(attrs);
		rest.remove(Integer.valueOf(best));
		List<Object> fork = new ArrayList<>(Arrays.asList(best));
		boolean allLeaves = true;
		for (int v = 0; v <= 1; v++) {
			int value = v;
			List<int[]> part = new ArrayList<>();
			for (int[] r : rows)
				if (r[best] == value)
					part.add(r);
			List<Object> sub = part.isEmpty() ? majority : chi2Tree(part, rest, topDown);
			allLeaves &= sub.size() == 1;
			fork.add(sub);
		}
		if (!topDown && allLeaves && deviation(rows, best) < 3.841)
			return majority;
		return fork;
	}

	@SuppressWarnings("unchecked")
	private static int classify(List<Object> tree, int[] row) {
		return tree.size() == 1 ? (Integer) tree.get(0) : classify((List<Object>) tree.get(1 + row[(Integer) tree.get(0)]), row);
	}

	@SuppressWarnings("unchecked")
	private static int treeDepth(List<Object> tree) {
		return tree.size() == 1 ? 0 : 1 + Math.max(treeDepth((List<Object>) tree.get(1)), treeDepth((List<Object>) tree.get(2)));
	}

	// 18-Learning-From-Examples/ex_11
	@Test
	public void testCh18Ex11() {
		List<int[]> rows = new ArrayList<>();
		for (int k = 0; k < 10; k++)
			for (int a = 0; a <= 1; a++)
				for (int b = 0; b <= 1; b++)
					rows.add(new int[] { a, b, a ^ b });
		int[][] array = rows.toArray(new int[0][]);
		Assert.assertEquals(0.0, gain(array, 0), 1e-12);
		Assert.assertEquals(0.0, gain(array, 1), 1e-12);
		// top down, no split is significant; bottom up the XOR is kept
		Assert.assertEquals(1, chi2Tree(rows, Arrays.asList(0, 1), true).size());
		List<Object> bottomUp = chi2Tree(rows, Arrays.asList(0, 1), false);
		Assert.assertEquals(2, treeDepth(bottomUp));
		for (int[] r : rows)
			Assert.assertEquals(r[2], classify(bottomUp, r));
	}

	/** Class weights for an example with missing (null) values: a test on a missing attribute follows every branch. */
	private static java.util.Map<String, Double> classifyWithMissing(DecisionTree tree, java.util.Map<String, String> example,
			List<Example> examples) {
		java.util.Map<String, Double> weights = new java.util.TreeMap<>();
		if (tree.getAttributeValues().isEmpty() || tree instanceof aima.core.learning.inductive.ConstantDecisonTree) {
			weights.put(tree.predict(examples.get(0)).toString(), 1.0);
			return weights;
		}
		String attr = tree.getAttributeName(), value = example.get(attr);
		for (String v : tree.getAttributeValues()) {
			if (value != null && !value.equals(v))
				continue;
			List<Example> reaching = new ArrayList<>();
			for (Example e : examples)
				if (e.getAttributeValueAsString(attr).equals(v))
					reaching.add(e);
			if (reaching.isEmpty())
				continue;
			double share = value != null ? 1 : (double) reaching.size() / examples.size();
			classifyWithMissing(tree.getSubtree(v), example, reaching).forEach((c, w) -> weights.merge(c, w * share, Double::sum));
		}
		return weights;
	}

	// 18-Learning-From-Examples/ex_12
	@Test
	public void testCh18Ex12() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		DecisionTree tree = learner.getDecisionTree();
		List<String> attrs = ds.getNonTargetAttributes();
		Random r = new Random(12);
		for (Example e : ds) {
			java.util.Map<String, String> full = new HashMap<>();
			for (String a : attrs)
				full.put(a, e.getAttributeValueAsString(a));
			java.util.Map<String, Double> w = classifyWithMissing(tree, full, ds.examples);
			Assert.assertEquals(Collections.singletonMap(learner.predict(e), 1.0), w);
			// three values deleted: the weights still sum to one
			List<String> shuffled = new ArrayList<>(attrs);
			Collections.shuffle(shuffled, r);
			for (String a : shuffled.subList(0, 3))
				full.put(a, null);
			Assert.assertEquals(1.0, classifyWithMissing(tree, full, ds.examples).values().stream().mapToDouble(x -> x).sum(),
					1e-12);
		}
	}

	private static double information(List<Example> exs, String attr) {
		java.util.Map<String, Integer> counts = new HashMap<>();
		for (Example e : exs)
			counts.merge(e.getAttributeValueAsString(attr), 1, Integer::sum);
		double h = 0;
		for (int c : counts.values()) {
			double p = (double) c / exs.size();
			h -= p * Math.log(p) / Math.log(2);
		}
		return h;
	}

	private static double gain(List<Example> exs, String attr, String target) {
		java.util.Map<String, List<Example>> split = new HashMap<>();
		for (Example e : exs)
			split.computeIfAbsent(e.getAttributeValueAsString(attr), k -> new ArrayList<>()).add(e);
		double remainder = 0;
		for (List<Example> part : split.values())
			remainder += (double) part.size() / exs.size() * information(part, target);
		return information(exs, target) - remainder;
	}

	// 18-Learning-From-Examples/ex_13
	@Test
	public void testCh18Ex13() throws Exception {
		DataSet restaurant = DataSetFactory.getRestaurantDataSet();
		// a data set with a unique ID as an extra attribute
		DataSetSpecification spec = new DataSetSpecification();
		String[] ids = new String[restaurant.size()];
		for (int i = 0; i < ids.length; i++)
			ids[i] = "id" + i;
		spec.defineStringAttribute("ID", ids);
		for (String a : restaurant.specification.getAttributeNames())
			spec.defineStringAttribute(a, restaurant.getPossibleAttributeValues(a).toArray(new String[0]));
		spec.setTarget(restaurant.getTargetAttributeName());
		DataSet ds = new DataSet(spec);
		for (int i = 0; i < restaurant.size(); i++) {
			StringBuilder row = new StringBuilder("id" + i);
			for (String a : restaurant.specification.getAttributeNames())
				row.append(',').append(restaurant.getExample(i).getAttributeValueAsString(a));
			ds.add(DataSetFactory.exampleFromString(row.toString(), spec, ","));
		}
		String target = ds.getTargetAttributeName();
		String byGain = null, byRatio = null;
		double bestGain = Double.NEGATIVE_INFINITY, bestRatio = Double.NEGATIVE_INFINITY;
		for (String a : ds.getNonTargetAttributes()) {
			double g = gain(ds.examples, a, target), intrinsic = information(ds.examples, a);
			double ratio = intrinsic > 0 ? g / intrinsic : 0;
			if (g > bestGain) {
				bestGain = g;
				byGain = a;
			}
			if (ratio > bestRatio) {
				bestRatio = ratio;
				byRatio = a;
			}
		}
		Assert.assertEquals("ID", byGain);
		Assert.assertNotEquals("ID", byRatio);
		// and so does the decision tree learner of the library, splitting on the ID at the root
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		Assert.assertEquals("ID", learner.getDecisionTree().getAttributeName());
	}

	// 18-Learning-From-Examples/ex_21
	@Test
	public void testCh18Ex21() {
		java.util.function.DoubleBinaryOperator[] shapes = { (x1, x2) -> Math.pow(x1 - 1, 2) + Math.pow(x2 + 0.5, 2) - 0.64,
				(x1, x2) -> 2 * Math.pow(x1 - 0.5, 2) + 0.5 * Math.pow(x2 - 1, 2) - 1 };
		for (int k = 0; k < 2; k++) {
			List<double[]> xs = new ArrayList<>();
			List<Integer> ys = new ArrayList<>();
			for (int i = -10; i <= 10; i++)
				for (int j = -10; j <= 10; j++) {
					double x1 = i / 10.0 * 2 + 0.5, x2 = j / 10.0 * 2 + 0.25, f = shapes[k].applyAsDouble(x1, x2);
					if (Math.abs(f) < 0.1)
						continue;
					xs.add(k == 0 ? new double[] { x1, x2, x1 * x1, x2 * x2, 1 } : new double[] { x1, x2, x1 * x1, x2 * x2, x1 * x2, 1 });
					ys.add(f < 0 ? 1 : 0);
				}
			// the perceptron rule with a hard threshold, the last input being the bias
			double[] w = new double[xs.get(0).length];
			boolean perfect = false;
			for (int epoch = 0; epoch < 2000 && !perfect; epoch++) {
				perfect = true;
				for (int n = 0; n < xs.size(); n++) {
					double in = 0;
					for (int i = 0; i < w.length; i++)
						in += w[i] * xs.get(n)[i];
					int out = in >= 0 ? 1 : 0;
					if (out != ys.get(n)) {
						perfect = false;
						for (int i = 0; i < w.length; i++)
							w[i] += 0.1 * (ys.get(n) - out) * xs.get(n)[i];
					}
				}
			}
			Assert.assertTrue(perfect);
		}
	}

	// 18-Learning-From-Examples/ex_29
	@Test
	public void testCh18Ex29() {
		Random r = new Random(1829);
		aima.core.learning.neural.PureLinearActivationFunction linear = new aima.core.learning.neural.PureLinearActivationFunction();
		double[][] w1 = new double[4][4], w2 = new double[2][5];
		for (double[] row : w1)
			for (int i = 0; i < row.length; i++)
				row[i] = r.nextDouble() - 0.5;
		for (double[] row : w2)
			for (int i = 0; i < row.length; i++)
				row[i] = r.nextDouble() - 0.5;
		// y = W2 (W1 x + b1) + b2: the weights W2 W1 and the bias W2 b1 + b2 (the bias is the last input)
		double[][] composed = new double[2][4];
		for (int o = 0; o < 2; o++) {
			for (int k = 0; k < 3; k++)
				for (int j = 0; j < 4; j++)
					composed[o][k] += w2[o][j] * w1[j][k];
			composed[o][3] = w2[o][4];
			for (int j = 0; j < 4; j++)
				composed[o][3] += w2[o][j] * w1[j][3];
		}
		DenseNetwork deep = new DenseNetwork(Arrays.asList(layer(w1, linear), layer(w2, linear)));
		DenseNetwork single = new DenseNetwork(Arrays.asList(layer(composed, linear)));
		for (int t = 0; t < 5; t++) {
			double[] x = { r.nextDouble() * 4 - 2, r.nextDouble() * 4 - 2, r.nextDouble() * 4 - 2 };
			Assert.assertArrayEquals(single.forward(x), deep.forward(x), 1e-12);
		}
	}
}

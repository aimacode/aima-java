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
		// as in the community answer: the gains at the root and at the node A2 = 1, and y = A1 and A2
		Assert.assertArrayEquals(new double[] { 0.171, 0.420, 0.020 },
				new double[] { gain(rows, 0), gain(rows, 1), gain(rows, 2) }, 5e-4);
		int[][] below = { rows[2], rows[3], rows[4] };
		Assert.assertArrayEquals(new double[] { 0.918, 0.252 }, new double[] { gain(below, 0), gain(below, 2) }, 5e-4);
		Assert.assertEquals("A2{0:0,1:A1{0:0,1:1}}", repr(learner.getDecisionTree()));
	}

	/** The tree as text: a leaf is its value, a test is attribute{value:subtree,...} in the order of the values. */
	private static String repr(DecisionTree tree) {
		if (tree.getAttributeValues().isEmpty())
			return tree.predict(null).toString();
		StringBuilder sb = new StringBuilder(tree.getAttributeName()).append('{');
		for (String v : new java.util.TreeSet<>(tree.getAttributeValues()))
			sb.append(sb.charAt(sb.length() - 1) == '{' ? "" : ",").append(v).append(':').append(repr(tree.getSubtree(v)));
		return sb.append('}').toString();
	}

	/** The tests of the tree, as the text of their subtrees. */
	private static List<String> forks(DecisionTree tree) {
		List<String> out = new ArrayList<>();
		if (!tree.getAttributeValues().isEmpty()) {
			out.add(repr(tree));
			for (String v : tree.getAttributeValues())
				out.addAll(forks(tree.getSubtree(v)));
		}
		return out;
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
		// as in the community answer: on each training set of 199 examples the majority is right 100 times
		DataSet train = all.emptyDataSet();
		for (int i = 1; i < all.size(); i++)
			train.add(all.getExample(i));
		MajorityLearner plurality = new MajorityLearner();
		plurality.train(train);
		int[] result = plurality.test(train);
		Assert.assertEquals(99.0 / 199, (double) result[1] / (result[0] + result[1]), 1e-12);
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
		// as in the community answer: the list built with the tie-breaking rules of the exercise
		Assert.assertEquals(Arrays.asList("A1=1 -> 1", "A3=1 A4=0 -> 0", "A2=0 -> 1", "A4=0 -> 1", "A1=0 -> 0"),
				exerciseDecisionList(rows));
	}

	/**
	 * The decision list of the exercise: the smallest consistent test first; among those, the one
	 * covering the most examples; then the lower attribute indices and values.
	 */
	private static List<String> exerciseDecisionList(int[][] rows) {
		int n = rows[0].length - 1;
		List<int[]> rest = new ArrayList<>(Arrays.asList(rows));
		List<String> rules = new ArrayList<>();
		while (!rest.isEmpty()) {
			String best = null;
			List<int[]> bestMatched = null;
			for (int size = 1; size <= n && best == null; size++)
				// the subsets of the attributes in lexicographic order, then the values
				for (int mask = 0; mask < 1 << n; mask++) {
					if (Integer.bitCount(mask) != size)
						continue;
					for (int values = 0; values < 1 << size; values++) {
						int[] attrs = new int[size], vals = new int[size];
						for (int i = 0, k = 0; i < n; i++)
							if ((mask >> i & 1) == 1) {
								attrs[k] = i;
								vals[k] = values >> (size - 1 - k) & 1;
								k++;
							}
						List<int[]> matched = new ArrayList<>();
						for (int[] r : rest) {
							boolean all = true;
							for (int k = 0; k < size; k++)
								all &= r[attrs[k]] == vals[k];
							if (all)
								matched.add(r);
						}
						if (matched.isEmpty() || matched.stream().mapToInt(r -> r[n]).distinct().count() > 1)
							continue;
						StringBuilder test = new StringBuilder();
						for (int k = 0; k < size; k++)
							test.append(k > 0 ? " " : "").append("A").append(attrs[k] + 1).append('=').append(vals[k]);
						String rule = test + " -> " + matched.get(0)[n];
						if (bestMatched == null || matched.size() > bestMatched.size()
								|| matched.size() == bestMatched.size() && rule.compareTo(best) < 0) {
							best = rule;
							bestMatched = matched;
						}
					}
				}
			rules.add(best);
			rest.removeAll(bestMatched);
		}
		return rules;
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
		// as in the community answer: the separator is x1 x2 = 0, and all four points lie on the margin (the
		// dual of the library puts its weight on two of them, which is another optimal solution)
		Assert.assertEquals(0, w1, 1e-3);
		Assert.assertEquals(-1, w2, 1e-3);
		Assert.assertEquals(0, b, 1e-3);
		for (double[] x : mapped)
			Assert.assertEquals(margin, Math.abs(svc.predictScore(x)) / norm, 1e-3);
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
				// as in the community answer: the hidden units compute OR and AND
				Assert.assertArrayEquals(new double[] { a | b, a & b }, xor.getLayers().get(0).getOutputs(), 0.0);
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
		// as in the community answer: with rate 1 and the inputs in the order of the bits, from the second
		// epoch on 12 of the 16 examples change the weights, which come back to the same vector at the end of
		// every epoch, right on half of the examples
		double[][] x = new double[16][];
		int[] y = new int[16];
		for (int m = 0; m < 16; m++) {
			x[m] = new double[] { 1, m >> 3 & 1, m >> 2 & 1, m >> 1 & 1, m & 1 };
			y[m] = Integer.bitCount(m) % 2;
		}
		Perceptron run = new Perceptron(x, y, 500, new double[] { 0.1, 0.1, 0.1, 0.1, 0.1 }, 1, false);
		Assert.assertEquals(500, run.history.size());
		Assert.assertArrayEquals(new double[] { 0.1, -0.9, 0.1, 0.1, 0.1 }, run.w, 1e-12);
		Assert.assertEquals(Collections.singleton(0.5), new java.util.HashSet<>(run.history));
	}

	/**
	 * The perceptron learning rule with a hard threshold (output 1 when w.x >= 0, or when w.x > 0 if
	 * strict); the inputs already have the bias first. The weights, and the training accuracy after each
	 * epoch, until an epoch makes no error.
	 */
	private static class Perceptron {
		final double[] w;
		final List<Double> history = new ArrayList<>();

		Perceptron(double[][] x, int[] y, int epochs, double[] w0, double rate, boolean strict) {
			w = w0 == null ? new double[x[0].length] : w0.clone();
			for (int epoch = 0; epoch < epochs; epoch++) {
				for (int n = 0; n < x.length; n++) {
					int out = output(x[n], strict);
					for (int i = 0; i < w.length; i++)
						w[i] += rate * (y[n] - out) * x[n][i];
				}
				int correct = 0;
				for (int n = 0; n < x.length; n++)
					correct += output(x[n], strict) == y[n] ? 1 : 0;
				history.add((double) correct / x.length);
				if (correct == x.length)
					break;
			}
		}

		int output(double[] x, boolean strict) {
			double in = 0;
			for (int i = 0; i < w.length; i++)
				in += w[i] * x[i];
			return (strict ? in > 0 : in >= 0) ? 1 : 0;
		}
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
		// as in the community answer: output 1 when w.x > 0, zero initial weights; the epoch after the last
		// one listed is error-free (4 epochs with either rate)
		double[][] x = new double[14][];
		int[] y = new int[14];
		for (int r = 0; r < 14; r++) {
			x[r] = new double[] { 1, rows[r][0], rows[r][1], rows[r][2], rows[r][3], rows[r][4], rows[r][5] };
			y[r] = rows[r][6];
		}
		Perceptron run = new Perceptron(x, y, 1000, null, 1, true);
		Assert.assertArrayEquals(new double[] { 0, 2, 0, 1, -1, -2, 1 }, run.w, 1e-12);
		Assert.assertEquals(3, run.history.size());
		// from zero weights the rate only scales them, so rate 1/10 gives the same epochs and one tenth of the
		// weights, in exact decimal arithmetic (in doubles 0.1 leaves w.x near 1e-17 instead of 0)
		java.math.BigDecimal rate = new java.math.BigDecimal("0.1");
		java.math.BigDecimal[] exact = new java.math.BigDecimal[7];
		Arrays.fill(exact, java.math.BigDecimal.ZERO);
		int epochs = 0;
		for (boolean done = false; !done; epochs++) {
			for (int r = 0; r < 14; r++) {
				java.math.BigDecimal in = java.math.BigDecimal.ZERO;
				for (int i = 0; i < 7; i++)
					in = in.add(exact[i].multiply(java.math.BigDecimal.valueOf(x[r][i])));
				int error = y[r] - (in.signum() > 0 ? 1 : 0);
				for (int i = 0; i < 7; i++)
					exact[i] = exact[i].add(rate.multiply(java.math.BigDecimal.valueOf(error * x[r][i])));
			}
			done = true;
			for (int r = 0; r < 14; r++) {
				java.math.BigDecimal in = java.math.BigDecimal.ZERO;
				for (int i = 0; i < 7; i++)
					in = in.add(exact[i].multiply(java.math.BigDecimal.valueOf(x[r][i])));
				done &= (in.signum() > 0 ? 1 : 0) == y[r];
			}
		}
		Assert.assertEquals(3, epochs);
		for (int i = 0; i < 7; i++)
			Assert.assertEquals(0, exact[i].compareTo(java.math.BigDecimal.valueOf(run.w[i] / 10)));
		// the tree of the answer (under I1 = 0, I3 and I5 tie) and the information gains at the root
		DecisionTree learned = tree.getDecisionTree();
		Assert.assertEquals("A1", learned.getAttributeName());
		Assert.assertTrue(Arrays.asList("A3", "A5").contains(learned.getSubtree("0").getAttributeName()));
		Assert.assertEquals("A3{0:A6{0:0,1:1},1:1}", repr(learned.getSubtree("1")));
		double[] gains = new double[6];
		for (int i = 0; i < 6; i++)
			gains[i] = gain(rows, i);
		Assert.assertArrayEquals(new double[] { 0.408, 0.015, 0.061, 0.015, 0.015, 0.015 }, gains, 5e-4);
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
		// as in the community answer: hidden weights (1, 1) and (1, -1), output weights (1, -1), no biases
		net = new DenseNetwork(Arrays.asList(layer(new double[][] { { 1, 1, 0 }, { 1, -1, 0 } }, g),
				layer(new double[][] { { 1, -1, 0 } }, g)));
		Assert.assertEquals(0.5941, net.forward(new double[] { 1, 1 })[0], 1e-4);
		Assert.assertEquals(0.5, net.forward(new double[] { 1, 0 })[0], 0);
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
		// as in the community answer: E(o) = 80 (1 - o)^2 + 20 o^2 has its minimum at o = 0.8
		int argmin = 0;
		for (int i = 1; i <= 1000; i++)
			if (80 * Math.pow(1 - i / 1000.0, 2) + 20 * Math.pow(i / 1000.0, 2) < 80 * Math.pow(1 - argmin / 1000.0, 2)
					+ 20 * Math.pow(argmin / 1000.0, 2))
				argmin = i;
		Assert.assertEquals(800, argmin);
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
		// the errors that java.util.Random gives with these seeds; the book fixes no outcome
		Assert.assertArrayEquals(new double[] { 8 / 12.0, 10 / 12.0, 10 / 12.0, 9 / 12.0 }, errors, 1e-12);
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
		// as in the community answer: 7 tests in the tree, 5 once the equal subtrees are merged into a graph
		List<String> tests = forks(learner.getDecisionTree());
		Assert.assertEquals(7, tests.size());
		Assert.assertEquals(5, new java.util.HashSet<>(tests).size());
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
		// as in the community answer (for even K a tie is broken by a fair coin)
		double[][] table = { { 5, 0.1, 0.00856 }, { 5, 0.2, 0.05792 }, { 5, 0.4, 0.31744 }, { 10, 0.1, 0.000891 },
				{ 10, 0.2, 0.019581 }, { 10, 0.4, 0.266568 }, { 20, 0.1, 4e-06 }, { 20, 0.2, 0.001579 },
				{ 20, 0.4, 0.186092 } };
		for (double[] row : table) {
			int k = (int) row[0];
			double e = row[1], exact = 0;
			for (int j = 0; j <= k; j++)
				if (2 * j > k)
					exact += binomial(k, j) * Math.pow(e, j) * Math.pow(1 - e, k - j);
			if (k % 2 == 0)
				exact += 0.5 * binomial(k, k / 2) * Math.pow(e, k / 2) * Math.pow(1 - e, k / 2);
			Assert.assertEquals(row[2], exact, 5e-7);
			Assert.assertTrue(exact < e);
		}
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
		// as in the community answer: 4 non-coplanar points in space are always separable, while the
		// bipyramid with the apexes positive and the middle triangle negative is not
		int[][] tetrahedron = { { 0, 0, 0 }, { 1, 0, 0 }, { 0, 1, 0 }, { 0, 0, 1 } };
		for (int labels = 0; labels < 16; labels++) {
			int[][] rows = new int[4][];
			for (int i = 0; i < 4; i++)
				rows[i] = new int[] { tetrahedron[i][0], tetrahedron[i][1], tetrahedron[i][2], labels >> i & 1 };
			Assert.assertTrue(linearlySeparable(rows));
		}
		Assert.assertFalse(linearlySeparable(new int[][] { { 0, 0, 1, 1 }, { 0, 0, -1, 1 }, { 1, 0, 0, 0 },
				{ -1, 1, 0, 0 }, { -1, -1, 0, 0 } }));
		// and a point inside the triangle of the other three, labelled differently from them
		Assert.assertFalse(linearlySeparable(new int[][] { { 0, 0, 0 }, { 3, 0, 0 }, { 0, 3, 0 }, { 1, 1, 1 } }));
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
		// as in the community answer: y = A1 xor A2, with A3 agreeing with y on 6 of the 8 examples
		int[][] xor = { { 0, 1, 1, 1 }, { 0, 1, 1, 1 }, { 1, 0, 1, 1 }, { 1, 0, 0, 1 }, { 0, 0, 0, 0 }, { 0, 0, 0, 0 },
				{ 1, 1, 0, 0 }, { 1, 1, 1, 0 } };
		Assert.assertArrayEquals(new double[] { 0, 0, 0.1887 }, new double[] { gain(xor, 0), gain(xor, 1), gain(xor, 2) },
				5e-5);
		ds = binaryDataSet(xor);
		learner = new DecisionTreeLearner();
		learner.train(ds);
		DecisionTree tree = learner.getDecisionTree();
		Assert.assertEquals("A3", tree.getAttributeName());
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), learner.predict(e));
		Assert.assertEquals(6, leaves(tree));
		Assert.assertEquals(3, depth(tree));
		// test A1, then A2
		Assert.assertEquals(4, minimalLeaves(Arrays.asList(xor), Arrays.asList(0, 1, 2)));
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
		// as in the community answer: Delta = 0 at the root, Delta = 20 at each node below it
		Assert.assertEquals(0, deviation(rows, 0), 1e-12);
		Assert.assertEquals(0, deviation(rows, 1), 1e-12);
		for (int a = 0; a <= 1; a++) {
			int value = a;
			List<int[]> part = new ArrayList<>();
			for (int[] r : rows)
				if (r[0] == value)
					part.add(r);
			Assert.assertEquals(20, deviation(part, 1), 1e-12);
		}
	}

	/** Class weights for an example with missing (null) values: a test on a missing attribute follows every branch. */
	private static java.util.Map<String, Double> classifyWithMissing(DecisionTree tree, java.util.Map<String, String> example,
			List<Example> examples) {
		java.util.Map<String, Double> weights = new java.util.TreeMap<>();
		if (tree.getAttributeValues().isEmpty() || tree instanceof aima.core.learning.inductive.ConstantDecisonTree) {
			weights.put(tree.predict(null).toString(), 1.0);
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
			// a known value is followed even if no training example reaches its branch
			if (reaching.isEmpty() && value == null)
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
		// as in the community answer: with the tree of figure 18.6, X1 with Patrons missing is Yes with weight
		// 10/12 (the Some branch, and the Full branch through Hungry and French)
		DecisionTree thai = new DecisionTree("fri/sat");
		thai.addLeaf("No", "No");
		thai.addLeaf("Yes", "Yes");
		DecisionTree type = new DecisionTree("type");
		type.addLeaf("French", "Yes");
		type.addLeaf("Italian", "No");
		type.addNode("Thai", thai);
		type.addLeaf("Burger", "Yes");
		DecisionTree hungry = new DecisionTree("hungry");
		hungry.addLeaf("No", "No");
		hungry.addNode("Yes", type);
		DecisionTree figure = new DecisionTree("patrons");
		figure.addLeaf("None", "No");
		figure.addLeaf("Some", "Yes");
		figure.addNode("Full", hungry);
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), figure.predict(e));
		java.util.Map<String, String> x1 = new HashMap<>();
		for (String a : attrs)
			x1.put(a, ds.getExample(0).getAttributeValueAsString(a));
		x1.put("patrons", null);
		java.util.Map<String, Double> weights = classifyWithMissing(figure, x1, ds.examples);
		Assert.assertEquals(5.0 / 6, weights.get("Yes"), 1e-12);
		Assert.assertEquals(1.0 / 6, weights.get("No"), 1e-12);
		// five attributes tie at the Full node; with Type there, French leads X1 to No, as X5
		List<Example> full = new ArrayList<>();
		for (Example e : ds.examples)
			if (e.getAttributeValueAsString("patrons").equals("Full"))
				full.add(e);
		String target = ds.getTargetAttributeName();
		List<String> tied = new ArrayList<>();
		for (String a : attrs)
			if (Math.abs(gain(full, a, target) - gain(full, "type", target)) < 1e-12)
				tied.add(a);
		Assert.assertEquals(Arrays.asList("hungry", "price", "reservation", "type", "wait_estimate"), tied);
		// as in the community answer: the gain of Patrons, and the gain with the value of X1 missing, where X1
		// counts in every branch weighted by the frequency of its value among the other examples
		Assert.assertEquals(0.5409, gain(ds.examples, "patrons", target), 1e-4);
		List<String> values = ds.getPossibleAttributeValues("patrons"), classes = ds.getPossibleAttributeValues(target);
		double[][] parts = new double[values.size()][classes.size()];
		List<Example> known = ds.examples.subList(1, ds.size());
		for (int i = 0; i < ds.size(); i++) {
			Example e = ds.getExample(i);
			int c = classes.indexOf(e.targetValue());
			for (int v = 0; v < values.size(); v++) {
				int value = v;
				parts[v][c] += i > 0 ? (e.getAttributeValueAsString("patrons").equals(values.get(v)) ? 1 : 0)
						: known.stream().filter(k -> k.getAttributeValueAsString("patrons").equals(values.get(value)))
								.count() / (double) known.size();
			}
		}
		double remainder = 0;
		for (double[] part : parts) {
			double mass = part[0] + part[1];
			if (mass > 0)
				remainder += mass / ds.size() * entropy(part[0] / mass);
		}
		Assert.assertEquals(0.3989, information(ds.examples, target) - remainder, 1e-4);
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
		// as in the community answer: the ID has gain 1 but ratio 1/log2(12); Patrons wins on the ratio, and
		// the ID comes back below it, in the Full branch
		Assert.assertEquals(1, gain(ds.examples, "ID", target), 1e-12);
		Assert.assertEquals(Math.log(2) / Math.log(12), gain(ds.examples, "ID", target) / information(ds.examples, "ID"),
				1e-12);
		Assert.assertEquals(0.3707, gain(ds.examples, "patrons", target) / information(ds.examples, "patrons"), 1e-4);
		Assert.assertEquals("patrons", byRatio);
		List<Example> full = new ArrayList<>();
		for (Example e : ds.examples)
			if (e.getAttributeValueAsString("patrons").equals("Full"))
				full.add(e);
		String below = null;
		double bestBelow = Double.NEGATIVE_INFINITY;
		for (String a : ds.getNonTargetAttributes()) {
			double intrinsic = information(full, a), ratio = intrinsic > 0 ? gain(full, a, target) / intrinsic : 0;
			if (!a.equals("patrons") && ratio > bestBelow) {
				bestBelow = ratio;
				below = a;
			}
		}
		Assert.assertEquals("ID", below);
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
		// as in the community answer: a = 1, b = -0.5, r = 1.5 give w = (a^2 + b^2 - r^2, -2a, -2b, 1, 1) on
		// (1, x1, x2, x1^2, x2^2), and the ellipse 0.5 (x1 - 0.5)^2 + 2 (x2 - 0.2)^2 + 0.8 x1 x2 < 2 expands
		// to the weights below on (1, x1, x2, x1^2, x2^2, x1 x2)
		double[] circle = { -1, -2, 1, 1, 1 }, ellipse = { -1.795, -0.5, -0.8, 0.5, 2, 0.8 };
		for (int i = -30; i <= 30; i++)
			for (int j = -30; j <= 30; j++) {
				double x1 = i / 10.0, x2 = j / 10.0;
				double[] f = { 1, x1, x2, x1 * x1, x2 * x2, x1 * x2 };
				double c = 0, e = 0;
				for (int k = 0; k < 6; k++) {
					c += k < 5 ? circle[k] * f[k] : 0;
					e += ellipse[k] * f[k];
				}
				Assert.assertEquals(Math.pow(x1 - 1, 2) + Math.pow(x2 + 0.5, 2) - 2.25, c, 1e-9);
				Assert.assertEquals(0.5 * Math.pow(x1 - 0.5, 2) + 2 * Math.pow(x2 - 0.2, 2) + 0.8 * x1 * x2 - 2, e, 1e-9);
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
		// as in the community answer: n = 10 inputs and outputs and h = 2 hidden units take 2 n h = 40
		// weights (without the biases), against the 100 of the n x n product W2 W1, whose rank is h = 2
		DenseLayer in = new DenseLayer(10, 2, linear, r), out = new DenseLayer(2, 10, linear, r);
		Assert.assertEquals(40, in.outputSize() * in.inputSize() + out.outputSize() * out.inputSize());
		double[][] product = new double[10][10];
		for (int i = 0; i < 10; i++)
			for (int j = 0; j < 10; j++)
				for (int k = 0; k < 2; k++)
					product[i][j] += out.getWeights()[i][k] * in.getWeights()[k][j];
		Assert.assertEquals(2, rank(product));
	}

	/** The rank of the matrix, by Gaussian elimination with partial pivoting. */
	private static int rank(double[][] m) {
		double[][] a = new double[m.length][];
		for (int i = 0; i < m.length; i++)
			a[i] = m[i].clone();
		int rank = 0;
		for (int col = 0; col < a[0].length && rank < a.length; col++) {
			int pivot = rank;
			for (int i = rank + 1; i < a.length; i++)
				if (Math.abs(a[i][col]) > Math.abs(a[pivot][col]))
					pivot = i;
			if (Math.abs(a[pivot][col]) < 1e-9)
				continue;
			double[] t = a[pivot];
			a[pivot] = a[rank];
			a[rank] = t;
			for (int i = rank + 1; i < a.length; i++) {
				double f = a[i][col] / a[rank][col];
				for (int j = col; j < a[0].length; j++)
					a[i][j] -= f * a[rank][j];
			}
			rank++;
		}
		return rank;
	}

	// 18-Learning-From-Examples/ex_5
	@Test
	public void testCh18Ex05() {
		List<int[]> rows = new ArrayList<>();
		for (int copy = 0; copy < 4; copy++)
			for (int m = 0; m < 8; m++) {
				int a = m >> 2 & 1, b = m >> 1 & 1, c = m & 1;
				rows.add(new int[] { a, b, c, a == 1 ? b : c });
			}
		DataSet ds = binaryDataSet(rows.toArray(new int[0][]));
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		// as in the community answer: A has gain 0, and the tree has 6 leaves, against 4 for the tree rooted at A
		Assert.assertTrue(Arrays.asList("A2", "A3").contains(learner.getDecisionTree().getAttributeName()));
		Assert.assertEquals(6, leaves(learner.getDecisionTree()));
		for (Example e : ds)
			Assert.assertEquals(e.targetValue(), learner.predict(e));
	}

	// 18-Learning-From-Examples/ex_6
	@Test
	public void testCh18Ex06() {
		for (int[] pn : new int[][] { { 3, 1 }, { 1, 4 }, { 2, 2 }, { 7, 3 } }) {
			int p = pn[0], n = pn[1];
			double minAbs = Double.POSITIVE_INFINITY, minSq = Double.POSITIVE_INFINITY, argminSq = 0;
			for (int i = 0; i <= 10000; i++) {
				double x = i / 10000.0, abs = p * (1 - x) + n * x, sq = p * (1 - x) * (1 - x) + n * x * x;
				minAbs = Math.min(minAbs, abs);
				if (sq < minSq) {
					minSq = sq;
					argminSq = x;
				}
			}
			// as in the community answer
			Assert.assertEquals(Math.min(p, n), minAbs, 1e-9);
			Assert.assertEquals((double) p / (p + n), argminSq, 1e-4);
			Assert.assertEquals((double) p * n / (p + n), minSq, 1e-6 * p * n / (p + n));
		}
	}

	// 18-Learning-From-Examples/ex_15
	@Test
	public void testCh18Ex15() {
		int[][] table = { { 4, 8 }, { 6, 14 }, { 8, 28 }, { 10, 54 }, { 12, 108 }, { 16, 427 }, { 20, 1706 } };
		double[] approx = { 6.7, 13.3, 26.6, 53.3, 106.6, 426.3, 1705.1 };
		for (int t = 0; t < table.length; t++) {
			int n = table[t][0];
			// the smallest m with P(contradiction among m random examples) >= 1/2, tracking the distribution
			// of the number of distinct inputs seen without contradiction
			double size = Math.pow(2, n);
			java.util.Map<Integer, Double> dist = new HashMap<>();
			dist.put(0, 1.0);
			int m = 0;
			while (1 - dist.values().stream().mapToDouble(x -> x).sum() < 0.5) {
				java.util.Map<Integer, Double> next = new HashMap<>();
				for (java.util.Map.Entry<Integer, Double> e : dist.entrySet()) {
					int k = e.getKey();
					next.merge(k + 1, e.getValue() * (size - k) / size, Double::sum);
					next.merge(k, e.getValue() * k / size / 2, Double::sum);
				}
				dist = next;
				m++;
			}
			// as in the community answer
			Assert.assertEquals(table[t][1], m);
			Assert.assertEquals(approx[t], Math.sqrt(Math.pow(2, n + 2) * Math.log(2)), 0.05);
		}
	}

	// 18-Learning-From-Examples/ex_17
	@Test
	public void testCh18Ex17() {
		int[][] rows = { { 0, 0, 0 }, { 0, 1, 1 }, { 1, 0, 1 }, { 1, 1, 1 } };
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(binaryDataSet(rows));
		// as in the community answer
		Assert.assertEquals(3, leaves(learner.getDecisionTree()));
		// the decision list (not A and not B -> 0), (true -> 1)
		for (int[] r : rows)
			Assert.assertEquals(r[2], r[0] == 0 && r[1] == 0 ? 0 : 1);
	}

	/** The point of the grid on [0, 120] with step 0.001 that minimizes the sum of absolute deviations, and that sum. */
	private static double[] l1Minimum(int[] ys) {
		double best = 0, bestSum = Double.POSITIVE_INFINITY;
		for (int i = 0; i <= 120000; i++) {
			double x = i / 1000.0, sum = 0;
			for (int y : ys)
				sum += Math.abs(y - x);
			if (sum < bestSum) {
				bestSum = sum;
				best = x;
			}
		}
		return new double[] { best, bestSum };
	}

	// 18-Learning-From-Examples/ex_19
	@Test
	public void testCh18Ex19() {
		int[] ys = { 7, 6, 8, 4, 7, 11, 100 };
		int[] sorted = ys.clone();
		Arrays.sort(sorted);
		// as in the community answer
		Assert.assertEquals(7, sorted[3]);
		Assert.assertArrayEquals(new double[] { 7, 102 }, l1Minimum(ys), 1e-9);
		Assert.assertEquals(143, Arrays.stream(ys).sum());
		Assert.assertEquals(20.43, Arrays.stream(ys).average().getAsDouble(), 0.005);
	}

	// 18-Learning-From-Examples/ex_20
	@Test
	public void testCh18Ex20() {
		int[] ys = { 4, 2, 8, 4, 9, 11, 100 };
		int[] sorted = ys.clone();
		Arrays.sort(sorted);
		// as in the community answer
		Assert.assertEquals(8, sorted[3]);
		Assert.assertArrayEquals(new double[] { 8, 110 }, l1Minimum(ys), 1e-9);
		Assert.assertEquals(138, Arrays.stream(ys).sum());
		Assert.assertEquals(19.71, Arrays.stream(ys).average().getAsDouble(), 0.005);
	}

	// 18-Learning-From-Examples/ex_26
	@Test
	public void testCh18Ex26() {
		int[] counts = new int[3];
		for (int n = 1; n <= 3; n++)
			for (int f = 0; f < 1 << (1 << n); f++) {
				int[][] rows = new int[1 << n][n + 1];
				for (int x = 0; x < 1 << n; x++) {
					for (int i = 0; i < n; i++)
						rows[x][i] = x >> i & 1;
					rows[x][n] = f >> x & 1;
				}
				counts[n - 1] += linearlySeparable(rows) ? 1 : 0;
			}
		// as in the community answer
		Assert.assertArrayEquals(new int[] { 4, 14, 104 }, counts);
	}

	// 18-Learning-From-Examples/ex_28
	@Test
	public void testCh18Ex28() {
		Random r = new Random(28);
		for (int t = 0; t < 20; t++) {
			double[] w = new double[4], x = { 1, r.nextGaussian(), r.nextGaussian(), r.nextGaussian() };
			for (int i = 0; i < 4; i++)
				w[i] = r.nextGaussian();
			java.util.function.Function<double[], Double> p = v -> {
				double in = 0;
				for (int i = 0; i < 4; i++)
					in += v[i] * x[i];
				return 1 / (1 + Math.exp(-in));
			};
			double h = 1e-6;
			for (int i = 0; i < 4; i++) {
				double[] plus = w.clone(), minus = w.clone();
				plus[i] += h;
				minus[i] -= h;
				double dLogP = (Math.log(p.apply(plus)) - Math.log(p.apply(minus))) / (2 * h);
				double dLog1mP = (Math.log(1 - p.apply(plus)) - Math.log(1 - p.apply(minus))) / (2 * h);
				// as in the community answer
				Assert.assertEquals((1 - p.apply(w)) * x[i], dLogP, 1e-5 * Math.abs(dLogP) + 1e-8);
				Assert.assertEquals(-p.apply(w) * x[i], dLog1mP, 1e-5 * Math.abs(dLog1mP) + 1e-8);
			}
		}
	}
}

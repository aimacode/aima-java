package aima.core.learning.numeric;

import java.util.Hashtable;
import java.util.List;
import java.util.Random;

import aima.core.learning.framework.Attribute;
import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.DataSetSpecification;
import aima.core.learning.framework.Example;
import aima.core.learning.inductive.DecisionTree;
import aima.core.util.Util;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Chapter 19 (3rd
 * Edition: Chapter 18).<br>
 * <br>
 * Random data sets to try the learners on: the majority and parity functions
 * of k bits, the exclusive or of two bits and its continuous version, and the
 * restaurant examples labeled by the decision tree of Figure 19.3 (3rd
 * Edition: Figure 18.2).
 *
 * @author Donato Meoli
 */
public class SyntheticDataSets {

	private SyntheticDataSets() {
	}

	/**
	 * @return n examples of k random bits, with target 1 if more than half
	 *         of the bits are 1, 0 otherwise.
	 */
	public static NumericDataSet majority(int k, int n, Random random) {
		NumericDataSet ds = new NumericDataSet();
		for (int j = 0; j < n; j++) {
			double[] bits = randomBits(k, random);
			int ones = ones(bits);
			ds.add(bits, ones > k / 2.0 ? "1" : "0");
		}
		return ds;
	}

	/**
	 * @return n examples of k random bits, with target 1 if an odd number of
	 *         bits are 1, 0 otherwise.
	 */
	public static NumericDataSet parity(int k, int n, Random random) {
		NumericDataSet ds = new NumericDataSet();
		for (int j = 0; j < n; j++) {
			double[] bits = randomBits(k, random);
			ds.add(bits, Integer.toString(ones(bits) % 2));
		}
		return ds;
	}

	/**
	 * @return n examples of the exclusive or of 2 bits.
	 */
	public static NumericDataSet xor(int n, Random random) {
		return parity(2, n, random);
	}

	/**
	 * @return n examples of 2 inputs uniform in [0, 2), whose target is 1 if
	 *         their integer parts differ, 0 otherwise.
	 */
	public static NumericDataSet continuousXor(int n, Random random) {
		NumericDataSet ds = new NumericDataSet();
		for (int j = 0; j < n; j++) {
			double x = 2 * random.nextDouble();
			double y = 2 * random.nextDouble();
			ds.add(new double[] { x, y }, (int) x != (int) y ? "1" : "0");
		}
		return ds;
	}

	/**
	 * @return n restaurant examples with random values of the attributes,
	 *         whose will_wait is the decision of
	 *         {@link #waitingDecisionTree()}.
	 */
	public static DataSet syntheticRestaurant(int n, Random random) {
		DataSetSpecification spec = DataSetFactory.createRestaurantDataSetSpec();
		DecisionTree tree = waitingDecisionTree();
		String target = spec.getTarget();
		DataSet ds = new DataSet(spec);
		for (int j = 0; j < n; j++) {
			Hashtable<String, Attribute> values = new Hashtable<>();
			for (String a : spec.getAttributeNames()) {
				List<String> possible = spec.getPossibleAttributeValues(a);
				values.put(a, spec.getAttributeSpecFor(a).createAttribute(possible.get(random.nextInt(possible.size()))));
			}
			String decision = (String) tree.predict(new Example(values, values.get(target)));
			values.put(target, spec.getAttributeSpecFor(target).createAttribute(decision));
			ds.add(new Example(values, values.get(target)));
		}
		return ds;
	}

	/**
	 * @return the decision tree of the book for deciding whether to wait for
	 *         a table, on the attributes of
	 *         {@link DataSetFactory#createRestaurantDataSetSpec()}.
	 */
	public static DecisionTree waitingDecisionTree() {
		DecisionTree bar = new DecisionTree("bar");
		bar.addLeaf(Util.NO, Util.NO);
		bar.addLeaf(Util.YES, Util.YES);
		DecisionTree reservation = new DecisionTree("reservation");
		reservation.addLeaf(Util.YES, Util.YES);
		reservation.addNode(Util.NO, bar);
		DecisionTree friSat = new DecisionTree("fri/sat");
		friSat.addLeaf(Util.NO, Util.NO);
		friSat.addLeaf(Util.YES, Util.YES);
		DecisionTree alternate1 = new DecisionTree("alternate");
		alternate1.addNode(Util.NO, reservation);
		alternate1.addNode(Util.YES, friSat);
		DecisionTree raining = new DecisionTree("raining");
		raining.addLeaf(Util.NO, Util.NO);
		raining.addLeaf(Util.YES, Util.YES);
		DecisionTree alternate2 = new DecisionTree("alternate");
		alternate2.addLeaf(Util.NO, Util.YES);
		alternate2.addNode(Util.YES, raining);
		DecisionTree hungry = new DecisionTree("hungry");
		hungry.addLeaf(Util.NO, Util.YES);
		hungry.addNode(Util.YES, alternate2);
		DecisionTree waitEstimate = new DecisionTree("wait_estimate");
		waitEstimate.addLeaf(">60", Util.NO);
		waitEstimate.addNode("30-60", alternate1);
		waitEstimate.addNode("10-30", hungry);
		waitEstimate.addLeaf("0-10", Util.YES);
		DecisionTree patrons = new DecisionTree("patrons");
		patrons.addLeaf("None", Util.NO);
		patrons.addLeaf("Some", Util.YES);
		patrons.addNode("Full", waitEstimate);
		return patrons;
	}

	private static double[] randomBits(int k, Random random) {
		double[] bits = new double[k];
		for (int i = 0; i < k; i++) {
			bits[i] = random.nextInt(2);
		}
		return bits;
	}

	private static int ones(double[] bits) {
		int ones = 0;
		for (double b : bits) {
			ones += (int) b;
		}
		return ones;
	}
}

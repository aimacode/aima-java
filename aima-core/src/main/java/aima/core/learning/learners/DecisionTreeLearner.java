package aima.core.learning.learners;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.learning.framework.NumericAttributeSpecification;
import aima.core.learning.inductive.ConstantDecisonTree;
import aima.core.learning.inductive.DecisionTree;
import aima.core.learning.inductive.SplitPointDecisionTree;
import aima.core.util.Util;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 * @author Mike Stampone
 */
public class DecisionTreeLearner implements Learner {
	private DecisionTree tree;

	private final String defaultValue;

	public DecisionTreeLearner() {
		this.defaultValue = "Unable To Classify";

	}

	// used when you have to test a non induced tree (eg: for testing)
	public DecisionTreeLearner(DecisionTree tree, String defaultValue) {
		this.tree = tree;
		this.defaultValue = defaultValue;
	}

	//
	// START-Learner

	/**
	 * Induces the decision tree from the specified set of examples
	 * 
	 * @param ds
	 *            a set of examples for constructing the decision tree
	 */
	@Override
	public void train(DataSet ds) {
		List<String> attributes = ds.getNonTargetAttributes();
		this.tree = decisionTreeLearning(ds, attributes,
				new ConstantDecisonTree(defaultValue));
	}

	@Override
	public String predict(Example e) {
		return (String) tree.predict(e);
	}

	@Override
	public int[] test(DataSet ds) {
		int[] results = new int[] { 0, 0 };

		for (Example e : ds.examples) {
			if (e.targetValue().equals(tree.predict(e))) {
				results[0] = results[0] + 1;
			} else {
				results[1] = results[1] + 1;
			}
		}
		return results;
	}

	// END-Learner
	//

	/**
	 * Returns the decision tree of this decision tree learner
	 * 
	 * @return the decision tree of this decision tree learner
	 */
	public DecisionTree getDecisionTree() {
		return tree;
	}

	//
	// PRIVATE METHODS
	//

	private DecisionTree decisionTreeLearning(DataSet ds,
			List<String> attributeNames, ConstantDecisonTree defaultTree) {
		if (ds.size() == 0) {
			return defaultTree;
		}
		if (allExamplesHaveSameClassification(ds)) {
			return new ConstantDecisonTree(ds.getExample(0).targetValue());
		}
		Split split = chooseSplit(ds, attributeNames);
		if (split == null) {
			return majorityValue(ds);
		}
		ConstantDecisonTree m = majorityValue(ds);

		if (split.isNumeric()) {
			// a numeric attribute can be tested again, on another split point,
			// further down: each subtree has fewer examples, so this ends
			DataSet atMost = ds.emptyDataSet();
			DataSet above = ds.emptyDataSet();
			for (Example e : ds.examples)
				(e.getAttributeValueAsDouble(split.attribute) <= split.splitPoint ? atMost : above).add(e);
			return new SplitPointDecisionTree(split.attribute, split.splitPoint,
					decisionTreeLearning(atMost, attributeNames, m),
					decisionTreeLearning(above, attributeNames, m));
		}

		DecisionTree tree = new DecisionTree(split.attribute);
		List<String> values = ds.getPossibleAttributeValues(split.attribute);
		for (String v : values) {
			DataSet filtered = ds.matchingDataSet(split.attribute, v);
			List<String> newAttribs = Util.removeFrom(attributeNames,
					split.attribute);
			DecisionTree subTree = decisionTreeLearning(filtered, newAttribs, m);
			tree.addNode(v, subTree);

		}

		return tree;
	}

	private ConstantDecisonTree majorityValue(DataSet ds) {
		Learner learner = new MajorityLearner();
		learner.train(ds);
		return new ConstantDecisonTree(learner.predict(ds.getExample(0)));
	}

	/**
	 * Returns the test with the greatest information gain: a string attribute
	 * or, for a numeric attribute, its best split point. Returns null if no
	 * attribute is left that can split the examples.
	 */
	private Split chooseSplit(DataSet ds, List<String> attributeNames) {
		Split best = null;
		for (String attr : attributeNames) {
			Split split = isNumeric(ds, attr) ? bestSplitPoint(ds, attr)
					: new Split(attr, Double.NaN, ds.calculateGainFor(attr));
			if (split != null && (best == null || split.gain > best.gain))
				best = split;
		}
		return best;
	}

	private static boolean isNumeric(DataSet ds, String attr) {
		return ds.specification.getAttributeSpecFor(attr) instanceof NumericAttributeSpecification;
	}

	/**
	 * Sorts the examples on the attribute and tries the midpoints between
	 * consecutive distinct values (AIMA4e, section 19.3.5). Returns null if
	 * all the examples have the same value.
	 */
	private static Split bestSplitPoint(DataSet ds, String attr) {
		List<Example> sorted = new ArrayList<>(ds.examples);
		sorted.sort(Comparator.comparingDouble(e -> e.getAttributeValueAsDouble(attr)));
		Map<String, Integer> atMost = new HashMap<>();
		Map<String, Integer> above = new HashMap<>();
		for (Example e : sorted)
			above.merge(e.targetValue(), 1, Integer::sum);
		double information = entropy(above);
		int n = sorted.size();
		Split best = null;
		for (int i = 0; i < n - 1; i++) {
			String target = sorted.get(i).targetValue();
			atMost.merge(target, 1, Integer::sum);
			above.merge(target, -1, Integer::sum);
			double v = sorted.get(i).getAttributeValueAsDouble(attr);
			double next = sorted.get(i + 1).getAttributeValueAsDouble(attr);
			if (v == next)
				continue;
			double remainder = (i + 1.0) / n * entropy(atMost) + (n - i - 1.0) / n * entropy(above);
			double gain = information - remainder;
			if (best == null || gain > best.gain)
				best = new Split(attr, (v + next) / 2, gain);
		}
		return best;
	}

	private static double entropy(Map<String, Integer> counts) {
		double[] data = counts.values().stream().filter(c -> c > 0).mapToDouble(c -> c).toArray();
		return Util.information(Util.normalize(data));
	}

	private static class Split {
		final String attribute;
		final double splitPoint; // NaN for a string attribute
		final double gain;

		Split(String attribute, double splitPoint, double gain) {
			this.attribute = attribute;
			this.splitPoint = splitPoint;
			this.gain = gain;
		}

		boolean isNumeric() {
			return !Double.isNaN(splitPoint);
		}
	}

	private boolean allExamplesHaveSameClassification(DataSet ds) {
		String classification = ds.getExample(0).targetValue();
		return ds.examples.stream().allMatch(ex -> ex.targetValue().equals(classification));
	}
}

package aima.core.learning.inductive;

import aima.core.learning.framework.Example;

/**
 * A decision tree node that tests a numeric attribute against a split point
 * (AIMA4e, section 19.3.5): the examples whose value is at most the split
 * point go to the first subtree, the others to the second one.
 *
 * @author Donato Meoli
 */
public class SplitPointDecisionTree extends DecisionTree {
	private final double splitPoint;
	private final DecisionTree atMost;
	private final DecisionTree above;

	public SplitPointDecisionTree(String attributeName, double splitPoint, DecisionTree atMost,
			DecisionTree above) {
		super(attributeName);
		this.splitPoint = splitPoint;
		this.atMost = atMost;
		this.above = above;
		addNode("<= " + splitPoint, atMost);
		addNode("> " + splitPoint, above);
	}

	public double getSplitPoint() {
		return splitPoint;
	}

	@Override
	public Object predict(Example e) {
		return e.getAttributeValueAsDouble(getAttributeName()) <= splitPoint ? atMost.predict(e)
				: above.predict(e);
	}
}
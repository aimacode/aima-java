package aima.core.learning.learners;

import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;
import java.util.Random;

import aima.core.learning.framework.Attribute;
import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetSpecification;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.8.2 (3rd
 * Edition: Section 18.10).<br>
 * <br>
 * Random forests: an ensemble of decision trees, each trained on a bootstrap
 * sample of the examples (bagging) and on a random subset of the attributes
 * (each kept with probability p, all of them if none is kept); the trees vote
 * on the classification.
 *
 * @author Donato Meoli
 */
public class RandomForestLearner implements Learner {

	private final int n;
	private final double p;
	private final Random random;
	private final List<DecisionTreeLearner> trees = new ArrayList<>();

	public RandomForestLearner() {
		this(5, 0.7, new Random(0));
	}

	public RandomForestLearner(int n, double p, Random random) {
		this.n = n;
		this.p = p;
		this.random = random;
	}

	@Override
	public void train(DataSet ds) {
		trees.clear();
		for (int k = 0; k < n; k++) {
			List<String> attributes = new ArrayList<>();
			for (String a : ds.getNonTargetAttributes()) {
				if (random.nextDouble() < p) {
					attributes.add(a);
				}
			}
			if (attributes.isEmpty()) {
				attributes = ds.getNonTargetAttributes();
			}
			DataSet bag = project(ds, attributes);
			DataSet sample = bag.emptyDataSet();
			for (int j = 0; j < ds.size(); j++) {
				sample.add(bag.getExample(random.nextInt(ds.size())));
			}
			DecisionTreeLearner tree = new DecisionTreeLearner();
			tree.train(sample);
			trees.add(tree);
		}
	}

	@Override
	public String predict(Example e) {
		List<String> votes = new ArrayList<>();
		for (DecisionTreeLearner t : trees) {
			votes.add(t.predict(e));
		}
		return EnsembleLearner.vote(votes);
	}

	@Override
	public int[] test(DataSet ds) {
		return EnsembleLearner.test(this, ds);
	}

	public List<DecisionTreeLearner> getTrees() {
		return new ArrayList<>(trees);
	}

	// the examples restricted to the attributes and the target
	private static DataSet project(DataSet ds, List<String> attributes) {
		DataSetSpecification spec = new DataSetSpecification();
		for (String a : attributes) {
			spec.defineStringAttribute(a, ds.getPossibleAttributeValues(a).toArray(new String[0]));
		}
		String target = ds.getTargetAttributeName();
		spec.defineStringAttribute(target, ds.getPossibleAttributeValues(target).toArray(new String[0]));
		DataSet projected = new DataSet(spec);
		for (Example e : ds.examples) {
			Hashtable<String, Attribute> values = new Hashtable<>();
			for (String a : attributes) {
				values.put(a, spec.getAttributeSpecFor(a).createAttribute(e.getAttributeValueAsString(a)));
			}
			values.put(target, spec.getAttributeSpecFor(target).createAttribute(e.targetValue()));
			projected.add(new Example(values, values.get(target)));
		}
		return projected;
	}

	@Override
	public String toString() {
		return "RandomForestLearner(" + n + " trees)";
	}
}

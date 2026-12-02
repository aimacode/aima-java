package aima.core.learning.learners;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.probability.util.CountingProbDist;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 20.2.2 (3rd
 * Edition: Section 20.2.2).<br>
 * <br>
 * The naive Bayes model: the attributes are independent given the class, so
 * the most likely class of an example is argmax<sub>c</sub> P(c)
 * &Pi;<sub>i</sub> P(x<sub>i</sub> | c), with the probabilities estimated by
 * counting the training examples in a {@link CountingProbDist}, with add-one
 * smoothing over the possible values of each attribute and of the class by
 * default, or with another pseudocount, 0 for the maximum-likelihood estimates
 * of the book (NaiveBayesDiscrete of aima-python).
 *
 * @author Donato Meoli
 */
public class NaiveBayesLearner implements Learner {

	private List<String> classes;
	private List<String> attributes;
	private CountingProbDist<String> classDist;
	private Map<String, Map<String, CountingProbDist<String>>> attributeDists;
	private final double smoothing;

	/** The learner with add-one smoothing. */
	public NaiveBayesLearner() {
		this(1);
	}

	/**
	 * @param smoothing
	 *            the pseudocount of every possible value: 1 for add-one
	 *            smoothing, 0 for the maximum-likelihood estimates.
	 */
	public NaiveBayesLearner(double smoothing) {
		this.smoothing = smoothing;
	}

	private CountingProbDist<String> counter(List<String> values) {
		CountingProbDist<String> dist = new CountingProbDist<>(null, smoothing);
		for (String v : values)
			dist.smoothFor(v);
		return dist;
	}

	@Override
	public void train(DataSet ds) {
		String target = ds.getTargetAttributeName();
		classes = ds.getPossibleAttributeValues(target);
		attributes = ds.getNonTargetAttributes();
		classDist = counter(classes);
		attributeDists = new HashMap<>();
		for (String c : classes) {
			Map<String, CountingProbDist<String>> dists = new HashMap<>();
			for (String a : attributes) {
				dists.put(a, counter(ds.getPossibleAttributeValues(a)));
			}
			attributeDists.put(c, dists);
		}
		for (Example e : ds.examples) {
			String c = e.targetValue();
			classDist.add(c);
			for (String a : attributes) {
				attributeDists.get(c).get(a).add(e.getAttributeValueAsString(a));
			}
		}
	}

	/**
	 * @return P(c) &Pi;<sub>i</sub> P(x<sub>i</sub> | c), the unnormalized
	 *         probability of the class for the example.
	 */
	public double classProbability(String c, Example e) {
		double p = classDist.probability(c);
		for (String a : attributes) {
			p *= attributeDists.get(c).get(a).probability(e.getAttributeValueAsString(a));
		}
		return p;
	}

	@Override
	public String predict(Example e) {
		String best = classes.get(0);
		for (String c : classes) {
			if (classProbability(c, e) > classProbability(best, e)) {
				best = c;
			}
		}
		return best;
	}

	@Override
	public int[] test(DataSet ds) {
		return EnsembleLearner.test(this, ds);
	}

	@Override
	public String toString() {
		return "NaiveBayesLearner(" + (classes == null ? "" : String.join(", ", classes)) + ")";
	}
}

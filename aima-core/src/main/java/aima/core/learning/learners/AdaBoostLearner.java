package aima.core.learning.learners;

import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.learning.framework.WeightedLearner;
import aima.core.util.Util;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 * 
 */
public class AdaBoostLearner implements Learner {

	private static final double EPSILON = 1.0e-10;

	private List<Learner> learners;

	private DataSet dataSet;

	private double[] exampleWeights;

	private Hashtable<Learner, Double> learnerWeights;

	public AdaBoostLearner(List<Learner> learners, DataSet ds) {
		this.learners = learners;
		this.dataSet = ds;

		initializeExampleWeights(ds.examples.size());
		initializeHypothesisWeights(learners.size());
	}

	/**
	 * ADABOOST of Figure 19.25, where the k-th learner of the list, trained on
	 * the weighted examples, gives the k-th hypothesis. The loop always goes on
	 * to the K-th hypothesis: an error of 0 is raised to a small epsilon, so
	 * that a perfect hypothesis gets a large but finite weight. It
	 * does not stop at an error above 1/2, as the figure does, since
	 * the learners of the list are fixed in advance (e.g., the stumps of the
	 * restaurant data) rather than chosen by L for the current weights: such a
	 * hypothesis gets a negative weight, i.e., its vote is reversed, and the
	 * error is kept below 1 - epsilon as in the figure.
	 */
	public void train(DataSet ds) {
		initializeExampleWeights(ds.examples.size());

		for (Learner learner : learners) {
			if (learner instanceof WeightedLearner) {
				// a learner that can use the weights of the examples
				((WeightedLearner) learner).train(ds, exampleWeights.clone());
			} else {
				learner.train(ds);
			}

			double error = calculateError(ds, learner);
			error = Math.min(Math.max(error, EPSILON), 1.0 - EPSILON);

			adjustExampleWeights(ds, learner, error);

			learnerWeights.put(learner, 0.5 * Math.log((1.0 - error) / error));
		}
	}

	public String predict(Example e) {
		return weightedMajority(e);
	}

	public int[] test(DataSet ds) {
		int[] results = new int[] { 0, 0 };

		for (Example e : ds.examples) {
			if (e.targetValue().equals(predict(e))) {
				results[0] = results[0] + 1;
			} else {
				results[1] = results[1] + 1;
			}
		}
		return results;
	}

	//
	// PRIVATE METHODS
	//

	private String weightedMajority(Example e) {
		return weightedMajority(learners, learnerWeights,
				dataSet.getPossibleAttributeValues(dataSet.getTargetAttributeName()), e);
	}

	/**
	 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.8.<br>
	 * <br>
	 * The weighted-majority vote of an ensemble: each learner votes for the
	 * value it predicts with its weight, and the value with the most votes
	 * wins (the first one of targetValues in case of ties).
	 *
	 * @param learners     the hypotheses of the ensemble.
	 * @param weights      the weight of each hypothesis.
	 * @param targetValues the possible values of the target attribute.
	 * @param e            the example to classify.
	 * @return the target value with the maximum weighted vote.
	 */
	public static String weightedMajority(List<Learner> learners, Map<Learner, Double> weights,
			List<String> targetValues, Example e) {
		Map<String, Double> votes = new HashMap<>();
		for (Learner learner : learners)
			votes.merge(learner.predict(e), weights.get(learner), Double::sum);
		String result = targetValues.get(0);
		double score = votes.getOrDefault(result, 0.0);
		for (String value : targetValues) {
			double scoreOfValue = votes.getOrDefault(value, 0.0);
			if (scoreOfValue > score) {
				result = value;
				score = scoreOfValue;
			}
		}
		return result;
	}

	private void initializeExampleWeights(int size) {
		if (size == 0) {
			throw new RuntimeException(
					"cannot initialize Ensemble learning with Empty Dataset");
		}
		double value = 1.0 / (1.0 * size);
		exampleWeights = new double[size];
		for (int i = 0; i < size; i++) {
			exampleWeights[i] = value;
		}
	}

	private void initializeHypothesisWeights(int size) {
		if (size == 0) {
			throw new RuntimeException(
					"cannot initialize Ensemble learning with Zero Learners");
		}

		learnerWeights = new Hashtable<Learner, Double>();
		for (Learner le : learners) {
			learnerWeights.put(le, 1.0);
		}
	}

	private double calculateError(DataSet ds, Learner l) {
		double error = 0.0;
		for (int i = 0; i < ds.examples.size(); i++) {
			Example e = ds.getExample(i);
			if (!(l.predict(e).equals(e.targetValue()))) {
				error = error + exampleWeights[i];
			}
		}
		return error;
	}

	private void adjustExampleWeights(DataSet ds, Learner l, double error) {
		double epsilon = error / (1.0 - error);
		for (int j = 0; j < ds.examples.size(); j++) {
			Example e = ds.getExample(j);
			if ((l.predict(e).equals(e.targetValue()))) {
				exampleWeights[j] = exampleWeights[j] * epsilon;
			}
		}
		exampleWeights = Util.normalize(exampleWeights);
	}
}

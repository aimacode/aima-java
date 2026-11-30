package aima.core.learning.learners;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.8 (3rd
 * Edition: Section 18.10).<br>
 * <br>
 * Ensemble learning: a collection of hypotheses, trained on the same examples,
 * that vote on the classification (the ties go to the value voted by the first
 * hypothesis among the tied ones).
 *
 * @author Donato Meoli
 */
public class EnsembleLearner implements Learner {

	private final List<Learner> learners;

	public EnsembleLearner(List<Learner> learners) {
		this.learners = new ArrayList<>(learners);
	}

	@Override
	public void train(DataSet ds) {
		for (Learner l : learners) {
			l.train(ds);
		}
	}

	@Override
	public String predict(Example e) {
		List<String> votes = new ArrayList<>();
		for (Learner l : learners) {
			votes.add(l.predict(e));
		}
		return vote(votes);
	}

	@Override
	public int[] test(DataSet ds) {
		return test(this, ds);
	}

	public List<Learner> getLearners() {
		return new ArrayList<>(learners);
	}

	/**
	 * @return the number of examples whose target the learner predicts and
	 *         of those it does not.
	 */
	static int[] test(Learner learner, DataSet ds) {
		int[] results = new int[] { 0, 0 };
		for (Example e : ds.examples) {
			if (e.targetValue().equals(learner.predict(e))) {
				results[0]++;
			} else {
				results[1]++;
			}
		}
		return results;
	}

	/**
	 * @return the most frequent of the values, the first one in case of ties.
	 */
	public static <T> T vote(List<T> values) {
		List<Double> ones = new ArrayList<>();
		for (int i = 0; i < values.size(); i++) {
			ones.add(1.0);
		}
		return weightedMode(values, ones);
	}

	/**
	 * @return the value with the greatest total weight, the first one in case
	 *         of ties (WEIGHTED-MODE of aima-python).
	 */
	public static <T> T weightedMode(List<T> values, List<Double> weights) {
		Map<T, Double> totals = new HashMap<>();
		for (int i = 0; i < values.size(); i++) {
			totals.merge(values.get(i), weights.get(i), Double::sum);
		}
		T best = values.get(0);
		for (T v : values) {
			if (totals.get(v) > totals.get(best)) {
				best = v;
			}
		}
		return best;
	}

	@Override
	public String toString() {
		return "EnsembleLearner(" + learners + ")";
	}
}

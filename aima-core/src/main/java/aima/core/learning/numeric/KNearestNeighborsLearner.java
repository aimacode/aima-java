package aima.core.learning.numeric;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.7.1 (3rd
 * Edition: Section 18.8.1).<br>
 * <br>
 * k-nearest neighbors: the class of an input is the majority vote of the k
 * training examples closest to it in Euclidean distance (the Minkowski
 * distance L<sup>2</sup>). The ties of distance go to the example that comes
 * first in the data set, the ties of the vote to the class of the nearest
 * example among the tied ones.
 *
 * @author Donato Meoli
 */
public class KNearestNeighborsLearner implements NumericLearner {

	private final int k;
	private NumericDataSet examples = new NumericDataSet();

	public KNearestNeighborsLearner() {
		this(1);
	}

	public KNearestNeighborsLearner(int k) {
		if (k < 1) {
			throw new IllegalArgumentException("k must be at least 1.");
		}
		this.k = k;
	}

	@Override
	public void train(NumericDataSet ds) {
		examples = ds;
	}

	@Override
	public String predict(double[] x) {
		List<Integer> indexes = new ArrayList<>();
		double[] distances = new double[examples.size()];
		for (int i = 0; i < examples.size(); i++) {
			indexes.add(i);
			distances[i] = distance(examples.getInput(i), x);
		}
		// the sort is stable, so the ties keep the order of the data set
		indexes.sort(Comparator.comparingDouble(i -> distances[i]));
		List<Integer> nearest = indexes.subList(0, Math.min(k, indexes.size()));
		Map<String, Integer> votes = new HashMap<>();
		for (int i : nearest) {
			votes.merge(examples.getTarget(i), 1, Integer::sum);
		}
		String best = examples.getTarget(nearest.get(0));
		for (int i : nearest) {
			String c = examples.getTarget(i);
			if (votes.get(c) > votes.get(best)) {
				best = c;
			}
		}
		return best;
	}

	/**
	 * @return the Euclidean distance of the two vectors.
	 */
	public static double distance(double[] a, double[] b) {
		double sum = 0;
		for (int i = 0; i < a.length; i++) {
			sum += (a[i] - b[i]) * (a[i] - b[i]);
		}
		return Math.sqrt(sum);
	}

	@Override
	public String toString() {
		return "KNearestNeighborsLearner(k = " + k + ")";
	}
}

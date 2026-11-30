package aima.core.learning.learners;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import aima.core.probability.util.CountingProbDist;
import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 20.2.2 (3rd
 * Edition: Section 20.2.2).<br>
 * <br>
 * A naive Bayes classifier given directly by the prior of each class and the
 * distribution of the observations in it: a sequence of observations goes to
 * the class that maximizes P(c) &Pi;<sub>i</sub> P(o<sub>i</sub> | c), the
 * first one in case of ties (NaiveBayesSimple of aima-python).
 *
 * @author Donato Meoli
 */
public class SimpleNaiveBayes<T> {

	private final Map<String, Pair<Double, CountingProbDist<T>>> classes;

	/**
	 * @param classes
	 *            for each class name, in order, its prior and the distribution
	 *            of the observations in it.
	 */
	public SimpleNaiveBayes(LinkedHashMap<String, Pair<Double, CountingProbDist<T>>> classes) {
		this.classes = new LinkedHashMap<>(classes);
	}

	public String predict(Iterable<T> observations) {
		String best = null;
		double bestP = Double.NEGATIVE_INFINITY;
		for (Map.Entry<String, Pair<Double, CountingProbDist<T>>> c : classes.entrySet()) {
			double p = c.getValue().getFirst();
			for (T o : observations) {
				p *= c.getValue().getSecond().probability(o);
			}
			if (p > bestP) {
				best = c.getKey();
				bestP = p;
			}
		}
		return best;
	}

	@Override
	public String toString() {
		return "SimpleNaiveBayes(" + new ArrayList<>(classes.keySet()) + ")";
	}
}

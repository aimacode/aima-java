package aima.core.probability.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 20.2 (3rd
 * Edition: Section 20.2).<br>
 * <br>
 * A probability distribution formed by observing and counting examples, the
 * maximum-likelihood estimate of the probability of each value as its relative
 * frequency. With a default count of 1 (add-one smoothing) every value asked
 * for counts as observed once more, so that the unseen values do not get
 * probability 0; as in aima-python, asking for the probability of an unseen
 * value adds it to the possible values with the default count.
 *
 * @author Donato Meoli
 */
public class CountingProbDist<T> {

	// the values in the order of their first occurrence
	private final List<T> values = new ArrayList<>();
	private final Map<T, Double> counts = new HashMap<>();
	private final double defaultCount;
	private double total;

	public CountingProbDist() {
		this(Collections.emptyList(), 0);
	}

	public CountingProbDist(Iterable<T> observations) {
		this(observations, 0);
	}

	/**
	 * @param observations
	 *            the observations to count (may be null).
	 * @param defaultCount
	 *            the count every value starts from (0 for no smoothing).
	 */
	public CountingProbDist(Iterable<T> observations, double defaultCount) {
		this.defaultCount = defaultCount;
		if (observations != null)
			for (T o : observations)
				add(o);
	}

	/**
	 * Adds an observation of the value.
	 */
	public void add(T o) {
		smoothFor(o);
		counts.merge(o, 1.0, Double::sum);
		total++;
	}

	/**
	 * Includes the value among the possible ones, with the default count,
	 * whether or not it has been observed.
	 */
	public void smoothFor(T o) {
		if (!counts.containsKey(o)) {
			values.add(o);
			counts.put(o, defaultCount);
			total += defaultCount;
		}
	}

	/**
	 * @return the estimate of the probability of the value (0 if nothing has
	 *         been observed).
	 */
	public double probability(T o) {
		smoothFor(o);
		return total == 0 ? 0 : counts.get(o) / total;
	}

	public double count(T o) {
		return counts.getOrDefault(o, 0.0);
	}

	public double getTotal() {
		return total;
	}

	public List<T> getValues() {
		return new ArrayList<>(values);
	}

	/**
	 * @return the n most frequent values with their counts; as in aima-python,
	 *         the ties go to the greater value if the values are comparable,
	 *         otherwise to the first occurrence.
	 */
	@SuppressWarnings("unchecked")
	public List<Pair<T, Double>> top(int n) {
		// the sort is stable, so the ties between values that are not
		// comparable keep the order of the first occurrence
		List<T> sorted = new ArrayList<>(values);
		sorted.sort((a, b) -> {
			int c = Double.compare(counts.get(b), counts.get(a));
			if (c == 0 && a instanceof Comparable && b instanceof Comparable)
				c = ((Comparable<Object>) b).compareTo(a);
			return c;
		});
		return sorted.stream().limit(n).map(v -> new Pair<>(v, counts.get(v))).collect(Collectors.toList());
	}

	/**
	 * @return a value sampled with the probability of its count.
	 */
	public T sample(Random random) {
		double r = random.nextDouble() * total;
		for (T v : values) {
			r -= counts.get(v);
			if (r < 0) {
				return v;
			}
		}
		return values.get(values.size() - 1);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		CountingProbDist<?> other = (CountingProbDist<?>) o;
		return defaultCount == other.defaultCount && counts.equals(other.counts);
	}

	@Override
	public int hashCode() {
		return 31 * Double.hashCode(defaultCount) + counts.hashCode();
	}

	@Override
	public String toString() {
		return values.stream().map(v -> v + ": " + counts.get(v)).collect(Collectors.joining(", ", "{", "}"));
	}
}

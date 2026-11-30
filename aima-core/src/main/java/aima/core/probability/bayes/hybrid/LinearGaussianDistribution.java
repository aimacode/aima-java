package aima.core.probability.bayes.hybrid;

import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.TreeMap;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 13.2.3.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 14.3.<br>
 * <br>
 * The linear Gaussian distribution of a continuous variable whose mean varies
 * linearly with the values h<sub>i</sub> of its continuous parents:
 * N(&Sigma;<sub>i</sub> a<sub>i</sub> h<sub>i</sub> + b, &sigma;<sup>2</sup>),
 * as P(c | h, subsidy) of the example of the harvest and the cost (Equation
 * 13.4).
 *
 * @author Donato Meoli
 */
public class LinearGaussianDistribution implements HybridDistribution {

	private final double sigma;
	private final double b;
	private final Map<String, Double> a;

	/**
	 * @param sigma
	 *            the standard deviation.
	 * @param b
	 *            the intercept of the mean.
	 * @param a
	 *            the coefficient of each continuous parent in the mean.
	 */
	public LinearGaussianDistribution(double sigma, double b, Map<String, Double> a) {
		this.sigma = sigma;
		this.b = b;
		this.a = new TreeMap<>(a);
	}

	@Override
	public double p(Object value, Map<String, Double> continuousEvent) {
		double mean = b;
		for (Map.Entry<String, Double> h : continuousEvent.entrySet()) {
			mean += a.getOrDefault(h.getKey(), 0.0) * h.getValue();
		}
		double z = (((Number) value).doubleValue() - mean) / sigma;
		return 1 / (sigma * Math.sqrt(2 * Math.PI)) * Math.exp(-0.5 * z * z);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		LinearGaussianDistribution other = (LinearGaussianDistribution) o;
		return sigma == other.sigma && b == other.b && a.equals(other.a);
	}

	@Override
	public int hashCode() {
		return Objects.hash(sigma, b, a);
	}

	@Override
	public String toString() {
		StringJoiner mean = new StringJoiner(" + ");
		for (Map.Entry<String, Double> kv : a.entrySet()) {
			mean.add(kv.getValue() + "*" + kv.getKey());
		}
		return "N(" + mean + " + " + b + ", " + sigma + "^2)";
	}
}

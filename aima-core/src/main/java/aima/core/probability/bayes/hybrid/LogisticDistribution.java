package aima.core.probability.bayes.hybrid;

import java.util.Map;
import java.util.Objects;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 13.2.3.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 14.3.<br>
 * <br>
 * The soft threshold of a Boolean variable with continuous parents, as P(buys
 * | cost): the logistic function of the standardized values (h - &mu;) /
 * &sigma; of the parents, with the slope 4 / &radic;(2&pi;) that makes it
 * close to the probit distribution (Equation 13.5); P(true) decreases as the
 * parent grows.
 *
 * @author Donato Meoli
 */
public class LogisticDistribution implements HybridDistribution {

	private final double mu;
	private final double sigma;

	public LogisticDistribution(double mu, double sigma) {
		this.mu = mu;
		this.sigma = sigma;
	}

	@Override
	public double p(Object value, Map<String, Double> continuousEvent) {
		double x = 1;
		for (double h : continuousEvent.values()) {
			x *= (h - mu) / sigma;
		}
		double pTrue = 1 - 1 / (1 + Math.exp(-4 / Math.sqrt(2 * Math.PI) * x));
		return (Boolean) value ? pTrue : 1 - pTrue;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		LogisticDistribution other = (LogisticDistribution) o;
		return mu == other.mu && sigma == other.sigma;
	}

	@Override
	public int hashCode() {
		return Objects.hash(mu, sigma);
	}

	@Override
	public String toString() {
		return "Logistic(" + mu + ", " + sigma + ")";
	}
}

package aima.core.probability.bayes.hybrid;

import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 13.2.3.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 14.3.<br>
 * <br>
 * The conditional distribution of a node of a hybrid Bayesian network given
 * the values of its continuous parents, for one assignment of its discrete
 * parents.
 *
 * @author Donato Meoli
 */
public interface HybridDistribution {

	/**
	 * @param value
	 *            the value of the node (a Double for a continuous node, a
	 *            Boolean for a discrete one).
	 * @param continuousEvent
	 *            the values of the continuous parents, by name.
	 * @return the density (continuous node) or the probability (discrete node)
	 *         of the value.
	 */
	double p(Object value, Map<String, Double> continuousEvent);
}

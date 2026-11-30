package aima.core.probability.bayes.hybrid;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 13.2.3.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 14.3.<br>
 * <br>
 * A node of a hybrid Bayesian network, i.e., a continuous node or a discrete
 * node with continuous parents. The values of its discrete parents select a
 * distribution (as the two linear Gaussians of P(Cost | Harvest, Subsidy) of
 * Figure 13.5), which is then evaluated on the values of its continuous
 * parents.
 *
 * @author Donato Meoli
 */
public class ContinuousBayesNode {

	private final String variable;
	private final List<String> discreteParents;
	private final List<String> continuousParents;
	private final Map<String, HybridDistribution> parameters;

	/**
	 * @param variable
	 *            the name of the variable.
	 * @param discreteParents
	 *            the names of the discrete parents.
	 * @param continuousParents
	 *            the names of the continuous parents.
	 * @param parameters
	 *            the distribution for each assignment of the discrete parents,
	 *            keyed by their values (as String.valueOf) joined with ", " in
	 *            the order of the parents ("" if there are none).
	 */
	public ContinuousBayesNode(String variable, List<String> discreteParents, List<String> continuousParents,
			Map<String, HybridDistribution> parameters) {
		this.variable = variable;
		this.discreteParents = new ArrayList<>(discreteParents);
		this.continuousParents = new ArrayList<>(continuousParents);
		this.parameters = new LinkedHashMap<>(parameters);
	}

	public String getVariable() {
		return variable;
	}

	public List<String> getParents() {
		List<String> parents = new ArrayList<>(discreteParents);
		parents.addAll(continuousParents);
		return parents;
	}

	/**
	 * @return the probability (or density) of the value of the node given the
	 *         values of its continuous and discrete parents.
	 */
	public double continuousP(Object value, Map<String, Double> continuousEvent, Map<String, Object> discreteEvent) {
		StringJoiner key = new StringJoiner(", ");
		for (String parent : discreteParents) {
			key.add(String.valueOf(discreteEvent.get(parent)));
		}
		HybridDistribution distribution = parameters.get(key.toString());
		if (distribution == null) {
			throw new IllegalArgumentException("No distribution for the discrete parents " + key);
		}
		Map<String, Double> parentValues = new LinkedHashMap<>();
		for (String parent : continuousParents) {
			parentValues.put(parent, continuousEvent.getOrDefault(parent, 0.0));
		}
		return distribution.p(value, parentValues);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		ContinuousBayesNode other = (ContinuousBayesNode) o;
		return variable.equals(other.variable) && discreteParents.equals(other.discreteParents)
				&& continuousParents.equals(other.continuousParents);
	}

	@Override
	public int hashCode() {
		return variable.hashCode();
	}

	@Override
	public String toString() {
		return "(" + variable + ", " + String.join(" ", getParents()) + ")";
	}
}

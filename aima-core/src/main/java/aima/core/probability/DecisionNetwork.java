package aima.core.probability;

import aima.core.probability.bayes.BayesInference;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.domain.FiniteDomain;
import aima.core.probability.proposition.AssignmentProposition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 16.5 (3rd
 * Edition: Section 16.5, page 626).<br>
 * <br>
 * Decision networks combine Bayesian networks with additional node types for
 * actions and utilities. This one has a single decision node D, whose values
 * are the actions, and a single utility node U with parents Pa(U); the
 * expected utility of an action a given the evidence e is
 *
 * <pre>
 * EU(a | e) = &Sigma;<sub>x</sub> P(Pa(U) = x | e, D = a) U(x, a)
 * </pre>
 *
 * and the best action is the one with the maximum expected utility. The
 * decision node may be a node of the Bayesian network (then it is set as
 * evidence and may influence the chance nodes) or a variable known only to
 * the utility function.
 *
 * @author Donato Meoli
 * @author Samagra Sharma
 */
public class DecisionNetwork {

	// The underlying Bayesian network
	private final BayesianNetwork network;
	// The single decision node
	private final RandomVariable decision;
	// The parents of the utility node
	private final List<RandomVariable> utilityParents;
	// The utility of an assignment to the parents of the utility node and to
	// the decision node
	private final ToDoubleFunction<Map<RandomVariable, Object>> utility;
	// To calculate various conditional probabilities
	private final BayesInference inferenceProcedure;

	/**
	 * @param network            the underlying Bayesian Network.
	 * @param decision           the decision node, with a finite domain of
	 *                           actions.
	 * @param utilityParents     the chance nodes the utility depends on.
	 * @param utility            the utility of an assignment to the utility
	 *                           parents and the decision node.
	 * @param inferenceProcedure the inference procedure to be utilised for
	 *                           probability calculations.
	 */
	public DecisionNetwork(BayesianNetwork network, RandomVariable decision, List<RandomVariable> utilityParents,
			ToDoubleFunction<Map<RandomVariable, Object>> utility, BayesInference inferenceProcedure) {
		this.network = network;
		this.decision = decision;
		this.utilityParents = new ArrayList<>(utilityParents);
		this.utility = utility;
		this.inferenceProcedure = inferenceProcedure;
	}

	/** Returns the actions, i.e., the values of the decision node. */
	public List<Object> getActions() {
		return new ArrayList<>(((FiniteDomain) decision.getDomain()).getPossibleValues());
	}

	/**
	 * Returns EU(action | evidence).
	 */
	public double getExpectedUtility(Object action, List<AssignmentProposition> evidence) {
		Map<RandomVariable, Object> known = new HashMap<>();
		List<AssignmentProposition> givens = new ArrayList<>();
		for (AssignmentProposition ap : evidence) {
			known.put(ap.getTermVariable(), ap.getValue());
			givens.add(ap);
		}
		known.put(decision, action);
		if (network.getVariablesInTopologicalOrder().contains(decision))
			givens.add(new AssignmentProposition(decision, action));
		List<RandomVariable> unknown = new ArrayList<>();
		for (RandomVariable var : utilityParents)
			if (!known.containsKey(var))
				unknown.add(var);
		if (unknown.isEmpty())
			return utility.applyAsDouble(known);
		CategoricalDistribution distribution = inferenceProcedure.ask(unknown.toArray(new RandomVariable[0]),
				givens.toArray(new AssignmentProposition[0]), network);
		double[] result = { 0 };
		distribution.iterateOver((possibleAssignment, probability) -> {
			Map<RandomVariable, Object> world = new HashMap<>(known);
			world.putAll(possibleAssignment);
			result[0] += probability * utility.applyAsDouble(world);
		});
		return result[0];
	}

	/**
	 * Returns the action with the maximum expected utility given the evidence
	 * (the first one in the domain of the decision node in case of ties).
	 */
	public Object getBestAction(List<AssignmentProposition> evidence) {
		Object best = null;
		double bestUtility = Double.NEGATIVE_INFINITY;
		for (Object action : getActions()) {
			double eu = getExpectedUtility(action, evidence);
			if (eu > bestUtility) {
				best = action;
				bestUtility = eu;
			}
		}
		return best;
	}

	/**
	 * Returns MEU(evidence), the expected utility of the best action.
	 */
	public double getMaximumExpectedUtility(List<AssignmentProposition> evidence) {
		return getExpectedUtility(getBestAction(evidence), evidence);
	}

	/**
	 * Returns the value of perfect information of a chance variable E given the
	 * evidence e (equation 16.9 of the 4th edition):
	 *
	 * <pre>
	 * VPI<sub>e</sub>(E) = (&Sigma;<sub>k</sub> P(E = e<sub>k</sub> | e) MEU(e, E = e<sub>k</sub>)) - MEU(e)
	 * </pre>
	 */
	public double getValueOfPerfectInformation(RandomVariable var, List<AssignmentProposition> evidence) {
		for (AssignmentProposition ap : evidence)
			if (ap.getTermVariable().equals(var))
				return 0;
		CategoricalDistribution distribution = inferenceProcedure.ask(new RandomVariable[] { var },
				evidence.toArray(new AssignmentProposition[0]), network);
		double vpi = 0;
		for (Object value : ((FiniteDomain) var.getDomain()).getPossibleValues()) {
			double p = distribution.getValue(value);
			if (p > 0) {
				List<AssignmentProposition> extended = new ArrayList<>(evidence);
				extended.add(new AssignmentProposition(var, value));
				vpi += p * getMaximumExpectedUtility(extended);
			}
		}
		return vpi - getMaximumExpectedUtility(evidence);
	}

	/** Returns the underlying Bayesian Network. */
	public BayesianNetwork getNetwork() {
		return network;
	}

	/** Returns the decision node. */
	public RandomVariable getDecision() {
		return decision;
	}
}

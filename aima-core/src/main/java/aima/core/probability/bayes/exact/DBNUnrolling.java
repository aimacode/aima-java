package aima.core.probability.bayes.exact;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesInference;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.DynamicBayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.Node;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 14.5.2.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 15.5.2.<br>
 * <br>
 * Exact inference in a dynamic Bayesian network by unrolling: the slices 0,
 * ..., t are replicated into an ordinary Bayesian network (the prior network
 * for slice 0, the transition and sensor models for each of the slices 1,
 * ..., t), which is then queried with an exact inference algorithm. Filtering
 * is the query for a state variable of the last slice given the whole
 * sequence of observations. The variable of slice k is named after the state
 * or evidence variable of the DBN, followed by "_k".
 *
 * @author Donato Meoli
 */
public class DBNUnrolling {

	private final DynamicBayesianNetwork dbn;
	// for each slice, the variable of the slice for each variable of X_1 and
	// E_1 of the network
	private final List<Map<RandomVariable, RandomVariable>> slices = new ArrayList<>();

	public DBNUnrolling(DynamicBayesianNetwork dbn) {
		this.dbn = dbn;
	}

	/**
	 * @return the Bayesian network over the slices 0, ..., steps, with the
	 *         evidence variables in the slices 1, ..., steps.
	 */
	public BayesianNetwork unroll(int steps) {
		slices.clear();
		List<Node> roots = new ArrayList<>();
		// slice 0 from the prior network over X_0
		Map<RandomVariable, RandomVariable> slice0 = new LinkedHashMap<>();
		Map<RandomVariable, FiniteNode> nodes0 = new LinkedHashMap<>();
		BayesianNetwork prior = dbn.getPriorNetwork();
		for (RandomVariable x0 : prior.getVariablesInTopologicalOrder()) {
			RandomVariable x1 = dbn.getX_0_to_X_1().get(x0);
			RandomVariable rv = new RandVar(x1.getName() + "_0", x0.getDomain());
			Node node = prior.getNode(x0);
			List<Node> parents = new ArrayList<>();
			for (Node p : node.getParents()) {
				parents.add(nodes0.get(p.getRandomVariable()));
			}
			FiniteNode copy = new FullCPTNode(rv, cptValues(node), parents.toArray(new Node[0]));
			nodes0.put(x0, copy);
			slice0.put(x1, rv);
			if (copy.isRoot()) {
				roots.add(copy);
			}
		}
		slices.add(slice0);
		Map<RandomVariable, FiniteNode> previous = new LinkedHashMap<>();
		for (Map.Entry<RandomVariable, FiniteNode> x0node : nodes0.entrySet()) {
			previous.put(dbn.getX_0_to_X_1().get(x0node.getKey()), x0node.getValue());
		}
		for (int t = 1; t <= steps; t++) {
			Map<RandomVariable, RandomVariable> slice = new LinkedHashMap<>();
			Map<RandomVariable, FiniteNode> current = new LinkedHashMap<>();
			for (RandomVariable v : dbn.getVariablesInTopologicalOrder()) {
				if (dbn.getX_0().contains(v)) {
					continue;
				}
				RandomVariable rv = new RandVar(v.getName() + "_" + t, v.getDomain());
				Node node = dbn.getNode(v);
				List<Node> parents = new ArrayList<>();
				for (Node p : node.getParents()) {
					RandomVariable prv = p.getRandomVariable();
					RandomVariable x1 = dbn.getX_0_to_X_1().get(prv);
					Node parent = x1 != null ? previous.get(x1) : current.get(prv);
					if (parent == null) {
						throw new IllegalArgumentException("A parent of " + v + " is not in the slices.");
					}
					parents.add(parent);
				}
				FiniteNode copy = new FullCPTNode(rv, cptValues(node), parents.toArray(new Node[0]));
				current.put(v, copy);
				slice.put(v, rv);
				if (copy.isRoot()) {
					roots.add(copy);
				}
			}
			slices.add(slice);
			previous = current;
		}
		return new BayesNet(roots.toArray(new Node[0]));
	}

	/**
	 * @return the variable of the slice for a variable of X_1 or E_1 of the
	 *         network, after the last unrolling.
	 */
	public RandomVariable variableAt(RandomVariable rv, int slice) {
		RandomVariable result = slice < 0 || slice >= slices.size() ? null : slices.get(slice).get(rv);
		if (result == null) {
			throw new IllegalArgumentException("No variable " + rv + " in slice " + slice);
		}
		return result;
	}

	/**
	 * Filtering: the distribution of the state variable at the last slice
	 * given the observations of each step.
	 *
	 * @param evidence
	 *            for each step 1, ..., t, the observed values of the evidence
	 *            variables of E_1.
	 * @param query
	 *            a state variable of X_1.
	 * @param inference
	 *            the exact inference algorithm.
	 */
	public CategoricalDistribution filter(List<List<AssignmentProposition>> evidence, RandomVariable query,
			BayesInference inference) {
		int steps = evidence.size();
		BayesianNetwork net = unroll(steps);
		List<AssignmentProposition> e = new ArrayList<>();
		for (int t = 1; t <= steps; t++) {
			for (AssignmentProposition ap : evidence.get(t - 1)) {
				e.add(new AssignmentProposition(variableAt(ap.getTermVariable(), t), ap.getValue()));
			}
		}
		return inference.ask(new RandomVariable[] { variableAt(query, steps) }, e.toArray(new AssignmentProposition[0]),
				net);
	}

	// the values of the CPT of the node, row by row as FullCPTNode takes them
	private static double[] cptValues(Node node) {
		return ((FiniteNode) node).getCPT().getFactorFor().getValues();
	}
}

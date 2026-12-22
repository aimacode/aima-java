package aima.core.probability.bayes.exact;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.Factor;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesInference;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.Node;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.ProbabilityTable;
import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 14.11, page
 * 528.<br>
 * <br>
 * 
 * <pre>
 * function ELIMINATION-ASK(X, e, bn) returns a distribution over X
 *   inputs: X, the query variable
 *           e, observed values for variables E
 *           bn, a Bayesian network specifying joint distribution P(X<sub>1</sub>, ..., X<sub>n</sub>)
 *   
 *   factors <- []
 *   for each var in ORDER(bn.VARS) do
 *       factors <- [MAKE-FACTOR(var, e) | factors]
 *       if var is hidden variable the factors <- SUM-OUT(var, factors)
 *   return NORMALIZE(POINTWISE-PRODUCT(factors))
 * </pre>
 * 
 * Figure 14.11 The variable elimination algorithm for inference in Bayesian
 * networks. <br>
 * <br>
 * <b>Note:</b> The implementation has been extended to handle queries with
 * multiple variables. <br>
 * <b>Note:</b> An elimination order other than the one of {@link #order} can
 * be given, and the scopes of the factors created by the eliminations can be
 * traced (AIMA4e Section 13.3.2), see
 * {@link #eliminationAsk(RandomVariable[], AssignmentProposition[], BayesianNetwork, List, List)}.
 * <br>
 * 
 * @author Ciaran O'Reilly
 */
public class EliminationAsk implements BayesInference {
	//
	private static final ProbabilityTable _identity = new ProbabilityTable(
			new double[] { 1.0 });

	public EliminationAsk() {

	}

	// function ELIMINATION-ASK(X, e, bn) returns a distribution over X
	/**
	 * The ELIMINATION-ASK algorithm in Figure 14.11.
	 * 
	 * @param X
	 *            the query variables.
	 * @param e
	 *            observed values for variables E.
	 * @param bn
	 *            a Bayes net with variables {X} &cup; E &cup; Y /* Y = hidden
	 *            variables //
	 * @return a distribution over the query variables.
	 */
	public CategoricalDistribution eliminationAsk(final RandomVariable[] X,
			final AssignmentProposition[] e, final BayesianNetwork bn) {
		return eliminationAsk(X, e, bn, null, null);
	}

	/**
	 * The ELIMINATION-ASK algorithm with a given elimination order and a trace
	 * of the eliminations.
	 * 
	 * @param X
	 *            the query variables.
	 * @param e
	 *            observed values for variables E.
	 * @param bn
	 *            a Bayes net with variables {X} &cup; E &cup; Y /* Y = hidden
	 *            variables //
	 * @param elimination
	 *            the hidden variables, each once, in the order in which they
	 *            are summed out (the product, then the sum, of AIMA4e Section
	 *            13.3.2), in which case the factors of all the variables are
	 *            made first; or null for the order of {@link #order}.
	 * @param trace
	 *            if not null, each elimination appends to it the pair (var,
	 *            scope), where scope is the set of the variables of the factor
	 *            that summing out var creates.
	 * @return a distribution over the query variables.
	 * @throws IllegalArgumentException
	 *             if elimination does not list each hidden variable once.
	 */
	public CategoricalDistribution eliminationAsk(final RandomVariable[] X,
			final AssignmentProposition[] e, final BayesianNetwork bn,
			final List<RandomVariable> elimination,
			final List<Pair<RandomVariable, Set<RandomVariable>>> trace) {

		// a query variable that is also observed: MAKE-FACTOR would fix it in
		// every factor and drop it from the product, so the query is answered
		// on the other evidence and the values of X that contradict the
		// observation get 0, which leaves all the probability on the observed
		// value, i.e., P(X | e) with X in e
		final Map<RandomVariable, Object> observedX = new HashMap<RandomVariable, Object>();
		List<AssignmentProposition> otherEvidence = new ArrayList<AssignmentProposition>();
		for (AssignmentProposition ap : e) {
			if (Arrays.asList(X).contains(ap.getTermVariable())) {
				observedX.put(ap.getTermVariable(), ap.getValue());
			} else {
				otherEvidence.add(ap);
			}
		}
		if (!observedX.isEmpty()) {
			final ProbabilityTable Q = (ProbabilityTable) eliminationAsk(X,
					otherEvidence.toArray(new AssignmentProposition[otherEvidence.size()]), bn, elimination,
					trace);
			Q.iterateOverTable(new ProbabilityTable.Iterator() {
				int cnt = 0;

				public void iterate(Map<RandomVariable, Object> possibleWorld, double probability) {
					for (Map.Entry<RandomVariable, Object> observed : observedX.entrySet()) {
						if (!observed.getValue().equals(possibleWorld.get(observed.getKey()))) {
							Q.setValue(cnt, 0);
						}
					}
					cnt++;
				}
			});
			return Q.normalize();
		}

		Set<RandomVariable> hidden = new HashSet<RandomVariable>();
		List<RandomVariable> VARS = new ArrayList<RandomVariable>();
		calculateVariables(X, e, bn, hidden, VARS);

		// factors <- []
		List<Factor> factors = new ArrayList<Factor>();
		if (elimination == null) {
			// for each var in ORDER(bn.VARS) do
			for (RandomVariable var : order(bn, VARS)) {
				// factors <- [MAKE-FACTOR(var, e) | factors]
				factors.add(0, makeFactor(var, e, bn));
				// if var is hidden variable then factors <- SUM-OUT(var, factors)
				if (hidden.contains(var)) {
					factors = sumOut(var, factors, bn, trace);
				}
			}
		} else {
			if (elimination.size() != hidden.size() || !hidden.equals(new HashSet<RandomVariable>(elimination))) {
				throw new IllegalArgumentException("The elimination order must list each hidden variable once: "
						+ hidden);
			}
			for (RandomVariable var : VARS) {
				factors.add(makeFactor(var, e, bn));
			}
			for (RandomVariable var : elimination) {
				factors = sumOut(var, factors, bn, trace);
			}
		}
		// return NORMALIZE(POINTWISE-PRODUCT(factors))
		Factor product = pointwiseProduct(factors);
		// Note: Want to ensure the order of the product matches the
		// query variables
		return ((ProbabilityTable) product.pointwiseProductPOS(_identity, X))
				.normalize();
	}

	//
	// START-BayesInference
	public CategoricalDistribution ask(final RandomVariable[] X,
			final AssignmentProposition[] observedEvidence,
			final BayesianNetwork bn) {
		return this.eliminationAsk(X, observedEvidence, bn);
	}

	// END-BayesInference
	//

	//
	// PROTECTED METHODS
	//
	/**
	 * <b>Note:</b>Override this method for a more efficient implementation as
	 * outlined in AIMA3e pgs. 527-28. Calculate the hidden variables from the
	 * Bayesian Network. The default implementation does not perform any of
	 * these.<br>
	 * <br>
	 * Two calcuations to be performed here in order to optimize iteration over
	 * the Bayesian Network:<br>
	 * 1. Calculate the hidden variables to be enumerated over. An optimization
	 * (AIMA3e pg. 528) is to remove 'every variable that is not an ancestor of
	 * a query variable or evidence variable as it is irrelevant to the query'
	 * (i.e. sums to 1). 2. The subset of variables from the Bayesian Network to
	 * be retained after irrelevant hidden variables have been removed.
	 * 
	 * @param X
	 *            the query variables.
	 * @param e
	 *            observed values for variables E.
	 * @param bn
	 *            a Bayes net with variables {X} &cup; E &cup; Y /* Y = hidden
	 *            variables //
	 * @param hidden
	 *            to be populated with the relevant hidden variables Y.
	 * @param bnVARS
	 *            to be populated with the subset of the random variables
	 *            comprising the Bayesian Network with any irrelevant hidden
	 *            variables removed.
	 */
	protected void calculateVariables(final RandomVariable[] X,
			final AssignmentProposition[] e, final BayesianNetwork bn,
			Set<RandomVariable> hidden, Collection<RandomVariable> bnVARS) {

		bnVARS.addAll(bn.getVariablesInTopologicalOrder());
		hidden.addAll(bnVARS);

		for (RandomVariable x : X) {
			hidden.remove(x);
		}
		for (AssignmentProposition ap : e) {
			hidden.removeAll(ap.getScope());
		}

		return;
	}

	/**
	 * <b>Note:</b>Override this method for a more efficient implementation as
	 * outlined in AIMA3e pgs. 527-28. The default implementation does not
	 * perform any of these.<br>
	 * 
	 * @param bn
	 *            the Bayesian Network over which the query is being made. Note,
	 *            is necessary to provide this in order to be able to determine
	 *            the dependencies between variables.
	 * @param vars
	 *            a subset of the RandomVariables making up the Bayesian
	 *            Network, with any irrelevant hidden variables alreay removed.
	 * @return a possibly opimal ordering for the random variables to be
	 *         iterated over by the algorithm. For example, one fairly effective
	 *         ordering is a greedy one: eliminate whichever variable minimizes
	 *         the size of the next factor to be constructed.
	 */
	protected List<RandomVariable> order(BayesianNetwork bn,
			Collection<RandomVariable> vars) {
		// Note: Trivial Approach:
		// For simplicity just return in the reverse order received,
		// i.e. received will be the default topological order for
		// the Bayesian Network and we want to ensure the network
		// is iterated from bottom up to ensure when hidden variables
		// are come across all the factors dependent on them have
		// been seen so far.
		List<RandomVariable> order = new ArrayList<RandomVariable>(vars);
		Collections.reverse(order);

		return order;
	}

	//
	// PRIVATE METHODS
	//
	private Factor makeFactor(RandomVariable var, AssignmentProposition[] e,
			BayesianNetwork bn) {

		Node n = bn.getNode(var);
		if (!(n instanceof FiniteNode)) {
			throw new IllegalArgumentException(
					"Elimination-Ask only works with finite Nodes.");
		}
		FiniteNode fn = (FiniteNode) n;
		List<AssignmentProposition> evidence = new ArrayList<AssignmentProposition>();
		for (AssignmentProposition ap : e) {
			if (fn.getCPT().contains(ap.getTermVariable())) {
				evidence.add(ap);
			}
		}

		return fn.getCPT().getFactorFor(
				evidence.toArray(new AssignmentProposition[evidence.size()]));
	}

	private List<Factor> sumOut(RandomVariable var, List<Factor> factors,
			BayesianNetwork bn, List<Pair<RandomVariable, Set<RandomVariable>>> trace) {
		List<Factor> summedOutFactors = new ArrayList<Factor>();
		List<Factor> toMultiply = new ArrayList<Factor>();
		for (Factor f : factors) {
			if (f.contains(var)) {
				toMultiply.add(f);
			} else {
				// This factor does not contain the variable
				// so no need to sum out - see AIMA3e pg. 527.
				summedOutFactors.add(f);
			}
		}

		Factor summedOut = pointwiseProduct(toMultiply).sumOut(var);
		summedOutFactors.add(summedOut);
		if (trace != null) {
			trace.add(new Pair<RandomVariable, Set<RandomVariable>>(var,
					new HashSet<RandomVariable>(summedOut.getArgumentVariables())));
		}

		return summedOutFactors;
	}

	private Factor pointwiseProduct(List<Factor> factors) {

		Factor product = factors.get(0);
		for (int i = 1; i < factors.size(); i++) {
			product = product.pointwiseProduct(factors.get(i));
		}

		return product;
	}
}
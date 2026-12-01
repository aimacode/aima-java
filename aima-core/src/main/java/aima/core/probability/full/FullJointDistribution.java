package aima.core.probability.full;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.ProbabilityModel;
import aima.core.probability.RandomVariable;
import aima.core.probability.domain.FiniteDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.ProbabilityTable;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 12.3.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 13.3.<br>
 * <br>
 * A full joint probability distribution over a set of random variables, with
 * inference by enumeration over its entries: the distribution of a query
 * variable X given the evidence e is <b>P</b>(X | e) = &alpha;
 * &Sigma;<sub>y</sub> <b>P</b>(X, e, y), where y ranges over the values of the
 * hidden variables (Equation 12.9). It also checks whether some variables are
 * independent (Section 12.4), i.e., whether the distribution of each of them
 * is not changed by the values of the others. It is the ENUMERATE-JOINT-ASK of
 * aima-python; {@link FullJointDistributionModel} answers the same queries
 * through the ProbabilityModel API.
 *
 * @author Donato Meoli
 */
public class FullJointDistribution {

	private final ProbabilityTable joint;

	/**
	 * @param values
	 *            the probabilities of the possible worlds, in the order of a
	 *            probability table over the variables (the first variable
	 *            varying slowest).
	 * @param vars
	 *            the variables of the distribution.
	 */
	public FullJointDistribution(double[] values, RandomVariable... vars) {
		joint = new ProbabilityTable(values, vars);
	}

	public List<RandomVariable> getVariables() {
		return new ArrayList<>(joint.getFor());
	}

	/**
	 * @return the probability of the possible world with the values given, one
	 *         for each variable in the order of the distribution.
	 */
	public double getValue(Object... values) {
		return joint.getValue(values);
	}

	/**
	 * ENUMERATE-JOINT: the sum of the entries of the distribution consistent
	 * with the evidence, i.e., the probability P(e).
	 */
	public double enumerateJoint(AssignmentProposition... e) {
		final double[] sum = { 0 };
		joint.iterateOverTable((possibleWorld, probability) -> sum[0] += probability, e);
		return sum[0];
	}

	/**
	 * @return P(query | evidence), the ratio of P(query, evidence) to
	 *         P(evidence), or 0 if the evidence has probability 0.
	 */
	public double probabilityOf(AssignmentProposition[] query, AssignmentProposition[] evidence) {
		double pe = enumerateJoint(evidence);
		if (pe == 0) {
			return 0;
		}
		AssignmentProposition[] both = Arrays.copyOf(query, query.length + evidence.length);
		System.arraycopy(evidence, 0, both, query.length, evidence.length);
		return enumerateJoint(both) / pe;
	}

	/**
	 * ENUMERATE-JOINT-ASK: the distribution of the query variable given the
	 * evidence, obtained by summing out the hidden variables and normalizing.
	 * When X is itself observed in e, the values of X other than the observed
	 * one contradict e and get 0, so all the probability goes to the observed
	 * value (or none, if e has probability 0).
	 */
	public CategoricalDistribution enumerateJointAsk(RandomVariable X, AssignmentProposition... e) {
		AssignmentProposition observed = null;
		for (AssignmentProposition ap : e) {
			if (ap.getTermVariable().equals(X)) {
				observed = ap;
			}
		}
		ProbabilityTable Q = new ProbabilityTable(X);
		int i = 0;
		for (Object value : ((FiniteDomain) X.getDomain()).getPossibleValues()) {
			if (observed != null) {
				Q.setValue(i++, observed.getValue().equals(value) ? enumerateJoint(e) : 0);
			} else {
				AssignmentProposition[] extended = Arrays.copyOf(e, e.length + 1);
				extended[e.length] = new AssignmentProposition(X, value);
				Q.setValue(i++, enumerateJoint(extended));
			}
		}
		return Q.normalize();
	}

	/**
	 * @return true if the variables are independent: for each of them, its
	 *         distribution given any event of positive probability over the
	 *         others equals its prior distribution.
	 */
	public boolean isIndependent(RandomVariable... vars) {
		for (RandomVariable X : vars) {
			double[] prior = enumerateJointAsk(X).getValues();
			List<RandomVariable> others = new ArrayList<>();
			for (RandomVariable v : vars) {
				if (!v.equals(X)) {
					others.add(v);
				}
			}
			for (AssignmentProposition[] e : possibleEvents(others)) {
				if (enumerateJoint(e) == 0) {
					continue;
				}
				double[] conditional = enumerateJointAsk(X, e).getValues();
				for (int i = 0; i < prior.length; i++) {
					if (Math.abs(prior[i] - conditional[i]) > ProbabilityModel.DEFAULT_ROUNDING_THRESHOLD) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/**
	 * @return all the assignments of values to the variables.
	 */
	private static List<AssignmentProposition[]> possibleEvents(List<RandomVariable> vars) {
		List<AssignmentProposition[]> events = new ArrayList<>();
		events.add(new AssignmentProposition[0]);
		for (RandomVariable v : vars) {
			List<AssignmentProposition[]> extended = new ArrayList<>();
			for (AssignmentProposition[] e : events) {
				for (Object value : ((FiniteDomain) v.getDomain()).getPossibleValues()) {
					AssignmentProposition[] next = Arrays.copyOf(e, e.length + 1);
					next[e.length] = new AssignmentProposition(v, value);
					extended.add(next);
				}
			}
			events = extended;
		}
		return events;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		FullJointDistribution other = (FullJointDistribution) o;
		return getVariables().equals(other.getVariables())
				&& Arrays.equals(joint.getValues(), other.joint.getValues());
	}

	@Override
	public int hashCode() {
		return 37 * getVariables().hashCode() + Arrays.hashCode(joint.getValues());
	}

	@Override
	public String toString() {
		return "P" + getVariables() + " = " + joint;
	}
}

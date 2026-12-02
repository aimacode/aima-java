package aima.core.probability.hmm.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.domain.FiniteDomain;
import aima.core.probability.hmm.HiddenMarkovModel;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.ProbabilityTable;
import aima.core.probability.util.RandVar;
import aima.core.util.Util;
import aima.core.util.datastructure.Pair;
import aima.core.util.math.Matrix;

/**
 * Default implementation of the HiddenMarkovModel interface.
 * 
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 */
public class HMM implements HiddenMarkovModel {
	private RandomVariable stateVariable = null;
	private FiniteDomain stateVariableDomain = null;
	private Matrix transitionModel = null;
	private Map<Object, Matrix> sensorModel = null;
	private Matrix prior = null;

	/**
	 * Instantiate a Hidden Markov Model.
	 * 
	 * @param stateVariable
	 *            the single discrete random variable used to describe the
	 *            process states 1,...,S.
	 * @param transitionModel
	 *            the transition model:<br>
	 *            <b>P</b>(X<sub>t</sub> | X<sub>t-1</sub>)<br>
	 *            is represented by an S * S matrix <b>T</b> where<br>
	 *            <b>T</b><sub>ij</sub> = P(X<sub>t</sub> = j | X<sub>t-1</sub>
	 *            = i).
	 * @param sensorModel
	 *            the sensor model in matrix form:<br>
	 *            P(e<sub>t</sub> | X<sub>t</sub> = i) for each state i. For
	 *            mathematical convenience we place each of these values into an
	 *            S * S diagonal matrix.
	 * @param prior
	 *            the prior distribution represented as a column vector in
	 *            Matrix form.
	 */
	public HMM(RandomVariable stateVariable, Matrix transitionModel,
			Map<Object, Matrix> sensorModel, Matrix prior) {
		if (!stateVariable.getDomain().isFinite()) {
			throw new IllegalArgumentException(
					"State Variable for HHM must be finite.");
		}
		this.stateVariable = stateVariable;
		stateVariableDomain = (FiniteDomain) stateVariable.getDomain();
		if (transitionModel.getRowDimension() != transitionModel
				.getColumnDimension()) {
			throw new IllegalArgumentException(
					"Transition Model row and column dimensions must match.");
		}
		if (stateVariableDomain.size() != transitionModel.getRowDimension()) {
			throw new IllegalArgumentException(
					"Transition Model Matrix does not map correctly to the HMM's State Variable.");
		}
		this.transitionModel = transitionModel;
		for (Matrix smVal : sensorModel.values()) {
			if (smVal.getRowDimension() != smVal.getColumnDimension()) {
				throw new IllegalArgumentException(
						"Sensor Model row and column dimensions must match.");
			}
			if (stateVariableDomain.size() != smVal.getRowDimension()) {
				throw new IllegalArgumentException(
						"Sensor Model Matrix does not map correctly to the HMM's State Variable.");
			}
		}
		this.sensorModel = sensorModel;
		if (transitionModel.getRowDimension() != prior.getRowDimension()
				&& prior.getColumnDimension() != 1) {
			throw new IllegalArgumentException(
					"Prior is not of the correct dimensions.");
		}
		this.prior = prior;
	}

	//
	// START-HiddenMarkovModel
	@Override
	public RandomVariable getStateVariable() {
		return stateVariable;
	}

	@Override
	public Matrix getTransitionModel() {
		return transitionModel;
	}

	@Override
	public Map<Object, Matrix> getSensorModel() {
		return sensorModel;
	}

	@Override
	public Matrix getPrior() {
		return prior;
	}

	@Override
	public Matrix getEvidence(List<AssignmentProposition> evidence) {
		if (evidence.size() != 1) {
			throw new IllegalArgumentException(
					"Only a single evidence observation value should be provided.");
		}
		Matrix e = sensorModel.get(evidence.get(0).getValue());
		if (null == e) {
			throw new IllegalArgumentException(
					"Evidence does not map to sensor model.");
		}
		return e;
	}

	@Override
	public Matrix createUnitMessage() {
		double[] values = new double[stateVariableDomain.size()];
		Arrays.fill(values, 1.0);
		return new Matrix(values, values.length);
	}

	@Override
	public Matrix convert(CategoricalDistribution fromCD) {
		double[] values = fromCD.getValues();
		return new Matrix(values, values.length);
	}

	@Override
	public CategoricalDistribution convert(Matrix fromMessage) {
		return new ProbabilityTable(fromMessage.getRowPackedCopy(),
				stateVariable);
	}

	@Override
	public List<CategoricalDistribution> convert(List<Matrix> matrixs) {
		List<CategoricalDistribution> cds = new ArrayList<CategoricalDistribution>();
		for (Matrix m : matrixs) {
			cds.add(convert(m));
		}
		return cds;
	}

	@Override
	public Matrix normalize(Matrix m) {
		double[] values = m.getRowPackedCopy();
		return new Matrix(Util.normalize(values), values.length);
	}

	// END-HiddenMarkovModel
	//

	/**
	 * @return the values of the state variable, in the order of the rows of the
	 *         matrices.
	 */
	public List<Object> getStates() {
		List<Object> states = new ArrayList<>();
		for (int i = 0; i < stateVariableDomain.size(); i++)
			states.add(stateVariableDomain.getValueAt(i));
		return states;
	}

	/**
	 * Samples a run of the HMM: X<sub>0</sub> from the prior (or from the given
	 * distribution over the states, if not null), then for t = 1..steps a
	 * transition and an evidence value drawn from the sensor model.
	 *
	 * @return the states X<sub>1</sub>..X<sub>steps</sub> and the evidence
	 *         e<sub>1</sub>..e<sub>steps</sub>.
	 */
	public Pair<List<Object>, List<Object>> sample(int steps, Random random, double[] prior) {
		int n = stateVariableDomain.size();
		List<Object> symbols = new ArrayList<>(sensorModel.keySet());
		double[] p0 = prior != null ? prior : this.prior.getRowPackedCopy();
		int i = draw(p0, random);
		List<Object> states = new ArrayList<>(), evidence = new ArrayList<>();
		for (int t = 0; t < steps; t++) {
			double[] row = new double[n];
			for (int j = 0; j < n; j++)
				row[j] = transitionModel.get(i, j);
			i = draw(row, random);
			states.add(stateVariableDomain.getValueAt(i));
			double[] likelihoods = new double[symbols.size()];
			for (int k = 0; k < likelihoods.length; k++)
				likelihoods[k] = sensorModel.get(symbols.get(k)).get(i, i);
			evidence.add(symbols.get(draw(likelihoods, random)));
		}
		return new Pair<>(states, evidence);
	}

	private static int draw(double[] weights, Random random) {
		double total = 0;
		for (double w : weights)
			total += w;
		double r = random.nextDouble() * total;
		int last = 0;
		for (int i = 0; i < weights.length; i++) {
			if (weights[i] > 0) {
				last = i;
				r -= weights[i];
				if (r < 0)
					return i;
			}
		}
		return last;
	}

	/**
	 * Artificial Intelligence A Modern Approach (3rd Edition): Exercise 15.9.<br>
	 * <br>
	 * An HMM for a process that follows one of several HMMs, chosen at the start
	 * with the given probabilities (uniform if null) and kept for ever: its states
	 * are the pairs [k, state of hmms[k]], its transition model is block
	 * diagonal, and its filtered distribution, summed over each block, is the
	 * posterior of each model.
	 */
	public static HMM mixture(String name, List<? extends HiddenMarkovModel> hmms, double[] weights) {
		int[] offsets = new int[hmms.size() + 1];
		for (int k = 0; k < hmms.size(); k++)
			offsets[k + 1] = offsets[k] + hmms.get(k).getTransitionModel().getRowDimension();
		int n = offsets[hmms.size()];
		Matrix transition = new Matrix(n, n);
		double[] prior = new double[n];
		List<Object> states = new ArrayList<>();
		Map<Object, Matrix> sensor = new LinkedHashMap<>();
		for (HiddenMarkovModel h : hmms)
			for (Object e : h.getSensorModel().keySet())
				sensor.putIfAbsent(e, new Matrix(n, n));
		for (int k = 0; k < hmms.size(); k++) {
			HiddenMarkovModel h = hmms.get(k);
			FiniteDomain domain = (FiniteDomain) h.getStateVariable().getDomain();
			int o = offsets[k], m = offsets[k + 1] - o;
			for (int i = 0; i < m; i++) {
				for (int j = 0; j < m; j++)
					transition.set(o + i, o + j, h.getTransitionModel().get(i, j));
				prior[o + i] = (weights != null ? weights[k] : 1.0 / hmms.size()) * h.getPrior().get(i, 0);
				states.add(Arrays.asList(k, domain.getValueAt(i)));
				for (Map.Entry<Object, Matrix> e : h.getSensorModel().entrySet())
					sensor.get(e.getKey()).set(o + i, o + i, e.getValue().get(i, i));
			}
		}
		return new HMM(new RandVar(name, new ArbitraryTokenDomain(true, states.toArray())), transition, sensor,
				new Matrix(prior, n));
	}
}

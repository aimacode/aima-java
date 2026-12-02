package aima.core.probability.hmm.learning;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import aima.core.probability.hmm.HiddenMarkovModel;
import aima.core.probability.hmm.impl.HMM;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.util.math.Matrix;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 20.3.3 (3rd
 * Edition: Section 20.3.3).<br>
 * <br>
 * The Baum-Welch algorithm, the instance of expectation-maximization that
 * learns the parameters of a hidden Markov model (transition model, sensor
 * model and prior) from a sequence of observations, starting from an initial
 * guess. The E-step runs a scaled forward-backward pass to compute the
 * smoothed marginals &gamma;<sub>t</sub>(i) = P(X<sub>t</sub> = i |
 * e<sub>1:T</sub>) and &xi;<sub>t</sub>(i, j) = P(X<sub>t</sub> = i,
 * X<sub>t+1</sub> = j | e<sub>1:T</sub>); the M-step re-estimates each
 * parameter as a normalized expected count:<br>
 * prior<sub>i</sub> = &gamma;<sub>1</sub>(i), T<sub>ij</sub> =
 * &Sigma;<sub>t</sub> &xi;<sub>t</sub>(i, j) / &Sigma;<sub>t&lt;T</sub>
 * &gamma;<sub>t</sub>(i), P(o | i) = &Sigma;<sub>t: e<sub>t</sub> = o</sub>
 * &gamma;<sub>t</sub>(i) / &Sigma;<sub>t</sub> &gamma;<sub>t</sub>(i).<br>
 * As in aima-python, the prior here is the distribution of the state of the
 * first observation, and the transition model T<sub>ij</sub> = P(X<sub>t+1</sub>
 * = j | X<sub>t</sub> = i) as in {@link HMM}.
 *
 * @author Donato Meoli
 */
public class BaumWelch {

	private BaumWelch() {
	}

	/**
	 * @param hmm
	 *            the initial guess, whose sensor model gives the possible
	 *            observations.
	 * @param ev
	 *            the observations e<sub>1</sub>, ..., e<sub>T</sub>.
	 * @param iterations
	 *            the number of iterations of EM.
	 * @return the hidden Markov model with the learned parameters. As in
	 *         aima-python, a parameter without expected counts keeps its
	 *         value: without observations the model is returned unchanged,
	 *         and with a single observation there is no transition to count,
	 *         so that only the prior and the sensor model are learned.
	 */
	public static HiddenMarkovModel learn(HiddenMarkovModel hmm, List<List<AssignmentProposition>> ev,
			int iterations) {
		int n = hmm.getTransitionModel().getRowDimension();
		int T = ev.size();
		if (T == 0) {
			iterations = 0;
		}
		List<Object> keys = new ArrayList<>(hmm.getSensorModel().keySet());
		Object[] obs = new Object[T];
		for (int t = 0; t < T; t++) {
			obs[t] = ev.get(t).get(0).getValue();
		}
		double[][] A = hmm.getTransitionModel().getArrayCopy();
		double[] prior = new double[n];
		for (int i = 0; i < n; i++) {
			prior[i] = hmm.getPrior().get(i, 0);
		}
		Map<Object, double[]> sensor = new HashMap<>();
		for (Object key : keys) {
			Matrix O = hmm.getSensorModel().get(key);
			double[] diagonal = new double[n];
			for (int i = 0; i < n; i++) {
				diagonal[i] = O.get(i, i);
			}
			sensor.put(key, diagonal);
		}
		for (int iteration = 0; iteration < iterations; iteration++) {
			double[][] B = new double[T][];
			for (int t = 0; t < T; t++) {
				B[t] = sensor.get(obs[t]);
			}
			// E-step: scaled forward and backward messages
			double[][] alpha = new double[T][n];
			double[] c = new double[T];
			for (int i = 0; i < n; i++) {
				alpha[0][i] = prior[i] * B[0][i];
			}
			c[0] = scale(alpha[0]);
			for (int t = 1; t < T; t++) {
				for (int j = 0; j < n; j++) {
					double s = 0;
					for (int i = 0; i < n; i++) {
						s += alpha[t - 1][i] * A[i][j];
					}
					alpha[t][j] = B[t][j] * s;
				}
				c[t] = scale(alpha[t]);
			}
			double[][] beta = new double[T][n];
			Arrays.fill(beta[T - 1], 1.0);
			for (int t = T - 2; t >= 0; t--) {
				for (int i = 0; i < n; i++) {
					double s = 0;
					for (int j = 0; j < n; j++) {
						s += A[i][j] * B[t + 1][j] * beta[t + 1][j];
					}
					beta[t][i] = s / c[t + 1];
				}
			}
			// the smoothed marginals, normalized, so that the scaling factors
			// cancel out
			double[][] gamma = new double[T][n];
			for (int t = 0; t < T; t++) {
				for (int i = 0; i < n; i++) {
					gamma[t][i] = alpha[t][i] * beta[t][i];
				}
				scale(gamma[t]);
			}
			double[][] xiSum = new double[n][n];
			for (int t = 0; t < T - 1; t++) {
				double[][] xi = new double[n][n];
				double total = 0;
				for (int i = 0; i < n; i++) {
					for (int j = 0; j < n; j++) {
						xi[i][j] = alpha[t][i] * A[i][j] * B[t + 1][j] * beta[t + 1][j];
						total += xi[i][j];
					}
				}
				for (int i = 0; i < n; i++) {
					for (int j = 0; j < n; j++) {
						xiSum[i][j] += xi[i][j] / total;
					}
				}
			}
			// M-step: the parameters from the expected counts
			prior = gamma[0].clone();
			Map<Object, double[]> newSensor = new HashMap<>();
			for (Object key : keys) {
				newSensor.put(key, new double[n]);
			}
			for (int i = 0; i < n; i++) {
				double fromI = 0;
				double inI = 0;
				for (int t = 0; t < T; t++) {
					if (t < T - 1) {
						fromI += gamma[t][i];
					}
					inI += gamma[t][i];
				}
				// with a single observation there is no transition to count
				if (T > 1) {
					for (int j = 0; j < n; j++) {
						A[i][j] = xiSum[i][j] / fromI;
					}
				}
				for (Object key : keys) {
					double s = 0;
					for (int t = 0; t < T; t++) {
						if (obs[t].equals(key)) {
							s += gamma[t][i];
						}
					}
					newSensor.get(key)[i] = s / inI;
				}
			}
			sensor = newSensor;
		}
		Map<Object, Matrix> sensorModel = new HashMap<>();
		for (Object key : keys) {
			List<Double> diagonal = new ArrayList<>();
			for (double v : sensor.get(key)) {
				diagonal.add(v);
			}
			sensorModel.put(key, Matrix.createDiagonalMatrix(diagonal));
		}
		return new HMM(hmm.getStateVariable(), new Matrix(A), sensorModel, new Matrix(prior, n));
	}

	/**
	 * @return the log likelihood log P(e<sub>1:T</sub>) of the observations
	 *         under the model, by the scaled forward algorithm.
	 */
	public static double logLikelihood(HiddenMarkovModel hmm, List<List<AssignmentProposition>> ev) {
		Matrix T = hmm.getTransitionModel();
		Matrix f = hmm.getPrior();
		double ll = 0;
		boolean first = true;
		for (List<AssignmentProposition> e : ev) {
			Matrix O = hmm.getEvidence(e);
			// the first observation is of the prior, the next ones of the
			// predictions
			Matrix predicted = first ? f : T.transpose().times(f);
			double[] values = O.times(predicted).getColumnPackedCopy();
			ll += Math.log(scale(values));
			f = new Matrix(values, values.length);
			first = false;
		}
		return ll;
	}

	// normalizes the values in place and returns their sum
	private static double scale(double[] values) {
		double s = 0;
		for (double v : values) {
			s += v;
		}
		for (int i = 0; i < values.length; i++) {
			values[i] /= s;
		}
		return s;
	}
}

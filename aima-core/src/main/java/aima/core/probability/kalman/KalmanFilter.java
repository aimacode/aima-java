package aima.core.probability.kalman;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import aima.core.util.math.Matrix;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 14.4.<br>
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 15.4.<br>
 * <br>
 * The Kalman filter of a linear Gaussian dynamical system, whose state evolves
 * and is observed as<br>
 * x<sub>t+1</sub> = F x<sub>t</sub> + noise, noise ~ N(0, &Sigma;<sub>x</sub>)
 * (transition model),<br>
 * z<sub>t</sub> = H x<sub>t</sub> + noise, noise ~ N(0, &Sigma;<sub>z</sub>)
 * (sensor model).<br>
 * As Gaussians are closed under the filtering update, the forward message
 * stays a Gaussian, i.e., a mean &mu; and a covariance &Sigma;, updated with
 * the Kalman gain K<sub>t+1</sub> = (F &Sigma;<sub>t</sub> F<sup>T</sup> +
 * &Sigma;<sub>x</sub>) H<sup>T</sup> (H (F &Sigma;<sub>t</sub> F<sup>T</sup> +
 * &Sigma;<sub>x</sub>) H<sup>T</sup> + &Sigma;<sub>z</sub>)<sup>-1</sup>.
 *
 * @author Donato Meoli
 */
public class KalmanFilter {

	/**
	 * A Gaussian estimate of the state: a column vector of means and a
	 * covariance matrix.
	 */
	public static class Estimate {
		private final Matrix mean;
		private final Matrix covariance;

		public Estimate(Matrix mean, Matrix covariance) {
			this.mean = mean;
			this.covariance = covariance;
		}

		public Matrix getMean() {
			return mean;
		}

		public Matrix getCovariance() {
			return covariance;
		}

		@Override
		public boolean equals(Object o) {
			if (this == o) {
				return true;
			}
			if (o == null || getClass() != o.getClass()) {
				return false;
			}
			Estimate other = (Estimate) o;
			return sameValues(mean, other.mean) && sameValues(covariance, other.covariance);
		}

		@Override
		public int hashCode() {
			return 37 * Arrays.hashCode(mean.getRowPackedCopy()) + Arrays.hashCode(covariance.getRowPackedCopy());
		}

		@Override
		public String toString() {
			return "N(" + Arrays.toString(mean.getRowPackedCopy()) + "; "
					+ Arrays.toString(covariance.getRowPackedCopy()) + ")";
		}

		private static boolean sameValues(Matrix a, Matrix b) {
			return a.getRowDimension() == b.getRowDimension() && a.getColumnDimension() == b.getColumnDimension()
					&& Arrays.equals(a.getRowPackedCopy(), b.getRowPackedCopy());
		}
	}

	private final Matrix F;
	private final Matrix H;
	private final Matrix sigmaX;
	private final Matrix sigmaZ;

	/**
	 * @param transitionModel
	 *            the transition matrix F.
	 * @param sensorModel
	 *            the sensor matrix H.
	 * @param transitionNoise
	 *            the covariance &Sigma;<sub>x</sub> of the transition noise.
	 * @param sensorNoise
	 *            the covariance &Sigma;<sub>z</sub> of the sensor noise.
	 */
	public KalmanFilter(Matrix transitionModel, Matrix sensorModel, Matrix transitionNoise, Matrix sensorNoise) {
		if (transitionModel.getRowDimension() != transitionModel.getColumnDimension()
				|| sensorModel.getColumnDimension() != transitionModel.getRowDimension()) {
			throw new IllegalArgumentException("The transition and sensor matrices do not match.");
		}
		F = transitionModel;
		H = sensorModel;
		sigmaX = transitionNoise;
		sigmaZ = sensorNoise;
	}

	/**
	 * The time update: the estimate projected one step forward through F.
	 */
	public Estimate predict(Estimate e) {
		Matrix mean = F.times(e.getMean());
		Matrix cov = F.times(e.getCovariance()).times(F.transpose()).plus(sigmaX);
		return new Estimate(mean, cov);
	}

	/**
	 * The measurement update: the predicted estimate conditioned on the
	 * observation z (a column vector).
	 */
	public Estimate update(Estimate e, Matrix z) {
		Matrix cov = e.getCovariance();
		Matrix K = cov.times(H.transpose()).times(H.times(cov).times(H.transpose()).plus(sigmaZ).inverse());
		Matrix mean = e.getMean().plus(K.times(z.minus(H.times(e.getMean()))));
		int n = cov.getRowDimension();
		Matrix newCov = Matrix.identity(n, n).minus(K.times(H)).times(cov);
		return new Estimate(mean, newCov);
	}

	/**
	 * One step of filtering, the prediction followed by the update with the
	 * new observation.
	 */
	public Estimate filter(Estimate e, Matrix z) {
		return update(predict(e), z);
	}

	/**
	 * Runs the filter over a sequence of observations, from the Gaussian
	 * prior.
	 *
	 * @return the filtered estimate after each observation.
	 */
	public List<Estimate> filter(Estimate prior, List<double[]> observations) {
		List<Estimate> estimates = new ArrayList<>();
		Estimate e = prior;
		for (double[] z : observations) {
			e = filter(e, columnVector(z));
			estimates.add(e);
		}
		return estimates;
	}

	/**
	 * @return the values as a column vector.
	 */
	public static Matrix columnVector(double... values) {
		return new Matrix(values, values.length);
	}

	@Override
	public String toString() {
		return "KalmanFilter(F = " + Arrays.toString(F.getRowPackedCopy()) + ", H = "
				+ Arrays.toString(H.getRowPackedCopy()) + ")";
	}
}

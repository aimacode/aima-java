package aima.core.learning.deep;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.4.2.<br>
 * <br>
 * Batch normalization: the values are standardized with their mean and
 * (sample) standard deviation, then scaled by &gamma; and shifted by &beta;,
 * &gamma; (x - &mu;) / &radic;(&epsilon; + &sigma;<sup>2</sup>) + &beta;.
 *
 * @author Donato Meoli
 */
public class BatchNormalizationLayer {

	private final double epsilon;
	private double gamma;
	private double beta;

	public BatchNormalizationLayer() {
		this(1, 0, 0.001);
	}

	public BatchNormalizationLayer(double gamma, double beta, double epsilon) {
		this.gamma = gamma;
		this.beta = beta;
		this.epsilon = epsilon;
	}

	public double[] forward(double[] inputs) {
		double mu = 0;
		for (double x : inputs) {
			mu += x;
		}
		mu /= inputs.length;
		double variance = 0;
		for (double x : inputs) {
			variance += (x - mu) * (x - mu);
		}
		variance /= inputs.length - 1;
		double[] out = new double[inputs.length];
		for (int i = 0; i < inputs.length; i++) {
			out[i] = gamma * (inputs[i] - mu) / Math.sqrt(epsilon + variance) + beta;
		}
		return out;
	}

	public void setParameters(double gamma, double beta) {
		this.gamma = gamma;
		this.beta = beta;
	}

	@Override
	public String toString() {
		return "BatchNormalizationLayer(" + gamma + ", " + beta + ")";
	}
}

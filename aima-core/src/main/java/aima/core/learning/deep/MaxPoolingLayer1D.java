package aima.core.learning.deep;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.3.1.<br>
 * <br>
 * A one-dimensional max pooling layer: each output is the maximum of a window
 * of the input channel, with stride 1.
 *
 * @author Donato Meoli
 */
public class MaxPoolingLayer1D {

	private final int kernelSize;

	public MaxPoolingLayer1D() {
		this(3);
	}

	public MaxPoolingLayer1D(int kernelSize) {
		this.kernelSize = kernelSize;
	}

	public double[][] forward(double[][] features) {
		double[][] out = new double[features.length][];
		for (int c = 0; c < features.length; c++) {
			double[] f = features[c];
			out[c] = new double[Math.max(0, f.length - kernelSize + 1)];
			for (int i = 0; i < out[c].length; i++) {
				double max = Double.NEGATIVE_INFINITY;
				for (int k = i; k < i + kernelSize; k++) {
					max = Math.max(max, f[k]);
				}
				out[c][i] = max;
			}
		}
		return out;
	}

	@Override
	public String toString() {
		return "MaxPoolingLayer1D(" + kernelSize + ")";
	}
}

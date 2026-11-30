package aima.core.learning.deep;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.3.<br>
 * <br>
 * A one-dimensional convolution layer: each channel of the input is convolved
 * with the kernel of its unit, the output having the size of the input (the
 * "same" mode of numpy). The kernels start as Gaussian kernels with standard
 * deviation 0.1, as in aima-python.
 *
 * @author Donato Meoli
 */
public class ConvLayer1D {

	private final double[][] kernels;

	public ConvLayer1D(int size) {
		this(size, 3);
	}

	public ConvLayer1D(int size, int kernelSize) {
		kernels = new double[size][];
		for (int c = 0; c < size; c++) {
			kernels[c] = gaussianKernel(kernelSize, 0.1);
		}
	}

	public ConvLayer1D(double[][] kernels) {
		this.kernels = kernels;
	}

	public double[][] forward(double[][] features) {
		if (features.length != kernels.length) {
			throw new IllegalArgumentException("One channel for each unit of the layer is expected.");
		}
		double[][] out = new double[features.length][];
		for (int c = 0; c < features.length; c++) {
			out[c] = convolve(features[c], kernels[c]);
		}
		return out;
	}

	/**
	 * @return the convolution of x with k, of the size of the longer of the
	 *         two and centered on the full convolution.
	 */
	public static double[] convolve(double[] x, double[] k) {
		int n = Math.max(x.length, k.length);
		int offset = (Math.min(x.length, k.length) - 1) / 2;
		double[] full = new double[x.length + k.length - 1];
		for (int t = 0; t < full.length; t++) {
			for (int j = 0; j < k.length; j++) {
				if (t - j >= 0 && t - j < x.length) {
					full[t] += x[t - j] * k[j];
				}
			}
		}
		double[] same = new double[n];
		System.arraycopy(full, offset, same, 0, n);
		return same;
	}

	/**
	 * @return the Gaussian with the deviation, centered in the middle of a
	 *         kernel of the size.
	 */
	public static double[] gaussianKernel(int size, double deviation) {
		double mean = (size - 1) / 2.0;
		double[] kernel = new double[size];
		for (int x = 0; x < size; x++) {
			double z = (x - mean) / deviation;
			kernel[x] = 1 / (Math.sqrt(2 * Math.PI) * deviation) * Math.exp(-0.5 * z * z);
		}
		return kernel;
	}

	@Override
	public String toString() {
		return "ConvLayer1D(" + kernels.length + " channels)";
	}
}

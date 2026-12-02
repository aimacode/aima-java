package aima.core.learning.deep;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.3.<br>
 * <br>
 * A one-dimensional convolution layer: each channel of the input is convolved
 * with the kernel of its unit as in equation (21.8), the output having the size
 * of the input. The kernels start as Gaussian kernels with standard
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
	 * The convolution of equation (21.8), z_i = sum_{j=1..l} k_j x_{j+i-(l+1)/2}
	 * for a kernel of length l. As in the book (footnote 4 of chapter 21), the
	 * kernel is not flipped, i.e., this is the cross-correlation of signal
	 * processing, and as in Figure 21.5 the input is padded with zeros, so that
	 * z is as long as x also when k is longer than x. For an even l, (l+1)/2 is
	 * rounded down: the kernel covers one element more to the right of x_i than
	 * to the left, as the "same" padding of the deep-learning libraries.
	 *
	 * @return the convolution of x with k, of the length of x.
	 */
	public static double[] convolve(double[] x, double[] k) {
		int left = (k.length - 1) / 2;
		double[] z = new double[x.length];
		for (int i = 0; i < x.length; i++) {
			for (int j = 0; j < k.length; j++) {
				int t = i + j - left;
				if (t >= 0 && t < x.length) {
					z[i] += k[j] * x[t];
				}
			}
		}
		return z;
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

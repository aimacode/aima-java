package aima.core.perception;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 25.2 (3rd
 * Edition: Section 24.2).<br>
 * <br>
 * Early image-processing operators on gray-scale images (arrays of intensities
 * indexed [row][column]): edge detection by convolution with the gradient
 * filters, with the derivatives of a Gaussian, or with the Laplacian, the
 * result normalized to [0, 255]; the histogram of oriented gradients of Dalal
 * and Triggs (Section 25.4.1), the descriptor of the book; and the sum of
 * squared differences for optical flow (Section 25.2.3).
 *
 * @author Donato Meoli
 */
public class ImageProcessing {

	private ImageProcessing() {
	}

	/**
	 * The shift of the second frame that best matches the first one, and the
	 * sum of squared differences of that shift.
	 */
	public static class FlowEstimate {
		private final int dx;
		private final int dy;
		private final double ssd;

		public FlowEstimate(int dx, int dy, double ssd) {
			this.dx = dx;
			this.dy = dy;
			this.ssd = ssd;
		}

		/** @return the shift by rows. */
		public int getDx() {
			return dx;
		}

		/** @return the shift by columns. */
		public int getDy() {
			return dy;
		}

		public double getSsd() {
			return ssd;
		}

		@Override
		public String toString() {
			return "FlowEstimate((" + dx + ", " + dy + "), ssd=" + ssd + ")";
		}
	}

	/**
	 * @return the values moved and scaled to the range [rangeMin, rangeMax].
	 */
	public static double[] arrayNormalization(double[] array, double rangeMin, double rangeMax) {
		double min = Double.POSITIVE_INFINITY;
		double max = Double.NEGATIVE_INFINITY;
		for (double v : array) {
			min = Math.min(min, v);
			max = Math.max(max, v);
		}
		double width = max - min;
		double[] result = new double[array.length];
		for (int i = 0; i < array.length; i++) {
			// a constant array, of width zero, goes to the bottom of the range
			result[i] = width == 0 ? rangeMin : (array[i] - min) * (rangeMax - rangeMin) / width + rangeMin;
		}
		return result;
	}

	/**
	 * @return the image with its values moved and scaled to the range
	 *         [rangeMin, rangeMax].
	 */
	public static double[][] arrayNormalization(double[][] image, double rangeMin, double rangeMax) {
		int rows = image.length;
		int cols = image[0].length;
		double[] flat = new double[rows * cols];
		for (int i = 0; i < rows; i++) {
			System.arraycopy(image[i], 0, flat, i * cols, cols);
		}
		double[] normalized = arrayNormalization(flat, rangeMin, rangeMax);
		double[][] result = new double[rows][cols];
		for (int i = 0; i < rows; i++) {
			System.arraycopy(normalized, i * cols, result[i], 0, cols);
		}
		return result;
	}

	/**
	 * The convolution of equation (21.8) along both dimensions, i.e., z_{i,j} =
	 * sum_{a,b} k_{a,b} x_{a+i-(p+1)/2, b+j-(q+1)/2} for a kernel of p rows and q
	 * columns, with the conventions of
	 * {@link aima.core.learning.deep.ConvLayer1D#convolve}: the kernel is not
	 * flipped, the image is padded with zeros, and the extra element of an even
	 * side of the kernel lies below and to the right.
	 *
	 * @return the two-dimensional convolution of the image with the kernel, of
	 *         the size of the image.
	 */
	public static double[][] convolve2D(double[][] image, double[][] kernel) {
		int m = image.length;
		int n = image[0].length;
		int p = kernel.length;
		int q = kernel[0].length;
		int top = (p - 1) / 2;
		int left = (q - 1) / 2;
		double[][] result = new double[m][n];
		for (int i = 0; i < m; i++) {
			for (int j = 0; j < n; j++) {
				double sum = 0;
				for (int a = 0; a < p; a++) {
					for (int b = 0; b < q; b++) {
						int r = i + a - top;
						int c = j + b - left;
						if (r >= 0 && r < m && c >= 0 && c < n) {
							sum += kernel[a][b] * image[r][c];
						}
					}
				}
				result[i][j] = sum;
			}
		}
		return result;
	}

	/**
	 * @return the edges as the sum of the convolutions with the gradient
	 *         filters [1, -1] and its transpose, normalized to [0, 255].
	 */
	public static double[][] gradientEdgeDetector(double[][] image) {
		double[][] yEdges = convolve2D(image, new double[][] { { 1, -1 } });
		double[][] xEdges = convolve2D(image, new double[][] { { 1 }, { -1 } });
		return arrayNormalization(add(xEdges, yEdges), 0, 255);
	}

	/**
	 * @return the edges by convolution with the derivatives of a 3 x 3
	 *         Gaussian kernel of deviation 0.5, normalized to [0, 255].
	 */
	public static double[][] gaussianDerivativeEdgeDetector(double[][] image) {
		double[][] gaussian = gaussianKernel2D(3, 0.5);
		double[][] xFilter = convolve2D(gaussian, new double[][] { { 1, -1 } });
		double[][] yFilter = convolve2D(gaussian, new double[][] { { 1 }, { -1 } });
		double[][] yEdges = convolve2D(image, xFilter);
		double[][] xEdges = convolve2D(image, yFilter);
		return arrayNormalization(add(xEdges, yEdges), 0, 255);
	}

	/**
	 * @return the edges by convolution with the Laplacian filter, normalized
	 *         to [0, 255].
	 */
	public static double[][] laplacianEdgeDetector(double[][] image) {
		double[][] laplacian = { { 0, -1, 0 }, { -1, 4, -1 }, { 0, -1, 0 } };
		return arrayNormalization(convolve2D(image, laplacian), 0, 255);
	}

	/**
	 * @return the size x size Gaussian kernel of deviation sigma, normalized to
	 *         sum to 1.
	 */
	public static double[][] gaussianKernel2D(int size, double sigma) {
		double[][] g = new double[size][size];
		int start = Math.floorDiv(-size, 2) + 1;
		double total = 0;
		for (int i = 0; i < size; i++) {
			for (int j = 0; j < size; j++) {
				double x = start + i;
				double y = start + j;
				g[i][j] = Math.exp(-(x * x + y * y) / (2 * sigma * sigma));
				total += g[i][j];
			}
		}
		for (int i = 0; i < size; i++) {
			for (int j = 0; j < size; j++) {
				g[i][j] /= total;
			}
		}
		return g;
	}

	/**
	 * The 3 x 3 Gaussian kernel of deviation 0.5.
	 */
	public static double[][] gaussianKernel2D() {
		return gaussianKernel2D(3, 0.5);
	}

	/**
	 * The histogram of oriented gradients with cells of 8 x 8 pixels, 9 bins
	 * and blocks of 2 x 2 cells.
	 *
	 * @see #hog(double[][], int, int, int)
	 */
	public static double[] hog(double[][] image) {
		return hog(image, 8, 9, 2);
	}

	/**
	 * The histogram of oriented gradients: the magnitude and the unsigned
	 * orientation (0 to 180 degrees) of the gradient of each pixel; for each
	 * cell of cellSize x cellSize pixels, a histogram of the orientations over
	 * the bins weighted by the magnitudes; the histograms of each block of
	 * blockSize x blockSize cells normalized in L<sup>2</sup> and
	 * concatenated.
	 *
	 * @return the feature vector.
	 */
	public static double[] hog(double[][] image, int cellSize, int bins, int blockSize) {
		double[][] gy = gradient(image, true);
		double[][] gx = gradient(image, false);
		int cellsY = image.length / cellSize;
		int cellsX = image[0].length / cellSize;
		double binWidth = 180.0 / bins;
		double[][][] histograms = new double[cellsY][cellsX][bins];
		for (int cy = 0; cy < cellsY; cy++) {
			for (int cx = 0; cx < cellsX; cx++) {
				for (int r = cy * cellSize; r < (cy + 1) * cellSize; r++) {
					for (int c = cx * cellSize; c < (cx + 1) * cellSize; c++) {
						double magnitude = Math.hypot(gx[r][c], gy[r][c]);
						double orientation = Math.toDegrees(Math.atan2(gy[r][c], gx[r][c]));
						orientation = ((orientation % 180) + 180) % 180;
						int bin = ((int) Math.floor(orientation / binWidth)) % bins;
						histograms[cy][cx][bin] += magnitude;
					}
				}
			}
		}
		double eps = 1e-5;
		List<Double> features = new ArrayList<>();
		for (int by = 0; by + blockSize <= cellsY; by++) {
			for (int bx = 0; bx + blockSize <= cellsX; bx++) {
				List<Double> block = new ArrayList<>();
				double squares = 0;
				for (int y = by; y < by + blockSize; y++) {
					for (int x = bx; x < bx + blockSize; x++) {
						for (int k = 0; k < bins; k++) {
							block.add(histograms[y][x][k]);
							squares += histograms[y][x][k] * histograms[y][x][k];
						}
					}
				}
				double norm = Math.sqrt(squares + eps * eps);
				for (double v : block) {
					features.add(v / norm);
				}
			}
		}
		if (features.isEmpty()) {
			for (double[][] row : histograms) {
				for (double[] cell : row) {
					for (double v : cell) {
						features.add(v);
					}
				}
			}
		}
		double[] result = new double[features.size()];
		for (int i = 0; i < result.length; i++) {
			result[i] = features.get(i);
		}
		return result;
	}

	/**
	 * The sum of squared differences for optical flow: the shift (dx, dy) of
	 * the second frame, cyclic and between -30 and 30 in each direction, that
	 * best matches the first one. Among the shifts of equal sum, the one
	 * closest to no motion wins (e.g., on frames smaller than the range of
	 * the shifts, where the cyclic shifts repeat, identical frames give no
	 * flow rather than a shift by a whole period).
	 *
	 * @return the best shift, by rows and columns, and its sum of squared
	 *         differences.
	 */
	public static FlowEstimate sumSquaredDifference(double[][] pic1, double[][] pic2) {
		return sumSquaredDifference(pic1, pic2, 30);
	}

	/**
	 * As {@link #sumSquaredDifference(double[][], double[][])}, with the shifts
	 * between -maxShift and maxShift in each direction; with maxShift = 0 the
	 * only shift is no motion.
	 */
	public static FlowEstimate sumSquaredDifference(double[][] pic1, double[][] pic2, int maxShift) {
		if (maxShift < 0) {
			throw new IllegalArgumentException("The largest shift cannot be negative.");
		}
		int rows = pic1.length;
		int cols = pic1[0].length;
		if (rows != pic2.length || cols != pic2[0].length) {
			throw new IllegalArgumentException("The frames must have the same size.");
		}
		double ssd = Double.POSITIVE_INFINITY;
		int bestDx = 0;
		int bestDy = 0;
		for (int dx = -maxShift; dx <= maxShift; dx++) {
			for (int dy = -maxShift; dy <= maxShift; dy++) {
				double diff = 0;
				for (int i = 0; i < rows; i++) {
					for (int j = 0; j < cols; j++) {
						// as np.roll: the value at i comes from i - dx
						double d = pic1[i][j] - pic2[Math.floorMod(i - dx, rows)][Math.floorMod(j - dy, cols)];
						diff += d * d;
					}
				}
				if (diff < ssd || (diff == ssd
						&& Math.abs(dx) + Math.abs(dy) < Math.abs(bestDx) + Math.abs(bestDy))) {
					ssd = diff;
					bestDx = dx;
					bestDy = dy;
				}
			}
		}
		return new FlowEstimate(bestDx, bestDy, ssd);
	}

	// the gradient along the rows (vertical) or the columns, with central
	// differences inside and one-sided ones at the borders, as numpy
	private static double[][] gradient(double[][] image, boolean alongRows) {
		int rows = image.length;
		int cols = image[0].length;
		int n = alongRows ? rows : cols;
		double[][] g = new double[rows][cols];
		for (int i = 0; i < rows; i++) {
			for (int j = 0; j < cols; j++) {
				int k = alongRows ? i : j;
				if (n == 1) {
					g[i][j] = 0;
				} else if (k == 0) {
					g[i][j] = at(image, i, j, 1, alongRows) - at(image, i, j, 0, alongRows);
				} else if (k == n - 1) {
					g[i][j] = at(image, i, j, n - 1, alongRows) - at(image, i, j, n - 2, alongRows);
				} else {
					g[i][j] = (at(image, i, j, k + 1, alongRows) - at(image, i, j, k - 1, alongRows)) / 2;
				}
			}
		}
		return g;
	}

	private static double at(double[][] image, int i, int j, int m, boolean alongRows) {
		return alongRows ? image[m][j] : image[i][m];
	}

	private static double[][] add(double[][] a, double[][] b) {
		double[][] c = new double[a.length][a[0].length];
		for (int i = 0; i < a.length; i++) {
			for (int j = 0; j < a[0].length; j++) {
				c[i][j] = a[i][j] + b[i][j];
			}
		}
		return c;
	}
}

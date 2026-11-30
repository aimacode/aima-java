package aima.core.perception;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;

import aima.core.util.datastructure.XYLocation;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 25.2.4 (3rd
 * Edition: Section 24.2.4).<br>
 * <br>
 * Segmentation of images into regions: contours by the difference of the
 * intensities in the two halves of discs at each pixel, regions by clustering
 * the intensities with k-means, and a graph of the pixels (each linked to the
 * next one down and to the right, with weight 255 minus the difference of the
 * intensities) whose minimum cut is computed by {@link ImageGraph}. The
 * regions of interest of a feature map are pooled as in Fast R-CNN (Section
 * 25.4.2). Pixels are {@link XYLocation}s with x the row and y the column.
 *
 * @author Donato Meoli
 */
public class Segmentation {

	private Segmentation() {
	}

	/**
	 * A picture with three levels of gray.
	 *
	 * @see #genGrayScalePicture(int, int)
	 */
	public static double[][] genGrayScalePicture(int size) {
		return genGrayScalePicture(size, 3);
	}

	/**
	 * @return a size x size picture with the levels of gray, rising towards
	 *         the lower right corner.
	 */
	public static double[][] genGrayScalePicture(int size, int level) {
		if (level <= 0) {
			throw new IllegalArgumentException("There must be at least one level.");
		}
		double[][] image = new double[size][size];
		if (level == 1) {
			return image;
		}
		for (int x = 0; x < size; x++) {
			for (int y = 0; y < size; y++) {
				image[x][y] = (250 / (level - 1)) * (Math.max(x, y) * level / size);
			}
		}
		return image;
	}

	/**
	 * The half discs of one scale.
	 *
	 * @see #genDiscs(int, int)
	 */
	public static List<List<double[][]>> genDiscs(int initScale) {
		return genDiscs(initScale, 1);
	}

	/**
	 * @return pairs of half discs of each scale (the scale size growing by
	 *         initScale each time): lower and upper, left and right, and the
	 *         two pairs of diagonal halves, with 255 inside.
	 */
	public static List<List<double[][]>> genDiscs(int initScale, int scales) {
		List<List<double[][]>> discs = new ArrayList<>();
		for (int m = 0; m < scales; m++) {
			int s = initScale * (m + 1);
			double[][] white = new double[s][s];
			double center = (s - 1) / 2.0;
			for (int i = 0; i < s; i++) {
				for (int j = 0; j < s; j++) {
					if ((i - center) * (i - center) + (j - center) * (j - center) <= center * center) {
						white[i][j] = 255;
					}
				}
			}
			double[][] lower = new double[s][s];
			double[][] upper = new double[s][s];
			double[][] left = new double[s][s];
			double[][] right = new double[s][s];
			double[][] tril = new double[s][s];
			double[][] triu = new double[s][s];
			double[][] trilFlipped = new double[s][s];
			double[][] triuFlipped = new double[s][s];
			for (int i = 0; i < s; i++) {
				for (int j = 0; j < s; j++) {
					lower[i][j] = i < (s - 1) / 2 ? 0 : white[i][j];
					tril[i][j] = j <= i ? white[i][j] : 0;
					triu[i][j] = j >= i ? white[i][j] : 0;
				}
			}
			for (int i = 0; i < s; i++) {
				for (int j = 0; j < s; j++) {
					upper[i][j] = lower[s - 1 - i][s - 1 - j];
					trilFlipped[i][j] = tril[s - 1 - i][j];
					triuFlipped[i][j] = triu[s - 1 - i][j];
				}
			}
			for (int i = 0; i < s; i++) {
				for (int j = 0; j < s; j++) {
					left[i][j] = lower[j][i];
					right[i][j] = upper[j][i];
				}
			}
			discs.add(Arrays.asList(lower, upper, left, right, tril, triu, trilFlipped, triuFlipped));
		}
		return discs;
	}

	/**
	 * @return the image of the contours: 255 at the center of each region where
	 *         the difference of the intensities under some pair of half discs
	 *         exceeds the threshold.
	 */
	public static double[][] probabilityContourDetection(double[][] image, List<double[][]> discs,
			double threshold) {
		int rows = image.length;
		int cols = image[0].length;
		int step = discs.get(0).length;
		double[][] result = new double[rows][cols];
		for (int x = 0; x + step <= rows; x++) {
			for (int y = 0; y + step <= cols; y++) {
				double maxDiff = Double.NEGATIVE_INFINITY;
				for (int d = 0; d + 1 < discs.size(); d += 2) {
					double[][] disc1 = discs.get(d);
					double[][] disc2 = discs.get(d + 1);
					double diff = 0;
					for (int i = 0; i < step; i++) {
						for (int j = 0; j < step; j++) {
							diff += image[x + i][y + j] * (disc1[i][j] - disc2[i][j]);
						}
					}
					maxDiff = Math.max(maxDiff, diff);
				}
				if (maxDiff > threshold) {
					result[x + step / 2][y + step / 2] = 255;
				}
			}
		}
		return result;
	}

	/**
	 * Groups the intensities of the image into k clusters by k-means (the
	 * centers starting at k distinct intensities chosen at random), in place
	 * of the k-means of OpenCV in aima-python.
	 *
	 * @return the image with each pixel replaced by the center of its cluster,
	 *         rounded.
	 */
	public static double[][] groupContourDetection(double[][] image, int k, Random random, int maxIterations) {
		int rows = image.length;
		int cols = image[0].length;
		double[] values = new double[rows * cols];
		TreeSet<Double> distinct = new TreeSet<>();
		for (int i = 0; i < rows; i++) {
			for (int j = 0; j < cols; j++) {
				values[i * cols + j] = image[i][j];
				distinct.add(image[i][j]);
			}
		}
		List<Double> shuffled = new ArrayList<>(distinct);
		Collections.shuffle(shuffled, random);
		double[] centers = new double[Math.min(k, shuffled.size())];
		for (int c = 0; c < centers.length; c++) {
			centers[c] = shuffled.get(c);
		}
		int[] labels = new int[values.length];
		for (int iteration = 0; iteration < maxIterations; iteration++) {
			for (int p = 0; p < values.length; p++) {
				int best = 0;
				for (int c = 1; c < centers.length; c++) {
					if (Math.abs(values[p] - centers[c]) < Math.abs(values[p] - centers[best])) {
						best = c;
					}
				}
				labels[p] = best;
			}
			boolean moved = false;
			for (int c = 0; c < centers.length; c++) {
				double sum = 0;
				int count = 0;
				for (int p = 0; p < values.length; p++) {
					if (labels[p] == c) {
						sum += values[p];
						count++;
					}
				}
				if (count > 0 && sum / count != centers[c]) {
					centers[c] = sum / count;
					moved = true;
				}
			}
			if (!moved) {
				break;
			}
		}
		double[][] result = new double[rows][cols];
		for (int p = 0; p < values.length; p++) {
			result[p / cols][p % cols] = Math.round(centers[labels[p]]);
		}
		return result;
	}

	/**
	 * k-means of at most 10 iterations.
	 *
	 * @see #groupContourDetection(double[][], int, Random, int)
	 */
	public static double[][] groupContourDetection(double[][] image, int k, Random random) {
		return groupContourDetection(image, k, random, 10);
	}

	/**
	 * @return 255 minus the difference of the intensities of the pixels.
	 */
	public static double generateEdgeWeight(double[][] image, XYLocation v1, XYLocation v2) {
		return 255 - Math.abs(image[v1.getX()][v1.getY()] - image[v2.getX()][v2.getY()]);
	}

	/**
	 * @return for each pixel, in the order of the rows, the next pixel down
	 *         and the one to the right (null outside the image).
	 */
	public static Map<XYLocation, XYLocation[]> imageToGraph(double[][] image) {
		Map<XYLocation, XYLocation[]> graph = new LinkedHashMap<>();
		int rows = image.length;
		int cols = image[0].length;
		for (int x = 0; x < rows; x++) {
			for (int y = 0; y < cols; y++) {
				graph.put(new XYLocation(x, y), new XYLocation[] { x + 1 < rows ? new XYLocation(x + 1, y) : null,
						y + 1 < cols ? new XYLocation(x, y + 1) : null });
			}
		}
		return graph;
	}

	/**
	 * @param featureMap
	 *            the feature map, indexed [row][column][channel].
	 * @param rois
	 *            the regions of interest, each given as the ratios [row min,
	 *            column min, row max, column max] of the feature map.
	 * @return the regions of interest pooled to pooledHeight x pooledWidth by
	 *         their maxima.
	 */
	public static List<double[][]> poolRois(double[][][] featureMap, double[][] rois, int pooledHeight,
			int pooledWidth) {
		List<double[][]> pooled = new ArrayList<>();
		for (double[] roi : rois) {
			pooled.add(poolRoi(featureMap, roi, pooledHeight, pooledWidth));
		}
		return pooled;
	}

	/**
	 * @return a single region of interest pooled to pooledHeight x
	 *         pooledWidth by its maxima.
	 */
	public static double[][] poolRoi(double[][][] featureMap, double[] roi, int pooledHeight, int pooledWidth) {
		int height = featureMap.length;
		int width = featureMap[0].length;
		int hStart = (int) (height * roi[0]);
		int wStart = (int) (width * roi[1]);
		int hEnd = (int) (height * roi[2]);
		int wEnd = (int) (width * roi[3]);
		int regionHeight = hEnd - hStart;
		int regionWidth = wEnd - wStart;
		int hStep = regionHeight / pooledHeight;
		int wStep = regionWidth / pooledWidth;
		double[][] pooled = new double[pooledHeight][pooledWidth];
		for (int i = 0; i < pooledHeight; i++) {
			for (int j = 0; j < pooledWidth; j++) {
				int r1 = i + 1 < pooledHeight ? (i + 1) * hStep : regionHeight;
				int c1 = j + 1 < pooledWidth ? (j + 1) * wStep : regionWidth;
				double max = Double.NEGATIVE_INFINITY;
				for (int r = i * hStep; r < r1; r++) {
					for (int c = j * wStep; c < c1; c++) {
						for (double v : featureMap[hStart + r][wStart + c]) {
							max = Math.max(max, v);
						}
					}
				}
				pooled[i][j] = max;
			}
		}
		return pooled;
	}
}

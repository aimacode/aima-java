package aima.test.core.unit.perception;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;
import java.util.function.UnaryOperator;

import org.junit.Assert;
import org.junit.Test;

import aima.core.perception.ImageGraph;
import aima.core.perception.ImageProcessing;
import aima.core.perception.Segmentation;
import aima.core.util.datastructure.Pair;
import aima.core.util.datastructure.XYLocation;

/**
 * @author Donato Meoli
 */
public class PerceptionTest {

	private static final double DELTA = 1e-9;

	// a rows x cols picture, dark on the left and with the given intensity
	// from column step on
	private static double[][] step(int rows, int cols, int step, double intensity) {
		double[][] image = new double[rows][cols];
		for (int r = 0; r < rows; r++) {
			for (int c = step; c < cols; c++) {
				image[r][c] = intensity;
			}
		}
		return image;
	}

	private static TreeSet<Double> distinct(double[][] image) {
		TreeSet<Double> values = new TreeSet<>();
		for (double[] row : image) {
			for (double v : row) {
				values.add(v);
			}
		}
		return values;
	}

	@Test
	public void testArrayNormalization() {
		Assert.assertArrayEquals(new double[] { 0, 0.25, 0.5, 0.75, 1 },
				ImageProcessing.arrayNormalization(new double[] { 1, 2, 3, 4, 5 }, 0, 1), DELTA);
		Assert.assertArrayEquals(new double[] { 1, 1.25, 1.5, 1.75, 2 },
				ImageProcessing.arrayNormalization(new double[] { 1, 2, 3, 4, 5 }, 1, 2), DELTA);
	}

	@Test
	public void testConvolution() {
		// equation (21.8) along both dimensions, the kernel not flipped: the
		// extra column of [1, -1] lies to the right, z_{i,j} = x_{i,j} - x_{i,j+1}
		double[][] c = ImageProcessing.convolve2D(new double[][] { { 1, 2, 3 }, { 4, 5, 6 } },
				new double[][] { { 1, -1 } });
		Assert.assertArrayEquals(new double[] { -1, -1, 3 }, c[0], DELTA);
		Assert.assertArrayEquals(new double[] { -1, -1, 6 }, c[1], DELTA);
		// an impulse gives the kernel rotated by 180 degrees
		double[][] box = ImageProcessing.convolve2D(new double[][] { { 0, 0, 0 }, { 0, 1, 0 }, { 0, 0, 0 } },
				new double[][] { { 1, 2, 3 }, { 4, 5, 6 }, { 7, 8, 9 } });
		Assert.assertArrayEquals(new double[] { 9, 8, 7 }, box[0], DELTA);
		Assert.assertArrayEquals(new double[] { 3, 2, 1 }, box[2], DELTA);
		// a kernel larger than the image: the result has the size of the image
		double[][] big = ImageProcessing.convolve2D(new double[][] { { 1, 2 } },
				new double[][] { { 1, 1, 1 }, { 1, 1, 1 }, { 1, 1, 1 } });
		Assert.assertEquals(1, big.length);
		Assert.assertArrayEquals(new double[] { 3, 3 }, big[0], DELTA);
		double[][] g = ImageProcessing.gaussianKernel2D();
		double sum = 0;
		for (double[] row : g) {
			for (double v : row) {
				sum += v;
			}
		}
		Assert.assertEquals(1, sum, 1e-12);
		Assert.assertTrue(g[1][1] > g[0][1] && g[0][1] > g[0][0]);
	}

	@Test
	public void testEdgeDetectors() {
		// a vertical step: the edges are where the intensity changes
		double[][] image = step(6, 6, 3, 100);
		for (UnaryOperator<double[][]> detector : edgeDetectors()) {
			double[][] edges = detector.apply(image);
			TreeSet<Double> values = distinct(edges);
			Assert.assertEquals(0, values.first(), DELTA);
			Assert.assertEquals(255, values.last(), DELTA);
			// the rows inside are the same, and the response at the step
			// differs from the one in the flat region (at column 2, the last
			// before the step: the kernel [1, -1], not flipped, gives
			// x_{i,2} - x_{i,3} there)
			Assert.assertArrayEquals(edges[2], edges[3], DELTA);
			Assert.assertNotEquals(edges[2][0], edges[2][2], DELTA);
		}
	}

	@Test
	public void testHistogramOfOrientedGradients() {
		double[] features = ImageProcessing.hog(step(16, 16, 8, 255), 8, 9, 2);
		Assert.assertEquals(2 * 2 * 9, features.length);
		double squares = 0;
		for (double f : features) {
			Assert.assertTrue(Double.isFinite(f));
			squares += f * f;
		}
		Assert.assertEquals(1, Math.sqrt(squares), 1e-3);
		// a vertical edge has horizontal gradients, in the first bin
		Assert.assertTrue(features[0] > 0);
		Assert.assertEquals(0, features[4], DELTA);
	}

	@Test
	public void testSumSquaredDifference() {
		// larger than the shifts tried, so that no two shifts are the same
		double[][] pic1 = new double[64][64];
		pic1[20][30] = 10;
		pic1[40][50] = 20;
		ImageProcessing.FlowEstimate same = ImageProcessing.sumSquaredDifference(pic1, pic1);
		Assert.assertEquals(0, same.getDx());
		Assert.assertEquals(0, same.getDy());
		Assert.assertEquals(0, same.getSsd(), DELTA);
		// the second frame is the first moved down by 1 and left by 2
		double[][] pic2 = new double[64][64];
		pic2[21][28] = 10;
		pic2[41][48] = 20;
		ImageProcessing.FlowEstimate moved = ImageProcessing.sumSquaredDifference(pic1, pic2);
		Assert.assertEquals(-1, moved.getDx());
		Assert.assertEquals(2, moved.getDy());
		Assert.assertEquals(0, moved.getSsd(), DELTA);
		try {
			ImageProcessing.sumSquaredDifference(pic1, new double[2][2]);
			Assert.fail();
		} catch (IllegalArgumentException expected) {
		}
	}

	@Test
	public void testGrayScalePicture() {
		double[][] image = Segmentation.genGrayScalePicture(3, 3);
		Assert.assertArrayEquals(new double[] { 0, 125, 250 }, image[0], DELTA);
		Assert.assertArrayEquals(new double[] { 125, 125, 250 }, image[1], DELTA);
		Assert.assertArrayEquals(new double[] { 250, 250, 250 }, image[2], DELTA);
		image = Segmentation.genGrayScalePicture(2, 2);
		Assert.assertArrayEquals(new double[] { 0, 250 }, image[0], DELTA);
		Assert.assertArrayEquals(new double[] { 250, 250 }, image[1], DELTA);
	}

	@Test
	public void testEdgeWeightsAndGraph() {
		double[][] gray = Segmentation.genGrayScalePicture(3);
		Assert.assertEquals(5,
				Segmentation.generateEdgeWeight(gray, new XYLocation(0, 0), new XYLocation(2, 2)), DELTA);
		Assert.assertEquals(255,
				Segmentation.generateEdgeWeight(gray, new XYLocation(1, 0), new XYLocation(0, 1)), DELTA);

		ImageGraph graph = new ImageGraph(gray);
		Assert.assertFalse(graph.bfs(new XYLocation(1, 1), new XYLocation(0, 0), new ArrayList<>()));
		List<Pair<XYLocation, XYLocation>> parents = new ArrayList<>();
		Assert.assertTrue(graph.bfs(new XYLocation(0, 0), new XYLocation(2, 2), parents));
		Assert.assertEquals(8, parents.size());
	}

	@Test
	public void testMinimumCut() {
		Assert.assertEquals(4, new ImageGraph(Segmentation.genGrayScalePicture(3, 2))
				.minCut(new XYLocation(0, 0), new XYLocation(2, 2)).size());
		Assert.assertEquals(10, new ImageGraph(Segmentation.genGrayScalePicture(10, 2))
				.minCut(new XYLocation(0, 0), new XYLocation(9, 9)).size());
	}

	@Test
	public void testDiscsAndContours() {
		List<List<double[][]>> discs = Segmentation.genDiscs(100, 2);
		Assert.assertEquals(2, discs.size());
		Assert.assertEquals(8, discs.get(0).size());
		Assert.assertEquals(8, discs.get(1).size());
		Assert.assertEquals(200, discs.get(1).get(0).length);

		// a picture split into a dark left half and a bright right half: the
		// contour is the band of the centers of the regions across the
		// boundary, as in aima-python
		double[][] contours = Segmentation.probabilityContourDetection(step(16, 16, 8, 255),
				Segmentation.genDiscs(6).get(0), 0);
		double[] expected = new double[16];
		expected[7] = expected[8] = expected[9] = 255;
		Assert.assertArrayEquals(expected, contours[8], DELTA);
	}

	@Test
	public void testGroupContours() {
		double[][] image = Segmentation.genGrayScalePicture(6, 3);
		double[][] grouped = Segmentation.groupContourDetection(image, 3, new Random(0));
		Assert.assertEquals(distinct(image), distinct(grouped));
		double[][] two = Segmentation.groupContourDetection(image, 2, new Random(0));
		Assert.assertEquals(2, distinct(two).size());
	}

	@Test
	public void testRegionOfInterestPooling() {
		double[][][] featureMap = new double[200][100][1];
		for (int r = 0; r < 200; r++) {
			for (int c = 0; c < 100; c++) {
				featureMap[r][c][0] = 1;
			}
		}
		featureMap[199][97][0] = 50;
		List<double[][]> pooled = Segmentation.poolRois(featureMap,
				new double[][] { { 0.5, 0.2, 0.7, 0.4 }, { 0.0, 0.0, 1.0, 1.0 } }, 3, 7);
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 7; j++) {
				Assert.assertEquals(1, pooled.get(0)[i][j], DELTA);
				Assert.assertEquals(i == 2 && j == 6 ? 50 : 1, pooled.get(1)[i][j], DELTA);
			}
		}
	}

	// edge cases

	@Test
	public void testNormalizationOfAConstantArray() {
		// without a spread the values cannot be scaled: they go to the bottom of the range
		Assert.assertArrayEquals(new double[] { 0, 0, 0 },
				ImageProcessing.arrayNormalization(new double[] { 7, 7, 7 }, 0, 1), DELTA);
		Assert.assertArrayEquals(new double[] { 2 }, ImageProcessing.arrayNormalization(new double[] { 5 }, 2, 3),
				DELTA);
	}

	@Test
	public void testIdenticalFramesHaveNoFlow() {
		double[][] frame = { { 0, 1, 0 }, { 1, 2, 1 }, { 0, 1, 0 } };
		ImageProcessing.FlowEstimate flow = ImageProcessing.sumSquaredDifference(frame, frame);
		// every shift by a multiple of 3 matches as well, and no motion is preferred
		Assert.assertEquals(0, flow.getDx());
		Assert.assertEquals(0, flow.getDy());
		Assert.assertEquals(0, flow.getSsd(), DELTA);
	}

	@Test
	public void testConvolutionWithTheIdentityKernel() {
		double[][] image = { { 1, 2 }, { 3, 4 } };
		double[][] identity = { { 0, 0, 0 }, { 0, 1, 0 }, { 0, 0, 0 } };
		double[][] result = ImageProcessing.convolve2D(image, identity);
		for (int i = 0; i < 2; i++)
			Assert.assertArrayEquals(image[i], result[i], DELTA);
	}
	private static List<UnaryOperator<double[][]>> edgeDetectors() {
		List<UnaryOperator<double[][]>> detectors = new ArrayList<>();
		detectors.add(ImageProcessing::gradientEdgeDetector);
		detectors.add(ImageProcessing::gaussianDerivativeEdgeDetector);
		detectors.add(ImageProcessing::laplacianEdgeDetector);
		return detectors;
	}

	@Test
	public void testEdgeDetectorsOnAUniformImage() {
		// away from the zero-padded border a uniform image has no edge: the
		// response is the same everywhere inside
		double[][] image = new double[8][8];
		for (double[] row : image)
			Arrays.fill(row, 7);
		for (UnaryOperator<double[][]> detector : edgeDetectors()) {
			double[][] edges = detector.apply(image);
			TreeSet<Double> inside = new TreeSet<>();
			for (int r = 2; r < 6; r++)
				for (int c = 2; c < 6; c++) {
					Assert.assertTrue(Double.isFinite(edges[r][c]));
					inside.add(edges[r][c]);
				}
			Assert.assertEquals(1, inside.size());
		}
	}

	@Test
	public void testEdgeDetectorsOnASinglePixel() {
		// a single value has no spread: it is normalized to the bottom of the
		// range
		for (UnaryOperator<double[][]> detector : edgeDetectors()) {
			double[][] edges = detector.apply(new double[][] { { 9 } });
			Assert.assertEquals(1, edges.length);
			Assert.assertArrayEquals(new double[] { 0 }, edges[0], DELTA);
		}
	}

	@Test
	public void testHistogramOfOrientedGradientsEdgeCases() {
		// a uniform image has no gradient, hence no feature
		double[][] uniform = new double[16][16];
		for (double[] row : uniform)
			Arrays.fill(row, 100);
		double[] flat = ImageProcessing.hog(uniform, 8, 9, 2);
		Assert.assertEquals(2 * 2 * 9, flat.length);
		for (double f : flat)
			Assert.assertEquals(0, f, DELTA);
		// an image of a single cell: no block of 2 x 2 cells fits, and the
		// histogram of the cell is returned; a horizontal ramp has horizontal
		// gradients, in the first bin
		double[][] ramp = new double[8][8];
		for (double[] row : ramp)
			for (int c = 0; c < 8; c++)
				row[c] = c;
		double[] cell = ImageProcessing.hog(ramp, 8, 9, 2);
		Assert.assertEquals(9, cell.length);
		Assert.assertEquals(64, cell[0], DELTA);
		for (int k = 1; k < 9; k++)
			Assert.assertEquals(0, cell[k], DELTA);
	}

	@Test
	public void testFlowOfASinglePixel() {
		// every cyclic shift of a single pixel is the pixel itself: they all
		// match, and no motion is preferred
		ImageProcessing.FlowEstimate flow = ImageProcessing.sumSquaredDifference(new double[][] { { 3 } },
				new double[][] { { 5 } });
		Assert.assertEquals(0, flow.getDx());
		Assert.assertEquals(0, flow.getDy());
		Assert.assertEquals(4, flow.getSsd(), DELTA);
	}

	@Test
	public void testFlowWithNoShiftAllowed() {
		// the second frame is the first moved down by one row; with no shift
		// allowed the flow is (0, 0), with the sum of squared differences of
		// the frames as they are, while a shift of 1 finds the motion
		double[][] pic1 = { { 0, 0, 0 }, { 0, 9, 0 }, { 0, 0, 0 }, { 0, 0, 0 } };
		double[][] pic2 = { { 0, 0, 0 }, { 0, 0, 0 }, { 0, 9, 0 }, { 0, 0, 0 } };
		ImageProcessing.FlowEstimate still = ImageProcessing.sumSquaredDifference(pic1, pic2, 0);
		Assert.assertEquals(0, still.getDx());
		Assert.assertEquals(0, still.getDy());
		Assert.assertEquals(162, still.getSsd(), DELTA);
		ImageProcessing.FlowEstimate moved = ImageProcessing.sumSquaredDifference(pic1, pic2, 1);
		Assert.assertEquals(0, moved.getSsd(), DELTA);
		Assert.assertEquals(moved.getDx(), ImageProcessing.sumSquaredDifference(pic1, pic2).getDx());
		Assert.assertEquals(1, Math.abs(moved.getDx()));
		Assert.assertEquals(0, moved.getDy());
	}

	@Test
	public void testSegmentationEdgeCases() {
		// a single pixel, and a single level, give a black picture
		Assert.assertArrayEquals(new double[] { 0 }, Segmentation.genGrayScalePicture(1)[0], DELTA);
		for (double[] row : Segmentation.genGrayScalePicture(4, 1))
			Assert.assertArrayEquals(new double[4], row, DELTA);
		// k-means of a single pixel, or of a constant image, keeps it as it is
		Assert.assertArrayEquals(new double[] { 42 },
				Segmentation.groupContourDetection(new double[][] { { 42 } }, 3, new Random(0))[0], DELTA);
		double[][] constant = new double[6][6];
		for (double[] row : constant)
			Arrays.fill(row, 90);
		Assert.assertEquals(new TreeSet<>(Arrays.asList(90.0)),
				distinct(Segmentation.groupContourDetection(constant, 2, new Random(0))));
		// a constant image has no contour: the half discs see no difference
		Assert.assertEquals(new TreeSet<>(Arrays.asList(0.0)), distinct(
				Segmentation.probabilityContourDetection(constant, Segmentation.genDiscs(4).get(0), 0)));
	}

	@Test
	public void testRegionOfInterestPoolingEdgeCases() {
		double[][][] featureMap = new double[4][4][1];
		for (int r = 0; r < 4; r++)
			for (int c = 0; c < 4; c++)
				featureMap[r][c][0] = 4 * r + c;
		// the whole map pooled to a single value: its maximum
		Assert.assertArrayEquals(new double[] { 15 },
				Segmentation.poolRoi(featureMap, new double[] { 0, 0, 1, 1 }, 1, 1)[0], DELTA);
		// no regions of interest, nothing pooled
		Assert.assertTrue(Segmentation.poolRois(featureMap, new double[0][], 2, 2).isEmpty());
	}
}

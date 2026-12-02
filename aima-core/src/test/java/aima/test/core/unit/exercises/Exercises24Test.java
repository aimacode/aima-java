package aima.test.core.unit.exercises;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tests for the exercises of chapter 24 (Perception).
 */
public class Exercises24Test {

	// 24-Perception/ex_5
	@Test
	public void testCh24Ex05() {
		// in meters: a pixel of 0.1 / 512, the focal length f = 0.16 and the baseline b = 1
		double pixel = 0.1 / 512, f = 0.16, b = 1.0;
		java.util.function.DoubleUnaryOperator disparityPixels = z -> f * b / z / pixel;
		java.util.function.DoubleUnaryOperator depth = d -> f * b / (d * pixel);
		// as in the community answer
		Assert.assertEquals(51.2, disparityPixels.applyAsDouble(16), 0.05);
		Assert.assertEquals(0.31, 16 * 16 * pixel / (f * b), 0.005);
		Assert.assertEquals(16.32, depth.applyAsDouble(51.2 - 1), 0.005);
		Assert.assertEquals(819.2, depth.applyAsDouble(1), 0.05);
	}

	private static final double[] X = { 50.8, 895.6 }, Y = { 50.8, 520.8 }, CENTER = { 1149.5, 699.8 };
	private static final double RADIUS = 204;

	/** The image coordinate of the point for the camera, with f = 1, positive toward the top of the figure. */
	private static double u(double[] camera, double[] point) {
		return (point[1] - camera[1]) / (point[0] - camera[0]);
	}

	/** The interval of image coordinates that the bottle covers for the camera. */
	private static double[] bottleInterval(double[] camera) {
		double d = Math.hypot(CENTER[0] - camera[0], CENTER[1] - camera[1]);
		double a = Math.atan2(CENTER[1] - camera[1], CENTER[0] - camera[0]), h = Math.asin(RADIUS / d);
		return new double[] { Math.tan(a - h), Math.tan(a + h) };
	}

	/** The far points, D and E, that the bottle hides from the camera. */
	private static List<String> hidden(double[] camera, Map<String, double[]> points) {
		double[] interval = bottleInterval(camera);
		List<String> hidden = new ArrayList<>();
		for (String name : new String[] { "D", "E" }) {
			double v = u(camera, points.get(name));
			if (interval[0] < v && v < interval[1])
				hidden.add(name);
		}
		return hidden;
	}

	// 24-Perception/ex_8
	@Test
	public void testCh24Ex08() {
		// the positions measured on the top view of the figure (bottle-stereo.svg)
		Map<String, double[]> points = new LinkedHashMap<>();
		points.put("A", new double[] { 1024.8, 862.2 });
		points.put("B", new double[] { 945.5, 704.5 });
		points.put("C", new double[] { 1026.9, 539.6 });
		points.put("D", new double[] { 2356.9, 1020.8 });
		points.put("E", new double[] { 2356.9, 367.3 });
		// as in the community answer: the bottle hides E from X and D from Y
		Assert.assertEquals(Arrays.asList("E"), hidden(X, points));
		Assert.assertEquals(Arrays.asList("D"), hidden(Y, points));
		// as in the community answer
		Assert.assertArrayEquals(new double[] { 0.05, -0.03, -0.21, -0.36 }, new double[] { u(X, points.get("D")),
				u(X, points.get("A")), u(X, points.get("B")), u(X, points.get("C")) }, 0.005);
		Assert.assertArrayEquals(new double[] { 0.35, 0.21, 0.02, -0.07 }, new double[] { u(Y, points.get("A")),
				u(Y, points.get("B")), u(Y, points.get("C")), u(Y, points.get("E")) }, 0.005);
		Map<String, Double> disparity = new LinkedHashMap<>();
		for (String name : new String[] { "A", "B", "C" })
			disparity.put(name, u(Y, points.get(name)) - u(X, points.get(name)));
		// as in the community answer: B, the nearest, has the largest disparity, 9% more than A
		Assert.assertEquals(0.385, disparity.get("A"), 5e-4);
		Assert.assertEquals(0.384, disparity.get("C"), 5e-4);
		Assert.assertEquals(0.42, disparity.get("B"), 0.005);
		Assert.assertEquals("B", disparity.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey());
		Assert.assertEquals(0.09, disparity.get("B") / disparity.get("A") - 1, 0.005);
		Assert.assertEquals(0.34, (X[1] - Y[1]) / (CENTER[0] - X[0]), 0.005);
	}
}

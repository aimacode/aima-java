package aima.core.learning.deep;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.2.2.<br>
 * <br>
 * The softmax output layer, which turns a vector of values into a probability
 * distribution, e<sup>v<sub>k</sub></sup> / &Sigma;<sub>k'</sub>
 * e<sup>v<sub>k'</sub></sup>.
 *
 * @author Donato Meoli
 */
public class SoftMax {

	private SoftMax() {
	}

	public static double[] forward(double[] v) {
		double max = Double.NEGATIVE_INFINITY;
		for (double x : v) {
			max = Math.max(max, x);
		}
		double[] e = new double[v.length];
		double sum = 0;
		for (int i = 0; i < v.length; i++) {
			// shifted by the maximum, which does not change the result, to
			// avoid overflows
			e[i] = Math.exp(v[i] - max);
			sum += e[i];
		}
		for (int i = 0; i < v.length; i++) {
			e[i] /= sum;
		}
		return e;
	}
}

package aima.core.learning.numeric;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.7.5.<br>
 * <br>
 * Support vector regression with the &epsilon;-insensitive loss: the flattest
 * function within &epsilon; of the targets, with the deviations beyond
 * penalized by C, from the dual in the variables &alpha; and &alpha;*, solved
 * by {@link SMO}; the prediction is &Sigma; (&alpha;<sub>j</sub> -
 * &alpha;*<sub>j</sub>) K(x<sub>j</sub>, x) + b.
 *
 * @author Donato Meoli
 */
public class SVR {

	private final Kernel kernel;
	private final double C;
	private final double epsilon;
	private List<double[]> supportVectors = new ArrayList<>();
	private List<Double> coefficients = new ArrayList<>();
	private double b;

	public SVR() {
		this(Kernel.linear(), 1.0, 0.1);
	}

	public SVR(Kernel kernel, double C, double epsilon) {
		this.kernel = kernel;
		this.C = C;
		this.epsilon = epsilon;
	}

	public SVR fit(List<double[]> X, List<Double> y) {
		int m = X.size();
		double[][] K = SVC.gram(X, kernel);
		double[] signs = new double[2 * m];
		double[] p = new double[2 * m];
		for (int j = 0; j < m; j++) {
			signs[j] = 1;
			signs[j + m] = -1;
			p[j] = epsilon - y.get(j);
			p[j + m] = epsilon + y.get(j);
		}
		SMO.Solution s = SMO.solve((i, j) -> signs[i] * signs[j] * K[i % m][j % m], p, signs, C);
		double[] alphas = s.getAlpha();
		supportVectors = new ArrayList<>();
		coefficients = new ArrayList<>();
		for (int j = 0; j < m; j++) {
			double coef = alphas[j] - alphas[j + m];
			if (Math.abs(coef) > 1e-8) {
				supportVectors.add(X.get(j));
				coefficients.add(coef);
			}
		}
		b = -s.getRho();
		return this;
	}

	public double predict(double[] x) {
		double s = b;
		for (int j = 0; j < supportVectors.size(); j++) {
			s += coefficients.get(j) * kernel.apply(supportVectors.get(j), x);
		}
		return s;
	}

	public List<double[]> getSupportVectors() {
		return new ArrayList<>(supportVectors);
	}

	public double getIntercept() {
		return b;
	}

	@Override
	public String toString() {
		return "SVR(C = " + C + ", epsilon = " + epsilon + ")";
	}
}

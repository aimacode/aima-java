package aima.core.learning.numeric;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.7.5 (3rd
 * Edition: Section 18.9).<br>
 * <br>
 * A support vector classifier with soft margin C, trained in the dual form:
 * maximize &Sigma; &alpha;<sub>j</sub> - &frac12; &Sigma;<sub>j,k</sub>
 * &alpha;<sub>j</sub> &alpha;<sub>k</sub> y<sub>j</sub> y<sub>k</sub>
 * K(x<sub>j</sub>, x<sub>k</sub>) with &Sigma; &alpha;<sub>j</sub>
 * y<sub>j</sub> = 0 and 0 &le; &alpha;<sub>j</sub> &le; C, solved by
 * {@link SMO}; the score of x is &Sigma; &alpha;<sub>j</sub> y<sub>j</sub>
 * K(x<sub>j</sub>, x) + b, and the class its sign. The labels are +1 and -1.
 *
 * @author Donato Meoli
 */
public class SVC {

	private final Kernel kernel;
	private final double C;
	private List<double[]> supportVectors = new ArrayList<>();
	private List<Double> coefficients = new ArrayList<>();
	private double b;

	public SVC() {
		this(Kernel.linear(), 1.0);
	}

	public SVC(Kernel kernel, double C) {
		this.kernel = kernel;
		this.C = C;
	}

	public SVC fit(List<double[]> X, List<Double> y) {
		int m = X.size();
		double[][] K = gram(X, kernel);
		double[] labels = new double[m];
		for (int j = 0; j < m; j++) {
			labels[j] = y.get(j);
		}
		double[] p = new double[m];
		Arrays.fill(p, -1.0);
		SMO.Solution s = SMO.solve((i, j) -> labels[i] * labels[j] * K[i][j], p, labels, C);
		supportVectors = new ArrayList<>();
		coefficients = new ArrayList<>();
		for (int j = 0; j < m; j++) {
			if (s.getAlpha()[j] > 1e-8) {
				supportVectors.add(X.get(j));
				coefficients.add(s.getAlpha()[j] * labels[j]);
			}
		}
		b = -s.getRho();
		return this;
	}

	public double predictScore(double[] x) {
		double s = b;
		for (int j = 0; j < supportVectors.size(); j++) {
			s += coefficients.get(j) * kernel.apply(supportVectors.get(j), x);
		}
		return s;
	}

	public double predict(double[] x) {
		return Math.signum(predictScore(x));
	}

	public List<double[]> getSupportVectors() {
		return new ArrayList<>(supportVectors);
	}

	public double getIntercept() {
		return b;
	}

	/**
	 * @return an untrained classifier with the same kernel and C.
	 */
	public SVC copy() {
		return new SVC(kernel, C);
	}

	/**
	 * @return the Gram matrix K(x<sub>i</sub>, x<sub>j</sub>) of the points.
	 */
	public static double[][] gram(List<double[]> X, Kernel kernel) {
		double[][] K = new double[X.size()][X.size()];
		for (int i = 0; i < X.size(); i++) {
			for (int j = 0; j <= i; j++) {
				K[i][j] = K[j][i] = kernel.apply(X.get(i), X.get(j));
			}
		}
		return K;
	}

	@Override
	public String toString() {
		return "SVC(C = " + C + ", " + supportVectors.size() + " support vectors)";
	}
}

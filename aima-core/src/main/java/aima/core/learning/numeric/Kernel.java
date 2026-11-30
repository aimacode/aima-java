package aima.core.learning.numeric;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.7.5 (3rd
 * Edition: Section 18.9).<br>
 * <br>
 * A kernel function K(x, z) of support vector machines, with the linear one x
 * &middot; z, the polynomial (x &middot; z + coef)<sup>degree</sup> and the
 * Gaussian radial basis function e<sup>-&gamma; |x - z|<sup>2</sup></sup>.
 *
 * @author Donato Meoli
 */
@FunctionalInterface
public interface Kernel {

	double apply(double[] x, double[] z);

	static Kernel linear() {
		return Kernel::dot;
	}

	static Kernel polynomial(int degree, double coef) {
		return (x, z) -> Math.pow(dot(x, z) + coef, degree);
	}

	static Kernel rbf(double gamma) {
		return (x, z) -> {
			double s = 0;
			for (int i = 0; i < x.length; i++) {
				s += (x[i] - z[i]) * (x[i] - z[i]);
			}
			return Math.exp(-gamma * s);
		};
	}

	static double dot(double[] x, double[] z) {
		double s = 0;
		for (int i = 0; i < x.length; i++) {
			s += x[i] * z[i];
		}
		return s;
	}
}

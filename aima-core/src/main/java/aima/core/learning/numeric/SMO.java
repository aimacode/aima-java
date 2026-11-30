package aima.core.learning.numeric;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.7.5 (3rd
 * Edition: Section 18.9).<br>
 * <br>
 * The quadratic program of the dual of support vector machines, min &frac12;
 * &alpha;<sup>T</sup> Q &alpha; + p<sup>T</sup> &alpha; s.t. y<sup>T</sup>
 * &alpha; = 0 and 0 &le; &alpha; &le; C with y in {+1, -1}, solved by
 * sequential minimal optimization (SMO): at each step the pair of variables
 * that most violates the optimality conditions is optimized analytically, with
 * the gradient kept up to date, as in LIBSVM (aima-python solves it with the QP
 * solver of cvxopt instead).
 *
 * @author Donato Meoli
 */
public class SMO {

	/**
	 * The entries Q<sub>ij</sub> of the matrix of the quadratic program.
	 */
	@FunctionalInterface
	public interface QMatrix {
		double get(int i, int j);
	}

	/**
	 * The optimal &alpha; and the offset rho of the decision function, which
	 * is &Sigma; coefficients K - rho.
	 */
	public static class Solution {
		private final double[] alpha;
		private final double rho;

		public Solution(double[] alpha, double rho) {
			this.alpha = alpha;
			this.rho = rho;
		}

		public double[] getAlpha() {
			return alpha;
		}

		public double getRho() {
			return rho;
		}
	}

	private SMO() {
	}

	public static Solution solve(QMatrix Q, double[] p, double[] y, double C) {
		return solve(Q, p, y, C, 1e-3, 100000);
	}

	public static Solution solve(QMatrix Q, double[] p, double[] y, double C, double eps, int maxIterations) {
		int n = p.length;
		double[] a = new double[n];
		double[] G = p.clone();
		for (int iteration = 0; iteration < maxIterations; iteration++) {
			// the maximal violating pair
			double gMax = Double.NEGATIVE_INFINITY;
			int i = -1;
			double gMax2 = Double.NEGATIVE_INFINITY;
			int j = -1;
			for (int t = 0; t < n; t++) {
				if (y[t] > 0) {
					if (a[t] < C && -G[t] >= gMax) {
						gMax = -G[t];
						i = t;
					}
					if (a[t] > 0 && G[t] >= gMax2) {
						gMax2 = G[t];
						j = t;
					}
				} else {
					if (a[t] > 0 && G[t] >= gMax) {
						gMax = G[t];
						i = t;
					}
					if (a[t] < C && -G[t] >= gMax2) {
						gMax2 = -G[t];
						j = t;
					}
				}
			}
			if (i < 0 || j < 0 || gMax + gMax2 < eps) {
				break;
			}
			double oldI = a[i];
			double oldJ = a[j];
			if (y[i] != y[j]) {
				double quad = positive(Q.get(i, i) + Q.get(j, j) + 2 * Q.get(i, j));
				double delta = (-G[i] - G[j]) / quad;
				double diff = a[i] - a[j];
				a[i] += delta;
				a[j] += delta;
				if (diff > 0) {
					if (a[j] < 0) {
						a[j] = 0;
						a[i] = diff;
					}
					if (a[i] > C) {
						a[i] = C;
						a[j] = C - diff;
					}
				} else {
					if (a[i] < 0) {
						a[i] = 0;
						a[j] = -diff;
					}
					if (a[j] > C) {
						a[j] = C;
						a[i] = C + diff;
					}
				}
			} else {
				double quad = positive(Q.get(i, i) + Q.get(j, j) - 2 * Q.get(i, j));
				double delta = (G[i] - G[j]) / quad;
				double sum = a[i] + a[j];
				a[i] -= delta;
				a[j] += delta;
				if (sum > C) {
					if (a[i] > C) {
						a[i] = C;
						a[j] = sum - C;
					}
					if (a[j] > C) {
						a[j] = C;
						a[i] = sum - C;
					}
				} else {
					if (a[j] < 0) {
						a[j] = 0;
						a[i] = sum;
					}
					if (a[i] < 0) {
						a[i] = 0;
						a[j] = sum;
					}
				}
			}
			double di = a[i] - oldI;
			double dj = a[j] - oldJ;
			for (int k = 0; k < n; k++) {
				G[k] += Q.get(i, k) * di + Q.get(j, k) * dj;
			}
		}
		// the offset from the free variables, or the middle of the bounds
		double ub = Double.POSITIVE_INFINITY;
		double lb = Double.NEGATIVE_INFINITY;
		int free = 0;
		double sumFree = 0;
		for (int t = 0; t < n; t++) {
			double yG = y[t] * G[t];
			if (a[t] >= C) {
				if (y[t] < 0) {
					ub = Math.min(ub, yG);
				} else {
					lb = Math.max(lb, yG);
				}
			} else if (a[t] <= 0) {
				if (y[t] > 0) {
					ub = Math.min(ub, yG);
				} else {
					lb = Math.max(lb, yG);
				}
			} else {
				free++;
				sumFree += yG;
			}
		}
		return new Solution(a, free > 0 ? sumFree / free : (ub + lb) / 2);
	}

	private static double positive(double quad) {
		return quad > 0 ? quad : 1e-12;
	}
}

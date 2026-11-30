package aima.core.gametheory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 18.2 (3rd
 * Edition: Section 17.5).<br>
 * <br>
 * Non-cooperative games in normal form between two players. The payoff
 * matrices are indexed [row][column]: payoff1 is the payoff of the row player
 * and payoff2 that of the column player when the row player plays the strategy
 * of the row and the column player that of the column. The class holds
 * dominance (strong or weak) and its iterated elimination, the pure strategy
 * Nash equilibria, and the solution by linear programming of a zero-sum game,
 * whose value and optimal mixed strategies exist by von Neumann's minimax
 * theorem.
 *
 * @author Donato Meoli
 */
public class NormalFormGame {

	private static final double EPSILON = 1e-12;

	private NormalFormGame() {
	}

	/**
	 * The value and the optimal mixed strategies of a two-player zero-sum
	 * game.
	 */
	public static class ZeroSumSolution {
		private final double value;
		private final double[] rowStrategy;
		private final double[] colStrategy;

		public ZeroSumSolution(double value, double[] rowStrategy, double[] colStrategy) {
			this.value = value;
			this.rowStrategy = rowStrategy;
			this.colStrategy = colStrategy;
		}

		public double getValue() {
			return value;
		}

		public double[] getRowStrategy() {
			return rowStrategy.clone();
		}

		public double[] getColStrategy() {
			return colStrategy.clone();
		}

		@Override
		public String toString() {
			return "ZeroSumSolution(value=" + value + ", row=" + Arrays.toString(rowStrategy) + ", col="
					+ Arrays.toString(colStrategy) + ")";
		}
	}

	/**
	 * The optimal solution of a linear program, of its dual and the optimal
	 * value.
	 */
	public static class LinearProgramSolution {
		private final double[] primal;
		private final double[] dual;
		private final double value;

		public LinearProgramSolution(double[] primal, double[] dual, double value) {
			this.primal = primal;
			this.dual = dual;
			this.value = value;
		}

		public double[] getPrimal() {
			return primal.clone();
		}

		public double[] getDual() {
			return dual.clone();
		}

		public double getValue() {
			return value;
		}
	}

	/**
	 * Strong dominance between two strategies.
	 *
	 * @see #dominates(double[][], int, int, boolean)
	 */
	public static boolean dominates(double[][] payoff, int s, int t) {
		return dominates(payoff, s, t, true);
	}

	/**
	 * @param payoff
	 *            the payoffs of a player, one row for each of its strategies,
	 *            one column for each strategy of the opponent.
	 * @param strongly
	 *            true for strong dominance, false for weak dominance.
	 * @return true if strategy s dominates strategy t: strongly if s is
	 *         better against every opponent strategy, weakly if it is never
	 *         worse and better against at least one.
	 */
	public static boolean dominates(double[][] payoff, int s, int t, boolean strongly) {
		return dominates(payoff[s], payoff[t], range(payoff[s].length), strongly);
	}

	/**
	 * Strong dominant strategy.
	 *
	 * @see #dominantStrategy(double[][], boolean)
	 */
	public static Integer dominantStrategy(double[][] payoff) {
		return dominantStrategy(payoff, true);
	}

	/**
	 * @return the strategy (row) that dominates all the other strategies of the
	 *         player, or null if there is none. For the column player, pass
	 *         the transpose of its payoff matrix.
	 */
	public static Integer dominantStrategy(double[][] payoff, boolean strongly) {
		for (int s = 0; s < payoff.length; s++) {
			boolean dominant = true;
			for (int t = 0; t < payoff.length && dominant; t++) {
				if (t != s && !dominates(payoff, s, t, strongly)) {
					dominant = false;
				}
			}
			if (dominant) {
				return s;
			}
		}
		return null;
	}

	/**
	 * Iterated elimination of strongly dominated strategies.
	 *
	 * @see #iteratedDominance(double[][], double[][], boolean)
	 */
	public static Pair<List<Integer>, List<Integer>> iteratedDominance(double[][] payoff1, double[][] payoff2) {
		return iteratedDominance(payoff1, payoff2, true);
	}

	/**
	 * Iterated elimination of dominated strategies: a rational player never
	 * plays a dominated strategy, so any strategy of either player dominated
	 * among those still in play is removed, until none is left.
	 *
	 * @return the surviving strategies of the row and of the column player.
	 */
	public static Pair<List<Integer>, List<Integer>> iteratedDominance(double[][] payoff1, double[][] payoff2,
			boolean strongly) {
		List<Integer> rows = range(payoff1.length);
		List<Integer> cols = range(payoff1[0].length);
		double[][] payoff2T = transpose(payoff2);
		boolean eliminated = true;
		while (eliminated) {
			Integer row = findDominated(payoff1, rows, cols, strongly);
			if (row != null) {
				rows.remove(row);
			}
			Integer col = findDominated(payoff2T, cols, rows, strongly);
			if (col != null) {
				cols.remove(col);
			}
			eliminated = row != null || col != null;
		}
		return new Pair<>(rows, cols);
	}

	/**
	 * @return the pure strategy Nash equilibria (row, column), the profiles in
	 *         which each player plays a best response to the other, in the
	 *         order of the rows and then of the columns.
	 */
	public static List<Pair<Integer, Integer>> pureNashEquilibria(double[][] payoff1, double[][] payoff2) {
		List<Pair<Integer, Integer>> equilibria = new ArrayList<>();
		int m = payoff1.length;
		int n = payoff1[0].length;
		for (int i = 0; i < m; i++) {
			for (int j = 0; j < n; j++) {
				boolean best = true;
				for (int k = 0; k < m && best; k++) {
					best = payoff1[i][j] >= payoff1[k][j];
				}
				for (int k = 0; k < n && best; k++) {
					best = payoff2[i][j] >= payoff2[i][k];
				}
				if (best) {
					equilibria.add(new Pair<>(i, j));
				}
			}
		}
		return equilibria;
	}

	/**
	 * Solves a two-player zero-sum game by linear programming. The payoff is
	 * that of the row (maximizing) player, the column player receiving its
	 * negation. With the payoffs shifted by k to be positive, the column player
	 * solves max &Sigma;<sub>j</sub> w<sub>j</sub> s.t. &Sigma;<sub>j</sub>
	 * payoff[i][j] w<sub>j</sub> &le; 1 for each row i, w &ge; 0; the value is
	 * 1 / &Sigma;<sub>j</sub> w<sub>j</sub> - k, the column strategy is w
	 * normalized and the row strategy is the normalized solution of the dual
	 * program, i.e., of the linear program of the row player.
	 *
	 * @return the value of the game and the optimal mixed strategies of the row
	 *         and of the column player.
	 */
	public static ZeroSumSolution solveZeroSumGame(double[][] payoff) {
		int m = payoff.length;
		int n = payoff[0].length;
		double min = Double.POSITIVE_INFINITY;
		for (double[] row : payoff) {
			for (double x : row) {
				min = Math.min(min, x);
			}
		}
		double k = 1 - Math.min(min, 0);
		double[][] a = new double[m][n];
		for (int i = 0; i < m; i++) {
			for (int j = 0; j < n; j++) {
				a[i][j] = payoff[i][j] + k;
			}
		}
		double[] ones = new double[Math.max(m, n)];
		Arrays.fill(ones, 1);
		LinearProgramSolution lp = simplex(a, Arrays.copyOf(ones, m), Arrays.copyOf(ones, n));
		double shiftedValue = 1 / lp.getValue();
		double[] colStrategy = lp.getPrimal();
		for (int j = 0; j < n; j++) {
			colStrategy[j] *= shiftedValue;
		}
		double[] rowStrategy = lp.getDual();
		for (int i = 0; i < m; i++) {
			rowStrategy[i] *= shiftedValue;
		}
		return new ZeroSumSolution(shiftedValue - k, rowStrategy, colStrategy);
	}

	/**
	 * The simplex method, with Bland's rule against cycling, for max c w s.t.
	 * A w &le; b, w &ge; 0, with b &ge; 0 so that the slack variables are a
	 * feasible basis.
	 *
	 * @return the optimal solution, the optimal solution of the dual program
	 *         and the optimal value.
	 */
	public static LinearProgramSolution simplex(double[][] a, double[] b, double[] c) {
		int m = b.length;
		int n = c.length;
		int rhs = n + m;
		double[][] t = new double[m + 1][n + m + 1];
		int[] basis = new int[m];
		for (int i = 0; i < m; i++) {
			if (b[i] < 0) {
				throw new IllegalArgumentException("The right-hand sides must be nonnegative.");
			}
			System.arraycopy(a[i], 0, t[i], 0, n);
			t[i][n + i] = 1;
			t[i][rhs] = b[i];
			basis[i] = n + i;
		}
		for (int j = 0; j < n; j++) {
			t[m][j] = -c[j];
		}
		while (true) {
			int enter = -1;
			for (int j = 0; j < n + m && enter < 0; j++) {
				if (t[m][j] < -EPSILON) {
					enter = j;
				}
			}
			if (enter < 0) {
				break;
			}
			int leave = -1;
			double best = Double.POSITIVE_INFINITY;
			for (int i = 0; i < m; i++) {
				if (t[i][enter] > EPSILON) {
					double ratio = t[i][rhs] / t[i][enter];
					if (leave < 0 || ratio < best - EPSILON
							|| (Math.abs(ratio - best) <= EPSILON && basis[i] < basis[leave])) {
						best = ratio;
						leave = i;
					}
				}
			}
			if (leave < 0) {
				throw new IllegalArgumentException("The linear program is unbounded.");
			}
			double pivot = t[leave][enter];
			for (int j = 0; j <= rhs; j++) {
				t[leave][j] /= pivot;
			}
			for (int i = 0; i <= m; i++) {
				if (i != leave && t[i][enter] != 0) {
					double factor = t[i][enter];
					for (int j = 0; j <= rhs; j++) {
						t[i][j] -= factor * t[leave][j];
					}
				}
			}
			basis[leave] = enter;
		}
		double[] x = new double[n];
		for (int i = 0; i < m; i++) {
			if (basis[i] < n) {
				x[basis[i]] = t[i][rhs];
			}
		}
		double[] dual = new double[m];
		for (int i = 0; i < m; i++) {
			dual[i] = t[m][n + i];
		}
		return new LinearProgramSolution(x, dual, t[m][rhs]);
	}

	// a strategy of own dominated by another against the opponent strategies
	// still in play
	private static Integer findDominated(double[][] payoff, List<Integer> own, List<Integer> opponent,
			boolean strongly) {
		for (int s : own) {
			for (int t : own) {
				if (s != t && dominates(payoff[t], payoff[s], opponent, strongly)) {
					return s;
				}
			}
		}
		return null;
	}

	private static boolean dominates(double[] better, double[] worse, List<Integer> columns, boolean strongly) {
		boolean strictSomewhere = false;
		for (int j : columns) {
			if (strongly ? better[j] <= worse[j] : better[j] < worse[j]) {
				return false;
			}
			strictSomewhere |= better[j] > worse[j];
		}
		return strongly || strictSomewhere;
	}

	private static List<Integer> range(int n) {
		List<Integer> result = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			result.add(i);
		}
		return result;
	}

	private static double[][] transpose(double[][] a) {
		double[][] t = new double[a[0].length][a.length];
		for (int i = 0; i < a.length; i++) {
			for (int j = 0; j < a[0].length; j++) {
				t[j][i] = a[i][j];
			}
		}
		return t;
	}
}

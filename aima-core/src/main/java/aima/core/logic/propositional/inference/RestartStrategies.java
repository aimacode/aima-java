package aima.core.logic.propositional.inference;

import java.util.List;

/**
 * The restart strategies of aima-python's CDCL solver: no restart, the
 * restarts after a number of conflicts given by the Luby sequence (M. Luby, A.
 * Sinclair and D. Zuckerman, "Optimal speedup of Las Vegas algorithms",
 * Information Processing Letters 47, 1993), and the dynamic restarts of Glucose
 * based on the literal block distance of the learnt clauses (G. Audemard and L.
 * Simon, "Predicting learnt clauses quality in modern SAT solvers", IJCAI 2009,
 * and "Refining restarts strategies for SAT and UNSAT", CP 2012).
 *
 * @author Donato Meoli
 */
public final class RestartStrategies {

	public static final RestartStrategy NO_RESTART = new NoRestart();
	public static final RestartStrategy LUBY = new LubyRestart(512);
	public static final RestartStrategy GLUCOSE = new GlucoseRestart(100, 0.7);

	private RestartStrategies() {
	}

	/**
	 * The i-th term (i &gt;= 1) of the Luby sequence 1, 1, 2, 1, 1, 2, 4, 1, 1,
	 * 2, 1, 1, 2, 4, 8, ...
	 */
	public static int luby(int i) {
		int k = 1;
		while (true) {
			if (i == (1 << k) - 1)
				return 1 << (k - 1);
			if ((1 << (k - 1)) <= i && i < (1 << k) - 1)
				return luby(i - (1 << (k - 1)) + 1);
			k++;
		}
	}

	/** Never restarts. */
	public static class NoRestart implements RestartStrategy {
		@Override
		public boolean restart(int conflicts, int restarts, List<Integer> queueLbd, int sumLbd) {
			return false;
		}

		@Override
		public String toString() {
			return "no_restart";
		}
	}

	/**
	 * Restarts when the conflicts since the last restart reach unit times the
	 * Luby term of the number of restarts (the literature tests units from 1 to
	 * 512).
	 */
	public static class LubyRestart implements RestartStrategy {
		private final int unit;

		public LubyRestart(int unit) {
			this.unit = unit;
		}

		@Override
		public boolean restart(int conflicts, int restarts, List<Integer> queueLbd, int sumLbd) {
			return unit * luby(restarts) == queueLbd.size();
		}

		@Override
		public String toString() {
			return "luby(unit=" + unit + ")";
		}
	}

	/**
	 * Restarts when there were at least x conflicts since the last restart and
	 * the average literal block distance of the clauses learnt since then,
	 * times k, exceeds the average of all the learnt clauses (the literature
	 * tests (x, k) = (50, 0.8) and (100, 0.7)).
	 */
	public static class GlucoseRestart implements RestartStrategy {
		private final int x;
		private final double k;

		public GlucoseRestart(int x, double k) {
			this.x = x;
			this.k = k;
		}

		@Override
		public boolean restart(int conflicts, int restarts, List<Integer> queueLbd, int sumLbd) {
			if (queueLbd.size() < x)
				return false;
			double recent = queueLbd.stream().mapToInt(Integer::intValue).sum();
			return recent / queueLbd.size() * k > (double) sumLbd / conflicts;
		}

		@Override
		public String toString() {
			return "glucose(x=" + x + ", k=" + k + ")";
		}
	}
}

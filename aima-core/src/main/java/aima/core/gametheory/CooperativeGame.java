package aima.core.gametheory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import aima.core.util.math.permute.PermutationGenerator;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 18.3.<br>
 * <br>
 * A cooperative game (N, v): the players and the characteristic function v,
 * which gives the value of each coalition. It computes the Shapley value, the
 * fair division that pays each player the average, over all the orderings of
 * the players, of its marginal contribution v(C &cup; {i}) - v(C) to the
 * players before it, checks whether a division of the value is in the core,
 * i.e., whether no coalition would be better off on its own, and finds a point
 * of the core, or that the core is empty, by linear programming.
 *
 * @param <P>
 *            the type of the players.
 *
 * @author Donato Meoli
 */
public class CooperativeGame<P> {

	private static final double TOLERANCE = 1e-9;

	private final List<P> players;
	private final Function<Set<P>, Double> v;

	/**
	 * @param players
	 *            the players N.
	 * @param characteristicFunction
	 *            the value v(C) of each coalition C.
	 */
	public CooperativeGame(Collection<P> players, Function<Set<P>, Double> characteristicFunction) {
		this.players = new ArrayList<>(players);
		this.v = characteristicFunction;
	}

	public List<P> getPlayers() {
		return new ArrayList<>(players);
	}

	public double value(Collection<P> coalition) {
		return v.apply(new HashSet<>(coalition));
	}

	/**
	 * @return the Shapley value of each player.
	 */
	public Map<P, Double> shapleyValue() {
		Map<P, Double> phi = new LinkedHashMap<>();
		for (P p : players) {
			phi.put(p, 0.0);
		}
		int orderings = 0;
		for (List<P> order : PermutationGenerator.generatePermutations(players, players.size())) {
			orderings++;
			Set<P> preceding = new HashSet<>();
			double before = value(preceding);
			for (P i : order) {
				preceding.add(i);
				double after = value(preceding);
				phi.put(i, phi.get(i) + after - before);
				before = after;
			}
		}
		for (P p : players) {
			phi.put(p, phi.get(p) / orderings);
		}
		return phi;
	}

	/**
	 * @return true if the payoff is in the core: it divides exactly the value
	 *         of the grand coalition, and each coalition C receives at least
	 *         v(C).
	 */
	public boolean isInCore(Map<P, Double> payoff) {
		if (Math.abs(total(players, payoff) - value(players)) > TOLERANCE) {
			return false;
		}
		int n = players.size();
		for (int mask = 1; mask < (1 << n) - 1; mask++) {
			List<P> coalition = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				if ((mask & (1 << i)) != 0) {
					coalition.add(players.get(i));
				}
			}
			if (total(coalition, payoff) < value(coalition) - TOLERANCE) {
				return false;
			}
		}
		return true;
	}

	/**
	 * A payoff vector in the core, found by the linear program that minimizes
	 * &Sigma;<sub>i</sub> x<sub>i</sub> subject to x(C) &ge; v(C) for every
	 * nonempty coalition C, the grand coalition N included: the core is
	 * nonempty if and only if the minimum is v(N), and then every optimal x is
	 * in the core. With x<sub>i</sub> = v({i}) + z<sub>i</sub>, z &ge; 0, the
	 * program is the dual of max &Sigma;<sub>C</sub> (v(C) - &Sigma;<sub>i
	 * &isin; C</sub> v({i})) w<sub>C</sub> subject to &Sigma;<sub>C &ni;
	 * i</sub> w<sub>C</sub> &le; 1 for each player i, w &ge; 0, which
	 * {@link NormalFormGame#simplex} solves together with its dual.
	 *
	 * @return the share of each player, or null if the core is empty.
	 */
	public Map<P, Double> corePoint() {
		int n = players.size();
		int coalitions = (1 << n) - 1;
		double[][] a = new double[n][coalitions];
		double[] b = new double[n];
		double[] c = new double[coalitions];
		double[] singleton = new double[n];
		for (int i = 0; i < n; i++) {
			singleton[i] = value(Collections.singletonList(players.get(i)));
			b[i] = 1;
		}
		for (int mask = 1; mask <= coalitions; mask++) {
			List<P> coalition = new ArrayList<>();
			double excess = 0;
			for (int i = 0; i < n; i++) {
				if ((mask & (1 << i)) != 0) {
					coalition.add(players.get(i));
					a[i][mask - 1] = 1;
					excess -= singleton[i];
				}
			}
			c[mask - 1] = value(coalition) + excess;
		}
		double[] z = NormalFormGame.simplex(a, b, c).getDual();
		Map<P, Double> x = new LinkedHashMap<>();
		double sum = 0;
		for (int i = 0; i < n; i++) {
			x.put(players.get(i), singleton[i] + z[i] + 0.0);
			sum += singleton[i] + z[i];
		}
		if (sum > value(players) + TOLERANCE * Math.max(1, Math.abs(sum))) {
			return null;
		}
		return x;
	}

	/**
	 * @return true if the core is empty, i.e., if every division of v(N)
	 *         leaves some coalition that would be better off on its own.
	 */
	public boolean isCoreEmpty() {
		return corePoint() == null;
	}

	private static <P> double total(List<P> coalition, Map<P, Double> payoff) {
		double sum = 0;
		for (P p : coalition) {
			sum += payoff.getOrDefault(p, 0.0);
		}
		return sum;
	}

	@Override
	public String toString() {
		return "CooperativeGame(" + players + ")";
	}
}

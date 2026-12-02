package aima.core.probability.mdp.search;

import aima.core.gametheory.NormalFormGame;
import aima.core.probability.mdp.POMDP;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 17.16 (3rd
 * Edition: Figure 17.9).<br>
 * <br>
 *
 * <pre>
 * function POMDP-VALUE-ITERATION(pomdp, ε) returns a utility function
 *  inputs: pomdp, a POMDP with states S, actions A(s), transition model P(s′ | s, a),
 *       sensor model P(e | s), rewards R(s), discount γ
 *      ε, the maximum error allowed in the utility of any state
 *  local variables: U, U′, sets of plans p with associated utility vectors αp
 *
 *  U′ ← a set containing just the empty plan [], with α[](s) = R(s)
 *  repeat
 *    U ← U′
 *    U′ ← the set of all plans consisting of an action and, for each possible next percept,
 *      a plan in U with utility vectors computed according to Equation(17.18)
 *    U′ ← REMOVE-DOMINATED-PLANS(U′)
 *  until MAX-DIFFERENCE(U, U′) ≤ ε(1 − γ) ⁄ γ
 *  return U
 * </pre>
 * <p>
 * Figure 17.16 A high-level sketch of the value iteration algorithm for
 * POMDPs. The REMOVE-DOMINATED-PLANS step and MAX-DIFFERENCE test are
 * typically implemented as linear programs.<br>
 * <br>
 * A plan is conditional: an action and, for each percept, the plan to follow
 * after it; the percepts are the states, as in the sensor model P(e | s) of
 * {@link POMDP}. The utility vector of the plan p = [a, p<sub>e</sub>] is that
 * of Equation 17.18,
 *
 * <pre>
 * α<sub>p</sub>(s) = Σ<sub>s′</sub> P(s′ | s, a) [R(s, a, s′) + γ Σ<sub>e</sub> P(e | s′) α<sub>p<sub>e</sub></sub>(s′)],
 * </pre>
 *
 * with R(s, a, s′) = R(s) by default. The plans are combined one percept at a
 * time, removing the dominated partial sums after each one (incremental
 * pruning), which keeps the same plans as combining all the percepts at once.
 * REMOVE-DOMINATED-PLANS keeps the plans whose vector is the best one on some
 * belief state, exactly: through the upper envelope of the lines on the belief
 * segment for two states, and by linear programs otherwise; MAX-DIFFERENCE is
 * the largest difference, over the belief states, between the two utility
 * functions, computed in the same way. The algorithm returns U′ rather than
 * the U of the figure, since by the contraction property U′ is within ε of the
 * true utility function, while U is only within ε / γ of it. An optional
 * maximum number of iterations bounds the length of the plans, since their
 * number can grow exponentially (and with γ = 1 the test of convergence never
 * holds).
 *
 * @param <S> the state type.
 * @param <A> the action type.
 * @author Donato Meoli
 * @author Samagra Sharma
 */
public class POMDPValueIteration<S, A> {

	/**
	 * A conditional plan with its utility vector, whose components follow the
	 * order of the states of the POMDP.
	 */
	public static class Plan<S, A> {
		private final A action;
		private final Map<S, Plan<S, A>> next;
		private final double[] utilities;

		Plan(A action, Map<S, Plan<S, A>> next, double[] utilities) {
			this.action = action;
			this.next = next;
			this.utilities = utilities;
		}

		/** @return the first action, null for the empty plan. */
		public A getAction() {
			return action;
		}

		/** @return the plan to follow after the percept, null for the empty plan. */
		public Plan<S, A> getNext(S percept) {
			return next.get(percept);
		}

		/** @return the number of actions along any branch of the plan. */
		public int getDepth() {
			return action == null ? 0 : 1 + next.values().iterator().next().getDepth();
		}

		/** @return the utility vector α<sub>p</sub>(s), in the order of the states of the POMDP. */
		public double[] getUtilities() {
			return utilities.clone();
		}

		@Override
		public String toString() {
			return action == null ? "[]" : "[" + action + ", " + next + "]";
		}
	}

	private static final double TOLERANCE = 1e-9;

	private final POMDP<S, A> pomdp;
	private final double maxError;
	private final int maxIterations;

	/**
	 * @param pomdp    the POMDP.
	 * @param maxError ε, the maximum error allowed in the utility of any state.
	 */
	public POMDPValueIteration(POMDP<S, A> pomdp, double maxError) {
		this(pomdp, maxError, Integer.MAX_VALUE);
	}

	/**
	 * @param pomdp         the POMDP.
	 * @param maxError      ε, the maximum error allowed in the utility of any
	 *                      state.
	 * @param maxIterations the maximum number of iterations, i.e., of actions
	 *                      in the plans returned.
	 */
	public POMDPValueIteration(POMDP<S, A> pomdp, double maxError, int maxIterations) {
		this.pomdp = pomdp;
		this.maxError = maxError;
		this.maxIterations = maxIterations;
	}

	/**
	 * The POMDP-VALUE-ITERATION algorithm.
	 *
	 * @return U′, the plans that are the best ones on some belief state, by
	 *         decreasing utility in the first state; the utility of a belief
	 *         state b is the maximum over them of α<sub>p</sub> · b.
	 */
	public List<Plan<S, A>> pomdpValueIteration() {
		List<S> states = new ArrayList<>(pomdp.states());
		int n = states.size();
		double gamma = pomdp.getDiscount();
		// U′ ← a set containing just the empty plan [], with α[](s) = R(s)
		double[] rewards = new double[n];
		for (int i = 0; i < n; i++)
			rewards[i] = pomdp.reward(states.get(i));
		List<Plan<S, A>> uDash = Collections.singletonList(new Plan<>(null, Collections.emptyMap(), rewards));
		for (int iteration = 0; iteration < maxIterations; iteration++) {
			// U ← U′
			List<Plan<S, A>> u = uDash;
			// U′ ← the plans of an action and a plan of U for each percept
			List<Plan<S, A>> all = new ArrayList<>();
			for (A a : pomdp.getAllActions()) {
				double[][] t = new double[n][n];
				double[] expected = new double[n];
				for (int i = 0; i < n; i++)
					for (int j = 0; j < n; j++) {
						t[i][j] = pomdp.transitionProbability(states.get(j), states.get(i), a);
						expected[i] += t[i][j] * pomdp.reward(states.get(i), a, states.get(j));
					}
				List<double[]> partial = new ArrayList<>(Collections.singletonList(expected));
				List<Map<S, Plan<S, A>>> choices = new ArrayList<>();
				choices.add(new LinkedHashMap<>());
				for (S e : states) {
					// γ Σ_s′ P(s′ | s, a) P(e | s′) α_p(s′) for each plan p of U
					List<double[]> future = new ArrayList<>();
					for (Plan<S, A> p : u) {
						double[] f = new double[n];
						for (int i = 0; i < n; i++)
							for (int j = 0; j < n; j++)
								f[i] += gamma * t[i][j] * pomdp.sensorModel(e, states.get(j)) * p.utilities[j];
						future.add(f);
					}
					List<double[]> sums = new ArrayList<>();
					List<Map<S, Plan<S, A>>> sumChoices = new ArrayList<>();
					for (int k = 0; k < partial.size(); k++)
						for (int q = 0; q < u.size(); q++) {
							double[] sum = new double[n];
							for (int i = 0; i < n; i++)
								sum[i] = partial.get(k)[i] + future.get(q)[i];
							Map<S, Plan<S, A>> choice = new LinkedHashMap<>(choices.get(k));
							choice.put(e, u.get(q));
							sums.add(sum);
							sumChoices.add(choice);
						}
					partial = new ArrayList<>();
					choices = new ArrayList<>();
					for (int k : removeDominated(sums)) {
						partial.add(sums.get(k));
						choices.add(sumChoices.get(k));
					}
				}
				for (int k = 0; k < partial.size(); k++)
					all.add(new Plan<>(a, choices.get(k), partial.get(k)));
			}
			// U′ ← REMOVE-DOMINATED-PLANS(U′)
			uDash = removeDominatedPlans(all);
			// until MAX-DIFFERENCE(U, U′) ≤ ε(1 − γ) ⁄ γ
			if (maxDifference(utilities(u), utilities(uDash)) <= maxError * (1 - gamma) / gamma)
				break;
		}
		return uDash;
	}

	/**
	 * REMOVE-DOMINATED-PLANS: the plans whose utility vector is the best one on
	 * some belief state, by decreasing utility in the first state.
	 */
	public static <S, A> List<Plan<S, A>> removeDominatedPlans(List<Plan<S, A>> plans) {
		List<Plan<S, A>> kept = new ArrayList<>();
		for (int k : removeDominated(utilities(plans)))
			kept.add(plans.get(k));
		kept.sort(Comparator.comparingDouble(p -> -p.utilities[0]));
		return kept;
	}

	/**
	 * MAX-DIFFERENCE: the largest difference, over the belief states b, between
	 * max<sub>α ∈ u1</sub> α · b and max<sub>α ∈ u2</sub> α · b; for two states
	 * it is attained at 0, at 1 or at a breakpoint of one of the two upper
	 * envelopes, and otherwise it is the largest advantage of a vector of one
	 * set over the other set.
	 */
	public static double maxDifference(List<double[]> u1, List<double[]> u2) {
		if (u1.get(0).length == 2) {
			List<Double> xs = new ArrayList<>(Arrays.asList(0.0, 1.0));
			xs.addAll(upperEnvelope(u1).breakpoints);
			xs.addAll(upperEnvelope(u2).breakpoints);
			double max = 0;
			for (double x : xs)
				max = Math.max(max, Math.abs(best(u1, x) - best(u2, x)));
			return max;
		}
		double max = 0;
		for (double[] alpha : u1)
			max = Math.max(max, advantage(alpha, u2));
		for (double[] alpha : u2)
			max = Math.max(max, advantage(alpha, u1));
		return max;
	}

	private static <S, A> List<double[]> utilities(List<Plan<S, A>> plans) {
		List<double[]> vectors = new ArrayList<>();
		for (Plan<S, A> p : plans)
			vectors.add(p.utilities);
		return vectors;
	}

	private static double best(List<double[]> alphas, double x) {
		double best = Double.NEGATIVE_INFINITY;
		for (double[] alpha : alphas)
			best = Math.max(best, (1 - x) * alpha[0] + x * alpha[1]);
		return best;
	}

	/**
	 * The indices of the vectors that are the best one on some belief state: the
	 * upper envelope for two states, and otherwise the vectors whose advantage
	 * over all the others exceeds the tolerance (after discarding the duplicates
	 * and the vectors dominated componentwise).
	 */
	static List<Integer> removeDominated(List<double[]> alphas) {
		if (alphas.get(0).length == 2)
			return upperEnvelope(alphas).lines;
		List<Integer> candidates = new ArrayList<>();
		for (int k = 0; k < alphas.size(); k++) {
			double[] alpha = alphas.get(k);
			boolean dominated = false;
			for (int j : candidates)
				dominated |= componentwiseAtMost(alpha, alphas.get(j));
			if (dominated)
				continue;
			candidates.removeIf(j -> componentwiseAtMost(alphas.get(j), alpha));
			candidates.add(k);
		}
		List<Integer> kept = new ArrayList<>();
		for (int k : candidates) {
			List<double[]> others = new ArrayList<>();
			for (int j : candidates)
				if (j != k)
					others.add(alphas.get(j));
			if (others.isEmpty() || advantage(alphas.get(k), others) > TOLERANCE)
				kept.add(k);
		}
		return kept;
	}

	private static boolean componentwiseAtMost(double[] alpha, double[] beta) {
		for (int i = 0; i < alpha.length; i++)
			if (alpha[i] > beta[i] + TOLERANCE)
				return false;
		return true;
	}

	/**
	 * The largest amount, over the belief states b, by which α · b exceeds
	 * max<sub>β ∈ others</sub> β · b, or 0 if it never does: the optimal value of
	 * the linear program max α · b - t s.t. β · b - t ≤ 0 (β in others),
	 * Σ<sub>s</sub> b(s) ≤ 1, b ≥ 0, with t = t<sup>+</sup> - t<sup>-</sup>; as
	 * the objective is positively homogeneous in (b, t), a positive optimum is
	 * attained with Σ<sub>s</sub> b(s) = 1. Without others it is the largest
	 * component of α.
	 */
	private static double advantage(double[] alpha, List<double[]> others) {
		int n = alpha.length;
		if (others.isEmpty())
			return Arrays.stream(alpha).max().getAsDouble();
		double[][] a = new double[others.size() + 1][n + 2];
		double[] b = new double[others.size() + 1];
		for (int k = 0; k < others.size(); k++) {
			System.arraycopy(others.get(k), 0, a[k], 0, n);
			a[k][n] = -1;
			a[k][n + 1] = 1;
		}
		Arrays.fill(a[others.size()], 0, n, 1);
		b[others.size()] = 1;
		double[] c = Arrays.copyOf(alpha, n + 2);
		c[n] = -1;
		c[n + 1] = 1;
		return Math.max(0, NormalFormGame.simplex(a, b, c).getValue());
	}

	/** The lines of the upper envelope from left to right, and the abscissae of their breakpoints. */
	private static class Envelope {
		final List<Integer> lines = new ArrayList<>();
		final List<Double> breakpoints = new ArrayList<>();
	}

	/**
	 * For two states, where the belief state is b = (1 - x, x) and each vector α
	 * is the line α(0) + (α(1) - α(0)) x on [0, 1], the lines of the upper
	 * envelope, by increasing slope; a line is kept only if it is the best one
	 * on an interval longer than the tolerance (of two equal lines, the first).
	 */
	private static Envelope upperEnvelope(List<double[]> alphas) {
		int m = alphas.size();
		double[] intercepts = new double[m], slopes = new double[m];
		Integer[] order = new Integer[m];
		for (int i = 0; i < m; i++) {
			intercepts[i] = alphas.get(i)[0];
			slopes[i] = alphas.get(i)[1] - alphas.get(i)[0];
			order[i] = i;
		}
		// by increasing slope, and for equal slopes by decreasing intercept (first index first)
		Arrays.sort(order, Comparator.<Integer>comparingDouble(i -> slopes[i]).thenComparingDouble(i -> -intercepts[i])
				.thenComparingInt(i -> i));
		List<Integer> hull = new ArrayList<>();
		List<Double> starts = new ArrayList<>();
		for (int i : order) {
			int last = hull.isEmpty() ? -1 : hull.get(hull.size() - 1);
			if (last >= 0 && slopes[i] == slopes[last])
				continue;
			double x = 0;
			while (!hull.isEmpty()) {
				last = hull.get(hull.size() - 1);
				x = (intercepts[last] - intercepts[i]) / (slopes[i] - slopes[last]);
				if (x <= starts.get(starts.size() - 1) + 1e-12) {
					hull.remove(hull.size() - 1);
					starts.remove(starts.size() - 1);
				} else
					break;
			}
			if (hull.isEmpty()) {
				hull.add(i);
				starts.add(Double.NEGATIVE_INFINITY);
			} else if (x < 1 - 1e-12) {
				hull.add(i);
				starts.add(x);
			}
		}
		// the lines that start before 0 and are overtaken there are not on [0, 1]
		while (hull.size() > 1 && starts.get(1) <= 1e-12) {
			hull.remove(0);
			starts.remove(0);
		}
		Envelope envelope = new Envelope();
		envelope.lines.addAll(hull);
		envelope.breakpoints.addAll(starts.subList(1, starts.size()));
		return envelope;
	}
}

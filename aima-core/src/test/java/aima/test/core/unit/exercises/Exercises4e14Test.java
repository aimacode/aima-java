package aima.test.core.unit.exercises;

import static aima.test.core.unit.exercises.BayesNets.bool;
import static aima.test.core.unit.exercises.BayesNets.close;
import static aima.test.core.unit.exercises.BayesNets.event;
import static aima.test.core.unit.exercises.BayesNets.names;
import static aima.test.core.unit.exercises.BayesNets.union;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.Node;
import aima.core.probability.bayes.exact.DBNUnrolling;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.DynamicBayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.hmm.exact.HMMForwardBackward;
import aima.core.probability.hmm.impl.HMM;
import aima.core.probability.kalman.KalmanFilter;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import aima.core.util.math.Matrix;
import aima.test.core.unit.exercises.BayesNets.Net;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Tests for the exercises new in the 4th edition, chapter 14 (Probabilistic Reasoning
 * over Time).
 */
public class Exercises4e14Test {

	private static final boolean T = true, F = false;
	private static final boolean[] TF = { T, F };

	// helpers _________________________________________________________________

	/** A node of a Boolean net: its name, its parents and P(true | row of the parents). */
	private static Object[] spec(String name, String parents, double... pTrue) {
		return new Object[] { name, parents, pTrue };
	}

	/** P(true | parents) drawn uniformly in [0.1, 0.9] for each row of k parents. */
	private static double[] booleanCpt(Random rng, int k) {
		double[] cpt = new double[1 << k];
		for (int i = 0; i < cpt.length; i++)
			cpt[i] = 0.1 + 0.8 * rng.nextDouble();
		return cpt;
	}

	private static double bern(double p, boolean v) {
		return v ? p : 1 - p;
	}

	/** The row of a CPT with two Boolean parents. */
	private static int row(boolean a, boolean b) {
		return (a ? 0 : 2) + (b ? 0 : 1);
	}

	private static int row(boolean a) {
		return a ? 0 : 1;
	}

	private static FullCPTNode node(RandomVariable var, double[] pTrue, Node... parents) {
		double[] values = new double[2 * pTrue.length];
		for (int i = 0; i < pTrue.length; i++) {
			values[2 * i] = pTrue[i];
			values[2 * i + 1] = 1 - pTrue[i];
		}
		return new FullCPTNode(var, values, parents);
	}

	/**
	 * A Boolean dynamic Bayesian network: the prior network over slice 0, the transition
	 * and the sensor models over slice 1, where a parent X_prev is X in the previous
	 * slice; the variables of the prior are the state of slice 0.
	 */
	private static DynamicBayesNet dbn(Object[][] prior, Object[][] transition, Object[][] sensors) {
		Map<RandomVariable, RandomVariable> x0ToX1 = new LinkedHashMap<>();
		Map<String, Node> priorNodes = new HashMap<>(), nodes = new HashMap<>();
		List<Node> priorRoots = new ArrayList<>(), roots = new ArrayList<>();
		for (Object[] s : prior) {
			String name = (String) s[0];
			RandVar x0 = bool(name + "_prev");
			x0ToX1.put(x0, bool(name));
			List<Node> parents = new ArrayList<>();
			for (String p : names((String) s[1]))
				parents.add(priorNodes.get(p));
			Node n = node(x0, (double[]) s[2], parents.toArray(new Node[0]));
			priorNodes.put(name, n);
			if (parents.isEmpty())
				priorRoots.add(n);
			// in the network of the slices 0 and 1 the state of slice 0 is a root
			Node root = node(x0, new double[] { 0.5 });
			nodes.put(name + "_prev", root);
			roots.add(root);
		}
		Set<RandomVariable> e1 = new LinkedHashSet<>();
		List<Object[]> slice = new ArrayList<>(Arrays.asList(transition));
		slice.addAll(Arrays.asList(sensors));
		for (Object[] s : slice) {
			String name = (String) s[0];
			List<Node> parents = new ArrayList<>();
			for (String p : names((String) s[1]))
				parents.add(nodes.get(p));
			Node n = node(bool(name), (double[]) s[2], parents.toArray(new Node[0]));
			nodes.put(name, n);
			if (parents.isEmpty())
				roots.add(n);
		}
		for (Object[] s : sensors)
			e1.add(bool((String) s[0]));
		return new DynamicBayesNet(new BayesNet(priorRoots.toArray(new Node[0])), x0ToX1, e1,
				roots.toArray(new Node[0]));
	}

	private static BayesianNetwork unroll(DynamicBayesNet dbn, int steps) {
		return new DBNUnrolling(dbn).unroll(steps);
	}

	private static RandomVariable var(BayesianNetwork bn, String name) {
		for (RandomVariable v : bn.getVariablesInTopologicalOrder())
			if (v.getName().equals(name))
				return v;
		throw new IllegalArgumentException("no variable " + name);
	}

	private static AssignmentProposition[] evidence(BayesianNetwork bn, Map<String, Boolean> e) {
		List<AssignmentProposition> result = new ArrayList<>();
		e.forEach((k, v) -> result.add(new AssignmentProposition(var(bn, k), v)));
		return result.toArray(new AssignmentProposition[0]);
	}

	/** P(X = value | e) by enumeration. */
	private static double enumeration(BayesianNetwork bn, String X, boolean value, Map<String, Boolean> e) {
		double p = new EnumerationAsk().ask(new RandomVariable[] { var(bn, X) }, evidence(bn, e), bn).getValues()[0];
		return value ? p : 1 - p;
	}

	private static double elimination(BayesianNetwork bn, String X, Map<String, Boolean> e) {
		return new EliminationAsk().ask(new RandomVariable[] { var(bn, X) }, evidence(bn, e), bn).getValues()[0];
	}

	/** The evidence X_t of each step t = 1, 2, ... */
	private static Map<String, Boolean> evidenceOf(List<Map<String, Boolean>> observations) {
		Map<String, Boolean> e = new LinkedHashMap<>();
		for (int t = 1; t <= observations.size(); t++)
			for (Map.Entry<String, Boolean> o : observations.get(t - 1).entrySet())
				e.put(o.getKey() + "_" + t, o.getValue());
		return e;
	}

	private static Map<String, Boolean> evidenceOf(String var, boolean... values) {
		List<Map<String, Boolean>> observations = new ArrayList<>();
		for (boolean v : values)
			observations.add(event(var, v));
		return evidenceOf(observations);
	}

	/** P of a complete world of the net, the product of the CPT entries. */
	private static double world(BayesianNetwork bn, Map<String, Boolean> e) {
		double p = 1;
		for (RandomVariable v : bn.getVariablesInTopologicalOrder()) {
			FiniteNode n = (FiniteNode) bn.getNode(v);
			List<AssignmentProposition> ap = new ArrayList<>();
			for (Node parent : n.getParents())
				ap.add(new AssignmentProposition(parent.getRandomVariable(), e.get(parent.getRandomVariable().getName())));
			ap.add(new AssignmentProposition(v, e.get(v.getName())));
			p *= n.getCPT().getValue(ap.toArray(new AssignmentProposition[0]));
		}
		return p;
	}

	private static Matrix column(double... values) {
		return new Matrix(values, values.length);
	}

	private static Matrix diagonal(double... values) {
		Matrix m = new Matrix(values.length, values.length);
		for (int i = 0; i < values.length; i++)
			m.set(i, i, values[i]);
		return m;
	}

	private static double[] values(Matrix column) {
		double[] v = new double[column.getRowDimension()];
		for (int i = 0; i < v.length; i++)
			v[i] = column.get(i, 0);
		return v;
	}

	private static Matrix power(Matrix M, int n) {
		Matrix result = Matrix.identity(M.getRowDimension(), M.getColumnDimension());
		for (int i = 0; i < n; i++)
			result = result.times(M);
		return result;
	}

	/** A Markov chain on the states A, B, C: an HMM whose only observation says nothing. */
	private static HMM chain(double[][] transition, double... prior) {
		Map<Object, Matrix> sensor = new HashMap<>();
		sensor.put("none", Matrix.identity(3, 3));
		return new HMM(new RandVar("S", new ArbitraryTokenDomain("A", "B", "C")), new Matrix(transition), sensor,
				column(prior));
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_1
	@Test
	public void testCh4e14Ex01() {
		// 4e/14/OBJT
		double p = 0.6, q = 0.3;
		HMM chain = chain(new double[][] { { p, 1 - p, 0 }, { 0, q, 1 - q }, { 0, 0, 1 } }, 1, 0, 0);
		HMMForwardBackward fb = new HMMForwardBackward(chain);
		// the distribution at time n, by forward steps with no evidence
		Matrix belief = column(1, 0, 0);
		List<double[]> beliefs = new ArrayList<>();
		beliefs.add(values(belief));
		for (int n = 1; n < 8; n++) {
			belief = fb.forward(belief, chain.getSensorModel().get("none"));
			beliefs.add(values(belief));
		}
		for (double[] b : beliefs)
			Assert.assertTrue(close(b[0] + b[1] + b[2], 1));
		// they are the powers of the transition matrix
		Matrix M = chain.getTransitionModel();
		for (int n = 0; n < beliefs.size(); n++)
			for (int j = 0; j < 3; j++)
				Assert.assertEquals(power(M, n).get(0, j), beliefs.get(n)[j], 1e-8);
		// the first passages: make the target absorbing, and the probability of first
		// reaching it at time n is the increase of the probability of being there
		for (int target : new int[] { 1, 2 }) {
			Matrix absorbing = M.copy();
			for (int j = 0; j < 3; j++)
				absorbing.set(target, j, j == target ? 1 : 0);
			double total = 0, previous = power(absorbing, 0).get(0, target);
			for (int n = 1; n < 30; n++) {
				double reached = power(absorbing, n).get(0, target);
				Assert.assertTrue(reached - previous >= 0);
				total += reached - previous;
				previous = reached;
			}
			Assert.assertTrue(close(total, 1, 1e-6));
		}
		// the state is A only at the start, so A is left at most once and never re-entered
		for (int n = 1; n < beliefs.size(); n++) {
			Assert.assertTrue(beliefs.get(n - 1)[0] >= beliefs.get(n)[0]);
			Assert.assertTrue(beliefs.get(n - 1)[2] <= beliefs.get(n)[2]);
		}
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_2
	@Test
	public void testCh4e14Ex02() {
		// 4e/14/STAD
		HMM chain = chain(new double[][] { { 0.25, 0.75, 0 }, { 0.75, 0, 0.25 }, { 0, 0.5, 0.5 } }, 1, 0, 0);
		HMMForwardBackward fb = new HMMForwardBackward(chain);
		Matrix belief = column(1, 0, 0);
		for (int i = 0; i < 200; i++)
			belief = fb.forward(belief, chain.getSensorModel().get("none"));
		// as in the authors' answer
		Assert.assertArrayEquals(new double[] { 0.4, 0.4, 0.2 }, values(belief), 1e-8);
		Assert.assertArrayEquals(values(belief), values(chain.getTransitionModel().transpose().times(belief)), 1e-8);
	}

	private static DynamicBayesNet umbrella() {
		return dbn(new Object[][] { spec("R", "", 0.5) }, new Object[][] { spec("R", "R_prev", 0.7, 0.3) },
				new Object[][] { spec("U", "R", 0.9, 0.2) });
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_3
	@Test
	public void testCh4e14Ex03() {
		// 4e/14/LIKL
		Map<Object, Matrix> sensor = new HashMap<>();
		sensor.put(T, diagonal(0.9, 0.2));
		sensor.put(F, diagonal(0.1, 0.8));
		HMM hmm = new HMM(bool("R"), new Matrix(new double[][] { { 0.7, 0.3 }, { 0.3, 0.7 } }), sensor,
				column(0.5, 0.5));
		HMMForwardBackward fb = new HMMForwardBackward(hmm);
		DynamicBayesNet dbn = umbrella();
		RandVar U = bool("U");
		for (boolean[] ev : new boolean[][] { { T }, { T, T }, { T, F, T }, { F, F, T, T } }) {
			// the unnormalized forward message gives P(e_1:t), as enumeration on the unrolled net
			BayesianNetwork net = unroll(dbn, ev.length);
			double likelihood = 1;
			for (int t = 1; t <= ev.length; t++) {
				Map<String, Boolean> prefix = new LinkedHashMap<>();
				for (int i = 1; i < t; i++)
					prefix.put("U_" + i, ev[i - 1]);
				likelihood *= enumeration(net, "U_" + t, ev[t - 1], prefix);
			}
			List<List<AssignmentProposition>> observations = new ArrayList<>();
			for (boolean u : ev)
				observations.add(Arrays.asList(new AssignmentProposition(U, u)));
			Assert.assertTrue(close(fb.likelihood(observations), likelihood));
			// and its normalization is the filtering message of forward
			Matrix message = hmm.getPrior(), belief = hmm.getPrior();
			for (boolean u : ev) {
				message = sensor.get(u).times(hmm.getTransitionModel().transpose().times(message));
				belief = fb.forward(belief, sensor.get(u));
			}
			double sum = message.get(0, 0) + message.get(1, 0);
			Assert.assertArrayEquals(values(belief), new double[] { message.get(0, 0) / sum, message.get(1, 0) / sum },
					1e-8);
		}
	}

	/** The pairs (X, Z): TT, TF, FT, FF. */
	private static final boolean[][] PAIRS = { { T, T }, { T, F }, { F, T }, { F, F } };

	interface PairTransition {
		double p(boolean[] a, boolean[] b, Boolean previous);
	}

	/**
	 * Filtering over the pairs (X, Z), each step a forward step of an HMM whose transition
	 * (built from the CPTs, and given the previous evidence) and sensor are the arguments.
	 */
	private static double[] pairFilter(boolean[] observations, double[] prior, PairTransition transition,
			double[] sensorCpt, Boolean previous) {
		Matrix belief = column(prior);
		for (boolean e : observations) {
			double[][] M = new double[4][4];
			double[] O = new double[4];
			for (int i = 0; i < 4; i++) {
				for (int j = 0; j < 4; j++)
					M[i][j] = transition.p(PAIRS[i], PAIRS[j], previous);
				O[i] = bern(sensorCpt[row(PAIRS[i][0], PAIRS[i][1])], e);
			}
			Map<Object, Matrix> sensor = new HashMap<>();
			sensor.put(e, diagonal(O));
			HMM hmm = new HMM(new RandVar("XZ", new ArbitraryTokenDomain("TT", "TF", "FT", "FF")), new Matrix(M),
					sensor, column(prior));
			belief = new HMMForwardBackward(hmm).forward(belief, sensor.get(e));
			previous = e;
		}
		return values(belief);
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_5
	@Test
	public void testCh4e14Ex05() {
		// 4e/14/ELPS
		Random rng = new Random(5);
		boolean[] observations = { T, F, F, T };
		// (i) X_t depends on X_t-1 and Z_t-1, Z_t on nothing, E_t on X_t and Z_t
		double[] px = booleanCpt(rng, 2), pz = booleanCpt(rng, 0), pe = booleanCpt(rng, 2);
		DynamicBayesNet first = dbn(new Object[][] { spec("X", "", 0.5), spec("Z", "", pz) },
				new Object[][] { spec("X", "X_prev Z_prev", px), spec("Z", "", pz) },
				new Object[][] { spec("E", "X Z", pe) });
		PairTransition transitionI = (a, b, previous) -> bern(px[row(a[0], a[1])], b[0]) * bern(pz[0], b[1]);
		// (ii) Z_t depends on E_t-1, X_t on X_t-1 and Z_t, E_t on X_t and Z_t
		double[] qz = booleanCpt(rng, 1), qx = booleanCpt(rng, 2), qe = booleanCpt(rng, 2);
		double qz0 = 0.1 + 0.8 * rng.nextDouble();
		DynamicBayesNet second = dbn(
				new Object[][] { spec("Z", "", qz0), spec("X", "Z", booleanCpt(rng, 1)), spec("E", "X Z", qe) },
				new Object[][] { spec("Z", "E_prev", qz), spec("X", "X_prev Z", qx) },
				new Object[][] { spec("E", "X Z", qe) });
		PairTransition transitionII = (a, b, previous) -> bern(qz[row(previous)], b[1])
				* bern(qx[row(a[0], b[1])], b[0]);
		Object[][] cases = { { first, transitionI, pe, null }, { second, transitionII, qe, T } };
		for (Object[] c : cases) {
			DynamicBayesNet dbn = (DynamicBayesNet) c[0];
			Boolean e0 = (Boolean) c[3];
			int steps = observations.length;
			BayesianNetwork net = unroll(dbn, steps), slice0 = unroll(dbn, 0);
			Map<String, Boolean> e = evidenceOf("E", observations);
			Map<String, Boolean> given0 = new LinkedHashMap<>();
			if (e0 != null) {
				e.put("E_0", e0);
				given0.put("E_0", e0);
			}
			// the prior belief over the pair at slice 0, by enumeration
			double[] prior = new double[4];
			for (int i = 0; i < 4; i++)
				prior[i] = enumeration(slice0, "X_0", PAIRS[i][0], union(given0, event("Z_0", PAIRS[i][1])))
						* enumeration(slice0, "Z_0", PAIRS[i][1], given0);
			double[] belief = pairFilter(observations, prior, (PairTransition) c[1], (double[]) c[2], e0);
			// the filtered beliefs over the pair agree with enumeration on the unrolled net
			double sum = 0;
			for (int i = 0; i < 4; i++) {
				double exact = enumeration(net, "X_" + steps, PAIRS[i][0], union(e, event("Z_" + steps, PAIRS[i][1])))
						* enumeration(net, "Z_" + steps, PAIRS[i][1], e);
				Assert.assertTrue(close(belief[i], exact));
				sum += belief[i];
			}
			Assert.assertTrue(close(sum, 1));
		}
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_6
	@Test
	public void testCh4e14Ex06() {
		// 4e/14/TRFC
		Random rng = new Random(6);
		double[] px = booleanCpt(rng, 1), ps = booleanCpt(rng, 2), pg = booleanCpt(rng, 1);
		DynamicBayesNet dbn = dbn(new Object[][] { spec("X", "", 0.5) }, new Object[][] { spec("X", "X_prev", px) },
				new Object[][] { spec("S", "X_prev X", ps), spec("G", "X", pg) });
		List<Map<String, Boolean>> observations = Arrays.asList(event("S", T, "G", F), event("S", F, "G", F),
				event("S", T, "G", T));
		// (a) the forward update of the authors' answer, normalized, agrees with enumeration
		double[] belief = { 0.5, 0.5 };
		for (int t = 1; t <= observations.size(); t++) {
			Map<String, Boolean> obs = observations.get(t - 1);
			double[] update = new double[2];
			for (int i = 0; i < 2; i++)
				for (int j = 0; j < 2; j++) {
					boolean x = TF[i], y = TF[j];
					update[i] += bern(ps[row(y, x)], obs.get("S")) * bern(pg[row(x)], obs.get("G"))
							* bern(px[row(y)], x) * belief[j];
				}
			belief = new double[] { update[0] / (update[0] + update[1]), update[1] / (update[0] + update[1]) };
			Assert.assertTrue(close(belief[0],
					enumeration(unroll(dbn, t), "X_" + t, T, evidenceOf(observations.subList(0, t)))));
		}
		// (b) the Viterbi update of the authors' answer gives the most likely sequence
		int steps = observations.size();
		double[] m = { 0.5, 0.5 };
		List<boolean[]> back = new ArrayList<>();
		for (Map<String, Boolean> obs : observations) {
			boolean[] best = new boolean[2];
			double[] next = new double[2];
			for (int i = 0; i < 2; i++) {
				boolean x = TF[i];
				double bt = bern(ps[row(T, x)], obs.get("S")) * bern(px[row(T)], x) * m[0];
				double bf = bern(ps[row(F, x)], obs.get("S")) * bern(px[row(F)], x) * m[1];
				best[i] = bt >= bf;
				boolean y = best[i];
				next[i] = bern(ps[row(y, x)], obs.get("S")) * bern(pg[row(x)], obs.get("G")) * bern(px[row(y)], x)
						* m[row(y)];
			}
			m = next;
			back.add(best);
		}
		List<Boolean> path = new ArrayList<>();
		path.add(m[0] >= m[1]);
		for (int k = back.size() - 1; k >= 1; k--)
			path.add(0, back.get(k)[row(path.get(0))]);
		BayesianNetwork net = unroll(dbn, steps);
		Map<String, Boolean> e = evidenceOf(observations);
		double bestP = -1;
		List<Boolean> brute = null;
		for (int code = 0; code < 1 << (steps + 1); code++) {
			Map<String, Boolean> w = new LinkedHashMap<>(e);
			List<Boolean> xs = new ArrayList<>();
			for (int t = 0; t <= steps; t++) {
				boolean x = (code >> (steps - t) & 1) == 0;
				w.put("X_" + t, x);
				xs.add(x);
			}
			double p = world(net, w);
			if (p > bestP) {
				bestP = p;
				brute = xs;
			}
		}
		Assert.assertEquals(brute.subList(1, brute.size()), path);
	}

	/** The net of the figure over slices 1..steps, with two policies and two states. */
	private static Object[] policyNet(int steps, Random rng) {
		Net net = new Net().add("Pi", "", 0.2 + 0.6 * rng.nextDouble()).add("S_1", "", 0.2 + 0.6 * rng.nextDouble());
		double[] pa = booleanCpt(rng, 2), ps = booleanCpt(rng, 2);
		for (int t = 1; t <= steps; t++) {
			if (t > 1)
				net.add("S_" + t, "S_" + (t - 1) + " A_" + (t - 1), ps);
			net.add("A_" + t, "Pi S_" + t, pa);
		}
		return new Object[] { net, pa, ps };
	}

	private static int slice(String v) {
		return v.contains("_") ? Integer.parseInt(v.split("_")[1]) : 0;
	}

	/** n draws with replacement, each with probability proportional to its weight. */
	private static List<boolean[]> choices(Random rng, List<boolean[]> population, double[] weights, int n) {
		double[] cumulative = new double[weights.length];
		double total = 0;
		for (int i = 0; i < weights.length; i++)
			cumulative[i] = total += weights[i];
		List<boolean[]> result = new ArrayList<>();
		for (int k = 0; k < n; k++) {
			int i = Arrays.binarySearch(cumulative, rng.nextDouble() * total);
			result.add(population.get(i < 0 ? -i - 1 : i));
		}
		return result;
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_12
	@Test
	public void testCh4e14Ex12() {
		// 4e/14/PFDP
		Random rng = new Random(12);
		Object[] built = policyNet(5, rng);
		Net net = (Net) built[0];
		double[] pa = (double[]) built[1], ps = (double[]) built[2];
		// (a) the three sets of the authors' answer make S_4 independent of S_2, S_3 alone not
		List<String> actions = Arrays.asList("A_1", "A_2", "A_3");
		List<List<String>> sets = new ArrayList<>();
		List<String> s1 = new ArrayList<>(Arrays.asList("S_3"));
		s1.addAll(actions);
		sets.add(s1);
		sets.add(Arrays.asList("Pi", "S_3"));
		List<String> s3 = new ArrayList<>(Arrays.asList("Pi", "S_3"));
		s3.addAll(actions);
		sets.add(s3);
		for (List<String> given : sets)
			Assert.assertTrue(net.dSeparated("S_4", "S_2", given));
		Assert.assertFalse(net.dSeparated("S_4", "S_2", Arrays.asList("S_3")));
		boolean[] a = { T, F, F, T, T };
		// (b) the recursion of the authors' answer
		double[][] message = exact(net, a, 1);
		for (int t = 2; t <= 5; t++) {
			double[][] update = new double[2][2];
			double sum = 0;
			for (int i = 0; i < 2; i++)
				for (int j = 0; j < 2; j++) {
					for (int y = 0; y < 2; y++)
						update[i][j] += message[i][y] * bern(pa[row(TF[i], TF[j])], a[t - 1])
								* bern(ps[row(TF[y], a[t - 2])], TF[j]);
					sum += update[i][j];
				}
			double[][] target = exact(net, a, t);
			for (int i = 0; i < 2; i++)
				for (int j = 0; j < 2; j++) {
					message[i][j] = update[i][j] / sum;
					Assert.assertTrue(close(message[i][j], target[i][j]));
				}
		}
		// (c) the adapted particle filter of the authors' answer comes close to it
		Random sampler = new Random(120);
		double priorPi = net.cpt.get("Pi")[0], priorS = net.cpt.get("S_1")[0];
		int N = 20000;
		List<boolean[]> particles = new ArrayList<>();
		for (int k = 0; k < N; k++)
			particles.add(new boolean[] { sampler.nextDouble() < priorPi, sampler.nextDouble() < priorS });
		double[] weights = new double[N];
		for (int k = 0; k < N; k++)
			weights[k] = bern(pa[row(particles.get(k)[0], particles.get(k)[1])], a[0]);
		particles = choices(sampler, particles, weights, N);
		for (int t = 2; t <= 5; t++) {
			List<boolean[]> moved = new ArrayList<>();
			for (boolean[] p : particles)
				moved.add(new boolean[] { p[0], sampler.nextDouble() < ps[row(p[1], a[t - 2])] });
			for (int k = 0; k < N; k++)
				weights[k] = bern(pa[row(moved.get(k)[0], moved.get(k)[1])], a[t - 1]);
			particles = choices(sampler, moved, weights, N);
		}
		int pi = 0;
		for (boolean[] p : particles)
			if (p[0])
				pi++;
		Assert.assertEquals(message[0][0] + message[0][1], pi / (double) N, 0.02);
	}

	/** P(Pi, S_t | a_1:t) by enumeration, indexed [Pi][S_t] with true first. */
	private static double[][] exact(Net net, boolean[] a, int t) {
		Net sub = new Net();
		for (String v : net.variables)
			if (slice(v) <= t)
				sub.add(v, net.parents.get(v), net.cpt.get(v));
		Map<String, Boolean> e = new LinkedHashMap<>();
		for (int i = 1; i <= t; i++)
			e.put("A_" + i, a[i - 1]);
		double[][] result = new double[2][2];
		for (int i = 0; i < 2; i++)
			for (int j = 0; j < 2; j++)
				result[i][j] = bern(sub.enumeration("Pi", union(e, event("S_" + t, TF[j]))), TF[i])
						* bern(sub.enumeration("S_" + t, e), TF[j]);
		return result;
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_13
	@Test
	public void testCh4e14Ex13() {
		// 4e/14/BATT
		// a linear-Gaussian version of the battery: the state is (Battery, 1), the battery
		// drains at the rate r, and the meter reads it with standard deviation 0.1
		double r = 0.01, drift = 0.005, noise = 0.1;
		KalmanFilter kf = new KalmanFilter(new Matrix(new double[][] { { 1, -r }, { 0, 1 } }),
				new Matrix(new double[][] { { 1, 0 } }),
				new Matrix(new double[][] { { drift * drift, 0 }, { 0, 0 } }),
				new Matrix(new double[][] { { noise * noise } }));
		Random rng = new Random(13);
		double level = 1;
		List<Double> levels = new ArrayList<>();
		List<double[]> readings = new ArrayList<>();
		for (int i = 0; i < 60; i++) {
			level = Math.max(level - r + drift * rng.nextGaussian(), 0);
			levels.add(level);
			readings.add(new double[] { level + noise * rng.nextGaussian() });
		}
		List<KalmanFilter.Estimate> estimates = kf.filter(new KalmanFilter.Estimate(column(0.9, 1),
				new Matrix(new double[][] { { 0.05, 0 }, { 0, 0 } })), readings);
		// the filter tracks the level better than the meter alone, and its variance shrinks
		// (its error is below half of the meter's on most seeds of the generator, not all)
		double filterError = 0, meterError = 0;
		for (int i = 10; i < 60; i++) {
			filterError += Math.abs(estimates.get(i).getMean().get(0, 0) - levels.get(i));
			meterError += Math.abs(readings.get(i)[0] - levels.get(i));
		}
		Assert.assertTrue(filterError < meterError);
		Assert.assertTrue(estimates.get(59).getCovariance().get(0, 0) < estimates.get(0).getCovariance().get(0, 0));
	}

	// 4e14-Probabilistic-Reasoning-over-Time/ex_16
	@Test
	public void testCh4e14Ex16() {
		// 4e/14/DRGT
		// the CPTs read from the state diagrams; P(+r_t | d_t, r_t-1)
		DynamicBayesNet dbn = dbn(new Object[][] { spec("D", "", 0.5), spec("R", "", 0.5) },
				new Object[][] { spec("D", "D_prev", 0.9, 0.1), spec("R", "D R_prev", 0.2, 0.1, 0.4, 0.2) },
				new Object[][] {});
		boolean[] rains = { T, F, F, T };
		int t = rains.length;
		Map<String, Boolean> e = evidenceOf("R", rains);
		// the two prediction steps, from the filtered drought, agree with enumeration
		double pd = enumeration(unroll(dbn, t), "D_" + t, T, e);
		BayesianNetwork net = unroll(dbn, t + 1);
		double[] pNext = new double[2];
		for (int i = 0; i < 2; i++)
			pNext[i] = enumeration(net, "D_" + (t + 1), TF[i], event("D_" + t, T)) * pd
					+ enumeration(net, "D_" + (t + 1), TF[i], event("D_" + t, F)) * (1 - pd);
		Assert.assertTrue(close(pNext[0], enumeration(net, "D_" + (t + 1), T, e)));
		double rNext = 0;
		for (int i = 0; i < 2; i++)
			rNext += pNext[i] * enumeration(net, "R_" + (t + 1), T, event("D_" + (t + 1), TF[i], "R_" + t, rains[t - 1]));
		Assert.assertTrue(close(rNext, enumeration(net, "R_" + (t + 1), T, e)));
		Assert.assertTrue(close(rNext, elimination(net, "R_" + (t + 1), e)));
	}
}

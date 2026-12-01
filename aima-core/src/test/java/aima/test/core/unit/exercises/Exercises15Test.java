package aima.test.core.unit.exercises;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesInference;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.DynamicBayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.DBNUnrolling;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.DynamicBayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.example.HMMExampleFactory;
import aima.core.probability.hmm.HiddenMarkovModel;
import aima.core.probability.hmm.exact.HMMForwardBackward;
import aima.core.probability.hmm.impl.HMM;
import aima.core.probability.kalman.KalmanFilter;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import aima.core.util.math.Matrix;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Random;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.example.DynamicBayesNetExampleFactory;
import aima.core.probability.hmm.exact.Viterbi;
import aima.core.probability.util.ProbabilityTable;
import aima.core.probability.example.MazeHMMFactory;
import aima.core.util.datastructure.Pair;

/**
 * Tests for the exercises of chapter 15 (Probabilistic Reasoning over Time).
 */
public class Exercises15Test {

	private static final double DELTA = 1e-9;

	// 15-Probabilistic-Reasoning-Over-Time/ex_2
	@Test
	public void testCh15Ex02() {
		HiddenMarkovModel hmm = HMMExampleFactory.getUmbrellaWorldModel();
		HMMForwardBackward fb = new HMMForwardBackward(hmm);
		Matrix umbrella = hmm.getSensorModel().get(Boolean.TRUE);
		Matrix f = hmm.getPrior();
		double previous = f.get(0, 0);
		for (int t = 0; t < 30; t++) {
			f = fb.forward(f, umbrella);
			Assert.assertTrue(f.get(0, 0) >= previous - DELTA);
			previous = f.get(0, 0);
		}
		// the limit is a fixed point of the one-step map
		Assert.assertEquals(previous, fb.forward(f, umbrella).get(0, 0), 1e-12);
		// and it solves p = 0.9 (0.7p + 0.3(1-p)) / (0.9 (0.7p + 0.3(1-p)) + 0.2 (0.3p + 0.7(1-p)))
		double p = previous, prior = 0.7 * p + 0.3 * (1 - p);
		Assert.assertEquals(p, 0.9 * prior / (0.9 * prior + 0.2 * (1 - prior)), 1e-12);
		// prediction from two umbrella days tends to the stationary 0.5
		Matrix g = fb.forward(fb.forward(hmm.getPrior(), umbrella), umbrella);
		for (int k = 0; k < 60; k++)
			g = hmm.getTransitionModel().transpose().times(g);
		Assert.assertEquals(0.5, g.get(0, 0), 1e-9);
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_14
	@Test
	public void testCh15Ex14() {
		double[][] noises = { { 1, 1 }, { 0.5, 2 }, { 4, 0.1 }, { 0.01, 3 } };
		for (double[] n : noises) {
			double sx = n[0], sz = n[1];
			KalmanFilter kf = new KalmanFilter(new Matrix(new double[][] { { 1 } }), new Matrix(new double[][] { { 1 } }),
					new Matrix(new double[][] { { sx } }), new Matrix(new double[][] { { sz } }));
			KalmanFilter.Estimate e = new KalmanFilter.Estimate(KalmanFilter.columnVector(0),
					new Matrix(new double[][] { { 10 } }));
			for (int t = 0; t < 200; t++)
				e = kf.filter(e, KalmanFilter.columnVector(t % 3));
			// the positive root of s^2 + sx s - sx sz = 0
			double root = (-sx + Math.sqrt(sx * sx + 4 * sx * sz)) / 2;
			Assert.assertEquals(root, e.getCovariance().get(0, 0), 1e-9);
		}
	}

	private static final RandVar ES0 = new RandVar("EnoughSleep_t-1", new BooleanDomain());
	private static final RandVar ES1 = new RandVar("EnoughSleep_t", new BooleanDomain());
	private static final RandVar RED = new RandVar("RedEyes_t", new BooleanDomain());
	private static final RandVar SLEEP = new RandVar("SleepInClass_t", new BooleanDomain());

	/** The DBN of the sleep exercise. */
	private static DynamicBayesianNetwork sleepDbn() {
		BayesNet prior = new BayesNet(new FullCPTNode(ES0, new double[] { 0.7, 0.3 }));
		FiniteNode es0 = new FullCPTNode(ES0, new double[] { 0.7, 0.3 });
		FiniteNode es1 = new FullCPTNode(ES1, new double[] { 0.8, 0.2, 0.3, 0.7 }, es0);
		new FullCPTNode(RED, new double[] { 0.2, 0.8, 0.7, 0.3 }, es1);
		new FullCPTNode(SLEEP, new double[] { 0.1, 0.9, 0.3, 0.7 }, es1);
		Map<RandomVariable, RandomVariable> x0x1 = new HashMap<>();
		x0x1.put(ES0, ES1);
		Set<RandomVariable> e1 = new HashSet<>(Arrays.asList(RED, SLEEP));
		return new DynamicBayesNet(prior, x0x1, e1, es0);
	}

	private static List<List<AssignmentProposition>> evidence(boolean[][] obs) {
		List<List<AssignmentProposition>> result = new ArrayList<>();
		for (boolean[] o : obs)
			result.add(Arrays.asList(new AssignmentProposition(RED, o[0]), new AssignmentProposition(SLEEP, o[1])));
		return result;
	}

	/** One-step filtering for the sleep model by hand. */
	private static double filterStep(double p, boolean red, boolean sleep) {
		double prior = 0.8 * p + 0.3 * (1 - p);
		double yes = prior * (red ? 0.2 : 0.8) * (sleep ? 0.1 : 0.9);
		double no = (1 - prior) * (red ? 0.7 : 0.3) * (sleep ? 0.3 : 0.7);
		return yes / (yes + no);
	}

	private static final boolean[][] THREE_SLICES = { { false, false }, { true, false }, { true, true } };

	// 15-Probabilistic-Reasoning-Over-Time/ex_17
	@Test
	public void testCh15Ex17() {
		DBNUnrolling unrolling = new DBNUnrolling(sleepDbn());
		double p = 0.7;
		for (int t = 1; t <= 3; t++) {
			List<List<AssignmentProposition>> e = evidence(Arrays.copyOf(THREE_SLICES, t));
			double enumeration = unrolling.filter(e, ES1, new EnumerationAsk()).getValues()[0];
			double elimination = unrolling.filter(e, ES1, new EliminationAsk()).getValues()[0];
			Assert.assertEquals(enumeration, elimination, DELTA);
			p = filterStep(p, THREE_SLICES[t - 1][0], THREE_SLICES[t - 1][1]);
			Assert.assertEquals(p, enumeration, DELTA);
		}
		// smoothing: earlier slices of the network unrolled for three steps
		List<List<AssignmentProposition>> e = evidence(THREE_SLICES);
		BayesianNetwork net = unrolling.unroll(3);
		List<AssignmentProposition> all = new ArrayList<>();
		for (int t = 1; t <= 3; t++)
			for (AssignmentProposition ap : e.get(t - 1))
				all.add(new AssignmentProposition(unrolling.variableAt(ap.getTermVariable(), t), ap.getValue()));
		AssignmentProposition[] ev = all.toArray(new AssignmentProposition[0]);
		for (BayesInference inference : Arrays.<BayesInference>asList(new EnumerationAsk(), new EliminationAsk())) {
			// the last slice of the unrolled network is the filtered value
			Assert.assertEquals(p, inference.ask(new RandomVariable[] { unrolling.variableAt(ES1, 3) }, ev, net)
					.getValues()[0], DELTA);
			for (int k = 1; k <= 2; k++) {
				CategoricalDistribution smoothed = inference
						.ask(new RandomVariable[] { unrolling.variableAt(ES1, k) }, ev, net);
				Assert.assertEquals(1.0, smoothed.getSum(), DELTA);
			}
		}
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_18
	@Test
	public void testCh15Ex18() {
		// with red eyes and sleeping in class every day, filtering converges
		double p = 0.7, previous = -1;
		for (int t = 0; t < 100; t++) {
			previous = p;
			p = filterStep(p, true, true);
		}
		Assert.assertEquals(previous, p, 1e-12);
		// the DBN gives the same values on a prefix of the sequence
		DBNUnrolling unrolling = new DBNUnrolling(sleepDbn());
		boolean[][] obs = new boolean[6][];
		for (int t = 0; t < 6; t++)
			obs[t] = new boolean[] { true, true };
		double q = 0.7;
		for (int t = 0; t < 6; t++)
			q = filterStep(q, true, true);
		Assert.assertEquals(q, unrolling.filter(evidence(obs), ES1, new EliminationAsk()).getValues()[0], DELTA);
		// the limit solves the fixed-point equation p = f(p), found by bisection on [0, 1]
		double lo = 0, hi = 1;
		for (int i = 0; i < 200; i++) {
			double mid = (lo + hi) / 2;
			if (filterStep(mid, true, true) > mid)
				lo = mid;
			else
				hi = mid;
		}
		Assert.assertEquals(lo, p, 1e-9);
	}

	// ---- partial exercises ----

	private static void hmmWithFourSymbols() {
		RandVar state = new RandVar("EnoughSleep", new BooleanDomain());
		Map<Object, Matrix> sensor = new HashMap<>();
		for (boolean red : new boolean[] { true, false })
			for (boolean sleep : new boolean[] { true, false }) {
				double yes = (red ? 0.2 : 0.8) * (sleep ? 0.1 : 0.9);
				double no = (red ? 0.7 : 0.3) * (sleep ? 0.3 : 0.7);
				sensor.put((red ? "r" : "-") + (sleep ? "s" : "-"), new Matrix(new double[][] { { yes, 0 }, { 0, no } }));
			}
		// the HMM prior is the distribution at time 0, the DBN's EnoughSleep_t-1
		HMM hmm = new HMM(state, new Matrix(new double[][] { { 0.8, 0.2 }, { 0.3, 0.7 } }), sensor,
				new Matrix(new double[] { 0.7, 0.3 }, 2));
		HMMForwardBackward fb = new HMMForwardBackward(hmm);
		DBNUnrolling unrolling = new DBNUnrolling(sleepDbn());
		Matrix f = hmm.getPrior();
		for (int t = 1; t <= 3; t++) {
			boolean[] o = THREE_SLICES[t - 1];
			f = fb.forward(f, sensor.get((o[0] ? "r" : "-") + (o[1] ? "s" : "-")));
			double dbn = unrolling.filter(evidence(Arrays.copyOf(THREE_SLICES, t)), ES1, new EnumerationAsk())
					.getValues()[0];
			Assert.assertEquals(dbn, f.get(0, 0), DELTA);
		}
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_15
	@Test
	public void testCh15Ex15() {
		hmmWithFourSymbols();
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_16
	@Test
	public void testCh15Ex16() {
		hmmWithFourSymbols();
	}

	// ---- parity with the other ports ----

	/** One forward step on arrays: B[., o] * (f A), normalized when asked. */
	private static double[] forwardStep(double[][] a, double[][] b, double[] f, int o, boolean normalize) {
		int n = f.length;
		double[] g = new double[n];
		double s = 0;
		for (int j = 0; j < n; j++) {
			for (int i = 0; i < n; i++)
				g[j] += f[i] * a[i][j];
			g[j] *= b[j][o];
			s += g[j];
		}
		if (normalize && s > 0)
			for (int j = 0; j < n; j++)
				g[j] /= s;
		return g;
	}

	private static double[] backwardStep(double[][] a, double[][] b, double[] m, int o) {
		int n = m.length;
		double[] g = new double[n];
		for (int i = 0; i < n; i++)
			for (int j = 0; j < n; j++)
				g[i] += a[i][j] * b[j][o] * m[j];
		return g;
	}

	private static double[] normalized(double[] x) {
		double s = Arrays.stream(x).sum();
		return Arrays.stream(x).map(v -> v / s).toArray();
	}

	private static double[] times(double[] x, double[] y) {
		double[] z = new double[x.length];
		for (int i = 0; i < x.length; i++)
			z[i] = x[i] * y[i];
		return z;
	}

	private static List<double[]> filtering(double[][] a, double[][] b, double[] prior, int[] obs) {
		List<double[]> out = new ArrayList<>();
		double[] f = prior;
		for (int o : obs) {
			f = forwardStep(a, b, f, o, true);
			out.add(f);
		}
		return out;
	}

	private static List<double[]> smoothing(double[][] a, double[][] b, double[] prior, int[] obs) {
		List<double[]> forward = filtering(a, b, prior, obs);
		double[] m = new double[prior.length];
		Arrays.fill(m, 1);
		double[][] out = new double[obs.length][];
		for (int k = obs.length - 1; k >= 0; k--) {
			out[k] = normalized(times(forward.get(k), m));
			m = backwardStep(a, b, m, obs[k]);
		}
		return Arrays.asList(out);
	}

	/** The smoother that splits the range in halves, with the forward message at its start and the backward one at its end. */
	private static List<double[]> divideSmooth(double[][] a, double[][] b, int[] obs, int lo, int hi, double[] f, double[] m) {
		if (hi - lo == 1)
			return new ArrayList<>(Arrays.asList(normalized(times(forwardStep(a, b, f, obs[lo], true), m))));
		int mid = (lo + hi) / 2;
		double[] fm = f;
		for (int k = lo; k < mid; k++)
			fm = forwardStep(a, b, fm, obs[k], true);
		double[] bm = m;
		for (int k = hi - 1; k >= mid; k--)
			bm = backwardStep(a, b, bm, obs[k]);
		List<double[]> out = divideSmooth(a, b, obs, lo, mid, f, bm);
		out.addAll(divideSmooth(a, b, obs, mid, hi, fm, m));
		return out;
	}

	private static double pathProbability(double[][] a, double[][] b, double[] prior, int[] obs, int[] path) {
		double p = 0;
		for (int i = 0; i < prior.length; i++)
			p += prior[i] * a[i][path[0]];
		p *= b[path[0]][obs[0]];
		for (int k = 1; k < path.length; k++)
			p *= a[path[k - 1]][path[k]] * b[path[k]][obs[k]];
		return p;
	}

	// the umbrella world as arrays: observation 0 no umbrella, 1 umbrella
	private static final double[][] UMBRELLA_A = { { 0.7, 0.3 }, { 0.3, 0.7 } }, UMBRELLA_B = { { 0.1, 0.9 }, { 0.8, 0.2 } };

	// 15-Probabilistic-Reasoning-Over-Time/ex_3
	@Test
	public void testCh15Ex03() {
		Random r = new Random(3);
		double[][][] models = { UMBRELLA_A, UMBRELLA_B, { { 0.9, 0.1 }, { 0.4, 0.6 } }, { { 0.2, 0.8 }, { 0.7, 0.3 } } };
		double[][] priors = { { 0.5, 0.5 }, { 0.3, 0.7 } };
		HMMForwardBackward library = new HMMForwardBackward(HMMExampleFactory.getUmbrellaWorldModel());
		for (int h = 0; h < 2; h++)
			for (int t = 0; t < 10; t++) {
				int[] obs = new int[1 + r.nextInt(9)];
				for (int k = 0; k < obs.length; k++)
					obs[k] = r.nextBoolean() ? 1 : 0;
				double[] ones = { 1, 1 };
				List<double[]> divided = divideSmooth(models[2 * h], models[2 * h + 1], obs, 0, obs.length, priors[h], ones);
				List<double[]> reference = smoothing(models[2 * h], models[2 * h + 1], priors[h], obs);
				for (int k = 0; k < obs.length; k++)
					Assert.assertArrayEquals(reference.get(k), divided.get(k), 1e-12);
				if (h == 0) {
					// and the forward-backward of the library on the umbrella world
					List<List<AssignmentProposition>> ev = new ArrayList<>();
					for (int o : obs)
						ev.add(Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, o == 1)));
					List<CategoricalDistribution> smoothed = library.forwardBackward(ev,
							new ProbabilityTable(new double[] { 0.5, 0.5 }, ExampleRV.RAIN_t_RV));
					for (int k = 0; k < obs.length; k++)
						Assert.assertEquals(divided.get(k)[0], smoothed.get(k).getValues()[0], 1e-9);
				}
			}
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_4
	@Test
	public void testCh15Ex04() {
		// states S, A, B, C, D: from S to A (0.4), which stays, or to B (0.6), which splits evenly between C and D;
		// the sensor tells nothing
		double[][] a = { { 0, 0.4, 0.6, 0, 0 }, { 0, 1, 0, 0, 0 }, { 0, 0, 0, 0.5, 0.5 }, { 0, 0, 0, 1, 0 }, { 0, 0, 0, 0, 1 } };
		double[][] b = { { 1 }, { 1 }, { 1 }, { 1 }, { 1 } };
		double[] prior = { 1, 0, 0, 0, 0 };
		int[] obs = { 0, 0 };
		int[] flawed = new int[2];
		List<double[]> smoothed = smoothing(a, b, prior, obs);
		for (int k = 0; k < 2; k++)
			for (int i = 0; i < 5; i++)
				if (smoothed.get(k)[i] > smoothed.get(k)[flawed[k]])
					flawed[k] = i;
		Assert.assertArrayEquals(new int[] { 2, 1 }, flawed); // B then A
		Assert.assertEquals(0.0, pathProbability(a, b, prior, obs, flawed), 0.0);
		// the Viterbi of the library finds the possible sequence A, A
		RandVar state = new RandVar("State", new ArbitraryTokenDomain("S", "A", "B", "C", "D"));
		RandVar seen = new RandVar("Seen", new ArbitraryTokenDomain("y"));
		java.util.Map<Object, Matrix> sensor = new java.util.HashMap<>();
		sensor.put("y", Matrix.identity(5, 5));
		HMM hmm = new HMM(state, new Matrix(a), sensor, new Matrix(prior, 5));
		List<List<AssignmentProposition>> ev = Arrays.asList(Collections.singletonList(new AssignmentProposition(seen, "y")),
				Collections.singletonList(new AssignmentProposition(seen, "y")));
		Assert.assertEquals(Arrays.<Object>asList("A", "A"), new Viterbi(hmm).mostLikelySequence(ev));
		Assert.assertEquals(0.4, pathProbability(a, b, prior, obs, new int[] { 1, 1 }), 1e-12);
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_5
	@Test
	public void testCh15Ex05() {
		DBNUnrolling unrolling = new DBNUnrolling(DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork());
		for (boolean[] evidence : new boolean[][] { { true }, { true, true, false }, { false, true, false, true } }) {
			double[] f = { 0.5, 0.5 };
			for (boolean e : evidence)
				f = forwardStep(UMBRELLA_A, UMBRELLA_B, f, e ? 1 : 0, false);
			double likelihood = f[0] + f[1];
			// P(e_1:t) = prod_k P(e_k | e_1:k-1), each by enumeration over the unrolled network
			BayesianNetwork net = unrolling.unroll(evidence.length);
			double chain = 1;
			List<AssignmentProposition> seen = new ArrayList<>();
			for (int k = 1; k <= evidence.length; k++) {
				RandomVariable u = unrolling.variableAt(ExampleRV.UMBREALLA_t_RV, k);
				double[] p = new EnumerationAsk().ask(new RandomVariable[] { u }, seen.toArray(new AssignmentProposition[0]), net)
						.getValues();
				chain *= evidence[k - 1] ? p[0] : p[1];
				seen.add(new AssignmentProposition(u, evidence[k - 1]));
			}
			Assert.assertEquals(likelihood, chain, 1e-12);
		}
	}

	private static final String[] MAZE = { "#######", "#.....#", "#.#.#.#", "#.....#", "#######" };

	/** The maze HMM: moves to a random free neighbour; the sensor reports the four wall bits, each wrong with epsilon. */
	private static double[][][] mazeHmm(double epsilon, List<int[]> cells, int[] trueSymbol) {
		int[][] moves = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };
		for (int r = 0; r < MAZE.length; r++)
			for (int c = 0; c < MAZE[r].length(); c++)
				if (MAZE[r].charAt(c) == '.')
					cells.add(new int[] { r, c });
		int n = cells.size();
		double[][] a = new double[n][n], b = new double[n][16];
		for (int i = 0; i < n; i++) {
			int[] cell = cells.get(i);
			List<Integer> nb = new ArrayList<>();
			int walls = 0;
			for (int d = 0; d < 4; d++) {
				int r = cell[0] + moves[d][0], c = cell[1] + moves[d][1];
				if (MAZE[r].charAt(c) == '.') {
					for (int j = 0; j < n; j++)
						if (cells.get(j)[0] == r && cells.get(j)[1] == c)
							nb.add(j);
				} else
					walls |= 1 << d;
			}
			for (int j : nb)
				a[i][j] = 1.0 / nb.size();
			trueSymbol[i] = walls;
			for (int s = 0; s < 16; s++) {
				int wrong = Integer.bitCount(s ^ walls);
				b[i][s] = Math.pow(epsilon, wrong) * Math.pow(1 - epsilon, 4 - wrong);
			}
		}
		return new double[][][] { a, b };
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_6
	@Test
	public void testCh15Ex06() {
		List<int[]> cells = new ArrayList<>();
		int[] symbol = new int[20];
		double[][][] exactModel = mazeHmm(0, cells, symbol);
		int n = cells.size();
		int[][] path = { { 1, 1 }, { 1, 2 }, { 1, 3 }, { 2, 3 } };
		int[] obs = new int[path.length];
		for (int k = 0; k < path.length; k++)
			for (int i = 0; i < n; i++)
				if (cells.get(i)[0] == path[k][0] && cells.get(i)[1] == path[k][1])
					obs[k] = symbol[i];
		double[] prior = new double[n];
		Arrays.fill(prior, 1.0 / n);
		List<double[]> exact = filtering(exactModel[0], exactModel[1], prior, obs);
		double[] last = exact.get(exact.size() - 1);
		// perfect sensing singles out one location
		Assert.assertEquals(1, Arrays.stream(last).filter(p -> p > 0).count());
		for (double epsilon : new double[] { 0.01, 0.001 }) {
			double[][][] noisy = mazeHmm(epsilon, new ArrayList<>(), new int[20]);
			double[] f = filtering(noisy[0], noisy[1], prior, obs).get(obs.length - 1);
			Assert.assertEquals(argmax(last), argmax(f));
		}
	}

	private static int argmax(double[] x) {
		int best = 0;
		for (int i = 1; i < x.length; i++)
			if (x[i] > x[best])
				best = i;
		return best;
	}

	/**
	 * Tracking on an n x m grid: states (x, y, heading), the heading kept with probability keep, otherwise (or at a
	 * wall) a new one at random; the sensor reports the true cell w.p. 0.1, each of the 8 around it w.p. 0.05, each of
	 * the 16 around those w.p. 0.025, and nothing otherwise. The mean distance of the filtered mode from the truth.
	 */
	private static double[] track(int n, int m, double keep, int steps, long seed) {
		int[][] headings = { { 0, 1 }, { 1, 0 }, { 0, -1 }, { -1, 0 } };
		int states = n * m * 4, cells = n * m;
		double[][] a = new double[states][states], b = new double[states][cells + 1];
		for (int x = 0; x < n; x++)
			for (int y = 0; y < m; y++)
				for (int h = 0; h < 4; h++) {
					int s = (x * m + y) * 4 + h;
					List<Integer> options = new ArrayList<>();
					for (int d = 0; d < 4; d++) {
						int xx = x + headings[d][0], yy = y + headings[d][1];
						if (xx >= 0 && xx < n && yy >= 0 && yy < m)
							options.add(d);
					}
					boolean straight = options.contains(h);
					for (int d : options) {
						double w = straight ? (1 - keep) / options.size() + (d == h ? keep : 0) : 1.0 / options.size();
						int xx = x + headings[d][0], yy = y + headings[d][1];
						a[s][(xx * m + yy) * 4 + d] += w;
					}
					double rest = 1;
					for (int k = 0; k < cells; k++) {
						int ring = Math.max(Math.abs(k / m - x), Math.abs(k % m - y));
						b[s][k] = ring == 0 ? 0.1 : ring == 1 ? 0.05 : ring == 2 ? 0.025 : 0;
						rest -= b[s][k];
					}
					b[s][cells] = rest;
				}
		Random r = new Random(seed);
		int state = r.nextInt(states);
		int[] obs = new int[steps];
		int[][] truth = new int[steps][];
		for (int t = 0; t < steps; t++) {
			state = sample(a[state], r);
			truth[t] = new int[] { state / 4 / m, state / 4 % m };
			obs[t] = sample(b[state], r);
		}
		double[] prior = new double[states];
		Arrays.fill(prior, 1.0 / states);
		List<double[]> filtered = filtering(a, b, prior, obs);
		double error = 0, blind = 0;
		for (int t = 5; t < steps; t++) {
			// a guess that ignores the sensor: the middle of the grid
			blind += Math.abs((n - 1) / 2 - truth[t][0]) + Math.abs((m - 1) / 2 - truth[t][1]);
			double[] location = new double[cells];
			for (int s = 0; s < states; s++)
				location[s / 4] += filtered.get(t)[s];
			int mode = argmax(location);
			error += Math.abs(mode / m - truth[t][0]) + Math.abs(mode % m - truth[t][1]);
		}
		return new double[] { error / (steps - 5), blind / (steps - 5) };
	}

	/** Over five seeded runs, the filtered mode stays within two squares and well under the blind guess. */
	private static void assertTracks(double keep, long seed) {
		double error = 0, blind = 0;
		for (long s = seed; s < seed + 5; s++) {
			double[] e = track(6, 6, keep, 60, s);
			error += e[0] / 5;
			blind += e[1] / 5;
		}
		Assert.assertTrue(error + " " + blind, error <= 2 && error < 0.7 * blind);
	}

	private static int sample(double[] p, Random r) {
		double u = r.nextDouble(), c = 0;
		for (int i = 0; i < p.length; i++) {
			c += p[i];
			if (u < c)
				return i;
		}
		return p.length - 1;
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_10
	@Test
	public void testCh15Ex10() {
		assertTracks(0.8, 10);
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_11
	@Test
	public void testCh15Ex11() {
		assertTracks(0.7, 11);
	}

	/** A factor over boolean variables (indices of Rain_k), as a table indexed by the bits of their values. */
	private static class Factor {
		final List<Integer> vars;
		final double[] table;

		Factor(List<Integer> vars, java.util.function.ToDoubleFunction<boolean[]> f) {
			this.vars = vars;
			table = new double[1 << vars.size()];
			for (int i = 0; i < table.length; i++)
				table[i] = f.applyAsDouble(bits(i, vars.size()));
		}

		double value(java.util.Map<Integer, Boolean> world) {
			int i = 0;
			for (int k = 0; k < vars.size(); k++)
				i |= world.get(vars.get(k)) ? 1 << k : 0;
			return table[i];
		}
	}

	private static boolean[] bits(int i, int n) {
		boolean[] b = new boolean[n];
		for (int k = 0; k < n; k++)
			b[k] = (i >> k & 1) == 1;
		return b;
	}

	/** Sums out the variable: the product of the factors that mention it, and the size of that product. */
	private static List<Factor> sumOut(int v, List<Factor> factors, int[] largest) {
		List<Factor> touching = new ArrayList<>(), rest = new ArrayList<>();
		for (Factor f : factors)
			(f.vars.contains(v) ? touching : rest).add(f);
		java.util.TreeSet<Integer> joined = new java.util.TreeSet<>();
		touching.forEach(f -> joined.addAll(f.vars));
		largest[0] = Math.max(largest[0], joined.size());
		joined.remove(v);
		List<Integer> vars = new ArrayList<>(joined);
		rest.add(new Factor(vars, b -> {
			java.util.Map<Integer, Boolean> world = new java.util.HashMap<>();
			for (int k = 0; k < vars.size(); k++)
				world.put(vars.get(k), b[k]);
			double s = 0;
			for (boolean value : new boolean[] { true, false }) {
				world.put(v, value);
				double prod = 1;
				for (Factor f : touching)
					prod *= f.value(world);
				s += prod;
			}
			return s;
		}));
		return rest;
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_20
	@Test
	public void testCh15Ex20() {
		DBNUnrolling unrolling = new DBNUnrolling(DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork());
		int[] sizes = new int[2];
		for (int t = 3; t <= 6; t++) {
			// P(Rain_0), P(Rain_k | Rain_k-1) and P(umbrella_k | Rain_k), with variable k for Rain_k
			List<Factor> factors = new ArrayList<>(Arrays.asList(new Factor(Arrays.asList(0), b -> 0.5)));
			for (int k = 1; k <= t; k++) {
				factors.add(new Factor(Arrays.asList(k - 1, k), b -> b[0] == b[1] ? 0.7 : 0.3));
				factors.add(new Factor(Arrays.asList(k), b -> b[0] ? 0.9 : 0.2));
			}
			List<AssignmentProposition> umbrellas = Collections.singletonList(
					new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, true));
			List<List<AssignmentProposition>> ev = new ArrayList<>(Collections.nCopies(t, umbrellas));
			double library = unrolling.filter(ev, ExampleRV.RAIN_t_RV, new EliminationAsk()).getValues()[0];
			for (int order = 0; order < 2; order++) {
				int[] largest = { 0 };
				List<Factor> fs = factors;
				for (int i = 0; i < t; i++)
					fs = sumOut(order == 0 ? i : t - 1 - i, fs, largest);
				java.util.Map<Integer, Boolean> world = new java.util.HashMap<>();
				double[] p = new double[2];
				for (int v = 0; v < 2; v++) {
					world.put(t, v == 0);
					p[v] = 1;
					for (Factor f : fs)
						p[v] *= f.value(world);
				}
				Assert.assertEquals(library, p[0] / (p[0] + p[1]), 1e-12);
				// the largest factor does not grow with t
				if (t == 3)
					sizes[order] = largest[0];
				Assert.assertEquals(sizes[order], largest[0]);
				Assert.assertTrue(largest[0] <= 3);
			}
		}
	}

	// A maze for exercises 7-9, of the kind of Figure 15.7.
	private static final String[] ROOM = { "##################", "#....#.....##....#", "#.##...#.#....#..#",
			"#..#.#...#.##...##", "#....#.#......#..#", "##################" };

	/** The mean Manhattan distance between the cells of two state sequences. */
	private static double pathError(List<Object> path, List<Object> truth) {
		double total = 0;
		for (int i = 0; i < path.size(); i++) {
			List<Integer> a = MazeHMMFactory.cell(path.get(i)), b = MazeHMMFactory.cell(truth.get(i));
			total += Math.abs(a.get(0) - b.get(0)) + Math.abs(a.get(1) - b.get(1));
		}
		return total / path.size();
	}

	/** The mean error of the most likely cell of the filtered distribution, step by step. */
	private static double localisationError(HMM model, List<Object> truth, List<Object> evidence) {
		HMMForwardBackward fb = new HMMForwardBackward(model);
		Matrix f = model.getPrior();
		List<Object> states = model.getStates(), best = new ArrayList<>();
		for (Object e : evidence) {
			f = fb.forward(f, model.getSensorModel().get(e));
			int argmax = 0;
			for (int i = 1; i < states.size(); i++)
				if (f.get(i, 0) > f.get(argmax, 0))
					argmax = i;
			best.add(states.get(argmax));
		}
		return pathError(best, truth);
	}

	private static List<Object> viterbi(HMM model, List<Object> evidence) {
		List<List<AssignmentProposition>> ev = new ArrayList<>();
		for (Object e : evidence)
			ev.add(Collections.singletonList(new AssignmentProposition(model.getStateVariable(), e)));
		return new Viterbi(model).mostLikelySequence(ev);
	}

	/**
	 * The mean localisation error of the fixed HMM (uniform prior, random walk)
	 * minus that of the true model, for a robot that starts in the northwest
	 * quadrant and moves southeast with the given bias.
	 */
	private static double excessLocalisationError(double bias, int seeds) {
		HMM fixed = MazeHMMFactory.create(ROOM, 0.2, MazeHMMFactory.Policy.RANDOM, 0);
		HMM robot = MazeHMMFactory.create(ROOM, 0.2, MazeHMMFactory.Policy.SOUTHEAST, bias);
		List<Object> states = robot.getStates();
		double[] northwest = new double[states.size()];
		double mass = 0;
		for (int i = 0; i < northwest.length; i++) {
			List<Integer> c = MazeHMMFactory.cell(states.get(i));
			mass += northwest[i] = c.get(0) <= 2 && c.get(1) <= 8 ? 1 : 0;
		}
		double[] prior = new double[northwest.length];
		for (int i = 0; i < prior.length; i++)
			prior[i] = northwest[i] / mass;
		HMM trueModel = new HMM(robot.getStateVariable(), robot.getTransitionModel(), robot.getSensorModel(),
				new Matrix(prior, prior.length));
		double excess = 0;
		for (int seed = 0; seed < seeds; seed++) {
			Pair<List<Object>, List<Object>> run = robot.sample(30, new Random(seed), northwest);
			excess += localisationError(fixed, run.getFirst(), run.getSecond())
					- localisationError(trueModel, run.getFirst(), run.getSecond());
		}
		return excess / seeds;
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_7
	@Test
	public void testCh15Ex07() {
		Assert.assertTrue(excessLocalisationError(0.9, 150) > excessLocalisationError(0, 150));
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_8
	@Test
	public void testCh15Ex08() {
		HMM bump = MazeHMMFactory.create(ROOM, 0.2, MazeHMMFactory.Policy.BUMP, 0);
		HMM randomWalk = MazeHMMFactory.create(ROOM, 0.2, MazeHMMFactory.Policy.RANDOM, 0);
		double withHeading = 0, without = 0;
		for (int seed = 0; seed < 20; seed++) {
			Pair<List<Object>, List<Object>> run = bump.sample(30, new Random(seed), null);
			withHeading += pathError(viterbi(bump, run.getSecond()), run.getFirst());
			without += pathError(viterbi(randomWalk, run.getSecond()), run.getFirst());
		}
		Assert.assertTrue(withHeading < 0.5 * without);
	}

	// 15-Probabilistic-Reasoning-Over-Time/ex_9
	@Test
	public void testCh15Ex09() {
		List<HMM> policies = Arrays.asList(MazeHMMFactory.create(ROOM, 0.2, MazeHMMFactory.Policy.RANDOM, 0),
				MazeHMMFactory.create(ROOM, 0.2, MazeHMMFactory.Policy.SOUTHEAST, 0.9),
				MazeHMMFactory.create(ROOM, 0.2, MazeHMMFactory.Policy.BUMP, 0));
		HMM observer = HMM.mixture("Policy", policies, null);
		HMMForwardBackward fb = new HMMForwardBackward(observer);
		List<Object> states = observer.getStates();
		double known = 0, guessed = 0;
		int runs = 0;
		for (int k = 0; k < policies.size(); k++) {
			int identified = 0;
			for (int seed = 0; seed < 20; seed++) {
				Pair<List<Object>, List<Object>> run = policies.get(k).sample(40, new Random(seed), null);
				// the filtered distribution of the mixture, summed over each policy, is its posterior
				Matrix f = observer.getPrior();
				for (Object e : run.getSecond())
					f = fb.forward(f, observer.getSensorModel().get(e));
				double[] posterior = new double[policies.size()];
				for (int i = 0; i < states.size(); i++)
					posterior[(Integer) ((List<?>) states.get(i)).get(0)] += f.get(i, 0);
				int best = 0;
				for (int j = 1; j < posterior.length; j++)
					if (posterior[j] > posterior[best])
						best = j;
				identified += best == k ? 1 : 0;
				known += pathError(viterbi(policies.get(k), run.getSecond()), run.getFirst());
				guessed += pathError(viterbi(policies.get(best), run.getSecond()), run.getFirst());
				runs++;
			}
			Assert.assertTrue(identified >= 0.8 * 20);
		}
		// tracking with the policy the observer picks costs little more than knowing it
		Assert.assertTrue(guessed / runs <= known / runs + 0.5);
	}
}

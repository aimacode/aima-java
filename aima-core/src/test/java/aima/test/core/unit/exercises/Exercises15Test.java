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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
}

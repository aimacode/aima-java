package aima.test.core.unit.probability.temporal;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesInference;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.DynamicBayesianNetwork;
import aima.core.probability.bayes.exact.DBNUnrolling;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.example.DynamicBayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.example.HMMExampleFactory;
import aima.core.probability.hmm.HiddenMarkovModel;
import aima.core.probability.hmm.exact.HMMForwardBackward;
import aima.core.probability.hmm.exact.Viterbi;
import aima.core.probability.hmm.impl.HMM;
import aima.core.probability.kalman.KalmanFilter;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.ProbabilityTable;
import aima.core.util.datastructure.Pair;
import aima.core.util.math.Matrix;

/**
 * @author Donato Meoli
 */
public class TemporalModelsTest {

	private static List<List<AssignmentProposition>> umbrellas(boolean... values) {
		List<List<AssignmentProposition>> ev = new ArrayList<>();
		for (boolean v : values) {
			ev.add(Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, v)));
		}
		return ev;
	}

	private static Matrix m(double[]... rows) {
		return new Matrix(rows);
	}

	@Test
	public void testViterbiOnTheUmbrellaWorld() {
		Viterbi viterbi = new Viterbi(HMMExampleFactory.getUmbrellaWorldModel());

		double[] p = new double[5];
		List<Object> path = viterbi.mostLikelySequence(umbrellas(true, true, false, true, true), p);
		assertEquals(Arrays.<Object>asList(true, true, false, true, true), path);
		assertArrayEquals(new double[] { 0.8182, 0.5155, 0.1237, 0.0334, 0.0210 }, p, 1e-4);

		path = viterbi.mostLikelySequence(umbrellas(true, false, true, false, true), p);
		assertEquals(Arrays.<Object>asList(true, false, false, false, true), path);
		assertArrayEquals(new double[] { 0.8182, 0.1964, 0.0275, 0.0154, 0.0042 }, p, 1e-4);

		assertTrue(viterbi.mostLikelySequence(umbrellas()).isEmpty());
	}

	@Test
	public void testViterbiBreaksTiesTowardTheFirstState() {
		// an umbrella says nothing and the weather is as likely to change as
		// not: every path ties, and each step takes the first value, rain
		Map<Object, Matrix> sensor = new HashMap<>();
		sensor.put(Boolean.TRUE, m(new double[] { 0.5, 0 }, new double[] { 0, 0.5 }));
		sensor.put(Boolean.FALSE, m(new double[] { 0.5, 0 }, new double[] { 0, 0.5 }));
		HiddenMarkovModel flat = new HMM(ExampleRV.RAIN_t_RV, m(new double[] { 0.5, 0.5 }, new double[] { 0.5, 0.5 }), sensor,
				new Matrix(new double[] { 0.5, 0.5 }, 2));
		double[] p = new double[3];
		assertEquals(Arrays.<Object>asList(true, true, true),
				new Viterbi(flat).mostLikelySequence(umbrellas(true, false, true), p));
		assertArrayEquals(new double[] { 0.5, 0.125, 0.03125 }, p, 1e-12);
	}

	@Test
	public void testKalmanFilterOnARandomWalk() {
		// x_t+1 = x_t + noise, z_t = x_t + noise, with prior N(0, 1),
		// transition variance 2 and sensor variance 1: after z = 2.5 the
		// posterior is N(3 * 2.5 / 4, 3 * 1 / 4)
		KalmanFilter kf = new KalmanFilter(m(new double[] { 1.0 }), m(new double[] { 1.0 }), m(new double[] { 2.0 }),
				m(new double[] { 1.0 }));
		List<KalmanFilter.Estimate> estimates = kf.filter(
				new KalmanFilter.Estimate(KalmanFilter.columnVector(0), m(new double[] { 1.0 })),
				Collections.singletonList(new double[] { 2.5 }));
		assertEquals(1, estimates.size());
		assertEquals(1.875, estimates.get(0).getMean().get(0, 0), 1e-9);
		assertEquals(0.75, estimates.get(0).getCovariance().get(0, 0), 1e-9);
	}

	@Test
	public void testKalmanFilterInfersTheVelocity() {
		// the state is [position, velocity] and only the position is observed,
		// steadily increasing
		KalmanFilter kf = new KalmanFilter(m(new double[] { 1.0, 1.0 }, new double[] { 0.0, 1.0 }),
				m(new double[] { 1.0, 0.0 }), m(new double[] { 0.01, 0.0 }, new double[] { 0.0, 0.01 }),
				m(new double[] { 1.0 }));
		List<KalmanFilter.Estimate> estimates = kf.filter(
				new KalmanFilter.Estimate(KalmanFilter.columnVector(0, 0), Matrix.identity(2, 2)),
				Arrays.asList(new double[] { 1.0 }, new double[] { 2.0 }, new double[] { 3.0 }, new double[] { 4.0 },
						new double[] { 5.0 }));
		assertEquals(5, estimates.size());
		KalmanFilter.Estimate last = estimates.get(4);
		assertTrue(last.getMean().get(1, 0) > 0);
		assertEquals(2, last.getCovariance().getRowDimension());
		assertEquals(2, last.getCovariance().getColumnDimension());
	}

	@Test
	public void testKalmanFilterSteadyState() {
		// with unit variances the filtered variance converges to the fixed
		// point of s = (s + 1) / (s + 2), i.e. (sqrt(5) - 1) / 2
		KalmanFilter kf = new KalmanFilter(m(new double[] { 1.0 }), m(new double[] { 1.0 }), m(new double[] { 1.0 }),
				m(new double[] { 1.0 }));
		List<double[]> zeros = new ArrayList<>();
		for (int i = 0; i < 60; i++) {
			zeros.add(new double[] { 0.0 });
		}
		List<KalmanFilter.Estimate> estimates = kf
				.filter(new KalmanFilter.Estimate(KalmanFilter.columnVector(0), m(new double[] { 1.0 })), zeros);
		assertEquals((Math.sqrt(5) - 1) / 2, estimates.get(59).getCovariance().get(0, 0), 1e-6);
	}

	@Test
	public void testUnrolledUmbrellaNetwork() {
		DBNUnrolling unrolling = new DBNUnrolling(DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork());
		BayesianNetwork net = unrolling.unroll(2);
		List<String> names = new ArrayList<>();
		for (RandomVariable v : net.getVariablesInTopologicalOrder()) {
			names.add(v.getName());
		}
		Collections.sort(names);
		assertEquals(Arrays.asList("Rain_t_0", "Rain_t_1", "Rain_t_2", "Umbrella_t_1", "Umbrella_t_2"), names);
		assertEquals("Umbrella_t_2", unrolling.variableAt(ExampleRV.UMBREALLA_t_RV, 2).getName());
	}

	@Test
	public void testFilteringByUnrollingAgreesWithTheForwardAlgorithm() {
		DBNUnrolling unrolling = new DBNUnrolling(DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork());
		for (BayesInference inference : new BayesInference[] { new EliminationAsk(), new EnumerationAsk() }) {
			assertEquals(0.8182, unrolling.filter(umbrellas(true), ExampleRV.RAIN_t_RV, inference).getValues()[0],
					1e-4);
			assertEquals(0.8834,
					unrolling.filter(umbrellas(true, true), ExampleRV.RAIN_t_RV, inference).getValues()[0], 1e-4);

			boolean[] sequence = { true, true, false, true, true };
			HMMForwardBackward hmm = new HMMForwardBackward(HMMExampleFactory.getUmbrellaWorldModel());
			CategoricalDistribution f = new ProbabilityTable(new double[] { 0.5, 0.5 }, ExampleRV.RAIN_t_RV);
			for (List<AssignmentProposition> e : umbrellas(sequence)) {
				f = hmm.forward(f, e);
			}
			double belief = unrolling.filter(umbrellas(sequence), ExampleRV.RAIN_t_RV, inference).getValues()[0];
			assertEquals(f.getValues()[0], belief, 1e-9);
			assertEquals(0.8673, belief, 1e-4);
		}
	}

	@Test
	public void testDynamicBayesianNetwork() {
		DynamicBayesianNetwork dbn = DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork();
		assertEquals(Collections.singleton(ExampleRV.RAIN_tm1_RV), dbn.getX_0());
		assertEquals(Collections.singleton(ExampleRV.RAIN_t_RV), dbn.getX_1());
		assertEquals(Collections.singleton(ExampleRV.UMBREALLA_t_RV), dbn.getE_1());
		assertEquals(ExampleRV.RAIN_t_RV, dbn.getX_0_to_X_1().get(ExampleRV.RAIN_tm1_RV));
		assertEquals(ExampleRV.RAIN_tm1_RV, dbn.getX_1_to_X_0().get(ExampleRV.RAIN_t_RV));
		assertEquals(Collections.singletonList(ExampleRV.RAIN_tm1_RV),
				dbn.getPriorNetwork().getVariablesInTopologicalOrder());
		// one time slice is a Bayesian network: P(Rain_t | umbrella_t) =
		// 0.45 / (0.45 + 0.1), the filtered estimate of day 1 in section 14.2
		CategoricalDistribution d = new EnumerationAsk().ask(new RandomVariable[] { ExampleRV.RAIN_t_RV },
				new AssignmentProposition[] { new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, true) }, dbn);
		assertEquals(0.45 / 0.55, d.getValues()[0], 1e-9);
	}

	// edge cases

	@Test
	public void testViterbiOnASingleObservation() {
		Viterbi viterbi = new Viterbi(HMMExampleFactory.getUmbrellaWorldModel());
		double[] p = new double[1];
		// 0.5 * 0.9 against 0.5 * 0.2, normalized
		assertEquals(Arrays.<Object>asList(true), viterbi.mostLikelySequence(umbrellas(true), p));
		assertEquals(0.45 / 0.55, p[0], 1e-9);
		assertEquals(Arrays.<Object>asList(false), viterbi.mostLikelySequence(umbrellas(false), p));
	}

	@Test
	public void testKalmanFilterWithoutObservations() {
		KalmanFilter kf = new KalmanFilter(m(new double[] { 1 }), m(new double[] { 1 }), m(new double[] { 1 }),
				m(new double[] { 1 }));
		KalmanFilter.Estimate prior = new KalmanFilter.Estimate(KalmanFilter.columnVector(3), m(new double[] { 2 }));
		assertTrue(kf.filter(prior, new ArrayList<double[]>()).isEmpty());
		// prediction alone keeps the mean and adds the transition noise
		KalmanFilter.Estimate next = kf.predict(prior);
		assertEquals(3.0, next.getMean().get(0, 0), 1e-12);
		assertEquals(3.0, next.getCovariance().get(0, 0), 1e-12);
	}
	// a deterministic umbrella world: the weather never changes and the
	// umbrella always tells it
	private static HMM certainUmbrellaWorld() {
		Map<Object, Matrix> sensor = new HashMap<>();
		sensor.put(Boolean.TRUE, m(new double[] { 1, 0 }, new double[] { 0, 0 }));
		sensor.put(Boolean.FALSE, m(new double[] { 0, 0 }, new double[] { 0, 1 }));
		return new HMM(ExampleRV.RAIN_t_RV, Matrix.identity(2, 2), sensor, new Matrix(new double[] { 0.5, 0.5 }, 2));
	}

	@Test
	public void testHMMWithProbabilitiesZeroAndOne() {
		HMM hmm = certainUmbrellaWorld();
		// a sample keeps its first state, and its evidence tells the state
		Pair<List<Object>, List<Object>> run = hmm.sample(10, new Random(0), null);
		for (int t = 0; t < 10; t++) {
			assertEquals(run.getFirst().get(0), run.getFirst().get(t));
			assertEquals(run.getFirst().get(t), run.getSecond().get(t));
		}
		// one umbrella makes rain certain, for ever
		HMMForwardBackward fb = new HMMForwardBackward(hmm);
		CategoricalDistribution f = fb.forward(new ProbabilityTable(new double[] { 0.5, 0.5 }, ExampleRV.RAIN_t_RV),
				umbrellas(true).get(0));
		assertArrayEquals(new double[] { 1, 0 }, f.getValues(), 1e-12);
	}

	@Test
	public void testHMMOfASingleStepAndOfASingleModel() {
		HiddenMarkovModel umbrella = HMMExampleFactory.getUmbrellaWorldModel();
		Pair<List<Object>, List<Object>> run = ((HMM) umbrella).sample(1, new Random(1), null);
		assertEquals(1, run.getFirst().size());
		assertEquals(1, run.getSecond().size());
		// the mixture of a single model is the model
		HMM mixture = HMM.mixture("M", Collections.singletonList(umbrella), null);
		assertArrayEquals(umbrella.getTransitionModel().getRowPackedCopy(),
				mixture.getTransitionModel().getRowPackedCopy(), 0);
		assertArrayEquals(umbrella.getPrior().getRowPackedCopy(), mixture.getPrior().getRowPackedCopy(), 0);
		for (Object e : umbrella.getSensorModel().keySet())
			assertArrayEquals(umbrella.getSensorModel().get(e).getRowPackedCopy(),
					mixture.getSensorModel().get(e).getRowPackedCopy(), 0);
	}

	@Test
	public void testKalmanFilterWithAPerfectSensor() {
		// a sensor without noise: the estimate is the observation, with no
		// uncertainty left
		KalmanFilter kf = new KalmanFilter(m(new double[] { 1 }), m(new double[] { 1 }), m(new double[] { 1 }),
				m(new double[] { 0 }));
		List<KalmanFilter.Estimate> estimates = kf.filter(
				new KalmanFilter.Estimate(KalmanFilter.columnVector(0), m(new double[] { 4 })),
				Arrays.asList(new double[] { 2.5 }, new double[] { -1 }));
		assertEquals(2.5, estimates.get(0).getMean().get(0, 0), 1e-12);
		assertEquals(-1, estimates.get(1).getMean().get(0, 0), 1e-12);
		assertEquals(0, estimates.get(1).getCovariance().get(0, 0), 1e-12);
	}

	@Test
	public void testUnrollingNoSteps() {
		// zero steps leave the prior slice alone, and filtering on no
		// evidence gives the prior P(Rain_0)
		DBNUnrolling unrolling = new DBNUnrolling(DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork());
		List<RandomVariable> vars = unrolling.unroll(0).getVariablesInTopologicalOrder();
		assertEquals(1, vars.size());
		assertEquals("Rain_t_0", vars.get(0).getName());
		assertArrayEquals(new double[] { 0.5, 0.5 },
				unrolling.filter(new ArrayList<>(), ExampleRV.RAIN_t_RV, new EnumerationAsk()).getValues(), 1e-12);
	}
}

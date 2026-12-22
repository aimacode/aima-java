package aima.test.core.unit.probability.bayes.approx;

import org.junit.Assert;
import org.junit.Test;

import aima.core.probability.ProbabilityModel;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.approx.PriorSample;
import aima.core.probability.bayes.approx.RejectionSampling;
import aima.core.probability.example.BayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.util.MockRandomizer;
import aima.core.probability.CategoricalDistribution;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.util.RandVar;
import aima.core.util.JavaRandomizer;
import java.util.Random;

/**
 * 
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 */
public class RejectionSamplingTest {

	public static final double DELTA_THRESHOLD = ProbabilityModel.DEFAULT_ROUNDING_THRESHOLD;

	@Test
	public void testIsConsistent() {
		// a sample is kept when it agrees with every observed value
		java.util.Map<RandomVariable, Object> x = new java.util.HashMap<>();
		x.put(ExampleRV.CLOUDY_RV, Boolean.TRUE);
		x.put(ExampleRV.RAIN_RV, Boolean.FALSE);
		Assert.assertTrue(RejectionSampling.isConsistent(x, new AssignmentProposition[0]));
		Assert.assertTrue(RejectionSampling.isConsistent(x,
				new AssignmentProposition[] { new AssignmentProposition(ExampleRV.CLOUDY_RV, Boolean.TRUE) }));
		Assert.assertFalse(RejectionSampling.isConsistent(x,
				new AssignmentProposition[] { new AssignmentProposition(ExampleRV.CLOUDY_RV, Boolean.TRUE),
						new AssignmentProposition(ExampleRV.RAIN_RV, Boolean.TRUE) }));
	}

	@Test
	public void testPriorSample_basic() {

		BayesianNetwork bn = BayesNetExampleFactory
				.constructCloudySprinklerRainWetGrassNetwork();
		AssignmentProposition[] e = new AssignmentProposition[] { new AssignmentProposition(
				ExampleRV.SPRINKLER_RV, Boolean.TRUE) };
		MockRandomizer r = new MockRandomizer(new double[] { 0.1 });
		RejectionSampling rs = new RejectionSampling(new PriorSample(r));

		double[] estimate = rs.rejectionSampling(
				new RandomVariable[] { ExampleRV.RAIN_RV }, e, bn, 100)
				.getValues();

		Assert.assertArrayEquals(new double[] { 1.0, 0.0 }, estimate,
				DELTA_THRESHOLD);
	}

	@Test
	public void testRejectionSampling_AIMA3e_pg532() {
		// AIMA3e pg. 532

		BayesianNetwork bn = BayesNetExampleFactory
				.constructCloudySprinklerRainWetGrassNetwork();
		AssignmentProposition[] e = new AssignmentProposition[] { new AssignmentProposition(
				ExampleRV.SPRINKLER_RV, Boolean.TRUE) };

		// 400 required as 4 variables and 100 samples planned
		double[] ma = new double[400];
		for (int i = 0; i < ma.length; i += 4) {
			// Of the 100 that we generate, suppose
			// that 73 have Sprinkler = false and are rejected,
			if (i < (73 * 4)) {
				ma[i] = 0.5; // i.e Cloudy=true
				ma[i + 1] = 0.2; // i.e. Sprinkler=false
				ma[i + 2] = 0.5; // i.e. Rain=true
				ma[i + 3] = 0.1; // i.e. WetGrass=true
			} else {
				ma[i] = 0.5; // i.e Cloudy=true
				ma[i + 1] = 0.09; // i.e. Sprinkler=true
				// while 27 have Sprinkler = true; of the 27,
				// 8 have Rain = true
				if (i < ((73 + 8) * 4)) {
					ma[i + 2] = 0.5; // i.e. Rain=true
				} else {
					// and 19 have Rain = false.
					ma[i + 2] = 0.9; // i.e. Rain=false
				}

				ma[i + 3] = 0.1; // i.e. WetGrass=true
			}
		}
		MockRandomizer r = new MockRandomizer(ma);
		RejectionSampling rs = new RejectionSampling(new PriorSample(r));

		double[] estimate = rs.rejectionSampling(
				new RandomVariable[] { ExampleRV.RAIN_RV }, e, bn, 100)
				.getValues();

		Assert.assertArrayEquals(new double[] { 0.2962962962962963,
				0.7037037037037037 }, estimate, DELTA_THRESHOLD);
	}

	// edge cases

	/** X with P(x) = 0.3 and Y, an exact copy of X. */
	private static RandVar edgeX = new RandVar("EdgeX", new BooleanDomain());
	private static RandVar edgeY = new RandVar("EdgeY", new BooleanDomain());

	private static BayesianNetwork copyNetwork() {
		FiniteNode x = new FullCPTNode(edgeX, new double[] { 0.3, 0.7 });
		new FullCPTNode(edgeY, new double[] { 1, 0, 0, 1 }, x);
		return new BayesNet(x);
	}

	@Test
	public void testEdgeCaseDeterministicEvidence() {
		CategoricalDistribution d = new RejectionSampling(new PriorSample(new JavaRandomizer(new Random(1)))).rejectionSampling(new RandomVariable[] { edgeX },
				new AssignmentProposition[] { new AssignmentProposition(edgeY, Boolean.TRUE) }, copyNetwork(), 200);
		// only samples with x agree with the copy y
		Assert.assertEquals(1.0, d.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseCertainRoot() {
		BayesianNetwork single = new BayesNet(new FullCPTNode(edgeX, new double[] { 1.0, 0.0 }));
		CategoricalDistribution d = new RejectionSampling(new PriorSample(new JavaRandomizer(new Random(1)))).rejectionSampling(new RandomVariable[] { edgeX }, new AssignmentProposition[0], single, 50);
		Assert.assertEquals(1.0, d.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseEvidenceOnTheQueryVariable() {
		// e extended with X = x_i contradicts the observation X = false for
		// x_i = true, so all the probability goes to the observed value
		AssignmentProposition[] e = { new AssignmentProposition(edgeX, Boolean.FALSE) };
		CategoricalDistribution d = new RejectionSampling(new PriorSample(new JavaRandomizer(new Random(1)))).rejectionSampling(
				new RandomVariable[] { edgeX }, e, copyNetwork(), 200);
		Assert.assertEquals(0.0, d.getValue(Boolean.TRUE), 1e-12);
		Assert.assertEquals(1.0, d.getValue(Boolean.FALSE), 1e-12);
	}
}

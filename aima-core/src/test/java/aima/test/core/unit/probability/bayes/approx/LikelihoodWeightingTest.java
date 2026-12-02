package aima.test.core.unit.probability.bayes.approx;

import org.junit.Assert;
import org.junit.Test;

import aima.core.probability.ProbabilityModel;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.approx.LikelihoodWeighting;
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
public class LikelihoodWeightingTest {

	public static final double DELTA_THRESHOLD = ProbabilityModel.DEFAULT_ROUNDING_THRESHOLD;

	@Test
	public void testLikelihoodWeighting_basic() {
		BayesianNetwork bn = BayesNetExampleFactory
				.constructCloudySprinklerRainWetGrassNetwork();
		AssignmentProposition[] e = new AssignmentProposition[] { new AssignmentProposition(
				ExampleRV.SPRINKLER_RV, Boolean.TRUE) };
		MockRandomizer r = new MockRandomizer(
				new double[] { 0.5, 0.5, 0.5, 0.5 });

		LikelihoodWeighting lw = new LikelihoodWeighting(r);

		double[] estimate = lw.likelihoodWeighting(
				new RandomVariable[] { ExampleRV.RAIN_RV }, e, bn, 1000)
				.getValues();

		Assert.assertArrayEquals(new double[] { 1.0, 0.0 }, estimate,
				DELTA_THRESHOLD);
	}

	@Test
	public void testLikelihoodWeighting_AIMA3e_pg533() {
		// AIMA3e pg. 533
		// <b>P</b>(Rain | Cloudy = true, WetGrass = true)
		BayesianNetwork bn = BayesNetExampleFactory
				.constructCloudySprinklerRainWetGrassNetwork();
		AssignmentProposition[] e = new AssignmentProposition[] {
				new AssignmentProposition(ExampleRV.CLOUDY_RV, Boolean.TRUE),
				new AssignmentProposition(ExampleRV.WET_GRASS_RV, Boolean.TRUE) };
		// sample P(Sprinkler | Cloudy = true) = <0.1, 0.9>; suppose
		// Sprinkler=false
		// sample P(Rain | Cloudy = true) = <0.8, 0.2>; suppose Rain=true
		MockRandomizer r = new MockRandomizer(new double[] { 0.5, 0.5 });

		LikelihoodWeighting lw = new LikelihoodWeighting(r);
		double[] estimate = lw.likelihoodWeighting(
				new RandomVariable[] { ExampleRV.RAIN_RV }, e, bn, 1)
				.getValues();

		// Here the event [true,false,true,true] should have weight 0.45,
		// and this is tallied under Rain = true, which when normalized
		// should be <1.0, 0.0>;
		Assert.assertArrayEquals(new double[] { 1.0, 0.0 }, estimate,
				DELTA_THRESHOLD);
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
		CategoricalDistribution d = new LikelihoodWeighting(new JavaRandomizer(new Random(2))).likelihoodWeighting(new RandomVariable[] { edgeX },
				new AssignmentProposition[] { new AssignmentProposition(edgeY, Boolean.TRUE) }, copyNetwork(), 200);
		// only samples with x agree with the copy y
		Assert.assertEquals(1.0, d.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseCertainRoot() {
		BayesianNetwork single = new BayesNet(new FullCPTNode(edgeX, new double[] { 1.0, 0.0 }));
		CategoricalDistribution d = new LikelihoodWeighting(new JavaRandomizer(new Random(2))).likelihoodWeighting(new RandomVariable[] { edgeX }, new AssignmentProposition[0], single, 50);
		Assert.assertEquals(1.0, d.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseEvidenceOnTheQueryVariable() {
		// e extended with X = x_i contradicts the observation X = false for
		// x_i = true, so all the probability goes to the observed value
		AssignmentProposition[] e = { new AssignmentProposition(edgeX, Boolean.FALSE) };
		CategoricalDistribution d = new LikelihoodWeighting(new JavaRandomizer(new Random(2))).likelihoodWeighting(
				new RandomVariable[] { edgeX }, e, copyNetwork(), 200);
		Assert.assertEquals(0.0, d.getValue(Boolean.TRUE), 1e-12);
		Assert.assertEquals(1.0, d.getValue(Boolean.FALSE), 1e-12);
	}
}

package aima.test.core.unit.probability.bayes.approx;

import org.junit.Assert;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.approx.ParticleFiltering;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.DynamicBayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.example.DynamicBayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.util.MockRandomizer;

/**
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 */
public class ParticleFilterTest {

	@Test
	public void test_AIMA3e_Fig15_18() {
		MockRandomizer mr = new MockRandomizer(new double[] {
				// Prior Sample:
				// 8 with Rain_t-1=true from prior distribution
				0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5,
				// 2 with Rain_t-1=false from prior distribution
				0.6, 0.6,
				// (a) Propagate 6 samples Rain_t=true
				0.7, 0.7, 0.7, 0.7, 0.7, 0.7,
				// 4 samples Rain_t=false
				0.71, 0.71, 0.31, 0.31,
				// (b) Weight should be for first 6 samples:
				// Rain_t-1=true, Rain_t=true, Umbrella_t=false = 0.1
				// Next 2 samples:
				// Rain_t-1=true, Rain_t=false, Umbrealla_t=false= 0.8
				// Final 2 samples:
				// Rain_t-1=false, Rain_t=false, Umbrella_t=false = 0.8
				// gives W[] =
				// [0.1, 0.1, 0.1, 0.1, 0.1, 0.1, 0.8, 0.8, 0.8, 0.8]
				// normalized =
				// [0.026, ...., 0.211, ....] is approx. 0.156 = true
				// the remainder is false
				// (c) Resample 2 Rain_t=true, 8 Rain_t=false
				0.15, 0.15, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2,
				//
				// Next Sample:
				// (a) Propagate 1 samples Rain_t=true
				0.7,
				// 9 samples Rain_t=false
				0.71, 0.31, 0.31, 0.31, 0.31, 0.31, 0.31, 0.31, 0.31,
				// (c) resample 1 Rain_t=true, 9 Rain_t=false
				0.0001, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2, 0.2 });

		int N = 10;
		ParticleFiltering pf = new ParticleFiltering(N,
				DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork(), mr);

		AssignmentProposition[] e = new AssignmentProposition[] { new AssignmentProposition(
				ExampleRV.UMBREALLA_t_RV, false) };

		AssignmentProposition[][] S = pf.particleFiltering(e);

		Assert.assertEquals(N, S.length);
		for (int i = 0; i < N; i++) {
			Assert.assertEquals(1, S[i].length);
			AssignmentProposition ap = S[i][0];
			Assert.assertEquals(ExampleRV.RAIN_t_RV, ap.getTermVariable());
			if (i < 2) {
				Assert.assertEquals(true, ap.getValue());
			} else {
				Assert.assertEquals(false, ap.getValue());
			}
		}

		// Generate next sample to ensure everything roles forward ok
		// in this case with prefixed probabilities only expect 1 Rain_t=true
		S = pf.particleFiltering(e);
		Assert.assertEquals(N, S.length);
		for (int i = 0; i < N; i++) {
			Assert.assertEquals(1, S[i].length);
			AssignmentProposition ap = S[i][0];
			Assert.assertEquals(ExampleRV.RAIN_t_RV, ap.getTermVariable());
			if (i < 1) {
				Assert.assertEquals(true, ap.getValue());
			} else {
				Assert.assertEquals(false, ap.getValue());
			}
		}
	}
	@Test
	public void testASingleParticle() {
		// the prior gives Rain_0 = true (0.5), the transition Rain_1 = true
		// (0.7), and resampling a single particle keeps it
		ParticleFiltering pf = new ParticleFiltering(1, DynamicBayesNetExampleFactory.getUmbrellaWorldNetwork(),
				new MockRandomizer(new double[] { 0.5, 0.7, 0.3 }));
		AssignmentProposition[][] S = pf.particleFiltering(new AssignmentProposition[] {
				new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, false) });
		Assert.assertEquals(1, S.length);
		Assert.assertEquals(ExampleRV.RAIN_t_RV, S[0][0].getTermVariable());
		Assert.assertEquals(true, S[0][0].getValue());
	}

	@Test
	public void testAPerfectSensorRulesOutTheParticlesThatContradictIt() {
		// the umbrella world with P(umbrella | rain) = 1 and P(umbrella | not
		// rain) = 0: the particles without rain get weight 0 and are never
		// resampled
		FiniteNode prior = new FullCPTNode(ExampleRV.RAIN_tm1_RV, new double[] { 0.5, 0.5 });
		FiniteNode rainTm1 = new FullCPTNode(ExampleRV.RAIN_tm1_RV, new double[] { 0.5, 0.5 });
		FiniteNode rainT = new FullCPTNode(ExampleRV.RAIN_t_RV, new double[] { 0.7, 0.3, 0.3, 0.7 }, rainTm1);
		new FullCPTNode(ExampleRV.UMBREALLA_t_RV, new double[] { 1, 0, 0, 1 }, rainT);
		Map<RandomVariable, RandomVariable> x0ToX1 = new HashMap<>();
		x0ToX1.put(ExampleRV.RAIN_tm1_RV, ExampleRV.RAIN_t_RV);
		DynamicBayesNet dbn = new DynamicBayesNet(new BayesNet(prior), x0ToX1,
				Collections.singleton(ExampleRV.UMBREALLA_t_RV), rainTm1);
		// the prior gives rain to the first two particles; the transitions
		// give rain at t to the first and the third; resampling draws from
		// the weights (1/2, 0, 1/2, 0)
		ParticleFiltering pf = new ParticleFiltering(4, dbn, new MockRandomizer(
				new double[] { 0.4, 0.4, 0.6, 0.6, 0.7, 0.71, 0.29, 0.31, 0.1, 0.45, 0.55, 0.99 }));
		AssignmentProposition[][] S = pf.particleFiltering(new AssignmentProposition[] {
				new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, true) });
		Assert.assertEquals(4, S.length);
		for (AssignmentProposition[] particle : S)
			Assert.assertEquals(true, particle[0].getValue());
	}
}

package aima.test.core.unit.probability.bayes.approx;

import java.util.Collections;
import java.util.Map;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.approx.PriorSample;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.example.BayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.util.RandVar;
import aima.core.util.JavaRandomizer;
import aima.core.util.MockRandomizer;

/**
 * 
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 */
public class PriorSampleTest {

	@Test
	public void testPriorSample_basic() {
		// AIMA3e pg. 530
		BayesianNetwork bn = BayesNetExampleFactory
				.constructCloudySprinklerRainWetGrassNetwork();
		MockRandomizer r = new MockRandomizer(
				new double[] { 0.5, 0.5, 0.5, 0.5 });

		PriorSample ps = new PriorSample(r);
		Map<RandomVariable, Object> event = ps.priorSample(bn);

		Assert.assertEquals(4, event.keySet().size());
		Assert.assertEquals(Boolean.TRUE, event.get(ExampleRV.CLOUDY_RV));
		Assert.assertEquals(Boolean.FALSE, event.get(ExampleRV.SPRINKLER_RV));
		Assert.assertEquals(Boolean.TRUE, event.get(ExampleRV.RAIN_RV));
		Assert.assertEquals(Boolean.TRUE, event.get(ExampleRV.WET_GRASS_RV));
	}
	// edge cases

	@Test
	public void testPriorSampleOfASingleVariable() {
		// one root: its value is drawn from its prior, true when the random
		// number falls below P(A = true) = 0.3
		RandVar a = new RandVar("A", new BooleanDomain());
		BayesianNetwork bn = new BayesNet(new FullCPTNode(a, new double[] { 0.3, 0.7 }));
		PriorSample ps = new PriorSample(new MockRandomizer(new double[] { 0.2, 0.5 }));
		Assert.assertEquals(Collections.singletonMap(a, Boolean.TRUE), ps.priorSample(bn));
		Assert.assertEquals(Collections.singletonMap(a, Boolean.FALSE), ps.priorSample(bn));
	}

	@Test
	public void testPriorSampleWithProbabilitiesZeroAndOne() {
		// A is always true and B copies A: every sample is (true, true)
		RandVar a = new RandVar("A", new BooleanDomain());
		RandVar b = new RandVar("B", new BooleanDomain());
		FullCPTNode nodeA = new FullCPTNode(a, new double[] { 1.0, 0.0 });
		new FullCPTNode(b, new double[] { 1.0, 0.0, 0.0, 1.0 }, nodeA);
		BayesianNetwork bn = new BayesNet(nodeA);
		PriorSample ps = new PriorSample(new JavaRandomizer(new Random(0)));
		for (int i = 0; i < 100; i++) {
			Map<RandomVariable, Object> event = ps.priorSample(bn);
			Assert.assertEquals(Boolean.TRUE, event.get(a));
			Assert.assertEquals(Boolean.TRUE, event.get(b));
		}
	}
}

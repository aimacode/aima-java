package aima.test.core.unit.probability.hmm.exact;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.probability.example.ExampleRV;
import aima.core.probability.example.HMMExampleFactory;
import aima.core.probability.hmm.exact.HMMForwardBackward;
import aima.core.probability.proposition.AssignmentProposition;
import aima.test.core.unit.probability.temporal.CommonForwardBackwardTest;

/**
 * 
 * @author Ciaran O'Reilly
 *
 */
public class HMMForwardBackwardTest extends CommonForwardBackwardTest {

	//
	private HMMForwardBackward uw = null;

	@Before
	public void setUp() {
		uw = new HMMForwardBackward(HMMExampleFactory.getUmbrellaWorldModel());
	}

	@Test
	public void testForwardStep_UmbrellaWorld() {
		super.testForwardStep_UmbrellaWorld(uw);
	}

	@Test
	public void testBackwardStep_UmbrellaWorld() {
		super.testBackwardStep_UmbrellaWorld(uw);
	}

	@Test
	public void testForwardBackward_UmbrellaWorld() {
		super.testForwardBackward_UmbrellaWorld(uw);
	}

	private static List<List<AssignmentProposition>> umbrellas(boolean... days) {
		List<List<AssignmentProposition>> ev = new ArrayList<>();
		for (boolean u : days) {
			ev.add(Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, u)));
		}
		return ev;
	}

	@Test
	public void testLikelihood_UmbrellaWorld() {
		// [Figure 14.2] the umbrella world, with the prior <0.5, 0.5> of Rain_0
		Assert.assertEquals(1, uw.likelihood(umbrellas()), 1e-12);
		Assert.assertEquals(0.55, uw.likelihood(umbrellas(true)), 1e-12);
		// the unnormalized message after day 1 is <0.45, 0.1>, its prediction
		// <0.345, 0.205>, and the umbrella of day 2 weights it to <0.3105,
		// 0.041>
		Assert.assertEquals(0.3515, uw.likelihood(umbrellas(true, true)), 1e-12);
		// the likelihoods of all the evidence sequences of a given length sum
		// to 1, and each is the sum over the hidden sequences of the joint
		// probability
		double[][] T = { { 0.7, 0.3 }, { 0.3, 0.7 } };
		double[] umbrella = { 0.9, 0.2 };
		for (int t = 1; t < 5; t++) {
			double total = 0;
			for (int mask = 0; mask < 1 << t; mask++) {
				boolean[] days = new boolean[t];
				for (int i = 0; i < t; i++) {
					days[i] = (mask & 1 << i) != 0;
				}
				double likelihood = uw.likelihood(umbrellas(days));
				total += likelihood;
				double joint = 0;
				for (int x = 0; x < 1 << (t + 1); x++) {
					double p = 0.5;
					for (int i = 0; i < t; i++) {
						int from = x >> i & 1, to = x >> (i + 1) & 1;
						p *= T[from][to] * (days[i] ? umbrella[to] : 1 - umbrella[to]);
					}
					joint += p;
				}
				Assert.assertEquals(joint, likelihood, 1e-12);
			}
			Assert.assertEquals(1, total, 1e-12);
		}
	}
}

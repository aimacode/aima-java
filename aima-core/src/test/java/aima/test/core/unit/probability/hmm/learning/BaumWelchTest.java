package aima.test.core.unit.probability.hmm.learning;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import aima.core.probability.example.ExampleRV;
import aima.core.probability.example.HMMExampleFactory;
import aima.core.probability.hmm.HiddenMarkovModel;
import aima.core.probability.hmm.learning.BaumWelch;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.util.math.Matrix;

/**
 * @author Donato Meoli
 */
public class BaumWelchTest {

	@Test
	public void testBaumWelchNeverDecreasesTheLikelihood() {
		// as test_baum_welch of aima-python
		HiddenMarkovModel umbrella = HMMExampleFactory.getUmbrellaWorldModel();
		boolean[] values = { true, true, false, true, true, false, false, false, true, false, true, true };
		List<List<AssignmentProposition>> ev = new ArrayList<>();
		for (boolean v : values) {
			ev.add(Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, v)));
		}
		int[] iterations = { 1, 2, 5, 10, 20 };
		double[] ll = new double[iterations.length];
		for (int i = 0; i < iterations.length; i++) {
			ll[i] = BaumWelch.logLikelihood(BaumWelch.learn(umbrella, ev, iterations[i]), ev);
		}
		for (int i = 1; i < ll.length; i++) {
			Assert.assertTrue(ll[i] >= ll[i - 1] - 1e-9);
		}
		Assert.assertTrue(ll[ll.length - 1] >= BaumWelch.logLikelihood(umbrella, ev) - 1e-9);

		// the learned parameters are still probability distributions
		HiddenMarkovModel learned = BaumWelch.learn(umbrella, ev, 20);
		Matrix T = learned.getTransitionModel();
		for (int i = 0; i < 2; i++) {
			Assert.assertEquals(1, T.get(i, 0) + T.get(i, 1), 1e-9);
			Assert.assertEquals(1, learned.getSensorModel().get(Boolean.TRUE).get(i, i)
					+ learned.getSensorModel().get(Boolean.FALSE).get(i, i), 1e-9);
		}
		Assert.assertEquals(1, learned.getPrior().get(0, 0) + learned.getPrior().get(1, 0), 1e-9);
		Assert.assertEquals(umbrella.getStateVariable(), learned.getStateVariable());
	}

	@Test
	public void testBaumWelchWithASingleObservationKeepsTheTransitionModel() {
		// as test_baum_welch_without_observations_with_one_and_without_iterations
		// of aima-python: there is no transition to count, while the prior is
		// the filtered P(R_1 | u_1) = <9/11, 2/11> and the umbrella is always
		// seen
		HiddenMarkovModel umbrella = HMMExampleFactory.getUmbrellaWorldModel();
		HiddenMarkovModel learned = BaumWelch.learn(umbrella, Collections.singletonList(
				Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, true))), 5);
		Assert.assertArrayEquals(umbrella.getTransitionModel().getRowPackedCopy(),
				learned.getTransitionModel().getRowPackedCopy(), 0);
		Assert.assertArrayEquals(new double[] { 9.0 / 11, 2.0 / 11 }, learned.getPrior().getRowPackedCopy(), 1e-12);
		Assert.assertEquals(1.0, learned.getSensorModel().get(true).get(0, 0), 1e-12);
		Assert.assertEquals(1.0, learned.getSensorModel().get(true).get(1, 1), 1e-12);
		Assert.assertEquals(0.0, learned.getSensorModel().get(false).get(0, 0), 1e-12);
	}

	@Test
	public void testBaumWelchWithoutObservationsReturnsTheModel() {
		HiddenMarkovModel umbrella = HMMExampleFactory.getUmbrellaWorldModel();
		HiddenMarkovModel same = BaumWelch.learn(umbrella, new ArrayList<>(), 5);
		Assert.assertArrayEquals(umbrella.getTransitionModel().getRowPackedCopy(),
				same.getTransitionModel().getRowPackedCopy(), 0);
		Assert.assertArrayEquals(umbrella.getPrior().getRowPackedCopy(), same.getPrior().getRowPackedCopy(), 0);
		for (Object e : umbrella.getSensorModel().keySet())
			Assert.assertArrayEquals(umbrella.getSensorModel().get(e).getRowPackedCopy(),
					same.getSensorModel().get(e).getRowPackedCopy(), 0);
	}

	@Test
	public void testBaumWelchWithNoIterationsReturnsTheModel() {
		HiddenMarkovModel umbrella = HMMExampleFactory.getUmbrellaWorldModel();
		List<List<AssignmentProposition>> ev = new ArrayList<>();
		for (boolean v : new boolean[] { true, false, true })
			ev.add(Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, v)));
		HiddenMarkovModel same = BaumWelch.learn(umbrella, ev, 0);
		Assert.assertArrayEquals(umbrella.getTransitionModel().getRowPackedCopy(),
				same.getTransitionModel().getRowPackedCopy(), 0);
		Assert.assertArrayEquals(umbrella.getPrior().getRowPackedCopy(), same.getPrior().getRowPackedCopy(), 0);
		for (Object e : umbrella.getSensorModel().keySet())
			Assert.assertArrayEquals(umbrella.getSensorModel().get(e).getRowPackedCopy(),
					same.getSensorModel().get(e).getRowPackedCopy(), 0);
		Assert.assertEquals(BaumWelch.logLikelihood(umbrella, ev), BaumWelch.logLikelihood(same, ev), 0);
	}
}

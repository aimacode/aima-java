package aima.test.core.unit.probability.temporal.generic;

import org.junit.Before;
import org.junit.Test;

import aima.core.probability.example.GenericTemporalModelFactory;
import aima.core.probability.temporal.generic.ForwardBackward;
import aima.test.core.unit.probability.temporal.CommonForwardBackwardTest;
import aima.core.probability.CategoricalDistribution;
import aima.core.probability.util.ProbabilityTable;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.proposition.AssignmentProposition;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.Assert;

/**
 * 
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 *
 */
public class ForwardBackwardTest extends CommonForwardBackwardTest {

	//
	private ForwardBackward uw = null;

	@Before
	public void setUp() {
		uw = new ForwardBackward(
				GenericTemporalModelFactory.getUmbrellaWorldTransitionModel(),
				GenericTemporalModelFactory.getUmbrellaWorld_Xt_to_Xtm1_Map(),
				GenericTemporalModelFactory.getUmbrellaWorldSensorModel());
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

	// edge cases

	@Test
	public void testNoEvidenceGivesNoSmoothedDistributions() {
		CategoricalDistribution prior = new ProbabilityTable(new double[] { 0.5, 0.5 }, ExampleRV.RAIN_t_RV);
		Assert.assertTrue(uw.forwardBackward(new ArrayList<List<AssignmentProposition>>(), prior).isEmpty());
	}

	@Test
	public void testOneObservationGivesTheFilteredEstimate() {
		// with t = 1 the backward message is all ones, so the only smoothed
		// estimate is P(R_1 | u_1) = <0.818, 0.182> of Section 14.2.1
		CategoricalDistribution prior = new ProbabilityTable(new double[] { 0.5, 0.5 }, ExampleRV.RAIN_t_RV);
		List<CategoricalDistribution> sv = uw.forwardBackward(Collections.singletonList(
				Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, Boolean.TRUE))), prior);
		Assert.assertEquals(1, sv.size());
		Assert.assertEquals(0.45 / (0.45 + 0.1), sv.get(0).getValues()[0], 1e-9);
	}

	@Test
	public void testForwardBackwardFromACertainPrior() {
		// rain for sure on day 0 does not stay certain, since rain changes with
		// probability 0.3: with an umbrella on days 1 and 2, the forward message
		// of day 1 is proportional to <0.7 * 0.9, 0.3 * 0.2> = <0.63, 0.06>
		CategoricalDistribution prior = new ProbabilityTable(new double[] { 1.0, 0.0 }, ExampleRV.RAIN_t_RV);
		List<AssignmentProposition> umbrella = Collections
				.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, Boolean.TRUE));
		CategoricalDistribution f = uw.forward(prior, umbrella);
		Assert.assertEquals(0.63 / (0.63 + 0.06), f.getValues()[0], 1e-9);
		List<CategoricalDistribution> sv = uw.forwardBackward(java.util.Arrays.asList(umbrella, umbrella), prior);
		Assert.assertEquals(2, sv.size());
		// day 1 smoothed by the backward message of day 2,
		// <0.7 * 0.9 + 0.3 * 0.2, 0.3 * 0.9 + 0.7 * 0.2> = <0.69, 0.41>
		Assert.assertEquals(0.63 * 0.69 / (0.63 * 0.69 + 0.06 * 0.41), sv.get(0).getValues()[0], 1e-9);
		// day 2 is the last one, so its smoothed estimate is the filtered one
		double r1 = 0.63 / 0.69;
		double rain2 = (0.7 * r1 + 0.3 * (1 - r1)) * 0.9;
		double dry2 = (0.3 * r1 + 0.7 * (1 - r1)) * 0.2;
		Assert.assertEquals(rain2 / (rain2 + dry2), sv.get(1).getValues()[0], 1e-9);
	}
}

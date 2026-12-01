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
	public void testCertainPriorStaysCertainWithoutTransitionsAway() {
		// one forward step from rain for sure, with an umbrella: 0.7 * 0.9 against 0.3 * 0.2
		CategoricalDistribution f = uw.forward(new ProbabilityTable(new double[] { 1.0, 0.0 }, ExampleRV.RAIN_t_RV),
				Collections.singletonList(new AssignmentProposition(ExampleRV.UMBREALLA_t_RV, Boolean.TRUE)));
		Assert.assertEquals(0.63 / (0.63 + 0.06), f.getValues()[0], 1e-9);
	}
}

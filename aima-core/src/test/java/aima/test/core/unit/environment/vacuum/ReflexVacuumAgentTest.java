package aima.test.core.unit.environment.vacuum;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.agent.impl.SimpleActionTracker;
import aima.core.environment.vacuum.ReflexVacuumAgent;
import aima.core.environment.vacuum.VacuumEnvironment;
import aima.core.environment.vacuum.VacuumPercept;
import java.util.Optional;

/**
 * @author Ciaran O'Reilly
 * 
 */
public class ReflexVacuumAgentTest {
	private ReflexVacuumAgent agent;

	private SimpleActionTracker actionTracker;

	@Before
	public void setUp() {
		agent = new ReflexVacuumAgent();
		actionTracker = new SimpleActionTracker();
	}

	@Test
	public void testCleanClean() {
		VacuumEnvironment tve = new VacuumEnvironment(
				VacuumEnvironment.LocationState.Clean,
				VacuumEnvironment.LocationState.Clean);
		tve.addAgent(agent, VacuumEnvironment.LOCATION_A);

		tve.addEnvironmentListener(actionTracker);

		tve.step(8);

		Assert.assertEquals(
				"Action[name=Right], Action[name=Left], Action[name=Right], Action[name=Left], Action[name=Right], Action[name=Left], Action[name=Right], Action[name=Left]",
				actionTracker.getActions());
	}

	@Test
	public void testCleanDirty() {
		VacuumEnvironment tve = new VacuumEnvironment(
				VacuumEnvironment.LocationState.Clean,
				VacuumEnvironment.LocationState.Dirty);
		tve.addAgent(agent, VacuumEnvironment.LOCATION_A);

		tve.addEnvironmentListener(actionTracker);

		tve.step(8);

		Assert.assertEquals(
				"Action[name=Right], Action[name=Suck], Action[name=Left], Action[name=Right], Action[name=Left], Action[name=Right], Action[name=Left], Action[name=Right]",
				actionTracker.getActions());
	}

	@Test
	public void testDirtyClean() {
		VacuumEnvironment tve = new VacuumEnvironment(
				VacuumEnvironment.LocationState.Dirty,
				VacuumEnvironment.LocationState.Clean);
		tve.addAgent(agent, VacuumEnvironment.LOCATION_A);

		tve.addEnvironmentListener(actionTracker);

		tve.step(8);

		Assert.assertEquals(
				"Action[name=Suck], Action[name=Right], Action[name=Left], Action[name=Right], Action[name=Left], Action[name=Right], Action[name=Left], Action[name=Right]",
				actionTracker.getActions());
	}

	@Test
	public void testDirtyDirty() {
		VacuumEnvironment tve = new VacuumEnvironment(
				VacuumEnvironment.LocationState.Dirty,
				VacuumEnvironment.LocationState.Dirty);
		tve.addAgent(agent, VacuumEnvironment.LOCATION_A);

		tve.addEnvironmentListener(actionTracker);

		tve.step(8);

		Assert.assertEquals(
				"Action[name=Suck], Action[name=Right], Action[name=Suck], Action[name=Left], Action[name=Right], Action[name=Left], Action[name=Right], Action[name=Left]",
				actionTracker.getActions());
	}

	// edge cases

	@Test
	public void testSinglePercepts() {
		Assert.assertEquals(Optional.of(VacuumEnvironment.ACTION_SUCK),
				agent.act(new VacuumPercept(VacuumEnvironment.LOCATION_B, VacuumEnvironment.LocationState.Dirty)));
		Assert.assertEquals(Optional.of(VacuumEnvironment.ACTION_MOVE_LEFT),
				agent.act(new VacuumPercept(VacuumEnvironment.LOCATION_B, VacuumEnvironment.LocationState.Clean)));
		Assert.assertEquals(Optional.of(VacuumEnvironment.ACTION_MOVE_RIGHT),
				agent.act(new VacuumPercept(VacuumEnvironment.LOCATION_A, VacuumEnvironment.LocationState.Clean)));
	}

	@Test
	public void testNoStepsNoScore() {
		VacuumEnvironment tve = new VacuumEnvironment(VacuumEnvironment.LocationState.Dirty,
				VacuumEnvironment.LocationState.Dirty);
		tve.addAgent(agent, VacuumEnvironment.LOCATION_A);
		tve.addEnvironmentListener(actionTracker);
		tve.step(0);
		Assert.assertEquals("", actionTracker.getActions());
		Assert.assertEquals(0.0, tve.getPerformanceMeasure(agent), 0.0);
	}
}

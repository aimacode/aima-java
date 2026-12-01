package aima.test.core.unit.agent.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import aima.core.agent.impl.EnvironmentSimulator;
import aima.core.environment.vacuum.ModelBasedReflexVacuumAgent;
import aima.core.environment.vacuum.ReflexVacuumAgent;
import aima.core.environment.vacuum.VacuumEnvironment;
import aima.core.environment.vacuum.VacuumEnvironment.LocationState;

/**
 * @author Donato Meoli
 */
public class EnvironmentSimulatorTest {

	// the even environments have both squares dirty, the odd ones both clean,
	// so the scores do not depend on the random square the agent starts in
	private static VacuumEnvironment environment(int i) {
		LocationState state = i % 2 == 0 ? LocationState.Dirty : LocationState.Clean;
		return new VacuumEnvironment(state, state);
	}

	@Test
	public void testAgent() {
		// dirty: suck (+10), move (-1), suck (+10), then 7 moves; clean: 10 moves
		Assert.assertEquals((12 - 10) / 2.0, EnvironmentSimulator.testAgent(
				EnvironmentSimulatorTest::environment, ReflexVacuumAgent::new, 2, 10), 1e-9);
	}

	@Test
	public void testCompareAgents() {
		// the model-based agent stops once it knows both squares are clean:
		// 10 - 1 + 10 when dirty, -1 when clean
		List<Double> scores = EnvironmentSimulator.compareAgents(
				EnvironmentSimulatorTest::environment,
				Arrays.asList(ReflexVacuumAgent::new, ModelBasedReflexVacuumAgent::new), 4, 10);
		Assert.assertEquals(Arrays.asList(1.0, 9.0), scores);
	}

	// edge cases

	@Test
	public void testNoStepsScoreZero() {
		Assert.assertEquals(0.0, EnvironmentSimulator.testAgent(EnvironmentSimulatorTest::environment,
				ReflexVacuumAgent::new, 3, 0), 0.0);
	}

	@Test
	public void testASingleEnvironment() {
		// both squares dirty: suck, move, suck
		Assert.assertEquals(19.0, EnvironmentSimulator.testAgent(EnvironmentSimulatorTest::environment,
				ReflexVacuumAgent::new, 1, 3), 1e-9);
	}
	@Test
	public void testEnvironmentWithoutAgentsIsDone() {
		VacuumEnvironment env = new VacuumEnvironment(LocationState.Dirty, LocationState.Dirty);
		Assert.assertTrue(env.isDone());
		env.step();
		Assert.assertEquals(LocationState.Dirty, env.getCurrentState().getLocationState(VacuumEnvironment.LOCATION_A));
		// and no agents to compare give no scores
		Assert.assertTrue(EnvironmentSimulator.compareAgents(EnvironmentSimulatorTest::environment,
				new ArrayList<>(), 3, 10).isEmpty());
	}

	@Test
	public void testAnAgentThatIsNotAliveEndsTheRun() {
		// the environment is done at once, so the agent scores nothing in
		// the dirty squares
		Assert.assertEquals(0.0, EnvironmentSimulator.testAgent(EnvironmentSimulatorTest::environment, () -> {
			ReflexVacuumAgent agent = new ReflexVacuumAgent();
			agent.setAlive(false);
			return agent;
		}, 2, 10), 0.0);
	}
}

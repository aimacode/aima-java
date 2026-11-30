package aima.test.core.unit.environment.vacuum;

import aima.core.agent.Action;
import aima.core.environment.vacuum.RandomWalkVacuumAgent;
import aima.core.environment.vacuum.VacuumEnvironment.LocationState;
import aima.core.environment.vacuum.VacuumPercept;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static aima.core.environment.vacuum.MazeVacuumEnvironment.*;

/**
 * @author Donato Meoli
 */
public class RandomWalkVacuumAgentTest {

	private static VacuumPercept percept(LocationState state, boolean up, boolean left, boolean down,
			boolean right) {
		VacuumPercept p = new VacuumPercept("1", state);
		p.setAttribute(ATT_CAN_MOVE_UP, up);
		p.setAttribute(ATT_CAN_MOVE_LEFT, left);
		p.setAttribute(ATT_CAN_MOVE_DOWN, down);
		p.setAttribute(ATT_CAN_MOVE_RIGHT, right);
		return p;
	}

	@Test
	public void testSucksOnDirt() {
		RandomWalkVacuumAgent agent = new RandomWalkVacuumAgent();
		for (int i = 0; i < 20; i++)
			Assert.assertEquals(Optional.of(ACTION_SUCK),
					agent.act(percept(LocationState.Dirty, true, true, true, true)));
	}

	@Test
	public void testAvoidsObstacles() {
		RandomWalkVacuumAgent agent = new RandomWalkVacuumAgent();
		// only the move to the right is free
		for (int i = 0; i < 50; i++)
			Assert.assertEquals(Optional.of(ACTION_MOVE_RIGHT),
					agent.act(percept(LocationState.Clean, false, false, false, true)));
	}

	@Test
	public void testWalksAtRandom() {
		RandomWalkVacuumAgent agent = new RandomWalkVacuumAgent();
		Set<Action> moves = new HashSet<>();
		for (int i = 0; i < 200; i++)
			moves.add(agent.act(percept(LocationState.Clean, true, true, true, true)).get());
		Assert.assertTrue(moves.contains(ACTION_MOVE_UP));
		Assert.assertTrue(moves.contains(ACTION_MOVE_LEFT));
		Assert.assertTrue(moves.contains(ACTION_MOVE_DOWN));
		Assert.assertTrue(moves.contains(ACTION_MOVE_RIGHT));
		Assert.assertFalse(moves.contains(ACTION_SUCK));
	}
}

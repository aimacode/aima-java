package aima.test.core.unit.environment.wumpusworld;

import aima.core.environment.wumpusworld.ProbabilisticWumpusAgent;
import aima.core.environment.wumpusworld.Room;
import aima.core.environment.wumpusworld.WumpusCave;
import aima.core.environment.wumpusworld.WumpusEnvironment;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

/**
 * @author Donato Meoli
 */
public class ProbabilisticWumpusAgentTest {

	@Test
	public void testDangerOfFigure13_5() {
		// breezes in [1,2] and [2,1], no stench: the situation of Figure 13.5
		WumpusCave cave = new WumpusCave(4, 4);
		cave.setPit(new Room(2, 2), true);
		cave.setWumpus(new Room(4, 4));
		cave.setGold(new Room(4, 1));
		WumpusEnvironment env = new WumpusEnvironment(cave);
		ProbabilisticWumpusAgent agent = new ProbabilisticWumpusAgent(4, 0.2);
		env.addAgent(agent);
		for (int step = 0; step < 50 && agent.getObservations().size() < 3; step++)
			env.step();
		Assert.assertEquals(3, agent.getObservations().size());
		Map<Room, Double> danger = agent.danger();
		// P(P[1,3] | known, b) = 0.31 and P(P[2,2] | known, b) = 0.86 (Section 13.6)
		Assert.assertEquals(0.31, danger.get(new Room(1, 3)), 0.005);
		Assert.assertEquals(0.86, danger.get(new Room(2, 2)), 0.005);
		Assert.assertEquals(0.31, danger.get(new Room(3, 1)), 0.005);
		Assert.assertEquals(0, danger.get(new Room(1, 1)), 0);
		// so the agent risks [1,3] or [3,1], not [2,2]
		for (int step = 0; step < 20 && agent.getRisks().isEmpty(); step++)
			env.step();
		Assert.assertNotEquals(new Room(2, 2), agent.getRisks().get(0));
	}
}

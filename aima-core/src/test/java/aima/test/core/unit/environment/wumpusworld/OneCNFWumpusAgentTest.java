package aima.test.core.unit.environment.wumpusworld;

import aima.core.environment.wumpusworld.OneCNFWumpusAgent;
import aima.core.environment.wumpusworld.Room;
import aima.core.environment.wumpusworld.WumpusAction;
import aima.core.environment.wumpusworld.WumpusCave;
import aima.core.environment.wumpusworld.WumpusPercept;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * @author Donato Meoli
 */
public class OneCNFWumpusAgentTest {

	/** Do the pits (bit i of the mask for room i) and the wumpus satisfy the literals and the physics? */
	private static boolean satisfies(int n, List<Room> rooms, int pits, Room w, OneCNFWumpusAgent.Literals l) {
		for (int i = 0; i < rooms.size(); i++) {
			Room r = rooms.get(i);
			boolean pit = (pits >> i & 1) == 1, breeze = false, stench = false;
			for (Room m : OneCNFWumpusAgent.neighbours(r, n)) {
				breeze |= (pits >> rooms.indexOf(m) & 1) == 1;
				stench |= m.equals(w);
			}
			if (l.pits.containsKey(r) && l.pits.get(r) != pit || l.wumpus.containsKey(r) && l.wumpus.get(r) != r.equals(w)
					|| l.breezes.containsKey(r) && l.breezes.get(r) != breeze
					|| l.stenches.containsKey(r) && l.stenches.get(r) != stench)
				return false;
		}
		return true;
	}

	@Test
	public void testEntailedLiteralsAgreeWithModelChecking() {
		int n = 3;
		List<Room> rooms = new ArrayList<>();
		for (int x = 1; x <= n; x++)
			for (int y = 1; y <= n; y++)
				rooms.add(new Room(x, y));
		Random random = new Random(7);
		for (int trial = 0; trial < 30; trial++) {
			// literals perceived in a random world
			int truePits = 0;
			for (int i = 1; i < rooms.size(); i++)
				if (random.nextDouble() < 0.3)
					truePits |= 1 << i;
			Room trueW = rooms.get(1 + random.nextInt(rooms.size() - 1));
			OneCNFWumpusAgent.Literals l = new OneCNFWumpusAgent.Literals();
			l.pits.put(new Room(1, 1), false);
			l.wumpus.put(new Room(1, 1), false);
			List<Room> shuffled = new ArrayList<>(rooms);
			Collections.shuffle(shuffled, random);
			for (Room r : shuffled.subList(0, 3)) {
				boolean b = false, s = false;
				for (Room m : OneCNFWumpusAgent.neighbours(r, n)) {
					b |= (truePits >> rooms.indexOf(m) & 1) == 1;
					s |= m.equals(trueW);
				}
				l.breezes.put(r, b);
				l.stenches.put(r, s);
			}
			OneCNFWumpusAgent.Literals entailed = OneCNFWumpusAgent.entailedLiterals(n, l);
			// a literal is entailed iff it holds in every model
			for (int i = 0; i < rooms.size(); i++) {
				Room r = rooms.get(i);
				boolean pitTrue = false, pitFalse = false, wTrue = false, wFalse = false;
				for (int pits = 0; pits < 1 << rooms.size(); pits++)
					for (Room w : rooms)
						if (satisfies(n, rooms, pits, w, l)) {
							pitTrue |= (pits >> i & 1) == 1;
							pitFalse |= (pits >> i & 1) == 0;
							wTrue |= w.equals(r);
							wFalse |= !w.equals(r);
						}
				Assert.assertEquals(pitTrue && !pitFalse ? Boolean.TRUE : !pitTrue ? Boolean.FALSE : null,
						entailed.pits.get(r));
				Assert.assertEquals(wTrue && !wFalse ? Boolean.TRUE : !wTrue ? Boolean.FALSE : null,
						entailed.wumpus.get(r));
			}
		}
	}

	@Test(expected = IllegalStateException.class)
	public void testInconsistentLiterals() {
		OneCNFWumpusAgent.Literals l = new OneCNFWumpusAgent.Literals();
		l.pits.put(new Room(2, 1), true);
		l.breezes.put(new Room(1, 1), false);
		OneCNFWumpusAgent.entailedLiterals(4, l);
	}

	@Test
	public void testFirstMoves() {
		OneCNFWumpusAgent agent = new OneCNFWumpusAgent(4, false);
		// nothing here: [2,1] is safe, and the agent faces north, so it turns right first
		Assert.assertEquals(WumpusAction.TURN_RIGHT, agent.act(new WumpusPercept()).get());
		Assert.assertTrue(agent.isSafe(new Room(1, 2)) && agent.isSafe(new Room(2, 1)));
		Assert.assertEquals(WumpusAction.FORWARD, agent.act(new WumpusPercept()).get());
		Assert.assertEquals(new Room(2, 1), agent.getLocation());
		// breeze in [2,1]: P[3,1] | P[2,2], lost in 1-CNF
		agent.act(new WumpusPercept().setBreeze());
		Assert.assertNull(agent.getBelief().pits.get(new Room(3, 1)));
		Assert.assertNull(agent.getBelief().pits.get(new Room(2, 2)));
		agent = new OneCNFWumpusAgent(4, true);
		agent.act(new WumpusPercept());
		agent.act(new WumpusPercept());
		agent.act(new WumpusPercept().setBreeze());
		Assert.assertEquals(Boolean.TRUE, agent.getBelief().breezes.get(new Room(2, 1)));
	}

	@Test
	public void testRandomCave() {
		for (int seed = 0; seed < 50; seed++) {
			WumpusCave cave = WumpusCave.createRandom(4, 4, 0.2, new Random(seed));
			Assert.assertFalse(cave.isPit(new Room(1, 1)));
			Assert.assertNotEquals(new Room(1, 1), cave.getWumpus());
			Assert.assertNotEquals(new Room(1, 1), cave.getGold());
			Assert.assertTrue(cave.getAllRooms().contains(cave.getWumpus()));
			Assert.assertTrue(cave.getAllRooms().contains(cave.getGold()));
		}
	}
}

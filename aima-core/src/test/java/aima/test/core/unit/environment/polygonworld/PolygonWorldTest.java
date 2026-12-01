package aima.test.core.unit.environment.polygonworld;

import aima.core.agent.impl.SimpleAgent;
import aima.core.environment.polygonworld.ConvexPolygon;
import aima.core.environment.polygonworld.Point;
import aima.core.environment.polygonworld.PolygonNavigationAgent;
import aima.core.environment.polygonworld.PolygonWorld;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * @author Donato Meoli
 */
public class PolygonWorldTest {
	private final ConvexPolygon square = new ConvexPolygon(
			Arrays.asList(new Point(1, 1), new Point(3, 1), new Point(3, 3), new Point(1, 3)));

	@Test
	public void testPolygon() {
		Assert.assertTrue(square.contains(new Point(2, 2)));
		Assert.assertFalse(square.contains(new Point(1, 2)));
		Assert.assertFalse(square.contains(new Point(4, 2)));
		Assert.assertEquals(0.25, square.entry(new Point(0, 2), new Point(4, 2)).getAsDouble(), 1e-6);
		// touching a side or a vertex is not entering
		Assert.assertFalse(square.entry(new Point(1, 1), new Point(3, 1)).isPresent());
		Assert.assertFalse(square.entry(new Point(0, 0), new Point(1, 1)).isPresent());
	}

	@Test
	public void testWorld() {
		PolygonWorld world = new PolygonWorld(Collections.singletonList(square), new Point(4, 2), 10, 10, 0,
				new Random(1));
		SimpleAgent<List<Point>, Point> agent = new SimpleAgent<>(p -> Optional.empty());
		world.addAgent(agent, new Point(0, 2));
		Assert.assertEquals(Arrays.asList(new Point(1, -1), new Point(1, 1)),
				sortedByY(world.getPerceptSeenBy(agent)));
		// stopped by the square
		world.execute(agent, new Point(4, 0));
		Assert.assertEquals(1, world.getLocation(agent).x(), 1e-6);
		Assert.assertEquals(-1, world.getPerformanceMeasure(agent), 1e-6);
		// at the goal: reward and teleport
		world.setLocation(agent, new Point(4, 2));
		world.execute(agent, new Point(0, 0));
		Assert.assertEquals(1, world.getGoalsReached());
		Assert.assertEquals(999, world.getPerformanceMeasure(agent), 1e-6);
		Assert.assertNotEquals(new Point(4, 2), world.getLocation(agent));
		Assert.assertFalse(square.contains(world.getLocation(agent)));
	}

	private static List<Point> sortedByY(List<Point> points) {
		points.sort((a, b) -> Double.compare(a.y(), b.y()));
		return points;
	}

	@Test
	public void testNavigation() {
		List<ConvexPolygon> obstacles = Collections.singletonList(square);
		List<Point> path = PolygonNavigationAgent.shortestPath(new Point(0, 2), new Point(4, 2), obstacles);
		double cost = 0;
		Point p = new Point(0, 2);
		for (Point q : path) {
			cost += p.distance(q);
			p = q;
		}
		Assert.assertEquals(2 * Math.sqrt(2) + 2, cost, 1e-9);
		PolygonNavigationAgent agent = new PolygonNavigationAgent(obstacles, new Point(4, 2),
				PolygonNavigationAgent.Recovery.REPLAN);
		// from (0, 2) the agent sees the two near vertices; it localises and heads for one
		Point action = agent.act(Arrays.asList(new Point(1, -1), new Point(1, 1))).get();
		Assert.assertEquals(new Point(0, 2), agent.getPosition());
		Assert.assertTrue(Arrays.asList(new Point(1, -1), new Point(1, 1)).contains(action));
	}
}

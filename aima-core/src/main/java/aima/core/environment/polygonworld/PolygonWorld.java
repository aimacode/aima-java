package aima.core.environment.polygonworld;

import aima.core.agent.Agent;
import aima.core.agent.impl.AbstractEnvironment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Exercise 4.12.<br>
 * <br>
 * The navigation problem of exercise 3.9 as an environment: convex polygonal
 * obstacles in a width x height rectangle and a fixed goal. The percept is the
 * list of the positions, relative to the agent, of the visible vertices, and an
 * action is a vector: the agent moves along it until it first meets an
 * obstacle. With probability error the agent ends instead at another visible
 * vertex chosen at random (or does not move, if there is none). An agent at the
 * goal that does the zero vector gains 1000 and is teleported to a random point
 * outside the obstacles; every unit of distance costs 1. The environment counts
 * the goals reached and the distance travelled.
 *
 * @author Donato Meoli
 */
public class PolygonWorld extends AbstractEnvironment<List<Point>, Point> {
	private final List<ConvexPolygon> obstacles;
	private final Point goal;
	private final double width, height, error;
	private final Random random;
	private final Map<Agent<?, ?>, Point> locations = new HashMap<>();
	private int goalsReached;
	private double distance;

	public PolygonWorld(List<ConvexPolygon> obstacles, Point goal, double width, double height, double error,
			Random random) {
		this.obstacles = obstacles;
		this.goal = goal;
		this.width = width;
		this.height = height;
		this.error = error;
		this.random = random;
	}

	public List<ConvexPolygon> getObstacles() {
		return obstacles;
	}

	public Point getGoal() {
		return goal;
	}

	public int getGoalsReached() {
		return goalsReached;
	}

	/** The distance travelled by all the agents. */
	public double getDistance() {
		return distance;
	}

	public Point getLocation(Agent<?, ?> agent) {
		return locations.get(agent);
	}

	public void setLocation(Agent<?, ?> agent, Point location) {
		locations.put(agent, location);
	}

	/** Adds the agent at a random point outside the obstacles. */
	@Override
	public void addAgent(Agent<? super List<Point>, ? extends Point> agent) {
		addAgent(agent, randomLocation());
	}

	public void addAgent(Agent<? super List<Point>, ? extends Point> agent, Point location) {
		super.addAgent(agent);
		locations.put(agent, location);
	}

	/** The vertices of the obstacles that can be seen from p. */
	public List<Point> visibleVertices(Point p) {
		List<Point> result = new ArrayList<>();
		for (ConvexPolygon o : obstacles)
			for (Point v : o.getVertices())
				if (ConvexPolygon.visible(p, v, obstacles))
					result.add(v);
		return result;
	}

	/** A random point of the world that is not inside an obstacle. */
	public Point randomLocation() {
		while (true) {
			Point p = new Point(random.nextDouble() * width, random.nextDouble() * height);
			if (obstacles.stream().noneMatch(o -> o.contains(p)))
				return p;
		}
	}

	/** The visible vertices, relative to the agent. */
	@Override
	public List<Point> getPerceptSeenBy(Agent<?, ?> agent) {
		Point p = locations.get(agent);
		List<Point> percept = new ArrayList<>();
		for (Point v : visibleVertices(p))
			percept.add(v.minus(p));
		return percept;
	}

	@Override
	public void execute(Agent<?, ?> agent, Point action) {
		Point p = locations.get(agent);
		if (action.x() == 0 && action.y() == 0) {
			if (p.distance(goal) < 1e-6) {
				updatePerformanceMeasure(agent, 1000);
				goalsReached++;
				locations.put(agent, randomLocation());
			}
			return;
		}
		Point q = p.plus(action);
		if (random.nextDouble() < error) {
			List<Point> others = new ArrayList<>();
			for (Point v : visibleVertices(p))
				if (v.distance(q) > 1e-6 && !v.equals(p))
					others.add(v);
			q = others.isEmpty() ? p : others.get(random.nextInt(others.size()));
		}
		double t = 1;
		for (ConvexPolygon o : obstacles) {
			java.util.OptionalDouble e = o.entry(p, q);
			if (e.isPresent())
				t = Math.min(t, e.getAsDouble());
		}
		Point destination = t == 1 ? q : new Point(p.x() + t * (q.x() - p.x()), p.y() + t * (q.y() - p.y()));
		double travelled = p.distance(destination);
		updatePerformanceMeasure(agent, -travelled);
		distance += travelled;
		locations.put(agent, destination);
	}
}

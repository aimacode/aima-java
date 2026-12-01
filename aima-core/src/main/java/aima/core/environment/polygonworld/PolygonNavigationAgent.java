package aima.core.environment.polygonworld;

import aima.core.agent.impl.SimpleAgent;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.AStarSearch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Exercise 4.12.<br>
 * <br>
 * A problem-solving agent for the {@link PolygonWorld}. It knows the obstacles
 * and the goal but not its own position, which it finds by matching the
 * percept (the visible vertices, relative to itself) with the map; it then
 * follows the shortest path to the goal, and at the goal does the zero vector.
 * When it finds itself where it did not plan to be (a motion error), it
 * recovers by one of three schemes: BACK goes back to where the failed move
 * started and resumes the old plan, ROUTE heads for the closest point of the
 * old route and resumes from there, and REPLAN plans a new route to the goal.
 * The agent writes its commentary in a log.
 *
 * @author Donato Meoli
 */
public class PolygonNavigationAgent extends SimpleAgent<List<Point>, Point> {

	public enum Recovery {
		BACK, ROUTE, REPLAN
	}

	private static final double TOLERANCE = 1e-6;
	private final List<ConvexPolygon> obstacles;
	private final Point goal;
	private final Recovery recovery;
	private final List<Point> vertices = new ArrayList<>();
	private List<Point> route = new ArrayList<>();
	private Point position, expected, previous;
	private final List<String> log = new ArrayList<>();

	public PolygonNavigationAgent(List<ConvexPolygon> obstacles, Point goal, Recovery recovery) {
		this.obstacles = obstacles;
		this.goal = goal;
		this.recovery = recovery;
		for (ConvexPolygon o : obstacles)
			vertices.addAll(o.getVertices());
	}

	/**
	 * The shortest path between two points among the obstacles: the states are
	 * the points, the goal and the vertices, and an action goes straight to a
	 * visible one (exercise 3.9).
	 */
	public static GeneralProblem<Point, Point> problem(Point start, Point goal, List<ConvexPolygon> obstacles) {
		List<Point> points = new ArrayList<>(Collections.singletonList(goal));
		for (ConvexPolygon o : obstacles)
			points.addAll(o.getVertices());
		return new GeneralProblem<>(start, s -> {
			List<Point> actions = new ArrayList<>();
			for (Point q : points)
				if (!q.equals(s) && ConvexPolygon.visible(s, q, obstacles))
					actions.add(q);
			return actions;
		}, (s, q) -> q, goal::equals, (s, q, t) -> s.distance(t));
	}

	/** The points after start on the shortest path from start to goal (empty if there is none). */
	public static List<Point> shortestPath(Point start, Point goal, List<ConvexPolygon> obstacles) {
		return new AStarSearch<Point, Point>(new GraphSearch<>(), n -> n.getState().distance(goal))
				.findActions(problem(start, goal, obstacles)).orElse(new ArrayList<>());
	}

	public Point getPosition() {
		return position;
	}

	public List<String> getLog() {
		return log;
	}

	/**
	 * Localises: the position p such that the vertices visible from p, relative
	 * to p, are exactly the percept (each location is assumed to have a different
	 * view).
	 */
	public Point localise(List<Point> percept) {
		if (percept.isEmpty())
			return position;
		List<Point> seen = sorted(percept);
		for (Point v : vertices) {
			Point p = v.minus(seen.get(0));
			List<Point> view = new ArrayList<>();
			for (Point w : vertices)
				if (ConvexPolygon.visible(p, w, obstacles))
					view.add(w.minus(p));
			view = sorted(view);
			boolean same = view.size() == seen.size();
			for (int i = 0; same && i < view.size(); i++)
				same = view.get(i).distance(seen.get(i)) < TOLERANCE;
			if (same)
				return p;
		}
		return position;
	}

	private static List<Point> sorted(List<Point> points) {
		List<Point> result = new ArrayList<>(points);
		result.sort((a, b) -> Math.abs(a.x() - b.x()) > TOLERANCE ? Double.compare(a.x(), b.x())
				: Double.compare(a.y(), b.y()));
		return result;
	}

	private static boolean at(Point p, Point q) {
		return q != null && p.distance(q) < TOLERANCE;
	}

	/** Rebuilds the route after a motion error, by the chosen scheme. */
	private void recover() {
		List<Point> old = new ArrayList<>(Collections.singletonList(expected));
		old.addAll(route);
		if (recovery == Recovery.BACK) {
			route = shortestPath(position, previous, obstacles);
			route.addAll(old);
		} else if (recovery == Recovery.ROUTE) {
			int closest = 0;
			for (int i = 1; i < old.size(); i++)
				if (position.distance(old.get(i)) < position.distance(old.get(closest)))
					closest = i;
			route = shortestPath(position, old.get(closest), obstacles);
			route.addAll(old.subList(closest + 1, old.size()));
		} else
			route = shortestPath(position, goal, obstacles);
		log.add("motion error: at " + position + " instead of " + expected + ", " + recovery);
	}

	@Override
	public Optional<Point> act(List<Point> percept) {
		position = localise(percept);
		if (at(position, goal)) {
			log.add("at the goal");
			route = new ArrayList<>();
			expected = null;
			return Optional.of(new Point(0, 0));
		}
		if (expected != null && !at(position, expected))
			recover();
		if (route.isEmpty()) {
			log.add("localised at " + position + ", planning");
			route = shortestPath(position, goal, obstacles);
		}
		previous = position;
		expected = route.remove(0);
		return Optional.of(expected.minus(position));
	}
}

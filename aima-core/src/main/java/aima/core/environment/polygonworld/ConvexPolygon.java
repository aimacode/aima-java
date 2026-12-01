package aima.core.environment.polygonworld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalDouble;

/**
 * A convex polygonal obstacle, given by its vertices in order (clockwise or
 * counterclockwise). Touching a side or a vertex does not count as entering
 * it.
 *
 * @author Donato Meoli
 */
public class ConvexPolygon {
	private static final double EPS = 1e-9;
	private final List<Point> vertices;
	private final int orientation;

	public ConvexPolygon(List<Point> vertices) {
		this.vertices = Collections.unmodifiableList(new ArrayList<>(vertices));
		double area = 0;
		for (int i = 0; i < vertices.size(); i++) {
			Point a = vertices.get(i), b = vertices.get((i + 1) % vertices.size());
			area += a.x() * b.y() - b.x() * a.y();
		}
		orientation = area > 0 ? 1 : -1;
	}

	public List<Point> getVertices() {
		return vertices;
	}

	/**
	 * @return the fraction t of the segment p -> q at which it first enters the
	 *         interior of the polygon, or empty if it never does.
	 */
	public OptionalDouble entry(Point p, Point q) {
		// p + t (q - p) is inside iff a + t b > 0 for every side (Cyrus-Beck clipping)
		double dx = q.x() - p.x(), dy = q.y() - p.y(), lo = 0, hi = 1;
		for (int i = 0; i < vertices.size(); i++) {
			Point v1 = vertices.get(i), v2 = vertices.get((i + 1) % vertices.size());
			double ex = v2.x() - v1.x(), ey = v2.y() - v1.y();
			double a = orientation * (ex * (p.y() - v1.y()) - ey * (p.x() - v1.x()));
			double b = orientation * (ex * dy - ey * dx);
			if (Math.abs(b) < 1e-12) {
				if (a <= EPS)
					return OptionalDouble.empty();
			} else if (b > 0)
				lo = Math.max(lo, (EPS - a) / b);
			else
				hi = Math.min(hi, (EPS - a) / b);
		}
		return lo < hi - EPS ? OptionalDouble.of(lo) : OptionalDouble.empty();
	}

	/** Is the point strictly inside the polygon? */
	public boolean contains(Point p) {
		for (int i = 0; i < vertices.size(); i++) {
			Point v1 = vertices.get(i), v2 = vertices.get((i + 1) % vertices.size());
			if (orientation * ((v2.x() - v1.x()) * (p.y() - v1.y()) - (v2.y() - v1.y()) * (p.x() - v1.x())) <= EPS)
				return false;
		}
		return true;
	}

	/** Can one go from p to q in a straight line without entering any of the obstacles? */
	public static boolean visible(Point p, Point q, List<ConvexPolygon> obstacles) {
		for (ConvexPolygon o : obstacles)
			if (o.entry(p, q).isPresent())
				return false;
		return true;
	}
}

package aima.core.environment.polygonworld;

/**
 * A point (or a vector) of the plane, with exact equality so that it can be a
 * search state.
 *
 * @author Donato Meoli
 */
public record Point(double x, double y) {

	public Point plus(Point v) {
		return new Point(x + v.x, y + v.y);
	}

	public Point minus(Point p) {
		return new Point(x - p.x, y - p.y);
	}

	public double distance(Point p) {
		return Math.hypot(x - p.x, y - p.y);
	}
}

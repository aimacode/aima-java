package aima.core.robotics;

import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Exercises 25.3 and
 * 25.4.<br>
 * <br>
 * The configuration space of two square blocks of side 2: A slides along the
 * x-axis and B along the y-axis, both between -limit and limit, and a
 * configuration (x, y) gives the centres of A, at (x, 0), and of B, at (0, y).
 * The blocks may touch but not overlap. The space is discretised with the given
 * step, and hill climbing descends the potential, which by default is that of
 * exercise 25.4: D(A, Goal)<sup>2</sup> + D(B, Goal)<sup>2</sup> + 1 / D(A,
 * B)<sup>2</sup>.
 *
 * @author Donato Meoli
 */
public class SlidingManipulators {

	/** A configuration (x, y): A at (x, 0) and B at (0, y); also a move (dx, dy). */
	public record Configuration(double x, double y) {
		public Configuration plus(Configuration m) {
			return new Configuration(x + m.x, y + m.y);
		}
	}

	private final Configuration goal;
	private final double step, limit;
	private final ToDoubleFunction<Configuration> potential;

	/** The manipulators with the default potential, a step of 0.5 and rods from -10 to 10. */
	public SlidingManipulators(Configuration goal) {
		this(goal, 0.5, 10, null);
	}

	/** A null potential stands for the default one. */
	public SlidingManipulators(Configuration goal, double step, double limit,
			ToDoubleFunction<Configuration> potential) {
		this.goal = goal;
		this.step = step;
		this.limit = limit;
		this.potential = potential != null ? potential : this::defaultPotential;
	}

	/** The blocks do not overlap (touching is allowed). */
	public static boolean isFree(Configuration c) {
		return Math.abs(c.x()) >= 2 || Math.abs(c.y()) >= 2;
	}

	/** The distance between the closest points of A and B. */
	public static double blocksDistance(Configuration c) {
		return Math.hypot(Math.max(0, Math.abs(c.x()) - 2), Math.max(0, Math.abs(c.y()) - 2));
	}

	/** D(A, Goal)^2 + D(B, Goal)^2 + 1 / D(A, B)^2, infinite when the blocks touch. */
	public double defaultPotential(Configuration c) {
		double d = blocksDistance(c);
		return Math.pow(c.x() - goal.x(), 2) + Math.pow(c.y() - goal.y(), 2)
				+ (d > 0 ? 1 / (d * d) : Double.POSITIVE_INFINITY);
	}

	/** Hill climbing maximises, so the value is minus the potential. */
	public double value(Configuration c) {
		return -potential.applyAsDouble(c);
	}

	/** Moves of A or B by one step, staying on the rods and in free space. */
	public List<Configuration> actions(Configuration c) {
		List<Configuration> result = new ArrayList<>();
		for (Configuration m : new Configuration[] { new Configuration(step, 0), new Configuration(-step, 0),
				new Configuration(0, step), new Configuration(0, -step) }) {
			Configuration next = c.plus(m);
			if (Math.abs(next.x()) <= limit && Math.abs(next.y()) <= limit && isFree(next))
				result.add(m);
		}
		return result;
	}

	/** The problem of reaching the goal from the start. */
	public Problem<Configuration, Configuration> problem(Configuration start) {
		return new GeneralProblem<>(start, this::actions, Configuration::plus, goal::equals);
	}
}

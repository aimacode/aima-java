package aima.core.environment.grid;

import aima.core.search.framework.Node;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.util.datastructure.XYLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Shortest-path finding on a two-dimensional grid, the GridProblem of
 * aima-python. A state is the cell (x, y), with 0 &le; x &lt; width and 0 &le;
 * y &lt; height; the agent steps between the cells which are on the grid and are
 * not obstacles, 4-connected by default or 8-connected with
 * {@link GridDirection#EIGHT}. Every step costs 1, and {@link #h(Node)} gives
 * the Manhattan distance to the goal, which is admissible for the 4-connected
 * grid.
 *
 * @author Donato Meoli
 */
public class GridProblem extends GeneralProblem<XYLocation, GridDirection> {

	private final XYLocation goal;
	private final int width;
	private final int height;
	private final Set<XYLocation> obstacles;
	private final List<GridDirection> directions;

	public GridProblem(XYLocation initial, XYLocation goal, int width, int height,
			Collection<XYLocation> obstacles) {
		this(initial, goal, width, height, obstacles, GridDirection.FOUR);
	}

	public GridProblem(XYLocation initial, XYLocation goal, int width, int height, Collection<XYLocation> obstacles,
			List<GridDirection> directions) {
		super(initial, null, null, Predicate.isEqual(goal));
		this.goal = goal;
		this.width = width;
		this.height = height;
		this.obstacles = new HashSet<>(obstacles);
		this.directions = directions;
	}

	/** Returns true if the cell is on the grid and is not an obstacle. */
	public boolean isPassable(XYLocation cell) {
		return cell.getX() >= 0 && cell.getX() < width && cell.getY() >= 0 && cell.getY() < height
				&& !obstacles.contains(cell);
	}

	@Override
	public List<GridDirection> getActions(XYLocation state) {
		List<GridDirection> result = new ArrayList<>();
		for (GridDirection d : directions)
			if (isPassable(d.apply(state)))
				result.add(d);
		return result;
	}

	@Override
	public XYLocation getResult(XYLocation state, GridDirection action) {
		return action.apply(state);
	}

	/** The Manhattan distance from the state of the node to the goal. */
	public double h(Node<XYLocation, GridDirection> node) {
		XYLocation cell = node.getState();
		return Math.abs(cell.getX() - goal.getX()) + Math.abs(cell.getY() - goal.getY());
	}
}

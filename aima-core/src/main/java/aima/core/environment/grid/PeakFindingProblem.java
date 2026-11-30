package aima.core.environment.grid;

import aima.core.search.framework.Node;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.util.datastructure.XYLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * The problem of finding the highest peak in a limited grid, the
 * PeakFindingProblem of aima-python on which it tests the local search
 * algorithms of Section 4.1 of the book. A state is the cell (x, y), with 0
 * &le; x &lt; rows and 0 &le; y &lt; columns, whose value is grid[x][y]; the
 * moves are the directions which stay within the grid. No state is a goal: the
 * problem is meant for local search, which returns the local maximum it
 * reaches. {@link #value(Node)} is the evaluation function to climb.
 *
 * @author Donato Meoli
 */
public class PeakFindingProblem extends GeneralProblem<XYLocation, GridDirection> {

	private final double[][] grid;
	private final List<GridDirection> directions;

	public PeakFindingProblem(XYLocation initial, double[][] grid) {
		this(initial, grid, GridDirection.FOUR);
	}

	public PeakFindingProblem(XYLocation initial, double[][] grid, List<GridDirection> directions) {
		super(initial, null, null, state -> false);
		if (grid.length == 0 || grid[0].length == 0)
			throw new IllegalArgumentException("The grid must not be empty.");
		this.grid = grid;
		this.directions = directions;
	}

	/** The value of a cell. */
	public double value(XYLocation cell) {
		return grid[cell.getX()][cell.getY()];
	}

	/** The value of the state of a node, the evaluation function to maximize. */
	public double value(Node<XYLocation, GridDirection> node) {
		return value(node.getState());
	}

	@Override
	public List<GridDirection> getActions(XYLocation state) {
		List<GridDirection> result = new ArrayList<>();
		for (GridDirection d : directions)
			if (isInside(d.apply(state)))
				result.add(d);
		return result;
	}

	@Override
	public XYLocation getResult(XYLocation state, GridDirection action) {
		return action.apply(state);
	}

	private boolean isInside(XYLocation cell) {
		return cell.getX() >= 0 && cell.getX() < grid.length && cell.getY() >= 0 && cell.getY() < grid[0].length;
	}
}

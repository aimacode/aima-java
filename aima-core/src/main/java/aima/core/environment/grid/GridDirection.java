package aima.core.environment.grid;

import aima.core.util.datastructure.XYLocation;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A move on a two-dimensional grid of cells, as the directions4 and directions8
 * of aima-python's search module: W, N, E and S, and, for the 8-connected grid,
 * also NW, NE, SE and SW. The cell (x, y) has (x, y + 1) to the north.
 *
 * @author Donato Meoli
 */
public enum GridDirection {
	W(-1, 0), N(0, 1), E(1, 0), S(0, -1), NW(-1, 1), NE(1, 1), SE(1, -1), SW(-1, -1);

	/** The 4-connected moves, in the order of aima-python's directions4. */
	public static final List<GridDirection> FOUR = Collections.unmodifiableList(Arrays.asList(W, N, E, S));

	/** The 8-connected moves, in the order of aima-python's directions8. */
	public static final List<GridDirection> EIGHT = Collections.unmodifiableList(Arrays.asList(values()));

	private final int dx;
	private final int dy;

	GridDirection(int dx, int dy) {
		this.dx = dx;
		this.dy = dy;
	}

	public int getDx() {
		return dx;
	}

	public int getDy() {
		return dy;
	}

	/** Returns the cell reached from the given cell with this move. */
	public XYLocation apply(XYLocation cell) {
		return new XYLocation(cell.getX() + dx, cell.getY() + dy);
	}
}

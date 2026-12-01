package aima.test.core.unit.environment.grid;

import aima.core.environment.grid.GridDirection;
import aima.core.environment.grid.GridProblem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.AStarSearch;
import aima.core.search.uninformed.BreadthFirstSearch;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author Donato Meoli
 */
public class GridProblemTest {

	private static XYLocation at(int x, int y) {
		return new XYLocation(x, y);
	}

	@Test
	public void testGoesAroundTheWall() {
		List<XYLocation> walls = new ArrayList<>();
		for (int y = 0; y < 4; y++)
			walls.add(at(2, y));
		GridProblem problem = new GridProblem(at(0, 0), at(4, 0), 5, 5, walls);
		List<GridDirection> astar = new AStarSearch<>(new GraphSearch<XYLocation, GridDirection>(), problem::h)
				.findActions(problem).get();
		List<GridDirection> bfs = new BreadthFirstSearch<XYLocation, GridDirection>().findActions(problem).get();
		Assert.assertEquals(12, astar.size());
		Assert.assertEquals(12, bfs.size());
		XYLocation state = problem.getInitialState();
		for (GridDirection d : astar) {
			state = problem.getResult(state, d);
			Assert.assertTrue(problem.isPassable(state));
		}
		Assert.assertEquals(at(4, 0), state);
		GridProblem boxed = new GridProblem(at(0, 0), at(4, 4), 5, 5, Arrays.asList(at(3, 4), at(4, 3)));
		Assert.assertFalse(new AStarSearch<>(new GraphSearch<XYLocation, GridDirection>(), boxed::h)
				.findActions(boxed).isPresent());
	}

	@Test
	public void testEightConnectedGrid() {
		GridProblem problem = new GridProblem(at(0, 0), at(3, 3), 4, 4, new ArrayList<>(), GridDirection.EIGHT);
		Assert.assertEquals(3, problem.getActions(at(0, 0)).size());
		List<GridDirection> bfs = new BreadthFirstSearch<XYLocation, GridDirection>().findActions(problem).get();
		Assert.assertEquals(3, bfs.size());
	}

	// edge cases

	@Test
	public void testStartIsGoal() {
		GridProblem problem = new GridProblem(at(1, 1), at(1, 1), 3, 3, new ArrayList<>());
		Assert.assertEquals(new ArrayList<GridDirection>(),
				new BreadthFirstSearch<XYLocation, GridDirection>().findActions(problem).get());
	}

	@Test
	public void testSingleCellGrid() {
		GridProblem problem = new GridProblem(at(0, 0), at(0, 0), 1, 1, new ArrayList<>());
		Assert.assertTrue(problem.getActions(at(0, 0)).isEmpty());
		Assert.assertFalse(problem.isPassable(at(1, 0)));
	}
}

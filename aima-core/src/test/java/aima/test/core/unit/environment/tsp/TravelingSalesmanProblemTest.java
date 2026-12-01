package aima.test.core.unit.environment.tsp;

import aima.core.environment.tsp.TravelingSalesmanProblem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.AStarSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

/**
 * @author Donato Meoli
 */
public class TravelingSalesmanProblemTest {

	@Test
	public void testShortestTour() {
		TravelingSalesmanProblem tsp = new TravelingSalesmanProblem(
				new double[][] { { 0, 0 }, { 0, 1 }, { 1, 1 }, { 1, 0 }, { 0.5, 2 } });
		List<Integer> actions = new AStarSearch<>(new GraphSearch<List<Integer>, Integer>(),
				tsp::h).findActions(tsp).get();
		List<Integer> tour = tsp.getInitialState();
		for (Integer city : actions)
			tour = tsp.getResult(tour, city);
		Assert.assertTrue(tsp.testGoal(tour));
		Assert.assertEquals(0, (int) tour.get(0));
		Assert.assertEquals(0, (int) tour.get(tour.size() - 1));
		Assert.assertEquals(new TreeSet<>(Arrays.asList(0, 1, 2, 3, 4)), new TreeSet<>(tour));
		Assert.assertEquals(3 + Math.sqrt(5), tsp.length(tour), 1e-9);
		// the heuristic is the weight of the spanning tree of the unvisited cities
		Assert.assertEquals(2.0, tsp.h(Arrays.asList(0, 4)), 1e-9);
		Assert.assertEquals(0.0, tsp.h(Arrays.asList(0, 1, 2, 3, 4)), 1e-9);
	}

	// edge cases

	@Test
	public void testTwoCities() {
		TravelingSalesmanProblem tsp = new TravelingSalesmanProblem(new double[][] { { 0, 0 }, { 3, 4 } });
		List<Integer> actions = new AStarSearch<>(new GraphSearch<List<Integer>, Integer>(), tsp::h)
				.findActions(tsp).get();
		List<Integer> tour = tsp.getInitialState();
		for (Integer city : actions)
			tour = tsp.getResult(tour, city);
		Assert.assertTrue(tsp.testGoal(tour));
		// there and back
		Assert.assertEquals(10.0, tsp.length(tour), 1e-9);
	}
	@Test
	public void testASingleCity() {
		// the tour goes back to the only city at once, and has length 0
		TravelingSalesmanProblem tsp = new TravelingSalesmanProblem(new double[][] { { 2, 3 } });
		Assert.assertEquals(Arrays.asList(0), tsp.getActions(tsp.getInitialState()));
		List<Integer> actions = new AStarSearch<>(new GraphSearch<List<Integer>, Integer>(), tsp::h)
				.findActions(tsp).get();
		Assert.assertEquals(Arrays.asList(0), actions);
		Assert.assertEquals(0.0, tsp.length(Arrays.asList(0, 0)), 0.0);
		Assert.assertEquals(0.0, tsp.h(Arrays.asList(0)), 0.0);
	}
}

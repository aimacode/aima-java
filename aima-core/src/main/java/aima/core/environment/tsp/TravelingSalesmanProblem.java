package aima.core.environment.tsp;

import aima.core.search.framework.Node;
import aima.core.search.framework.problem.GeneralProblem;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 3.2.2 (3rd
 * Edition: Section 3.2.2, page 74).<br>
 * <br>
 * The traveling salesperson problem, the TravelingSalesman of aima-python: the
 * shortest tour which starts from city 0, visits every city exactly once and
 * returns to city 0. A state is the list of the cities visited so far, an
 * action is the city visited next (a city not yet visited, or city 0 once all
 * the cities are visited), and its cost is the Euclidean distance between the
 * two cities. {@link #h(Node)} gives the total weight of the minimum spanning
 * tree of the cities not yet visited (the MST heuristic of the exercises of
 * chapter 3), computed with Kruskal's algorithm; it underestimates the cost of
 * the rest of the tour, so it is admissible.
 *
 * @author Donato Meoli
 */
public class TravelingSalesmanProblem extends GeneralProblem<List<Integer>, Integer> {

	private final double[][] distances;
	private final int count;

	/**
	 * @param coordinates the coordinates of the cities, one row (x, y) for each city.
	 */
	public TravelingSalesmanProblem(double[][] coordinates) {
		super(List.of(0), null, null, null);
		count = coordinates.length;
		distances = new double[count][count];
		for (int i = 0; i < count; i++)
			for (int j = 0; j < count; j++)
				distances[i][j] = Math.hypot(coordinates[i][0] - coordinates[j][0],
						coordinates[i][1] - coordinates[j][1]);
	}

	/** The number of cities. */
	public int getCount() {
		return count;
	}

	/** The distance between two cities. */
	public double getDistance(int city1, int city2) {
		return distances[city1][city2];
	}

	/** The total length of the path through the cities of the tour, in order. */
	public double length(List<Integer> tour) {
		double total = 0;
		for (int i = 0; i + 1 < tour.size(); i++)
			total += distances[tour.get(i)][tour.get(i + 1)];
		return total;
	}

	@Override
	public List<Integer> getActions(List<Integer> tour) {
		List<Integer> result = new ArrayList<>();
		if (tour.size() == count)
			result.add(tour.get(0));
		else if (tour.size() < count)
			result.addAll(unvisited(tour));
		return result;
	}

	@Override
	public List<Integer> getResult(List<Integer> tour, Integer city) {
		List<Integer> result = new ArrayList<>(tour);
		result.add(city);
		return result;
	}

	@Override
	public boolean testGoal(List<Integer> tour) {
		return tour.size() == count + 1 && tour.get(0).equals(tour.get(count));
	}

	@Override
	public double getStepCosts(List<Integer> tour, Integer city, List<Integer> next) {
		return distances[tour.get(tour.size() - 1)][city];
	}

	/** The weight of the minimum spanning tree of the cities not visited by the tour. */
	public double h(List<Integer> tour) {
		List<Integer> cities = unvisited(tour);
		// Kruskal's algorithm on the complete graph of the unvisited cities
		List<int[]> edges = new ArrayList<>();
		for (int u : cities)
			for (int v : cities)
				if (u < v)
					edges.add(new int[] { u, v });
		edges.sort(Comparator.comparingDouble(e -> distances[e[0]][e[1]]));
		int[] parent = new int[count];
		for (int i = 0; i < count; i++)
			parent[i] = i;
		double weight = 0;
		for (int[] e : edges) {
			int ru = find(parent, e[0]);
			int rv = find(parent, e[1]);
			if (ru != rv) {
				parent[ru] = rv;
				weight += distances[e[0]][e[1]];
			}
		}
		return weight;
	}

	/** The MST heuristic of the state of a node. */
	public double h(Node<List<Integer>, Integer> node) {
		return h(node.getState());
	}

	private List<Integer> unvisited(List<Integer> tour) {
		List<Integer> cities = new ArrayList<>();
		for (int city = 0; city < count; city++)
			if (!tour.contains(city))
				cities.add(city);
		return cities;
	}

	private static int find(int[] parent, int x) {
		while (parent[x] != x) {
			parent[x] = parent[parent[x]];
			x = parent[x];
		}
		return x;
	}
}

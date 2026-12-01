package aima.core.probability.example;

import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.hmm.impl.HMM;
import aima.core.probability.util.RandVar;
import aima.core.util.math.Matrix;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 15.3.2.<br>
 * <br>
 * The localisation HMM of the vacuum robot in a maze, given as rows of text
 * where '#' is a wall. A cell is the list [row, column], north is up, and the
 * sensor reports a wall bit per heading (N, S, W, E), each wrong with
 * probability epsilon; the evidence is the list of the four bits. The
 * transition model follows the policy of the robot:
 * <ul>
 * <li>RANDOM, a move to a neighbouring cell chosen uniformly, as in the book;</li>
 * <li>SOUTHEAST (exercise 15.7), with probability bias a move to the south or
 * east neighbours if there are any, and otherwise a random move;</li>
 * <li>BUMP (exercise 15.8), going straight as long as it can and taking a new
 * heading at random among the free ones when it meets an obstacle; its states
 * are the lists [cell, heading].</li>
 * </ul>
 * The prior is uniform.
 *
 * @author Donato Meoli
 */
public class MazeHMMFactory {

	public enum Policy {
		RANDOM, SOUTHEAST, BUMP
	}

	public static final List<String> HEADINGS = Arrays.asList("N", "S", "W", "E");
	private static final int[][] STEPS = { { -1, 0 }, { 1, 0 }, { 0, -1 }, { 0, 1 } };

	/** The free cells of the maze. */
	public static List<List<Integer>> cells(String[] maze) {
		List<List<Integer>> cells = new ArrayList<>();
		for (int r = 0; r < maze.length; r++)
			for (int c = 0; c < maze[r].length(); c++)
				if (maze[r].charAt(c) != '#')
					cells.add(Arrays.asList(r, c));
		return cells;
	}

	private static List<Integer> move(List<Integer> cell, int heading) {
		return Arrays.asList(cell.get(0) + STEPS[heading][0], cell.get(1) + STEPS[heading][1]);
	}

	private static boolean free(String[] maze, List<Integer> cell, int heading) {
		int r = cell.get(0) + STEPS[heading][0], c = cell.get(1) + STEPS[heading][1];
		return r >= 0 && r < maze.length && c >= 0 && c < maze[r].length() && maze[r].charAt(c) != '#';
	}

	/**
	 * @return the cell of a state of these HMMs, also of the states [k, state]
	 *         of a mixture of them.
	 */
	@SuppressWarnings("unchecked")
	public static List<Integer> cell(Object state) {
		List<Object> s = (List<Object>) state;
		if (s.get(0) instanceof List)
			return (List<Integer>) s.get(0);
		if (s.get(1) instanceof List)
			return cell(s.get(1));
		return (List<Integer>) state;
	}

	@SuppressWarnings("unchecked")
	public static HMM create(String[] maze, double epsilon, Policy policy, double bias) {
		List<List<Integer>> cells = cells(maze);
		List<Object> states = new ArrayList<>();
		for (List<Integer> cell : cells)
			if (policy == Policy.BUMP)
				for (String h : HEADINGS)
					states.add(Arrays.asList(cell, h));
			else
				states.add(cell);
		Map<Object, Integer> index = new HashMap<>();
		for (int i = 0; i < states.size(); i++)
			index.put(states.get(i), i);
		int n = states.size();
		Matrix transition = new Matrix(n, n);
		boolean[][] walls = new boolean[n][4];
		for (int i = 0; i < n; i++) {
			Object s = states.get(i);
			List<Integer> cell = policy == Policy.BUMP ? (List<Integer>) ((List<Object>) s).get(0) : (List<Integer>) s;
			List<Integer> free = new ArrayList<>();
			for (int h = 0; h < 4; h++) {
				walls[i][h] = !free(maze, cell, h);
				if (!walls[i][h])
					free.add(h);
			}
			if (policy == Policy.BUMP) {
				int heading = HEADINGS.indexOf(((List<Object>) s).get(1));
				if (free.contains(heading))
					transition.set(i, index.get(Arrays.asList(move(cell, heading), HEADINGS.get(heading))), 1);
				else
					for (int h : free) {
						int j = index.get(Arrays.asList(move(cell, h), HEADINGS.get(h)));
						transition.set(i, j, transition.get(i, j) + 1.0 / free.size());
					}
				continue;
			}
			List<Integer> southeast = new ArrayList<>();
			for (int h : free)
				if (h == 1 || h == 3)
					southeast.add(h);
			for (int h : free) {
				double p = 1.0 / free.size();
				if (policy == Policy.SOUTHEAST && !southeast.isEmpty())
					p = (1 - bias) / free.size() + (southeast.contains(h) ? bias / southeast.size() : 0);
				int j = index.get(move(cell, h));
				transition.set(i, j, transition.get(i, j) + p);
			}
		}
		Map<Object, Matrix> sensor = new LinkedHashMap<>();
		for (int bits = 0; bits < 16; bits++) {
			List<Boolean> reading = new ArrayList<>();
			for (int h = 0; h < 4; h++)
				reading.add((bits >> (3 - h) & 1) == 0);
			Matrix o = new Matrix(n, n);
			for (int i = 0; i < n; i++) {
				int errors = 0;
				for (int h = 0; h < 4; h++)
					errors += reading.get(h) != walls[i][h] ? 1 : 0;
				o.set(i, i, Math.pow(epsilon, errors) * Math.pow(1 - epsilon, 4 - errors));
			}
			sensor.put(reading, o);
		}
		double[] prior = new double[n];
		Arrays.fill(prior, 1.0 / n);
		return new HMM(new RandVar("Location", new ArbitraryTokenDomain(true, states.toArray())), transition, sensor,
				new Matrix(prior, n));
	}
}

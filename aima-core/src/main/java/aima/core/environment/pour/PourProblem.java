package aima.core.environment.pour;

import aima.core.search.framework.problem.GeneralProblem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The problem of pouring water between jugs to measure out a given level, the
 * PourProblem of aima-python (the water-jug puzzles of the exercises of
 * chapter 3). A state is the list of the levels of the jugs; the actions fill a
 * jug to its capacity, dump it, or pour it into another jug until the first is
 * empty or the second is full. The goal is reached when any jug holds one of
 * the goal levels. Every action costs 1.
 *
 * @author Donato Meoli
 */
public class PourProblem extends GeneralProblem<List<Integer>, PourAction> {

	private final int[] capacities;

	public PourProblem(int[] initial, int[] capacities, Collection<Integer> goals) {
		super(levels(initial), null, null, state -> isGoal(state, new HashSet<>(goals)));
		if (initial.length != capacities.length)
			throw new IllegalArgumentException("There must be a level for each jug.");
		this.capacities = capacities.clone();
	}

	/** Returns the state with the given levels of the jugs. */
	public static List<Integer> levels(int... levels) {
		List<Integer> result = new ArrayList<>();
		for (int level : levels)
			result.add(level);
		return result;
	}

	private static boolean isGoal(List<Integer> state, Set<Integer> goals) {
		for (int level : state)
			if (goals.contains(level))
				return true;
		return false;
	}

	@Override
	public List<PourAction> getActions(List<Integer> state) {
		int n = state.size();
		List<PourAction> result = new ArrayList<>();
		for (int i = 0; i < n; i++)
			if (state.get(i) != capacities[i])
				result.add(new PourAction(PourAction.Kind.FILL, i));
		for (int i = 0; i < n; i++)
			if (state.get(i) != 0)
				result.add(new PourAction(PourAction.Kind.DUMP, i));
		for (int i = 0; i < n; i++)
			for (int j = 0; j < n; j++)
				if (i != j)
					result.add(new PourAction(PourAction.Kind.POUR, i, j));
		return result;
	}

	@Override
	public List<Integer> getResult(List<Integer> state, PourAction action) {
		List<Integer> levels = new ArrayList<>(state);
		int i = action.getFrom();
		int j = action.getTo();
		switch (action.getKind()) {
		case FILL:
			levels.set(i, capacities[i]);
			break;
		case DUMP:
			levels.set(i, 0);
			break;
		default:
			int total = levels.get(i) + levels.get(j);
			if (total <= capacities[j]) {
				levels.set(i, 0);
				levels.set(j, total);
			} else {
				levels.set(i, total - capacities[j]);
				levels.set(j, capacities[j]);
			}
		}
		return levels;
	}

	@Override
	public String toString() {
		return "PourProblem" + Arrays.toString(capacities);
	}
}

package aima.core.gametheory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 18.2.4.<br>
 * <br>
 * Finite games in extensive form with perfect information, as game trees: a
 * leaf holds the payoffs, one per player (the players being numbered from 0),
 * and a decision node holds the player who moves there and the subtree reached
 * by each of its actions. Backward induction solves such a game from the
 * leaves up, and its choices make up a subgame-perfect equilibrium.
 *
 * @param <A>
 *            the type of the actions.
 *
 * @author Donato Meoli
 */
public class ExtensiveFormGame<A> {

	private final double[] payoffs;
	private final int player;
	private final Map<A, ExtensiveFormGame<A>> moves;

	private ExtensiveFormGame(double[] payoffs, int player, Map<A, ExtensiveFormGame<A>> moves) {
		this.payoffs = payoffs;
		this.player = player;
		this.moves = moves;
	}

	/**
	 * @return a leaf with the payoffs of the players.
	 */
	public static <A> ExtensiveFormGame<A> leaf(double... payoffs) {
		return new ExtensiveFormGame<>(payoffs.clone(), -1, null);
	}

	/**
	 * @param player
	 *            the player who chooses the action.
	 * @param moves
	 *            the subtree of each action, in the order in which ties are
	 *            broken.
	 * @return a decision node.
	 */
	public static <A> ExtensiveFormGame<A> decision(int player, Map<A, ExtensiveFormGame<A>> moves) {
		return new ExtensiveFormGame<>(null, player, new LinkedHashMap<>(moves));
	}

	public boolean isLeaf() {
		return moves == null;
	}

	/**
	 * The payoffs of the equilibrium found by backward induction, and the
	 * strategy as a map from the history of each decision node (the list of
	 * the actions that lead to it from the root) to the action chosen there.
	 */
	public static class Solution<A> {
		private final double[] payoffs;
		private final Map<List<A>, A> strategy;

		public Solution(double[] payoffs, Map<List<A>, A> strategy) {
			this.payoffs = payoffs;
			this.strategy = strategy;
		}

		public double[] getPayoffs() {
			return payoffs.clone();
		}

		public Map<List<A>, A> getStrategy() {
			return Collections.unmodifiableMap(strategy);
		}

		/**
		 * @return the actions chosen from the root on.
		 */
		public List<A> getEquilibriumPath() {
			List<A> path = new ArrayList<>();
			while (strategy.containsKey(path)) {
				path.add(strategy.get(new ArrayList<>(path)));
			}
			return path;
		}
	}

	/**
	 * Backward induction: at each decision node the player picks the action
	 * whose subtree gives it the largest payoff (the first such action, on
	 * ties).
	 *
	 * @return the payoffs of the subgame-perfect equilibrium and the strategy
	 *         of the players.
	 */
	public Solution<A> backwardInduction() {
		Map<List<A>, A> strategy = new LinkedHashMap<>();
		double[] payoffs = solve(new ArrayList<A>(), strategy);
		return new Solution<>(payoffs, strategy);
	}

	private double[] solve(List<A> history, Map<List<A>, A> strategy) {
		if (isLeaf()) {
			return payoffs.clone();
		}
		A bestAction = null;
		double[] best = null;
		for (Map.Entry<A, ExtensiveFormGame<A>> move : moves.entrySet()) {
			List<A> next = new ArrayList<>(history);
			next.add(move.getKey());
			double[] value = move.getValue().solve(next, strategy);
			if (best == null || value[player] > best[player]) {
				bestAction = move.getKey();
				best = value;
			}
		}
		strategy.put(history, bestAction);
		return best;
	}
}

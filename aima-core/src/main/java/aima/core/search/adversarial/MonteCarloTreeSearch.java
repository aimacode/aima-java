package aima.core.search.adversarial;

import aima.core.search.framework.GameTree;
import aima.core.search.framework.Metrics;
import aima.core.search.framework.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): page ???.<br>
 *
 * <pre>
 * <code>
 * function MONTE-CARLO-TREE-SEARCH(state) returns an action
 *   tree &larr; NODE(state)
 *   while TIME-REMAINING() do
 *   	leaf &larr; SELECT(tree)
 *   	child &larr; EXPAND(leaf)
 *   	result &larr; SIMULATE(child)
 *   	BACKPROPAGATE(result, child)
 *   return the move in ACTIONS(state) whose node has highest number of playouts
 * </code>
 * </pre>
 *
 * Figure ?.? The Monte Carlo tree search algorithm. A game tree, tree, is initialized, and
 * then we repeat the cycle of SELECT / EXPAND / SIMULATE/ BACKPROPAGATE until we run  out
 * of time, and return the move that led to the node with the highest number of playouts.
 *
 *
 * @author Suyash Jain
 *
 * @param <S>
 *            Type which is used for states in the game.
 * @param <A>
 *            Type which is used for actions in the game.
 * @param <P>
 *            Type which is used for players in the game.
 */

public class MonteCarloTreeSearch<S, A, P> implements AdversarialSearch<S, A> {
	private final int iterations;
	private final Game<S, A, P> game;
	private final Random random;
	private GameTree<S, A> tree;
	
	public MonteCarloTreeSearch(Game<S, A, P> game, int iterations) {
		this(game, iterations, new Random());
	}

	/**
	 * A search whose playouts and tie-breaks are drawn from the given random
	 * generator, so that a seed makes its decisions reproducible.
	 */
	public MonteCarloTreeSearch(Game<S, A, P> game, int iterations, Random random) {
		this.game = game;
		this.iterations = iterations;
		this.random = random;
		tree = new GameTree<>(random);
	}
	
	/**
	 * Each call grows a new tree with the given number of playouts, so that
	 * the search can be reused. A terminal state has no move to choose, and
	 * without playouts (no time remaining) the first legal move is returned.
	 */
	@Override
	public A makeDecision(S state) {
		if (game.isTerminal(state))
			throw new IllegalArgumentException("No move can be made in a terminal state.");
		if (iterations <= 0)
			return game.getActions(state).get(0);
		// tree <-- NODE(state)
		tree = new GameTree<>(random);
		tree.addRoot(state);
		// while TIME-REMAINING() do
		for (int remaining = iterations; remaining > 0; remaining--) {
			// leaf <-- SELECT(tree)
			Node<S, A> leaf = select(tree);
			// child <-- EXPAND(leaf)
			Node<S, A> child = expand(leaf);
			// result <-- SIMULATE(child)
			S result = simulate(child);
			// BACKPROPAGATE(result, child)
			backpropagate(result, child);
		}
		// return the move in ACTIONS(state) whose node has highest number of playouts
		return bestAction(tree.getRoot());
	}
	
	private Node<S, A> select(GameTree<S, A> gameTree) {
		Node<S, A> node = gameTree.getRoot();
		while (!game.isTerminal(node.getState()) && isNodeFullyExpanded(node)) {
			node = gameTree.getChildWithMaxUCT(node);
		}
		return node;
	}
	
	private Node<S, A> expand(Node<S, A> leaf) {
		if (game.isTerminal(leaf.getState()))
			return leaf;
		else
			return randomlySelectUnvisitedChild(leaf);
	}
	
	/** The terminal state of a random playout from the node. */
	private S simulate(Node<S, A> node) {
		S state = node.getState();
		while (!game.isTerminal(state)) {
			List<A> actions = game.getActions(state);
			state = game.getResult(state, actions.get(random.nextInt(actions.size())));
		}
		return state;
	}
	
	/**
	 * Adds the playout to the node and its ancestors. The wins of a node are
	 * those of the player who moved into it, the player to move at its parent,
	 * so that SELECT takes at each node the side of the player to move there.
	 */
	private void backpropagate(S result, Node<S, A> node) {
		Node<S, A> parent = tree.getParent(node);
		tree.updateStats(parent == null ? 0 : reward(result, game.getPlayer(parent.getState())), node);
		if (parent != null) backpropagate(result, parent);
	}

	/** 1 if the player has the largest utility in the terminal state, 0.5 if tied, else 0. */
	private double reward(S terminal, P player) {
		double mine = game.getUtility(terminal, player);
		double best = Double.NEGATIVE_INFINITY;
		for (P other : game.getPlayers())
			if (!other.equals(player))
				best = Math.max(best, game.getUtility(terminal, other));
		return mine > best ? 1 : mine == best ? 0.5 : 0;
	}
	
	private A bestAction(Node<S, A> root) {
		Node<S, A> bestChild = tree.getChildWithMaxPlayouts(root);
		for (A a : game.getActions(root.getState())) {
			S result = game.getResult(root.getState(), a);
			if (result.equals(bestChild.getState())) return a;
		}
		return null;
	}
	
	private boolean isNodeFullyExpanded(Node<S, A> node) {
		List<S> visitedChildren = tree.getVisitedChildren(node);
		for (A a : game.getActions(node.getState())) {
			S result = game.getResult(node.getState(), a);
			if (!visitedChildren.contains(result)) {
				return false;
			}
		}
		return true;
	}
	
	
	private Node<S, A> randomlySelectUnvisitedChild(Node<S, A> node) {
		List<S> unvisitedChildren = new ArrayList<>();
		List<S> visitedChildren = tree.getVisitedChildren(node);
		for (A a : game.getActions(node.getState())) {
			S result = game.getResult(node.getState(), a);
			if (!visitedChildren.contains(result)) unvisitedChildren.add(result);
		}
		return tree.addChild(node, unvisitedChildren.get(random.nextInt(unvisitedChildren.size())));
	}
	
	@Override
	public Metrics getMetrics() {
		return null;
	}
}

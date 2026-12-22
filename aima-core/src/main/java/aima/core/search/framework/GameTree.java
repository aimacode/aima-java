package aima.core.search.framework;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

/**
 *	Basic implementation of Game Tree for the Monte Carlo Tree Search
 *
 * 	Wi stands for the number of wins for the node considered after the i-th move.
 * 	Ni stands for the number of simulations for the node considered after the i-th move.
 *
 * @author Suyash Jain
 */

public class GameTree<S, A> {
	HashMap<Node<S, A>, List<Node<S, A>>> gameTree;
	// keyed by node, not by state: a state reached along two paths has two
	// nodes, each with its own statistics
	HashMap<Node<S, A>, Double> Wi, Ni;
	HashMap<Node<S, A>, Node<S, A>> parents = new HashMap<>();
	NodeFactory<S, A> nodeFactory;
	Node<S, A> root;
	private final Random random;
	
	
	public GameTree() {
		this(new Random());
	}

	/** A tree that breaks the ties among the best children with the given generator. */
	public GameTree(Random random) {
		this.random = random;
		this.gameTree = new HashMap<>();
		this.nodeFactory = new NodeFactory<>();
		Wi = new HashMap<>();
		Ni = new HashMap<>();
	}
	
	public void addRoot(S root) {
		Node<S, A> rootNode = nodeFactory.createNode(root);
		this.root = rootNode;
		gameTree.put(rootNode, new ArrayList<>());
		Wi.put(rootNode, 0.0);
		Ni.put(rootNode, 0.0);
	}
	
	public Node<S, A> getRoot() {
		return root;
	}
	
	public List<S> getVisitedChildren(Node<S, A> parent) {
		List<S> visitedChildren = new ArrayList<>();
		if (gameTree.containsKey(parent)) {
			for (Node<S, A> child : gameTree.get(parent)) {
				visitedChildren.add(child.getState());
			}
		}
		return visitedChildren;
	}
	
	public Node<S, A> addChild(Node<S, A> parent, S child) {
		Node<S, A> newChild = nodeFactory.createNode(child);
		List<Node<S, A>> children = successors(parent);
		children.add(newChild);
		gameTree.put(parent, children);
		parents.put(newChild, parent);
		Wi.put(newChild, 0.0);
		Ni.put(newChild, 0.0);
		return newChild;
	}
	
	public Node<S, A> getParent(Node<S, A> node) {
		return parents.get(node);
	}
	
	public List<Node<S, A>> successors(Node<S, A> node) {
		if (gameTree.containsKey(node)) return gameTree.get(node);
		else return new ArrayList<>();
	}
	
	public void updateStats(boolean result, Node<S, A> node) {
		updateStats(result ? 1 : 0, node);
	}

	/** Adds a playout to the node, and its reward (1 a win, 0.5 a draw) to the wins. */
	public void updateStats(double reward, Node<S, A> node) {
		Ni.put(node, Ni.get(node) + 1);
		Wi.put(node, Wi.get(node) + reward);
	}
	
	public Node<S, A> getChildWithMaxUCT(Node<S, A> node) {
		List<Node<S, A>> best_children = new ArrayList<>();
		double max_uct = Double.NEGATIVE_INFINITY;
		for (Node<S, A> child : successors(node)) {
			double uct = ((Wi.get(child)) / (Ni.get(child))) + Math.sqrt((2 / Ni.get(child)) * (Math.log(Ni.get(node))));
			if (uct > max_uct) {
				max_uct = uct;
				best_children = new ArrayList<>();
				best_children.add(child);
			} else if (uct == max_uct) {
				best_children.add(child);
			}
		}
		
		return best_children.get(random.nextInt(best_children.size()));
	}
	
	public Node<S, A> getChildWithMaxPlayouts(Node<S, A> node) {
		List<Node<S, A>> best_children = new ArrayList<>();
		double max_playouts = Double.NEGATIVE_INFINITY;
		for (Node<S, A> child : successors(node)) {
			double playouts = (Ni.get(child));
			if (playouts > max_playouts) {
				max_playouts = playouts;
				best_children = new ArrayList<>();
				best_children.add(child);
			} else if (playouts == max_playouts) {
				best_children.add(child);
			}
		}
		return best_children.get(random.nextInt(best_children.size()));
	}
}

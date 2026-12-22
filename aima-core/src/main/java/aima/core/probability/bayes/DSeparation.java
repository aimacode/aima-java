package aima.core.probability.bayes;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import aima.core.probability.RandomVariable;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 13.2.1.<br>
 * <br>
 * The d-separation test on the topology of a Bayesian network: if the
 * variables X and Y are d-separated by the variables Z, then X and Y are
 * conditionally independent given Z in every distribution that the network
 * can carry. The search is the reachability one of Koller and Friedman (2009,
 * Algorithm 3.1), a form of the Bayes ball of Shachter (1998): a trail from X
 * is followed node by node, remembering whether it entered the node from a
 * child (going up) or from a parent (going down). A node not in Z lets the
 * trail through, except that a trail going down cannot turn up again; a node
 * in Z blocks it, except that a trail going down into a node that is in Z or
 * has a descendant in Z (the common effect W of a v-structure X -&gt; W &lt;-
 * Y, or one of its descendants, being observed) turns up to the parents. X
 * and Y are d-separated when no node of Y is reached.
 *
 * @author Donato Meoli
 */
public class DSeparation {

	private DSeparation() {
	}

	/**
	 * @param bn
	 *            a Bayesian network.
	 * @param X
	 *            variables of bn.
	 * @param Y
	 *            variables of bn.
	 * @param Z
	 *            the observed variables of bn, possibly none.
	 * @return true if X and Y are d-separated by Z in bn.
	 */
	public static boolean isDSeparated(BayesianNetwork bn, Collection<RandomVariable> X,
			Collection<RandomVariable> Y, Collection<RandomVariable> Z) {
		// the nodes of Z and their ancestors: those through which a
		// v-structure is active
		Set<Node> ancestors = new HashSet<>();
		Deque<Node> frontier = new ArrayDeque<>();
		Set<Node> observed = new HashSet<>();
		for (RandomVariable z : Z) {
			observed.add(bn.getNode(z));
			frontier.push(bn.getNode(z));
		}
		while (!frontier.isEmpty()) {
			Node v = frontier.pop();
			if (ancestors.add(v)) {
				frontier.addAll(v.getParents());
			}
		}
		Set<Node> targets = new HashSet<>();
		for (RandomVariable y : Y) {
			targets.add(bn.getNode(y));
		}
		// a visit is a node and whether the trail goes up into it
		Set<Visit> visited = new HashSet<>();
		Deque<Visit> trails = new ArrayDeque<>();
		for (RandomVariable x : X) {
			trails.push(new Visit(bn.getNode(x), true));
		}
		while (!trails.isEmpty()) {
			Visit visit = trails.pop();
			if (!visited.add(visit)) {
				continue;
			}
			Node v = visit.node;
			boolean inZ = observed.contains(v);
			if (!inZ && targets.contains(v)) {
				return false;
			}
			if (visit.up && !inZ) {
				for (Node p : v.getParents()) {
					trails.push(new Visit(p, true));
				}
				for (Node c : v.getChildren()) {
					trails.push(new Visit(c, false));
				}
			} else if (!visit.up) {
				if (!inZ) {
					for (Node c : v.getChildren()) {
						trails.push(new Visit(c, false));
					}
				}
				if (ancestors.contains(v)) {
					for (Node p : v.getParents()) {
						trails.push(new Visit(p, true));
					}
				}
			}
		}
		return true;
	}

	private static class Visit {
		final Node node;
		final boolean up;

		Visit(Node node, boolean up) {
			this.node = node;
			this.up = up;
		}

		@Override
		public boolean equals(Object o) {
			if (!(o instanceof Visit)) {
				return false;
			}
			Visit other = (Visit) o;
			return node.equals(other.node) && up == other.up;
		}

		@Override
		public int hashCode() {
			return 31 * node.hashCode() + (up ? 1 : 0);
		}
	}
}

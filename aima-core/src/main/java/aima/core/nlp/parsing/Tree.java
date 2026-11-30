package aima.core.nlp.parsing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.2 (3rd
 * Edition: Section 23.1).<br>
 * <br>
 * A parse tree: a root label, such as S or NP, and a list of leaves, each
 * either a word (a string) or a subtree.
 *
 * @author Donato Meoli
 */
public class Tree {
	private final String root;
	private final List<Object> leaves;

	/**
	 * @param root
	 *            the label of the root.
	 * @param leaves
	 *            the leaves, strings (words) or trees.
	 */
	public Tree(String root, Object... leaves) {
		for (Object leaf : leaves) {
			if (!(leaf instanceof String) && !(leaf instanceof Tree)) {
				throw new IllegalArgumentException("a leaf is a word or a tree: " + leaf);
			}
		}
		this.root = root;
		this.leaves = new ArrayList<>(Arrays.asList(leaves));
	}

	public String getRoot() {
		return root;
	}

	public List<Object> getLeaves() {
		return new ArrayList<>(leaves);
	}

	@Override
	public boolean equals(Object o) {
		if (!(o instanceof Tree)) {
			return false;
		}
		Tree other = (Tree) o;
		return root.equals(other.root) && leaves.equals(other.leaves);
	}

	@Override
	public int hashCode() {
		return Objects.hash(root, leaves);
	}

	/**
	 * @return the tree in the bracketed notation of the Penn Treebank, e.g.,
	 *         (S (NP I) (VP saw (NP it))).
	 */
	@Override
	public String toString() {
		StringBuilder buf = new StringBuilder("(").append(root);
		for (Object leaf : leaves) {
			buf.append(' ').append(leaf);
		}
		return buf.append(')').toString();
	}
}

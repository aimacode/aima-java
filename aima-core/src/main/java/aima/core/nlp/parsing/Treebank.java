package aima.core.nlp.parsing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.3.2
 * (3rd Edition: Section 23.2.1).<br>
 * <br>
 * Trees in the bracketed notation of the Penn Treebank, with the annotated
 * tree of Figure 23.8.
 *
 * @author Donato Meoli
 */
public class Treebank {

	private Treebank() {
	}

	/**
	 * Reads a tree in the bracketed notation of the Penn Treebank, e.g., (S
	 * (NP-2 Her eyes) (VP were ...)), into a Tree whose leaves are the words
	 * and the subtrees.
	 */
	public static Tree parseTreebank(String text) {
		String[] tokens = text.replace("(", " ( ").replace(")", " ) ").trim().split("\\s+");
		int[] next = new int[1];
		Tree tree = read(tokens, 0, next);
		if (next[0] != tokens.length) {
			throw new IllegalArgumentException("text after the end of the tree");
		}
		return tree;
	}

	/**
	 * @return the words of a tree, left to right, without the traces such as
	 *         *-1.
	 */
	public static List<String> treeWords(Tree tree) {
		List<String> words = new ArrayList<>();
		for (Object leaf : tree.getLeaves()) {
			if (leaf instanceof Tree) {
				words.addAll(treeWords((Tree) leaf));
			} else if (!((String) leaf).startsWith("*")) {
				words.add((String) leaf);
			}
		}
		return words;
	}

	/**
	 * @return a map from the index of every trace (the n in *-n) to the words
	 *         of the constituent labelled with -n, the phrase that moved
	 *         there, the indices in increasing order.
	 */
	public static SortedMap<String, List<String>> treeTraces(Tree tree) {
		Map<String, List<String>> labelled = new HashMap<>();
		Set<String> traces = new HashSet<>();
		visit(tree, labelled, traces);
		SortedMap<String, List<String>> result = new TreeMap<>();
		for (String n : traces) {
			if (labelled.containsKey(n)) {
				result.put(n, labelled.get(n));
			}
		}
		return result;
	}

	/**
	 * Artificial Intelligence A Modern Approach (4th Edition): Figure 23.8
	 * (3rd Edition: Figure 23.6, page 895).<br>
	 * <br>
	 *
	 * <pre>
	 * [ [S [NP-2 Her eyes]
	 *      [VP were
	 *          [VP glazed
	 *              [NP *-2]
	 *              [SBAR-ADV as if
	 *                  [S [NP she]
	 *                     [VP did n't
	 *                         [VP [VP hear [NP *-1]]
	 *                             or
	 *                             [VP [ADVP even] see [NP *-1]]
	 *                             [NP-1 him]]]]]]]]
	 *   .]
	 * </pre>
	 *
	 * Figure 23.8 Annotated tree for the sentence "Her eyes were glazed as if
	 * she didn't hear or even see him." from the Penn Treebank. Note a
	 * grammatical phenomenon we have not covered yet: the movement of a phrase
	 * from one part of the tree to another. This tree analyzes the phrase
	 * "hear or even see him" as consisting of two constituent VPs, [VP hear [NP
	 * *-1]] and [VP [ADVP even] see [NP *-1]], both of which have a missing
	 * object, denoted *-1, which refers to the NP labeled elsewhere in the
	 * tree as [NP-1 him]. Similarly, the [NP *-2] refers to the [NP-2 Her
	 * eyes].<br>
	 * <br>
	 * Note: the outer brackets of the figure are dropped, and the full stop is
	 * the last leaf of the S.
	 */
	public static Tree sentenceTree() {
		return parseTreebank("(S (NP-2 Her eyes)"
				+ "   (VP were"
				+ "       (VP glazed"
				+ "           (NP *-2)"
				+ "           (SBAR-ADV as if"
				+ "               (S (NP she)"
				+ "                  (VP did n't"
				+ "                      (VP (VP hear (NP *-1))"
				+ "                          or"
				+ "                          (VP (ADVP even) see (NP *-1))"
				+ "                          (NP-1 him)))))))"
				+ "   .)");
	}

	// reads the tree that starts at tokens[i], and sets next[0] to the index
	// after its end
	private static Tree read(String[] tokens, int i, int[] next) {
		if (i + 1 >= tokens.length || !tokens[i].equals("(")) {
			throw new IllegalArgumentException("a tree starts with (");
		}
		String root = tokens[i + 1];
		List<Object> children = new ArrayList<>();
		i += 2;
		while (i < tokens.length && !tokens[i].equals(")")) {
			if (tokens[i].equals("(")) {
				children.add(read(tokens, i, next));
				i = next[0];
			} else {
				children.add(tokens[i]);
				i++;
			}
		}
		if (i >= tokens.length) {
			throw new IllegalArgumentException("a tree ends with )");
		}
		next[0] = i + 1;
		return new Tree(root, children.toArray());
	}

	private static void visit(Tree t, Map<String, List<String>> labelled, Set<String> traces) {
		// the index n of a label such as NP-2
		int dash = t.getRoot().lastIndexOf('-');
		if (dash > 0) {
			String index = t.getRoot().substring(dash + 1);
			if (index.matches("\\d+")) {
				labelled.put(index, treeWords(t));
			}
		}
		for (Object leaf : t.getLeaves()) {
			if (leaf instanceof Tree) {
				visit((Tree) leaf, labelled, traces);
			} else if (((String) leaf).startsWith("*-")) {
				traces.add(((String) leaf).substring(2));
			}
		}
	}
}

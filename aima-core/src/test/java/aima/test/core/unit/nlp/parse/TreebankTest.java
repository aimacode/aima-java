package aima.test.core.unit.nlp.parse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.SortedMap;
import java.util.List;

import org.junit.Test;

import aima.core.nlp.parsing.Tree;
import aima.core.nlp.parsing.Treebank;

/**
 * Tests of {@link Tree} and {@link Treebank}, SENTENCE-TREE of Figure 23.8,
 * from aima-python.
 *
 * @author Donato Meoli
 */
public class TreebankTest {

	@Test
	public void testSentenceTree() {
		Tree tree = Treebank.sentenceTree();
		assertEquals("S", tree.getRoot());
		assertEquals("Her eyes were glazed as if she did n't hear or even see him .",
				String.join(" ", Treebank.treeWords(tree)));
		SortedMap<String, List<String>> traces = Treebank.treeTraces(tree);
		assertEquals(Arrays.asList("1", "2"), Arrays.asList(traces.keySet().toArray()));
		assertEquals(Arrays.asList("him"), traces.get("1"));
		assertEquals(Arrays.asList("Her", "eyes"), traces.get("2"));
		// the bracketed notation reads back as the same tree
		assertEquals(tree, Treebank.parseTreebank(tree.toString()));
		assertEquals(tree.hashCode(), Treebank.parseTreebank(tree.toString()).hashCode());
	}

	@Test
	public void testParseTreebank() {
		Tree t = Treebank.parseTreebank("(S (NP I) (VP saw (NP it)))");
		assertEquals(Arrays.asList("I", "saw", "it"), Treebank.treeWords(t));
		assertTrue(Treebank.treeTraces(t).isEmpty());
		assertEquals(new Tree("S", new Tree("NP", "I"), new Tree("VP", "saw", new Tree("NP", "it"))), t);
		assertEquals("(S (NP I) (VP saw (NP it)))", t.toString());
		assertNotEquals(Treebank.sentenceTree(), t);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testTextAfterTheTree() {
		Treebank.parseTreebank("(S (NP I)) extra");
	}
	@Test
	public void testTreeOfASingleWord() {
		Tree t = Treebank.parseTreebank("(NN dog)");
		assertEquals("NN", t.getRoot());
		assertEquals(Arrays.asList("dog"), Treebank.treeWords(t));
		assertTrue(Treebank.treeTraces(t).isEmpty());
		// a single trace, without the phrase it refers to, is no word
		assertTrue(Treebank.treeWords(Treebank.parseTreebank("(NP *-1)")).isEmpty());
		assertTrue(Treebank.treeTraces(Treebank.parseTreebank("(NP *-1)")).isEmpty());
	}

	@Test
	public void testTreeWithoutWords() {
		Tree t = Treebank.parseTreebank("(S)");
		assertEquals("S", t.getRoot());
		assertTrue(t.getLeaves().isEmpty());
		assertTrue(Treebank.treeWords(t).isEmpty());
	}

	@Test(expected = IllegalArgumentException.class)
	public void testEmptyText() {
		Treebank.parseTreebank("");
	}
}

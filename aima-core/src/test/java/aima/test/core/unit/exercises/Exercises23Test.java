package aima.test.core.unit.exercises;

import aima.core.nlp.parsing.CYK;
import aima.core.nlp.parsing.Chart;
import aima.core.nlp.parsing.Grammar;
import aima.core.nlp.parsing.ProbGrammar;
import aima.core.nlp.parsing.grammars.ProbCNFGrammar;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tests for the exercises of chapter 23 (Natural Language for Communication).
 */
public class Exercises23Test {

	/** The words under a parse. */
	private static List<String> wordsUnder(Chart.Edge edge) {
		List<String> words = new ArrayList<>();
		for (Object o : edge.getFound()) {
			if (o instanceof Chart.Edge)
				words.addAll(wordsUnder((Chart.Edge) o));
			else
				words.add((String) ((Pair<?, ?>) o).getSecond());
		}
		return words;
	}

	/** The number of parse trees of the words as the category, by brute-force recursion over spans. */
	private static long count(Grammar g, String cat, List<String> w, int i, int j, Map<String, Long> memo) {
		String key = cat + " " + i + " " + j;
		Long cached = memo.get(key);
		if (cached != null)
			return cached;
		long n = 0;
		if (j == i + 1 && g.isa(w.get(i), cat))
			n++;
		for (List<String> rhs : g.rewritesFor(cat))
			n += countSeq(g, rhs, 0, w, i, j, memo);
		memo.put(key, n);
		return n;
	}

	private static long countSeq(Grammar g, List<String> rhs, int k, List<String> w, int i, int j,
			Map<String, Long> memo) {
		if (k == rhs.size())
			return i == j ? 1 : 0;
		long n = 0;
		// every category covers at least one word
		for (int m = i + 1; m <= j - (rhs.size() - k - 1); m++) {
			long first = count(g, rhs.get(k), w, i, m, memo);
			if (first > 0)
				n += first * countSeq(g, rhs, k + 1, w, m, j, memo);
		}
		return n;
	}

	private static void assertChartMatchesDerivations(Grammar g, String sentence, long expected) {
		List<String> words = Arrays.asList(sentence.split(" "));
		List<Chart.Edge> parses = new Chart(g).parses(sentence);
		long derivations = count(g, "S", words, 0, words.size(), new HashMap<>());
		Assert.assertEquals(derivations, parses.size());
		if (expected >= 0)
			Assert.assertEquals(expected, derivations);
		for (Chart.Edge e : parses)
			Assert.assertEquals(words, wordsUnder(e));
	}

	private static final String[] LEXICON = { "Pronoun", "someone", "Verb", "walked", "Adv", "slowly", "Prep", "to",
			"Article", "the", "Noun", "supermarket" };

	// 23-Natural-Language-For-Communication/ex_7
	@Test
	public void testCh23Ex07() {
		String sentence = "someone walked slowly to the supermarket";
		Grammar a = new Grammar("A", Grammar.rules("S", "NP VP", "NP", "Pronoun | Article Noun | Noun", "VP",
				"VP PP | VP Adv Adv | Verb", "PP", "Prep NP"), Grammar.lexicon(LEXICON));
		Grammar b = new Grammar("B", Grammar.rules("S", "NP VP", "NP", "Pronoun | Noun | Article NP", "VP",
				"Verb Vmod", "Vmod", "Adv Vmod | Adv", "Adv", "PP", "PP", "Prep NP"), Grammar.lexicon(LEXICON));
		Grammar c = new Grammar("C", Grammar.rules("S", "NP VP", "NP", "Pronoun | Article NP | Noun", "VP",
				"Verb Adv", "Adv", "Adv Adv | PP", "PP", "Prep NP"), Grammar.lexicon(LEXICON));
		for (Grammar g : Arrays.asList(a, b, c))
			assertChartMatchesDerivations(g, sentence, -1);
		// grammar (A) needs two adverbs after the verb phrase, so it does not generate the sentence
		Assert.assertTrue(new Chart(a).parses(sentence).isEmpty());
		Assert.assertFalse(new Chart(b).parses(sentence).isEmpty());
		Assert.assertFalse(new Chart(c).parses(sentence).isEmpty());
	}

	// 23-Natural-Language-For-Communication/ex_11
	@Test
	public void testCh23Ex11() {
		Grammar g = new Grammar("toy", Grammar.rules("S", "NP VP", "NP", "Noun | NP Conj NP | NP PP", "VP",
				"Verb | VP Conj VP | VP PP", "PP", "Prep NP"),
				Grammar.lexicon("Noun", "Sally | pools | streams | swims", "Prep", "in", "Verb",
						"pools | streams | swims", "Conj", "and"));
		assertChartMatchesDerivations(g, "Sally swims in streams and pools", -1);
		Assert.assertTrue(new Chart(g).parses("Sally swims in streams and pools").size() > 1);
	}

	// 23-Natural-Language-For-Communication/ex_13
	@Test
	public void testCh23Ex13() {
		// the PCFG in CNF: the unary NP rules folded into the lexicon, other words keep the rest of the mass
		ProbGrammar g = new ProbGrammar("fish",
				ProbGrammar.probRules("S", "NP VP [1.0]", "VP", "Verb NP [0.8] | Modal Verb [0.2]"),
				ProbGrammar.probLexicon("NP", "can [0.06] | fish [0.18] | i [0.16] | other [0.6]", "Verb",
						"can [0.01] | fish [0.1] | other [0.89]", "Modal", "can [0.3] | other [0.7]"));
		ProbCNFGrammar cnf = g.toProbCNFGrammar();
		float[][][] table = new CYK().parse(Arrays.asList("i", "can", "fish"), cnf);
		// S -> NP(Pronoun I) VP(Modal can, Verb fish) and S -> NP(Pronoun I) VP(Verb can, NP(Noun fish))
		double modal = 1.0 * (0.4 * 0.4) * 0.2 * 0.3 * 0.1;
		double verb = 1.0 * (0.4 * 0.4) * 0.8 * 0.01 * (0.6 * 0.3);
		Assert.assertEquals(Math.max(modal, verb), table[cnf.vars.indexOf("S")][0][2], 1e-7);
		Assert.assertTrue(modal > verb);
	}
}

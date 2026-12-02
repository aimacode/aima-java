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
import java.util.HashSet;
import java.util.Set;
import java.util.Collections;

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
		// as in the community answer: one parse tree in B and in C, and the six example sentences of each
		// grammar (three English, three not) with the extended lexicon
		Assert.assertEquals(1, new Chart(b).parses(sentence).size());
		Assert.assertEquals(1, new Chart(c).parses(sentence).size());
		Map<String, List<String>> lexicon = Grammar.lexicon("Pronoun", "someone | she", "Verb", "walked | slept | ran",
				"Adv", "slowly | soundly | very | quickly | quietly", "Prep", "to | in | after", "Article", "the | a", "Noun",
				"supermarket | dog | dogs | park | station | cat | dinner | garden");
		String[][] examples = {
				{ "the dog slept in the park", "she ran very quickly to the station",
						"the cat slept very soundly after dinner", "dog slept in park after the dinner",
						"she slept soundly very in the park", "a dogs slept in the garden" },
				{ "the dog ran quickly after the cat", "she slept soundly in the garden",
						"a cat walked in the park after dinner", "the the dog slept in the park",
						"dog ran quickly to the station", "she slept quickly soundly slowly in the park" },
				{ "a cat slept quietly in the garden", "someone walked to the station after dinner",
						"she ran to the park very quickly", "a the dog slept in the park",
						"she ran to the station quickly quickly", "a dogs ran quickly to the station" } };
		Grammar[] grammars = { a, b, c };
		for (int k = 0; k < 3; k++) {
			Chart chart = new Chart(new Grammar(grammars[k].getName(), grammars[k].getRules(), lexicon));
			for (String s : examples[k]) {
				Assert.assertTrue(s.split(" ").length >= 6);
				Assert.assertFalse(s, chart.parses(s).isEmpty());
			}
		}
		Assert.assertTrue(new Chart(new Grammar("B", b.getRules(), lexicon)).parses("she slept").isEmpty());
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
		// as in the community answer: two trees, and 22 entries of CYK on the CNF of the grammar
		Assert.assertEquals(2, new Chart(g).parses("Sally swims in streams and pools").size());
		ProbCNFGrammar cnf = recogniser(aima.core.nlp.parsing.GrammarCNF.toCNF(g));
		List<String> sentence = Arrays.asList("sally", "swims", "in", "streams", "and", "pools");
		float[][][] table = new CYK().parse(sentence, cnf);
		Map<String, Set<String>> entries = new HashMap<>();
		int total = 0;
		for (int start = 0; start < 6; start++)
			for (int length = 1; start + length <= 6; length++) {
				Set<String> symbols = new HashSet<>();
				// the table of the library is indexed by the variable, the start and the length - 1
				for (int v = 0; v < cnf.vars.size(); v++)
					if (table[v][start][length - 1] > 0)
						symbols.add(cnf.vars.get(v));
				entries.put(start + "," + length, symbols);
				total += symbols.size();
			}
		Assert.assertEquals(22, total);
		Set<String> npVp = new HashSet<>(Arrays.asList("NP", "VP"));
		Assert.assertEquals(Collections.singleton("NP"), entries.get("0,1"));
		Assert.assertEquals(Collections.singleton("PREP"), entries.get("2,1"));
		for (String key : new String[] { "1,1", "3,1", "5,1", "1,3", "3,3", "1,5" })
			Assert.assertEquals(key, npVp, entries.get(key));
		for (String key : new String[] { "0,2", "0,4", "0,6" })
			Assert.assertEquals(key, Collections.singleton("S"), entries.get(key));
		for (String key : new String[] { "2,2", "2,4" })
			Assert.assertEquals(key, Collections.singleton("PP"), entries.get(key));
		Assert.assertEquals(2, entries.get("4,2").size());
		for (String key : new String[] { "0,3", "0,5", "1,2", "1,4", "2,3", "3,2" })
			Assert.assertTrue(key, entries.get(key).isEmpty());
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
		// as in the community answer: the two priors, their sum, and the posteriors; the tree with the verb
		// can is the best one once the modal cannot be the word can
		ProbGrammar noModal = new ProbGrammar("fish",
				ProbGrammar.probRules("S", "NP VP [1.0]", "VP", "Verb NP [0.8] | Modal Verb [0.2]"),
				ProbGrammar.probLexicon("NP", "can [0.06] | fish [0.18] | i [0.16] | other [0.6]", "Verb",
						"can [0.01] | fish [0.1] | other [0.89]", "Modal", "other [1.0]"));
		ProbCNFGrammar withoutModal = noModal.toProbCNFGrammar();
		double modalTree = table[cnf.vars.indexOf("S")][0][2];
		double verbTree = new CYK().parse(Arrays.asList("i", "can", "fish"), withoutModal)[withoutModal.vars.indexOf("S")][0][2];
		Assert.assertEquals(0.00096, modalTree, 1e-9);
		Assert.assertEquals(0.0002304, verbTree, 1e-9);
		Assert.assertEquals(0.0011904, modalTree + verbTree, 1e-9);
		Assert.assertEquals(0.806, modalTree / (modalTree + verbTree), 5e-4);
		Assert.assertEquals(0.194, verbTree / (modalTree + verbTree), 5e-4);
	}

	// ---- parity with the other ports ----

	/** A PCFG as lines "p: LHS -> a b c"; symbols without rules are words, an empty right side is allowed. */
	private static Map<String, List<Pair<List<String>, Double>>> pcfg(String... lines) {
		Map<String, List<Pair<List<String>, Double>>> rules = new HashMap<>();
		for (String line : lines) {
			String[] pr = line.split(":", 2), lr = pr[1].split("->", -1);
			String rhs = lr[1].trim();
			rules.computeIfAbsent(lr[0].trim(), k -> new ArrayList<>()).add(
					new Pair<>(rhs.isEmpty() ? new ArrayList<>() : Arrays.asList(rhs.split("\\s+")), Double.parseDouble(pr[0])));
		}
		return rules;
	}

	/**
	 * The inside probability of the words as the start symbol, i.e., the sum of the probabilities of their
	 * parse trees; with counting, every rule weighs 1 and the result is the number of trees.
	 */
	private static double inside(Map<String, List<Pair<List<String>, Double>>> rules, String start, List<String> words,
			boolean counting) {
		Set<String> nullable = new HashSet<>();
		for (boolean changed = true; changed;) {
			changed = false;
			for (Map.Entry<String, List<Pair<List<String>, Double>>> e : rules.entrySet())
				for (Pair<List<String>, Double> r : e.getValue())
					if (!nullable.contains(e.getKey()) && nullable.containsAll(r.getFirst()))
						changed = nullable.add(e.getKey());
		}
		Map<String, Double> memo = new HashMap<>();
		return new Object() {
			double inside(String symbol, int i, int j) {
				if (!rules.containsKey(symbol))
					return j == i + 1 && words.get(i).equals(symbol) ? 1 : 0;
				String key = symbol + " " + i + " " + j;
				Double cached = memo.get(key);
				if (cached != null)
					return cached;
				double total = 0;
				for (Pair<List<String>, Double> r : rules.get(symbol))
					total += (counting ? 1 : r.getSecond()) * sequence(r.getFirst(), i, j);
				memo.put(key, total);
				return total;
			}

			double sequence(List<String> rhs, int i, int j) {
				if (rhs.isEmpty())
					return i == j ? 1 : 0;
				double total = 0;
				List<String> rest = rhs.subList(1, rhs.size());
				for (int k = i; k <= j; k++) {
					if (k == i && !nullable.contains(rhs.get(0)) || k == j && !nullable.containsAll(rest))
						continue;
					double first = inside(rhs.get(0), i, k);
					if (first != 0)
						total += first * sequence(rest, k, j);
				}
				return total;
			}
		}.inside(start, 0, words.size());
	}

	private static List<String> tokens(String s) {
		return Arrays.asList(s.split(" "));
	}

	// 23-Natural-Language-For-Communication/ex_2
	@Test
	public void testCh23Ex02() {
		String[] st = { "A", "B" }, ws = { "x", "y" };
		double[] prior = { 0.6, 0.4 };
		double[][] a = { { 0.7, 0.3 }, { 0.2, 0.8 } }, o = { { 0.9, 0.1 }, { 0.3, 0.7 } };
		// S -> N_s with the prior; N_s -> w N_t emits w and moves to t; N_s -> w emits the last word
		List<String> lines = new ArrayList<>();
		for (int s = 0; s < 2; s++) {
			lines.add(prior[s] + ": S -> N_" + st[s]);
			for (int w = 0; w < 2; w++) {
				lines.add(o[s][w] + ": N_" + st[s] + " -> " + ws[w]);
				for (int t = 0; t < 2; t++)
					lines.add(o[s][w] * a[s][t] + ": N_" + st[s] + " -> " + ws[w] + " N_" + st[t]);
			}
		}
		Map<String, List<Pair<List<String>, Double>>> rules = pcfg(lines.toArray(new String[0]));
		for (int length = 1; length <= 4; length++)
			for (int bits = 0; bits < 1 << length; bits++) {
				List<String> sentence = new ArrayList<>();
				for (int i = 0; i < length; i++)
					sentence.add(ws[bits >> i & 1]);
				int w0 = bits & 1;
				double[] f = { prior[0] * o[0][w0], prior[1] * o[1][w0] };
				for (int i = 1; i < length; i++) {
					int w = bits >> i & 1;
					f = new double[] { (f[0] * a[0][0] + f[1] * a[1][0]) * o[0][w], (f[0] * a[0][1] + f[1] * a[1][1]) * o[1][w] };
				}
				Assert.assertEquals(f[0] + f[1], inside(rules, "S", sentence, false), 1e-12);
			}
	}

	// 23-Natural-Language-For-Communication/ex_3
	@Test
	public void testCh23Ex03() {
		Map<String, List<Pair<List<String>, Double>>> rules = pcfg("0.1: VP -> Verb", "0.2: VP -> Copula Adjective",
				"0.5: VP -> Verb the Noun", "0.2: VP -> VP Adverb", "0.5: Verb -> is", "0.5: Verb -> shoots",
				"0.8: Copula -> is", "0.2: Copula -> seems", "0.5: Adjective -> unwell", "0.5: Adjective -> well",
				"0.5: Adverb -> well", "0.5: Adverb -> badly", "0.6: Noun -> duck", "0.4: Noun -> well");
		// the same grammar for the chart parser of the library
		Grammar g = new Grammar("VP", Grammar.rules("VP", "Verb | Copula Adjective | Verb The Noun | VP Adverb"),
				Grammar.lexicon("The", "the", "Verb", "is | shoots", "Copula", "is | seems", "Adjective", "unwell | well",
						"Adverb", "well | badly", "Noun", "duck | well"));
		String[] phrases = { "shoots the duck well well well", "seems the well well", "shoots the unwell well badly" };
		boolean[] generated = { true, false, false };
		for (int i = 0; i < phrases.length; i++) {
			Assert.assertEquals(generated[i], inside(rules, "VP", tokens(phrases[i]), true) > 0);
			Assert.assertEquals(generated[i], !new Chart(g).parses(tokens(phrases[i]), "VP").isEmpty());
		}
		Assert.assertEquals(2, inside(rules, "VP", tokens("is well well"), true), 0);
		Assert.assertEquals(2, new Chart(g).parses(tokens("is well well"), "VP").size());
		Assert.assertEquals(0.2 * 0.2 * 0.1 * 0.5 * 0.5 * 0.5 + 0.2 * 0.2 * 0.8 * 0.5 * 0.5,
				inside(rules, "VP", tokens("is well well"), false), 1e-12);
		// as in the community answer
		Assert.assertEquals(1.5e-4, inside(rules, "VP", tokens("shoots the duck well well well"), false), 1e-15);
		Assert.assertEquals(0.0085, inside(rules, "VP", tokens("is well well"), false), 1e-15);
		// the probability of a VP of exactly n words, by dynamic programming on the lengths, against the sum over
		// the strings of n words
		Set<String> vocabulary = new java.util.TreeSet<>();
		for (List<Pair<List<String>, Double>> alts : rules.values())
			for (Pair<List<String>, Double> r : alts)
				for (String s : r.getFirst())
					if (!rules.containsKey(s))
						vocabulary.add(s);
		List<String> vocab = new ArrayList<>(vocabulary);
		double[] lengths = new double[3];
		for (int n = 1; n <= 3; n++) {
			double brute = 0;
			for (int code = 0; code < Math.pow(vocab.size(), n); code++) {
				List<String> s = new ArrayList<>();
				for (int i = 0, c = code; i < n; i++, c /= vocab.size())
					s.add(vocab.get(c % vocab.size()));
				brute += inside(rules, "VP", s, false);
			}
			lengths[n - 1] = lengthProbability(rules, "VP", n);
			Assert.assertEquals(brute, lengths[n - 1], 1e-12);
		}
		Assert.assertArrayEquals(new double[] { 0.1, 0.22, 0.544 }, lengths, 5e-7);
		Assert.assertEquals(0.544 * Math.pow(0.2, 7), lengthProbability(rules, "VP", 10), 1e-15);
	}

	/** The probability that the symbol generates a string of exactly n words, for a PCFG with no empty rules. */
	private static double lengthProbability(Map<String, List<Pair<List<String>, Double>>> rules, String start, int n) {
		Map<String, Double> memo = new HashMap<>();
		return new Object() {
			double length(String symbol, int m) {
				if (!rules.containsKey(symbol))
					return m == 1 ? 1 : 0;
				String key = symbol + " " + m;
				Double cached = memo.get(key);
				if (cached != null)
					return cached;
				double total = 0;
				for (Pair<List<String>, Double> r : rules.get(symbol))
					total += r.getSecond() * sequence(r.getFirst(), m);
				memo.put(key, total);
				return total;
			}

			double sequence(List<String> rhs, int m) {
				if (rhs.size() == 1)
					return length(rhs.get(0), m);
				double total = 0;
				for (int k = 1; k <= m - rhs.size() + 1; k++)
					total += length(rhs.get(0), k) * sequence(rhs.subList(1, rhs.size()), m - k);
				return total;
			}
		}.length(start, n);
	}

	// 23-Natural-Language-For-Communication/ex_4
	@Test
	public void testCh23Ex04() {
		Map<String, List<Pair<List<String>, Double>>> rules = pcfg("0.6: NP -> Det AdjString Noun",
				"0.4: NP -> Det NounNounCompound", "0.5: AdjString -> Adj AdjString", "0.5: AdjString -> ",
				"1: NounNounCompound -> Noun Noun", "0.8: Det -> the", "0.2: Det -> a", "0.5: Adj -> small",
				"0.5: Adj -> green", "0.6: Noun -> village", "0.4: Noun -> green");
		String[] phrases = { "a small green village", "a green green green", "a small village green" };
		boolean[] generated = { true, true, false };
		for (int i = 0; i < phrases.length; i++)
			Assert.assertEquals(generated[i], inside(rules, "NP", tokens(phrases[i]), true) > 0);
		Assert.assertEquals(2, inside(rules, "NP", tokens("the green green"), true), 0);
		Assert.assertEquals(0.6 * 0.8 * (0.5 * 0.5 * 0.5) * 0.4 + 0.4 * 0.8 * 1 * 0.4 * 0.4,
				inside(rules, "NP", tokens("the green green"), false), 1e-12);
		// as in the community answer
		Assert.assertEquals(0.00225, inside(rules, "NP", tokens("a small green village"), false), 1e-15);
		Assert.assertEquals(0.0015, inside(rules, "NP", tokens("a green green green"), false), 1e-15);
		Assert.assertEquals(0.024, 0.6 * 0.8 * (0.5 * 0.5 * 0.5) * 0.4, 1e-15);
		Assert.assertEquals(0.0512, 0.4 * 0.8 * 1 * 0.4 * 0.4, 1e-15);
		Assert.assertEquals(0.0752, inside(rules, "NP", tokens("the green green"), false), 1e-15);
	}

	// 23-Natural-Language-For-Communication/ex_6
	@Test
	public void testCh23Ex06() {
		Map<String, List<String>> lexicon = Grammar.lexicon("A", "a", "B", "b");
		Grammar anbn = new Grammar("anbn", Grammar.rules("S", "A S B | A B"), lexicon);
		Grammar pal = new Grammar("pal", Grammar.rules("S", "A S A | B S B | A A | B B"), lexicon);
		for (int n = 1; n <= 6; n++)
			for (int bits = 0; bits < 1 << n; bits++) {
				List<String> s = new ArrayList<>();
				for (int i = 0; i < n; i++)
					s.add((bits >> i & 1) == 0 ? "a" : "b");
				boolean isAnbn = n % 2 == 0, isPal = n % 2 == 0;
				for (int i = 0; i < n; i++) {
					isAnbn &= s.get(i).equals(i < n / 2 ? "a" : "b");
					isPal &= s.get(i).equals(s.get(n - 1 - i));
				}
				Assert.assertEquals(s.toString(), isAnbn, !new Chart(anbn).parses(s, "S").isEmpty());
				Assert.assertEquals(s.toString(), isPal, !new Chart(pal).parses(s, "S").isEmpty());
			}
		// as in the community answer: the noncontracting grammar for ww, with shadows A, B, end markers AE, BE
		// and hatted letters ah, bh, generates exactly the 30 strings ww up to length 8
		List<List<List<String>>> grammar = new ArrayList<>();
		String[][] fixed = { { "S", "a A S" }, { "S", "b B S" }, { "S", "a AE" }, { "S", "b BE" }, { "AE", "ah" },
				{ "BE", "bh" }, { "ah", "a" }, { "bh", "b" } };
		for (String[] r : fixed)
			grammar.add(Arrays.asList(Arrays.asList(r[0].split(" ")), Arrays.asList(r[1].split(" "))));
		for (String x : new String[] { "A", "B" })
			for (String y : new String[] { "a", "b" }) {
				grammar.add(Arrays.asList(Arrays.asList(x, y), Arrays.asList(y, x)));
				grammar.add(Arrays.asList(Arrays.asList(x, y + "h"), Arrays.asList(x.toLowerCase() + "h", y)));
			}
		for (List<List<String>> r : grammar)
			Assert.assertTrue(r.get(1).size() >= r.get(0).size());
		Set<List<String>> seen = new HashSet<>();
		java.util.Deque<List<String>> frontier = new java.util.ArrayDeque<>();
		seen.add(Collections.singletonList("S"));
		frontier.push(Collections.singletonList("S"));
		Set<String> generated = new HashSet<>();
		while (!frontier.isEmpty()) {
			List<String> form = frontier.pop();
			if (form.stream().allMatch(x -> x.equals("a") || x.equals("b"))) {
				generated.add(String.join("", form));
				continue;
			}
			for (List<List<String>> r : grammar) {
				List<String> lhs = r.get(0);
				for (int i = 0; i + lhs.size() <= form.size(); i++)
					if (form.subList(i, i + lhs.size()).equals(lhs)) {
						List<String> next = new ArrayList<>(form.subList(0, i));
						next.addAll(r.get(1));
						next.addAll(form.subList(i + lhs.size(), form.size()));
						if (next.size() <= 8 && seen.add(next))
							frontier.push(next);
					}
			}
		}
		Set<String> ww = new HashSet<>();
		for (int n = 1; n <= 4; n++)
			for (int bits = 0; bits < 1 << n; bits++) {
				StringBuilder w = new StringBuilder();
				for (int i = 0; i < n; i++)
					w.append((bits >> i & 1) == 0 ? 'a' : 'b');
				ww.add(w.toString() + w);
			}
		Assert.assertEquals(ww, generated);
		Assert.assertEquals(30, generated.size());
	}

	// 23-Natural-Language-For-Communication/ex_12
	@Test
	public void testCh23Ex12() {
		Grammar g = new Grammar("agree", Grammar.rules("S", "NP1 VP1 | NP3 VP3", "VP1", "Verb1 NP1 | Verb1 NP3", "VP3",
				"Verb3 NP1 | Verb3 NP3", "NP3", "Article Noun"),
				Grammar.lexicon("NP1", "I", "Verb1", "smell", "Verb3", "smells", "Article", "the", "Noun", "wumpus"));
		Assert.assertEquals(1, new Chart(g).parses("I smell the wumpus").size());
		Assert.assertEquals(0, new Chart(g).parses("I smells the wumpus").size());
		Assert.assertEquals(1, new Chart(g).parses("the wumpus smells I").size());
		// as in the community answer, with the subject and the object pronouns
		Chart agreement = new Chart(new Grammar("agreement", Grammar.rules("S", "NPplain VPplain | NP3 VP3", "NPplain",
				"PronounPlain", "NP3", "PronounThird | Article Noun", "VPplain", "VerbPlain NP | VerbPlain", "VP3",
				"VerbThird NP | VerbThird", "NP", "PronounObject | Article Noun"),
				Grammar.lexicon("PronounPlain", "I | you | we | they", "PronounThird", "he | she | it", "PronounObject",
						"me | you | him | her | it | us | them", "Article", "the | a", "Noun", "wumpus | pit", "VerbPlain",
						"smell | shoot", "VerbThird", "smells | shoots")));
		Assert.assertFalse(agreement.parses("they shoot it").isEmpty());
		Assert.assertFalse(agreement.parses("he smells me").isEmpty());
		Assert.assertTrue(agreement.parses("they shoots it").isEmpty());
		Assert.assertTrue(agreement.parses("he smell me").isEmpty());
	}

	/** The augmented grammar S -> X(n) Y(n) Z(n), X(1) -> x, X(n + 1) -> x X(n): the values n of X over the span. */
	private static Set<Integer> run(String x, List<String> s, int i, int j) {
		Set<Integer> ns = new HashSet<>();
		if (j == i + 1 && s.get(i).equals(x))
			ns.add(1);
		if (j > i + 1 && s.get(i).equals(x))
			for (int n : run(x, s, i + 1, j))
				ns.add(n + 1);
		return ns;
	}

	private static boolean anbncn(List<String> s) {
		for (int m1 = 1; m1 < s.size(); m1++)
			for (int m2 = m1 + 1; m2 < s.size(); m2++) {
				Set<Integer> n = run("a", s, 0, m1);
				n.retainAll(run("b", s, m1, m2));
				n.retainAll(run("c", s, m2, s.size()));
				if (!n.isEmpty())
					return true;
			}
		return false;
	}

	private static List<String> repeat(String x, int n) {
		return java.util.Collections.nCopies(n, x);
	}

	// 23-Natural-Language-For-Communication/ex_14
	@Test
	public void testCh23Ex14() {
		for (int n = 1; n <= 5; n++) {
			List<String> ok = new ArrayList<>(repeat("a", n)), more = new ArrayList<>(repeat("a", n)),
					swapped = new ArrayList<>(repeat("a", n));
			ok.addAll(repeat("b", n));
			ok.addAll(repeat("c", n));
			more.addAll(repeat("b", n + 1));
			more.addAll(repeat("c", n - 1));
			swapped.addAll(repeat("c", n));
			swapped.addAll(repeat("b", n));
			Assert.assertTrue(anbncn(ok));
			Assert.assertFalse(anbncn(more));
			Assert.assertFalse(anbncn(swapped));
		}
		// every other string of the same length is rejected
		String[] abc = { "a", "b", "c" };
		for (int n = 1; n <= 3; n++) {
			List<String> ok = new ArrayList<>(repeat("a", n));
			ok.addAll(repeat("b", n));
			ok.addAll(repeat("c", n));
			for (int code = 0; code < Math.pow(3, 3 * n); code++) {
				List<String> s = new ArrayList<>();
				for (int i = 0, c = code; i < 3 * n; i++, c /= 3)
					s.add(abc[c % 3]);
				Assert.assertEquals(s.equals(ok), anbncn(s));
			}
		}
		// as in the community answer
		Assert.assertTrue(anbncn(tokens("a a b b c c")));
		Assert.assertFalse(anbncn(tokens("a a b b b c")));
	}

	// 23-Natural-Language-For-Communication/ex_15
	@Test
	public void testCh23Ex15() {
		Grammar g = new Grammar("E1", Grammar.rules("NP", "NounPl | ArticleSg NounSg | ArticleAny NounSg | ArticleAny NounPl"),
				Grammar.lexicon("NounSg", "agent", "NounPl", "agents", "ArticleSg", "a | an", "ArticleAny", "the"));
		String[] phrases = { "agents", "an agent", "agent", "an agents", "the agent", "the agents" };
		boolean[] ok = { true, true, false, false, true, true };
		for (int i = 0; i < phrases.length; i++)
			Assert.assertEquals(phrases[i], ok[i], !new Chart(g).parses(tokens(phrases[i]), "NP").isEmpty());
		// as in the community answer, with an only before a vowel
		Grammar e1 = new Grammar("E1 agreement", Grammar.rules("NP",
				"NounPlural | ArticleAny NounPlural | ArticleSg NounSg | AnSg NounSgVowel | ArticleAny NounSgVowel", "S",
				"NP Verb"),
				Grammar.lexicon("NounSg", "wumpus | pit", "NounSgVowel", "agent", "NounPlural", "agents | wumpuses | pits",
						"ArticleAny", "the", "ArticleSg", "a | the", "AnSg", "an", "Verb", "stinks"));
		String[] more = { "agents", "an agent", "agent", "an agents", "a pit", "the agents", "the agent", "a agent",
				"an pit", "a agents" };
		boolean[] accepted = { true, true, false, false, true, true, true, false, false, false };
		for (int i = 0; i < more.length; i++)
			Assert.assertEquals(more[i], accepted[i], !new Chart(e1).parses(tokens(more[i]), "NP").isEmpty());
	}

	// 23-Natural-Language-For-Communication/ex_20
	@Test
	public void testCh23Ex20() throws Exception {
		List<String> text;
		try (java.io.InputStream in = Exercises23Test.class.getResourceAsStream("/aima-data/EN-text/pride.txt")) {
			text = aima.core.nlp.text.TextUtils.words(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
		}
		List<String> train = text.subList(0, 100000), test = text.subList(100000, text.size());
		Map<String, Integer> unigrams = new HashMap<>(), bigrams = new HashMap<>();
		for (int i = 0; i < train.size(); i++) {
			unigrams.merge(train.get(i), 1, Integer::sum);
			if (i > 0)
				bigrams.merge(train.get(i - 1) + " " + train.get(i), 1, Integer::sum);
		}
		int vocabulary = unigrams.size() + 1;
		java.util.function.ToDoubleFunction<List<String>> logp = seq -> {
			double lp = 0;
			for (int i = 1; i < seq.size(); i++)
				lp += Math.log((bigrams.getOrDefault(seq.get(i - 1) + " " + seq.get(i), 0) + 1.0)
						/ (unigrams.getOrDefault(seq.get(i - 1), 0) + vocabulary));
			return lp;
		};
		java.util.Random random = new java.util.Random(20);
		int recovered = 0;
		for (int k = 0; k < 100; k++) {
			int s = random.nextInt(test.size() - 4);
			List<String> phrase = test.subList(s, s + 4), best = null;
			for (List<String> p : aima.core.util.math.permute.PermutationGenerator.generatePermutations(phrase, 4))
				if (best == null || logp.applyAsDouble(p) > logp.applyAsDouble(best))
					best = p;
			recovered += best.equals(phrase) ? 1 : 0;
		}
		// six times the 1 in 24 of a random order
		Assert.assertTrue(recovered >= 25);
		// as in the community answer: the best order of the words of the sentence of the exercise
		List<String> best = null;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (List<String> p : aima.core.util.math.permute.PermutationGenerator.generatePermutations(
				tokens("i have never seen a better programming language"), 8)) {
			double score = logp.applyAsDouble(p);
			if (score > bestScore) {
				bestScore = score;
				best = p;
			}
		}
		Assert.assertEquals("programming language never seen i have a better", String.join(" ", best));
		// the words permuted from a random order, so that ties do not favor the original one: the recovered
		// sequences of 3, 4 and 5 words out of 100 are 47, 31 and 23 in the answer; here the runs come from
		// java.util.Random, and they agree within 15
		int[] answer = { 47, 31, 23 };
		for (int n = 3; n <= 5; n++) {
			random = new java.util.Random(20);
			recovered = 0;
			for (int k = 0; k < 100; k++) {
				int s = random.nextInt(test.size() - n);
				List<String> phrase = test.subList(s, s + n), shuffled = new ArrayList<>(phrase);
				Collections.shuffle(shuffled, random);
				List<String> top = null;
				double topScore = Double.NEGATIVE_INFINITY;
				for (List<String> p : aima.core.util.math.permute.PermutationGenerator.generatePermutations(shuffled, n)) {
					double score = logp.applyAsDouble(p);
					if (score > topScore + 1e-9) {
						topScore = score;
						top = p;
					}
				}
				recovered += top.equals(phrase) ? 1 : 0;
			}
			Assert.assertEquals(answer[n - 3], recovered, 15);
		}
	}

	/** The grammar with probability 1 for every rule and word: the CYK parser then recognises its sentences. */
	private static ProbCNFGrammar recogniser(Grammar g) {
		Map<String, List<Pair<List<String>, Double>>> rules = new java.util.LinkedHashMap<>();
		g.getRules().forEach((lhs, alts) -> {
			for (List<String> rhs : alts)
				rules.computeIfAbsent(lhs, k -> new ArrayList<>()).add(new Pair<>(rhs, 1.0));
		});
		Map<String, List<Pair<String, Double>>> lexicon = new java.util.LinkedHashMap<>();
		g.getLexicon().forEach((cat, words) -> {
			for (String w : words)
				lexicon.computeIfAbsent(cat, k -> new ArrayList<>()).add(new Pair<>(w, 1.0));
		});
		return new ProbGrammar(g.getName(), rules, lexicon).toProbCNFGrammar();
	}

	private static boolean cykAccepts(ProbCNFGrammar g, List<String> s) {
		List<String> lower = new ArrayList<>();
		for (String w : s)
			lower.add(w.toLowerCase());
		return new CYK().parse(lower, g)[g.vars.indexOf("S")][0][s.size() - 1] > 0;
	}

	/** A random sentence of E0 from the symbol, or null if it gets deeper than depth. */
	private static List<String> generate(Grammar g, String symbol, int depth, java.util.Random random) {
		List<String> words = g.getLexicon().get(symbol);
		if (words != null && (!g.getRules().containsKey(symbol) || random.nextDouble() < 0.5))
			return new ArrayList<>(Collections.singletonList(words.get(random.nextInt(words.size()))));
		if (depth == 0)
			return null;
		List<List<String>> alts = g.getRules().get(symbol);
		List<String> out = new ArrayList<>();
		for (String s : alts.get(random.nextInt(alts.size()))) {
			List<String> part = generate(g, s, depth - 1, random);
			if (part == null)
				return null;
			out.addAll(part);
		}
		return out;
	}

	// 23-Natural-Language-For-Communication/ex_10
	@Test
	public void testCh23Ex10() {
		Grammar e0 = aima.core.nlp.data.grammars.GrammarExamples.E0();
		Grammar cnf = aima.core.nlp.parsing.GrammarCNF.toCNF(e0);
		for (List<List<String>> alts : cnf.getRules().values())
			for (List<String> rhs : alts) {
				Assert.assertEquals(2, rhs.size());
				Assert.assertFalse(rhs.contains("S"));
				for (String s : rhs)
					Assert.assertTrue(cnf.getRules().containsKey(s) || cnf.getLexicon().containsKey(s));
			}
		ProbCNFGrammar cyk = recogniser(cnf);
		// words with the same categories are interchangeable: one of each kind, all strings up to 4
		Map<Set<String>, String> kinds = new java.util.LinkedHashMap<>();
		Set<String> words = new java.util.TreeSet<>();
		for (List<String> ws : e0.getLexicon().values())
			words.addAll(ws);
		for (String w : words)
			kinds.putIfAbsent(new HashSet<>(e0.categoriesOf(w)), w);
		List<String> kindWords = new ArrayList<>(kinds.values());
		Chart original = new Chart(e0), converted = new Chart(cnf);
		int sentences = 0;
		for (int n = 1; n <= 4; n++)
			for (int code = 0; code < Math.pow(kindWords.size(), n); code++) {
				List<String> s = new ArrayList<>();
				for (int i = 0, c = code; i < n; i++, c /= kindWords.size())
					s.add(kindWords.get(c % kindWords.size()));
				boolean accepted = !original.parses(s, "S").isEmpty();
				Assert.assertEquals(s.toString(), accepted, !converted.parses(s, "S").isEmpty());
				Assert.assertEquals(s.toString(), accepted, cykAccepts(cyk, s));
				sentences += accepted ? 1 : 0;
			}
		Assert.assertTrue(sentences > 100);
		// as in the community answer: 15 binary rules, 17 words for NP and 12 for VP
		int binaryRules = 0;
		for (List<List<String>> alts : cnf.getRules().values())
			binaryRules += alts.size();
		Assert.assertEquals(15, binaryRules);
		java.util.function.Function<String, Set<List<String>>> rulesOf = x -> new HashSet<>(cnf.getRules().get(x));
		Set<List<String>> start = new HashSet<>(Arrays.asList(Arrays.asList("NP", "VP"), Arrays.asList("S'", "Conjunction_S'")));
		Assert.assertEquals(start, rulesOf.apply("S"));
		Assert.assertEquals(start, rulesOf.apply("S'"));
		Assert.assertEquals(Collections.singletonList(Arrays.asList("Conjunction", "S'")), cnf.getRules().get("Conjunction_S'"));
		Assert.assertEquals(new HashSet<>(Arrays.asList(Arrays.asList("Article", "Noun"), Arrays.asList("Digit", "Digit"),
				Arrays.asList("NP", "PP"), Arrays.asList("NP", "RelClause"))), rulesOf.apply("NP"));
		Assert.assertEquals(17, cnf.getLexicon().get("NP").size());
		Assert.assertEquals(12, cnf.getLexicon().get("VP").size());
		for (String gone : new String[] { "Pronoun", "Name", "Verb" })
			Assert.assertFalse(gone, cnf.getLexicon().containsKey(gone));
		// longer sentences of E0, generated with a depth bound, are accepted too
		java.util.Random random = new java.util.Random(10);
		int longer = 0;
		for (int k = 0; k < 500 && longer < 10; k++) {
			List<String> s = generate(e0, "S", 6, random);
			if (s == null || s.size() < 5 || s.size() > 8)
				continue;
			longer++;
			Assert.assertFalse(s.toString(), converted.parses(s, "S").isEmpty());
			Assert.assertTrue(s.toString(), cykAccepts(cyk, s));
		}
		Assert.assertEquals(10, longer);
	}

	// 23-Natural-Language-For-Communication/ex_21
	@Test
	public void testCh23Ex21() {
		// the phone HMM for [m]; the HMM starts from X_0, so a silent Start state enters Onset
		String[] states = { "Start", "Onset", "Mid", "End", "Final" };
		double[][] transition = { { 0, 1, 0, 0, 0 }, { 0, 0.3, 0.7, 0, 0 }, { 0, 0, 0.9, 0.1, 0 }, { 0, 0, 0, 0.4, 0.6 },
				{ 0, 0, 0, 0, 1 } };
		double[][] emission = { { 0, 0, 0, 0, 0, 0, 0 }, { 0.5, 0.2, 0.3, 0, 0, 0, 0 }, { 0, 0, 0.2, 0.7, 0.1, 0, 0 },
				{ 0, 0, 0, 0.1, 0, 0.5, 0.4 }, { 0, 0, 0, 0, 0, 0, 0 } };
		Map<Object, aima.core.util.math.Matrix> sensor = new java.util.LinkedHashMap<>();
		for (int k = 0; k < 7; k++) {
			aima.core.util.math.Matrix o = new aima.core.util.math.Matrix(5, 5);
			for (int i = 0; i < 5; i++)
				o.set(i, i, emission[i][k]);
			sensor.put("C" + (k + 1), o);
		}
		aima.core.probability.util.RandVar phone = new aima.core.probability.util.RandVar("Phone",
				new aima.core.probability.domain.ArbitraryTokenDomain(true, (Object[]) states));
		aima.core.probability.hmm.impl.HMM hmm = new aima.core.probability.hmm.impl.HMM(phone,
				new aima.core.util.math.Matrix(transition), sensor,
				new aima.core.util.math.Matrix(new double[] { 1, 0, 0, 0, 0 }, 5));
		int[] ev = { 1, 2, 3, 4, 4, 6, 7 };
		List<List<aima.core.probability.proposition.AssignmentProposition>> evidence = new ArrayList<>();
		for (int e : ev)
			evidence.add(Collections.singletonList(new aima.core.probability.proposition.AssignmentProposition(phone, "C" + e)));
		double[] probabilities = new double[ev.length];
		List<Object> path = new aima.core.probability.hmm.exact.Viterbi(hmm).mostLikelySequence(evidence, probabilities);
		// the best path by enumeration of the 5^7 sequences
		double best = 0;
		for (int code = 0; code < Math.pow(5, ev.length); code++) {
			double p = 1;
			int previous = 0;
			for (int t = 0, c = code; t < ev.length && p > 0; t++, c /= 5) {
				p *= transition[previous][c % 5] * emission[c % 5][ev[t] - 1];
				previous = c % 5;
			}
			best = Math.max(best, p);
		}
		Assert.assertEquals(Arrays.<Object>asList("Onset", "Onset", "Mid", "Mid", "Mid", "End", "End"), path);
		double expected = (0.5 * 0.2 * 0.2 * 0.7 * 0.7 * 0.5 * 0.4) * (0.3 * 0.7 * 0.9 * 0.9 * 0.1 * 0.4);
		Assert.assertEquals(expected, best, 1e-15);
		Assert.assertEquals(1.33358e-5, expected, 1e-10);
		// the probability of the best path divided by P(C1) = 0.5
		Assert.assertEquals(expected, probabilities[ev.length - 1] * 0.5, 1e-15);
		// as in the community answer: the Viterbi messages, the 5 possible paths, the second best, the total
		// probability, and the best path ending in Final
		double[] messages = new double[ev.length];
		for (int t = 0; t < ev.length; t++)
			messages[t] = probabilities[t] * 0.5;
		Assert.assertArrayEquals(new double[] { 0.5, 0.03, 0.0042, 0.002646, 0.00166698, 0.000083349, 0.000013336 },
				messages, 5e-10);
		List<Double> paths = new ArrayList<>();
		for (int code = 0; code < Math.pow(5, ev.length); code++) {
			double p = 1;
			int previous = 0;
			for (int t = 0, c = code; t < ev.length && p > 0; t++, c /= 5) {
				p *= transition[previous][c % 5] * emission[c % 5][ev[t] - 1];
				previous = c % 5;
			}
			if (p > 0)
				paths.add(p);
		}
		paths.sort(Collections.reverseOrder());
		Assert.assertEquals(5, paths.size());
		Assert.assertEquals(6.67e-6, paths.get(1), 5e-9);
		Assert.assertEquals(2.13e-5, paths.stream().mapToDouble(x -> x).sum(), 5e-8);
		Assert.assertEquals(8.00e-6, best * 0.6, 5e-9);
	}

	// 23-Natural-Language-For-Communication/ex_19
	@Test
	public void testCh23Ex19() {
		// d_i = START(f_i) - END(f_i-1) - 1, for the French spans (start, end) of the phrases f_1..f_n listed in
		// the order of the English phrases
		java.util.function.Function<int[][], int[]> distortions = spans -> {
			int[] d = new int[spans.length];
			for (int i = 0; i < spans.length; i++)
				d[i] = spans[i][0] - (i == 0 ? 0 : spans[i - 1][1]) - 1;
			return d;
		};
		// Figure 23.13: Il y a un (1-4), malodorant (6), wumpus (5), qui dort (7-8), a 2 2 (9-11)
		int[][] figure = { { 1, 4 }, { 6, 6 }, { 5, 5 }, { 7, 8 }, { 9, 11 } };
		Assert.assertArrayEquals(new int[] { 0, 1, -2, 1, 0 }, distortions.apply(figure));
		// "the red car" -> "la voiture rouge": la (1), rouge (3), voiture (2)
		int[] redCar = distortions.apply(new int[][] { { 1, 1 }, { 3, 3 }, { 2, 2 } });
		// as in the community answer
		Assert.assertArrayEquals(new int[] { 0, 1, -2 }, redCar);
		Assert.assertEquals(-1, Arrays.stream(redCar).sum());
		// in general the sum is END(f_n) - N
		int[] lengths = { 1, 2, 1, 3 };
		for (List<Integer> perm : aima.core.util.math.permute.PermutationGenerator
				.generatePermutations(Arrays.asList(0, 1, 2, 3), 4)) {
			int[] starts = new int[4];
			int pos = 1;
			for (int k : perm) {
				starts[k] = pos;
				pos += lengths[k];
			}
			int[][] spans = new int[4][];
			for (int k = 0; k < 4; k++)
				spans[k] = new int[] { starts[k], starts[k] + lengths[k] - 1 };
			// as in the community answer
			Assert.assertEquals(spans[3][1] - 7, Arrays.stream(distortions.apply(spans)).sum());
		}
	}
}

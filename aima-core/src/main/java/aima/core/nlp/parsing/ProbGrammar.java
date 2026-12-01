package aima.core.nlp.parsing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import aima.core.nlp.parsing.grammars.ProbCNFGrammar;
import aima.core.nlp.parsing.grammars.Rule;
import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.2
 * (3rd Edition: Section 23.1).<br>
 * <br>
 * A probabilistic context-free grammar: each rule and each word of the
 * lexicon has a probability, written in brackets as in aima-python, e.g.,
 * probRules("A", "B C [0.3] | D E [0.7]"). A random sentence comes with its
 * probability, the product of those of the rules and words used.
 *
 * @author Donato Meoli
 */
public class ProbGrammar {
	private final String name;
	private final Map<String, List<Pair<List<String>, Double>>> rules;
	private final Map<String, List<Pair<String, Double>>> lexicon;
	private final Map<String, List<Pair<String, Double>>> categories = new HashMap<>();

	public ProbGrammar(String name, Map<String, List<Pair<List<String>, Double>>> rules,
			Map<String, List<Pair<String, Double>>> lexicon) {
		this.name = name;
		this.rules = rules;
		this.lexicon = lexicon;
		for (Map.Entry<String, List<Pair<String, Double>>> e : lexicon.entrySet()) {
			for (Pair<String, Double> w : e.getValue()) {
				categories.computeIfAbsent(w.getFirst(), k -> new ArrayList<>())
						.add(new Pair<>(e.getKey(), w.getSecond()));
			}
		}
	}

	/**
	 * @param lhsAndRhs
	 *            the left-hand sides alternated with their right-hand sides,
	 *            e.g., "A", "B C [0.3] | D E [0.7]".
	 * @return the map {A=[&lt;[B, C], 0.3&gt;, &lt;[D, E], 0.7&gt;]}.
	 */
	public static Map<String, List<Pair<List<String>, Double>>> probRules(String... lhsAndRhs) {
		Map<String, List<Pair<List<String>, Double>>> rules = new LinkedHashMap<>();
		for (int i = 0; i + 1 < lhsAndRhs.length; i += 2) {
			List<Pair<List<String>, Double>> alternatives = new ArrayList<>();
			for (String alt : lhsAndRhs[i + 1].split("\\|")) {
				List<String> tokens = Grammar.tokens(alt);
				double p = probability(tokens.remove(tokens.size() - 1));
				alternatives.add(new Pair<>(tokens, p));
			}
			rules.put(lhsAndRhs[i], alternatives);
		}
		return rules;
	}

	/**
	 * @param lhsAndWords
	 *            the lexical categories alternated with their words, e.g.,
	 *            "Article", "the [0.5] | a [0.25] | an [0.25]".
	 * @return the map {Article=[&lt;the, 0.5&gt;, &lt;a, 0.25&gt;, &lt;an,
	 *         0.25&gt;]}.
	 */
	public static Map<String, List<Pair<String, Double>>> probLexicon(String... lhsAndWords) {
		Map<String, List<Pair<String, Double>>> lexicon = new LinkedHashMap<>();
		for (int i = 0; i + 1 < lhsAndWords.length; i += 2) {
			List<Pair<String, Double>> words = new ArrayList<>();
			for (String alt : lhsAndWords[i + 1].split("\\|")) {
				List<String> tokens = Grammar.tokens(alt);
				words.add(new Pair<>(tokens.get(0), probability(tokens.get(tokens.size() - 1))));
			}
			lexicon.put(lhsAndWords[i], words);
		}
		return lexicon;
	}

	private static double probability(String bracketed) {
		return Double.parseDouble(bracketed.substring(1, bracketed.length() - 1));
	}

	public String getName() {
		return name;
	}

	public Map<String, List<Pair<List<String>, Double>>> getRules() {
		return Collections.unmodifiableMap(rules);
	}

	public Map<String, List<Pair<String, Double>>> getLexicon() {
		return Collections.unmodifiableMap(lexicon);
	}

	/**
	 * @return the right-hand sides the category can be rewritten as, with
	 *         their probabilities.
	 */
	public List<Pair<List<String>, Double>> rewritesFor(String category) {
		return rules.getOrDefault(category, Collections.emptyList());
	}

	/**
	 * @return true if the word is of the category.
	 */
	public boolean isa(String word, String category) {
		for (Pair<String, Double> c : categoriesOf(word)) {
			if (c.getFirst().equals(category)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * @return the lexical categories of the word, with the probabilities of
	 *         the word in each.
	 */
	public List<Pair<String, Double>> categoriesOf(String word) {
		return categories.getOrDefault(word, Collections.emptyList());
	}

	/**
	 * @return the rules X -&gt; Y Z [p] of a grammar in Chomsky normal form, as
	 *         pairs ([X, Y, Z], p).
	 * @throws IllegalStateException
	 *             if a rule is not in Chomsky normal form.
	 */
	public List<Pair<List<String>, Double>> cnfRules() {
		List<Pair<List<String>, Double>> cnf = new ArrayList<>();
		for (Map.Entry<String, List<Pair<List<String>, Double>>> e : rules.entrySet()) {
			for (Pair<List<String>, Double> r : e.getValue()) {
				List<String> rhs = r.getFirst();
				if (rhs.size() != 2) {
					throw new IllegalStateException("The rule " + e.getKey() + " -> " + String.join(" ", rhs)
							+ " is not in CNF.");
				}
				cnf.add(new Pair<>(Arrays.asList(e.getKey(), rhs.get(0), rhs.get(1)), r.getSecond()));
			}
		}
		return cnf;
	}

	/**
	 * @return the grammar in Chomsky normal form as the ProbCNFGrammar of
	 *         {@link CYK}, whose variables are written in uppercase, so that
	 *         the categories become uppercase (e.g., Article becomes ARTICLE)
	 *         and the words lowercase; a category with characters other than
	 *         letters (e.g., NP_VP or S', as made by {@link GrammarCNF}) gets a
	 *         fresh name of uppercase letters.
	 */
	public ProbCNFGrammar toProbCNFGrammar() {
		Map<String, String> names = new HashMap<>();
		Set<String> used = new HashSet<>();
		for (String c : symbols())
			if (c.chars().allMatch(Character::isLetter))
				used.add(c.toUpperCase());
		int counter = 0;
		for (String c : symbols()) {
			if (c.chars().allMatch(Character::isLetter)) {
				names.put(c, c.toUpperCase());
				continue;
			}
			String name;
			do {
				name = "";
				for (int k = counter++; ; k = k / 26 - 1) {
					name = (char) ('A' + k % 26) + name;
					if (k < 26)
						break;
				}
				name = "X" + name;
			} while (used.contains(name));
			used.add(name);
			names.put(c, name);
		}
		List<Rule> cnf = new ArrayList<>();
		for (Pair<List<String>, Double> r : cnfRules()) {
			List<String> xyz = r.getFirst();
			cnf.add(new Rule(names.get(xyz.get(0)), names.get(xyz.get(1)) + "," + names.get(xyz.get(2)),
					r.getSecond().floatValue()));
		}
		for (Map.Entry<String, List<Pair<String, Double>>> e : lexicon.entrySet()) {
			for (Pair<String, Double> w : e.getValue()) {
				cnf.add(new Rule(names.get(e.getKey()), w.getFirst().toLowerCase(), w.getSecond().floatValue()));
			}
		}
		ProbCNFGrammar g = new ProbCNFGrammar();
		if (!g.addRules(cnf)) {
			throw new IllegalStateException("The grammar " + name + " is not a valid ProbCNFGrammar.");
		}
		return g;
	}

	/** The categories of the rules and of the lexicon. */
	private Set<String> symbols() {
		Set<String> symbols = new LinkedHashSet<>(rules.keySet());
		for (List<Pair<List<String>, Double>> alts : rules.values())
			for (Pair<List<String>, Double> r : alts)
				symbols.addAll(r.getFirst());
		symbols.addAll(lexicon.keySet());
		return symbols;
	}

	/**
	 * @return a random sentence of S, with the rules and words chosen with
	 *         their probabilities, and its probability.
	 */
	public Pair<String, Double> generateRandom(Random random) {
		return generateRandom("S", random);
	}

	/**
	 * @return a random sentence of the categories (separated by blanks), with
	 *         the rules and words chosen with their probabilities, and its
	 *         probability.
	 */
	public Pair<String, Double> generateRandom(String S, Random random) {
		List<String> into = new ArrayList<>();
		double p = rewrite(Grammar.tokens(S), into, random);
		return new Pair<>(String.join(" ", into), p);
	}

	private double rewrite(List<String> tokens, List<String> into, Random random) {
		double p = 1;
		for (String token : tokens) {
			if (rules.containsKey(token)) {
				Pair<List<String>, Double> choice = weightedChoice(rules.get(token), random);
				p *= choice.getSecond() * rewrite(choice.getFirst(), into, random);
			} else if (lexicon.containsKey(token)) {
				Pair<String, Double> choice = weightedChoice(lexicon.get(token), random);
				into.add(choice.getFirst());
				p *= choice.getSecond();
			} else {
				into.add(token);
			}
		}
		return p;
	}

	private static <T> Pair<T, Double> weightedChoice(List<Pair<T, Double>> choices, Random random) {
		double sum = 0;
		for (Pair<T, Double> c : choices) {
			sum += c.getSecond();
		}
		double r = random.nextDouble() * sum;
		for (Pair<T, Double> c : choices) {
			r -= c.getSecond();
			if (r < 0) {
				return c;
			}
		}
		return choices.get(choices.size() - 1);
	}

	@Override
	public String toString() {
		return "<ProbGrammar " + name + ">";
	}
}

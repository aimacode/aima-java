package aima.core.nlp.parsing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.2 (3rd
 * Edition: Section 23.1).<br>
 * <br>
 * A context-free grammar: rewrite rules from each nonterminal category to
 * alternative sequences of categories, and a lexicon from each lexical
 * category to its words, as the grammar E<sub>0</sub> of the wumpus world
 * (Figures 23.2 and 23.3). Rules and lexicon are written as in aima-python,
 * e.g., rules("A", "B C | D E") and lexicon("Article", "the | a | an").
 *
 * @author Donato Meoli
 */
public class Grammar {
	private final String name;
	private final Map<String, List<List<String>>> rules;
	private final Map<String, List<String>> lexicon;
	private final Map<String, List<String>> categories = new HashMap<>();

	/**
	 * @param rules
	 *            the alternatives of each nonterminal category, in the order of
	 *            the map.
	 * @param lexicon
	 *            the words of each lexical category.
	 */
	public Grammar(String name, Map<String, List<List<String>>> rules, Map<String, List<String>> lexicon) {
		this.name = name;
		this.rules = rules;
		this.lexicon = lexicon;
		for (Map.Entry<String, List<String>> e : lexicon.entrySet()) {
			for (String word : e.getValue()) {
				categories.computeIfAbsent(word, w -> new ArrayList<>()).add(e.getKey());
			}
		}
	}

	/**
	 * @param lhsAndRhs
	 *            the left-hand sides alternated with their right-hand sides,
	 *            e.g., "A", "B C | D E", "B", "E | a | b c".
	 * @return the map {A=[[B, C], [D, E]], B=[[E], [a], [b, c]]}.
	 */
	public static Map<String, List<List<String>>> rules(String... lhsAndRhs) {
		Map<String, List<List<String>>> rules = new LinkedHashMap<>();
		for (int i = 0; i + 1 < lhsAndRhs.length; i += 2) {
			List<List<String>> alternatives = new ArrayList<>();
			for (String alt : lhsAndRhs[i + 1].split("\\|")) {
				alternatives.add(tokens(alt));
			}
			rules.put(lhsAndRhs[i], alternatives);
		}
		return rules;
	}

	/**
	 * @param lhsAndWords
	 *            the lexical categories alternated with their words, e.g.,
	 *            "Article", "the | a | an".
	 * @return the map {Article=[the, a, an]}.
	 */
	public static Map<String, List<String>> lexicon(String... lhsAndWords) {
		Map<String, List<String>> lexicon = new LinkedHashMap<>();
		for (int i = 0; i + 1 < lhsAndWords.length; i += 2) {
			List<String> words = new ArrayList<>();
			for (String w : lhsAndWords[i + 1].split("\\|")) {
				words.add(w.trim());
			}
			lexicon.put(lhsAndWords[i], words);
		}
		return lexicon;
	}

	static List<String> tokens(String s) {
		String t = s.trim();
		return t.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(t.split("\\s+")));
	}

	public String getName() {
		return name;
	}

	public Map<String, List<List<String>>> getRules() {
		return Collections.unmodifiableMap(rules);
	}

	public Map<String, List<String>> getLexicon() {
		return Collections.unmodifiableMap(lexicon);
	}

	/**
	 * @return the right-hand sides the category can be rewritten as (none for
	 *         a lexical category).
	 */
	public List<List<String>> rewritesFor(String category) {
		return rules.getOrDefault(category, Collections.emptyList());
	}

	/**
	 * @return true if the word is of the category.
	 */
	public boolean isa(String word, String category) {
		return categoriesOf(word).contains(category);
	}

	/**
	 * @return the lexical categories of the word.
	 */
	public List<String> categoriesOf(String word) {
		return categories.getOrDefault(word, Collections.emptyList());
	}

	/**
	 * @return the rules X -&gt; Y Z of a grammar in Chomsky normal form, as
	 *         [X, Y, Z].
	 * @throws IllegalStateException
	 *             if a rule is not in Chomsky normal form.
	 */
	public List<List<String>> cnfRules() {
		List<List<String>> cnf = new ArrayList<>();
		for (Map.Entry<String, List<List<String>>> e : rules.entrySet()) {
			for (List<String> rhs : e.getValue()) {
				if (rhs.size() != 2) {
					throw new IllegalStateException("The rule " + e.getKey() + " -> " + String.join(" ", rhs)
							+ " is not in CNF.");
				}
				cnf.add(Arrays.asList(e.getKey(), rhs.get(0), rhs.get(1)));
			}
		}
		return cnf;
	}

	/**
	 * @return a random sentence of S, each category replaced by one of its
	 *         rules or words chosen at random.
	 */
	public String generateRandom(Random random) {
		return generateRandom("S", random);
	}

	/**
	 * @return a random sentence of the categories (separated by blanks), each
	 *         replaced by one of its rules or words chosen at random.
	 */
	public String generateRandom(String S, Random random) {
		List<String> into = new ArrayList<>();
		rewrite(tokens(S), into, random);
		return String.join(" ", into);
	}

	private void rewrite(List<String> tokens, List<String> into, Random random) {
		for (String token : tokens) {
			if (rules.containsKey(token)) {
				List<List<String>> alternatives = rules.get(token);
				rewrite(alternatives.get(random.nextInt(alternatives.size())), into, random);
			} else if (lexicon.containsKey(token)) {
				List<String> words = lexicon.get(token);
				into.add(words.get(random.nextInt(words.size())));
			} else {
				into.add(token);
			}
		}
	}

	@Override
	public String toString() {
		return "<Grammar " + name + ">";
	}
}

package aima.core.nlp.parsing;

import aima.core.util.datastructure.Pair;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Exercise 23.10.<br>
 * <br>
 * The conversion of a grammar into Chomsky Normal Form, where every rule is X
 * -&gt; Y Z or X -&gt; word and the start symbol never occurs on a right-hand
 * side, in the five steps of the exercise:
 * <ol>
 * <li>a new start symbol S' takes the place of S everywhere and S -&gt; S' is
 * added;</li>
 * <li>rules with an empty right-hand side are not supported (the grammars of
 * the book have none);</li>
 * <li>a word inside a longer right-hand side is replaced by a new symbol
 * W_word with W_word -&gt; word;</li>
 * <li>each unit rule X -&gt; Y is replaced by X -&gt; rhs for every rule Y
 * -&gt; rhs, multiplying the probabilities (a cycle of unit rules only adds
 * derivations that already exist in a Grammar, and is rejected in a
 * ProbGrammar);</li>
 * <li>each X -&gt; Y Z ... is split into X -&gt; Y Z' and Z' -&gt; Z ..., where
 * the new symbol is named after the symbols it stands for, joined by '_'.</li>
 * </ol>
 * Symbols that the start symbol can no longer reach are dropped. The result
 * generates the same sentences (with the same probabilities, for a
 * ProbGrammar).
 *
 * @author Donato Meoli
 */
public class GrammarCNF {

	private GrammarCNF() {
	}

	/** @return the grammar in CNF, with start symbol S. */
	public static Grammar toCNF(Grammar grammar) {
		Map<String, List<Pair<List<String>, Double>>> rules = new LinkedHashMap<>();
		grammar.getRules().forEach((lhs, alts) -> {
			List<Pair<List<String>, Double>> l = new ArrayList<>();
			for (List<String> rhs : alts)
				l.add(new Pair<>(rhs, 1.0));
			rules.put(lhs, l);
		});
		Map<String, List<Pair<String, Double>>> lexicon = new LinkedHashMap<>();
		grammar.getLexicon().forEach((cat, words) -> {
			List<Pair<String, Double>> l = new ArrayList<>();
			for (String w : words)
				l.add(new Pair<>(w, 1.0));
			lexicon.put(cat, l);
		});
		ProbGrammar cnf = convert(grammar.getName(), rules, lexicon, "S", false);
		Map<String, List<List<String>>> newRules = new LinkedHashMap<>();
		cnf.getRules().forEach((lhs, alts) -> {
			List<List<String>> l = new ArrayList<>();
			for (Pair<List<String>, Double> r : alts)
				l.add(r.getFirst());
			newRules.put(lhs, l);
		});
		Map<String, List<String>> newLexicon = new LinkedHashMap<>();
		cnf.getLexicon().forEach((cat, words) -> {
			List<String> l = new ArrayList<>();
			for (Pair<String, Double> w : words)
				l.add(w.getFirst());
			newLexicon.put(cat, l);
		});
		return new Grammar(cnf.getName(), newRules, newLexicon);
	}

	/**
	 * @return the grammar in CNF, with start symbol S.
	 * @throws IllegalArgumentException
	 *             if the grammar has a cycle of unit rules.
	 */
	public static ProbGrammar toCNF(ProbGrammar grammar) {
		return convert(grammar.getName(), grammar.getRules(), grammar.getLexicon(), "S", true);
	}

	private static class Rule {
		final String lhs;
		final List<String> rhs;
		final double p;

		Rule(String lhs, List<String> rhs, double p) {
			this.lhs = lhs;
			this.rhs = rhs;
			this.p = p;
		}
	}

	private static ProbGrammar convert(String name, Map<String, List<Pair<List<String>, Double>>> grammarRules,
			Map<String, List<Pair<String, Double>>> grammarLexicon, String start, boolean probabilistic) {
		Set<String> names = new HashSet<>(grammarRules.keySet());
		names.addAll(grammarLexicon.keySet());
		List<Rule> rules = new ArrayList<>(), lexicon = new ArrayList<>();
		// (a) a new start symbol, which then occurs only on the left-hand side of S -> S'
		String newStart = fresh(start + "'", names);
		grammarRules.forEach((lhs, alts) -> {
			for (Pair<List<String>, Double> r : alts) {
				List<String> rhs = new ArrayList<>();
				for (String s : r.getFirst())
					rhs.add(s.equals(start) ? newStart : s);
				rules.add(new Rule(lhs.equals(start) ? newStart : lhs, rhs, r.getSecond()));
			}
		});
		grammarLexicon.forEach((cat, words) -> {
			for (Pair<String, Double> w : words)
				lexicon.add(new Rule(cat.equals(start) ? newStart : cat, Collections.singletonList(w.getFirst()),
						w.getSecond()));
		});
		rules.add(new Rule(start, Collections.singletonList(newStart), 1.0));
		// (b) no empty right-hand sides
		for (Rule r : rules)
			if (r.rhs.isEmpty())
				throw new IllegalArgumentException("Rules with an empty right-hand side are not supported.");
		// (c) words only in rules of the form X -> word
		Set<String> categories = new HashSet<>();
		for (Rule r : rules)
			categories.add(r.lhs);
		for (Rule r : lexicon)
			categories.add(r.lhs);
		Map<String, String> wordSymbols = new LinkedHashMap<>();
		List<Rule> stepC = new ArrayList<>();
		for (Rule r : rules) {
			if (r.rhs.size() == 1 && !categories.contains(r.rhs.get(0))) {
				lexicon.add(r);
				continue;
			}
			List<String> rhs = new ArrayList<>();
			for (String s : r.rhs) {
				if (!categories.contains(s) && !wordSymbols.containsKey(s)) {
					wordSymbols.put(s, fresh("W_" + s, names));
					lexicon.add(new Rule(wordSymbols.get(s), Collections.singletonList(s), 1.0));
				}
				rhs.add(wordSymbols.getOrDefault(s, s));
			}
			stepC.add(new Rule(r.lhs, rhs, r.p));
		}
		// (d) no unit rules X -> Y: X takes the rules and the words of every Y it reaches
		Map<String, List<Pair<String, Double>>> units = new LinkedHashMap<>();
		for (Rule r : stepC)
			if (r.rhs.size() == 1)
				units.computeIfAbsent(r.lhs, k -> new ArrayList<>()).add(new Pair<>(r.rhs.get(0), r.p));
		Map<Pair<String, List<String>>, Double> merged = new LinkedHashMap<>();
		Map<Pair<String, String>, Double> words = new LinkedHashMap<>();
		Set<String> symbols = new LinkedHashSet<>();
		for (Rule r : stepC)
			symbols.add(r.lhs);
		for (Rule r : lexicon)
			symbols.add(r.lhs);
		for (String x : symbols) {
			List<Pair<String, Double>> reached = new ArrayList<>();
			reached.add(new Pair<>(x, 1.0));
			reach(x, 1.0, new HashSet<>(Collections.singleton(x)), units, reached, probabilistic);
			for (Pair<String, Double> yq : reached) {
				for (Rule r : stepC)
					if (r.lhs.equals(yq.getFirst()) && r.rhs.size() > 1)
						merged.merge(new Pair<>(x, r.rhs), yq.getSecond() * r.p, Double::sum);
				for (Rule r : lexicon)
					if (r.lhs.equals(yq.getFirst()))
						words.merge(new Pair<>(x, r.rhs.get(0)), yq.getSecond() * r.p, Double::sum);
			}
		}
		// (e) binary right-hand sides, sharing the new symbol of a common tail
		Map<List<String>, String> tails = new LinkedHashMap<>();
		Map<Pair<String, List<String>>, Double> binary = new LinkedHashMap<>();
		for (Map.Entry<Pair<String, List<String>>, Double> e : merged.entrySet()) {
			List<String> rhs = e.getKey().getSecond();
			List<String> two = rhs.size() == 2 ? rhs
					: Arrays.asList(rhs.get(0), tailSymbol(rhs.subList(1, rhs.size()), tails, binary, names));
			binary.merge(new Pair<>(e.getKey().getFirst(), two), e.getValue(), Double::sum);
		}
		// keep only what the start symbol reaches
		Set<String> reachable = new HashSet<>(Collections.singleton(start));
		Deque<String> frontier = new ArrayDeque<>(reachable);
		while (!frontier.isEmpty()) {
			String x = frontier.pop();
			for (Pair<String, List<String>> r : binary.keySet())
				if (r.getFirst().equals(x))
					for (String s : r.getSecond())
						if (reachable.add(s))
							frontier.push(s);
		}
		Map<String, List<Pair<List<String>, Double>>> newRules = new LinkedHashMap<>();
		binary.forEach((r, p) -> {
			if (reachable.contains(r.getFirst()))
				newRules.computeIfAbsent(r.getFirst(), k -> new ArrayList<>()).add(new Pair<>(r.getSecond(), p));
		});
		Map<String, List<Pair<String, Double>>> newLexicon = new LinkedHashMap<>();
		words.forEach((w, p) -> {
			if (reachable.contains(w.getFirst()))
				newLexicon.computeIfAbsent(w.getFirst(), k -> new ArrayList<>()).add(new Pair<>(w.getSecond(), p));
		});
		return new ProbGrammar(name + " (CNF)", newRules, newLexicon);
	}

	private static String fresh(String name, Set<String> names) {
		while (names.contains(name))
			name += "'";
		names.add(name);
		return name;
	}

	private static void reach(String x, double p, Set<String> chain, Map<String, List<Pair<String, Double>>> units,
			List<Pair<String, Double>> out, boolean probabilistic) {
		for (Pair<String, Double> yq : units.getOrDefault(x, Collections.emptyList())) {
			String y = yq.getFirst();
			if (chain.contains(y)) {
				if (probabilistic)
					throw new IllegalArgumentException("A cycle of unit rules through " + y + ".");
				continue;
			}
			out.add(new Pair<>(y, p * yq.getSecond()));
			Set<String> longer = new HashSet<>(chain);
			longer.add(y);
			reach(y, p * yq.getSecond(), longer, units, out, probabilistic);
		}
	}

	private static String tailSymbol(List<String> tail, Map<List<String>, String> tails,
			Map<Pair<String, List<String>>, Double> binary, Set<String> names) {
		String symbol = tails.get(tail);
		if (symbol == null) {
			symbol = fresh(String.join("_", tail), names);
			tails.put(new ArrayList<>(tail), symbol);
			List<String> two = Arrays.asList(tail.get(0),
					tail.size() == 2 ? tail.get(1) : tailSymbol(tail.subList(1, tail.size()), tails, binary, names));
			binary.merge(new Pair<>(symbol, two), 1.0, Double::sum);
		}
		return symbol;
	}
}

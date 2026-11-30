package aima.core.nlp.parsing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 23.4 and
 * Section 23.3 (3rd Edition: Figure 23.4 and Section 23.2).<br>
 * <br>
 * Bottom-up parsing as a search problem: a state is a sequence of words and
 * categories; the actions first replace each word with one of its lexical
 * categories and then, once only categories are left, replace a span that is
 * the right-hand side of a rule with its left-hand side; the goal is the
 * single category S. The search is A*, with the number of symbols left as
 * both the path cost and the heuristic, or beam search keeping the b
 * shortest states of each step (the ties broken by comparing the symbols, as
 * in aima-python).
 *
 * @author Donato Meoli
 */
public class TextParsing {
	// the shorter state first, then the order of the symbols
	private static final Comparator<List<String>> SHORTER_FIRST = (a, b) -> {
		if (a.size() != b.size()) {
			return Integer.compare(a.size(), b.size());
		}
		for (int i = 0; i < a.size(); i++) {
			int c = a.get(i).compareTo(b.get(i));
			if (c != 0) {
				return c;
			}
		}
		return 0;
	};

	private final Grammar grammar;
	private final String goal;
	// the left-hand sides of each right-hand side of the rules
	private final Map<String, List<String>> combinations = new HashMap<>();

	public TextParsing(Grammar grammar) {
		this(grammar, "S");
	}

	public TextParsing(Grammar grammar, String goal) {
		this.grammar = grammar;
		this.goal = goal;
		for (Map.Entry<String, List<List<String>>> e : grammar.getRules().entrySet()) {
			for (List<String> rhs : e.getValue()) {
				combinations.computeIfAbsent(String.join(" ", rhs), k -> new ArrayList<>()).add(e.getKey());
			}
		}
	}

	/**
	 * @return the states that follow the state: each word replaced by each of
	 *         its lexical categories or, if no word is left, each span that is
	 *         the right-hand side of a rule replaced by its left-hand side.
	 */
	public List<List<String>> actions(List<String> state) {
		List<List<String>> actions = new ArrayList<>();
		for (int i = 0; i < state.size(); i++) {
			for (String X : grammar.categoriesOf(state.get(i))) {
				List<String> next = new ArrayList<>(state);
				next.set(i, X);
				actions.add(next);
			}
		}
		if (actions.isEmpty()) {
			for (int start = 0; start < state.size(); start++) {
				for (int end = start; end <= state.size(); end++) {
					String span = String.join(" ", state.subList(start, end));
					for (String c : combinations.getOrDefault(span, new ArrayList<>())) {
						List<String> next = new ArrayList<>(state.subList(0, start));
						next.add(c);
						next.addAll(state.subList(end, state.size()));
						actions.add(next);
					}
				}
			}
		}
		return actions;
	}

	/**
	 * @return true if A* search reduces the words to the goal.
	 */
	public boolean astarSearchParsing(List<String> words) {
		PriorityQueue<List<String>> frontier = new PriorityQueue<>(SHORTER_FIRST);
		frontier.add(words);
		while (!frontier.isEmpty()) {
			List<String> state = frontier.poll();
			for (List<String> next : actions(state)) {
				if (next.size() == 1 && next.get(0).equals(goal)) {
					return true;
				}
				if (!next.equals(state)) {
					frontier.add(next);
				}
			}
		}
		return false;
	}

	/**
	 * @return true if beam search, with beam width 3, reduces the words to the
	 *         goal.
	 */
	public boolean beamSearchParsing(List<String> words) {
		return beamSearchParsing(words, 3);
	}

	/**
	 * @return true if beam search, with beam width b, reduces the words to the
	 *         goal.
	 */
	public boolean beamSearchParsing(List<String> words, int b) {
		List<List<String>> frontier = new ArrayList<>();
		frontier.add(words);
		while (!frontier.isEmpty()) {
			List<List<String>> next = new ArrayList<>();
			for (List<String> state : frontier) {
				if (state.size() == 1 && state.get(0).equals(goal)) {
					return true;
				}
				for (List<String> child : actions(state)) {
					if (!child.equals(state) && !next.contains(child)) {
						next.add(child);
					}
				}
			}
			next.sort(SHORTER_FIRST);
			frontier = new ArrayList<>(next.subList(0, Math.min(b, next.size())));
		}
		return false;
	}

	@Override
	public String toString() {
		return "TextParsing(" + grammar + ")";
	}
}

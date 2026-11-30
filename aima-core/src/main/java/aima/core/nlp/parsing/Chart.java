package aima.core.nlp.parsing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.3 (3rd
 * Edition: Section 23.2).<br>
 * <br>
 * A chart parser, which keeps in a chart the edges [i, j, A, found, expects]:
 * the words i..j-1 have been found to be the beginning found of a rule A
 * -&gt; found expects. The scanner extends the edges that expect the
 * category of the next word, the predictor adds the rules of the category an
 * edge expects, and the extender completes the edges that expect the
 * category of a complete edge. The parses are the complete edges of S over
 * all the words.
 *
 * @author Donato Meoli
 */
public class Chart {

	/**
	 * An edge of the chart. A found constituent is either a complete edge or a
	 * word with its lexical category, as a pair (category, word).
	 */
	public static class Edge {
		private final int start;
		private final int end;
		private final String lhs;
		private final List<Object> found;
		private final List<String> expects;

		public Edge(int start, int end, String lhs, List<Object> found, List<String> expects) {
			this.start = start;
			this.end = end;
			this.lhs = lhs;
			this.found = found;
			this.expects = expects;
		}

		public int getStart() {
			return start;
		}

		public int getEnd() {
			return end;
		}

		public String getLhs() {
			return lhs;
		}

		public List<Object> getFound() {
			return Collections.unmodifiableList(found);
		}

		public List<String> getExpects() {
			return Collections.unmodifiableList(expects);
		}

		public boolean isComplete() {
			return expects.isEmpty();
		}

		@Override
		public boolean equals(Object o) {
			if (!(o instanceof Edge)) {
				return false;
			}
			Edge other = (Edge) o;
			return start == other.start && end == other.end && lhs.equals(other.lhs) && found.equals(other.found)
					&& expects.equals(other.expects);
		}

		@Override
		public int hashCode() {
			return Objects.hash(start, end, lhs, found, expects);
		}

		@Override
		public String toString() {
			return "[" + start + ", " + end + ", " + lhs + ", " + found + ", " + expects + "]";
		}
	}

	private final Grammar grammar;
	// chart.get(i): the edges that end just before the i-th word
	private List<List<Edge>> chart;
	private List<Set<Edge>> inChart;

	public Chart(Grammar grammar) {
		this.grammar = grammar;
	}

	/**
	 * @return the parses of the words (separated by blanks) as S.
	 */
	public List<Edge> parses(String words) {
		return parses(Grammar.tokens(words), "S");
	}

	/**
	 * @return the parses of the words (separated by blanks) as the category.
	 */
	public List<Edge> parses(String words, String S) {
		return parses(Grammar.tokens(words), S);
	}

	/**
	 * @return the parses of the words as the category S: the complete edges of
	 *         S that span all the words.
	 */
	public List<Edge> parses(List<String> words, String S) {
		parse(words, S);
		List<Edge> parses = new ArrayList<>();
		for (Edge e : chart.get(words.size())) {
			if (e.start == 0 && e.lhs.equals(S) && e.isComplete()) {
				parses.add(new Edge(0, words.size(), S, e.found, new ArrayList<>()));
			}
		}
		return parses;
	}

	/**
	 * Fills the chart for the words.
	 *
	 * @return the chart: the edges that end just before each word.
	 */
	public List<List<Edge>> parse(List<String> words, String S) {
		chart = new ArrayList<>();
		inChart = new ArrayList<>();
		for (int i = 0; i <= words.size(); i++) {
			chart.add(new ArrayList<>());
			inChart.add(new HashSet<>());
		}
		List<String> expects = new ArrayList<>();
		expects.add(S);
		addEdge(new Edge(0, 0, "S_", new ArrayList<>(), expects));
		for (int i = 0; i < words.size(); i++) {
			scanner(i, words.get(i));
		}
		return chart;
	}

	// adds the edge to the chart, and sees if it extends or predicts another
	private void addEdge(Edge edge) {
		if (inChart.get(edge.end).add(edge)) {
			chart.get(edge.end).add(edge);
			if (edge.isComplete()) {
				extender(edge);
			} else {
				predictor(edge);
			}
		}
	}

	// for each edge expecting a word of this category here, extends it
	private void scanner(int j, String word) {
		List<Edge> edges = chart.get(j);
		for (int x = 0; x < edges.size(); x++) {
			Edge e = edges.get(x);
			if (!e.isComplete() && grammar.isa(word, e.expects.get(0))) {
				List<Object> found = new ArrayList<>(e.found);
				found.add(new Pair<>(e.expects.get(0), word));
				addEdge(new Edge(e.start, j + 1, e.lhs, found, new ArrayList<>(e.expects.subList(1, e.expects.size()))));
			}
		}
	}

	// adds the rules of the category the edge expects
	private void predictor(Edge edge) {
		String B = edge.expects.get(0);
		for (List<String> rhs : grammar.rewritesFor(B)) {
			addEdge(new Edge(edge.end, edge.end, B, new ArrayList<>(), new ArrayList<>(rhs)));
		}
	}

	// extends the edges that expect the category of the complete edge
	private void extender(Edge edge) {
		List<Edge> edges = chart.get(edge.start);
		for (int x = 0; x < edges.size(); x++) {
			Edge e = edges.get(x);
			if (!e.isComplete() && e.expects.get(0).equals(edge.lhs)) {
				List<Object> found = new ArrayList<>(e.found);
				found.add(edge);
				addEdge(new Edge(e.start, edge.end, e.lhs, found,
						new ArrayList<>(e.expects.subList(1, e.expects.size()))));
			}
		}
	}

	@Override
	public String toString() {
		return "Chart(" + grammar + ")";
	}
}

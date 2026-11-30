package aima.core.nlp.text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1.2
 * (3rd Edition: Section 22.1.4).<br>
 * <br>
 * A sequence of n tokens (words or characters), the key of an n-gram model;
 * n-grams are ordered lexicographically, as the tuples of aima-python.
 *
 * @author Donato Meoli
 */
public class NGram implements Comparable<NGram> {
	private final String[] tokens;

	public NGram(String... tokens) {
		this.tokens = tokens.clone();
	}

	public NGram(List<String> tokens) {
		this.tokens = tokens.toArray(new String[0]);
	}

	public int size() {
		return tokens.length;
	}

	public String get(int i) {
		return tokens[i];
	}

	public List<String> getTokens() {
		return new ArrayList<>(Arrays.asList(tokens));
	}

	/**
	 * @return the n-gram without its last token.
	 */
	public NGram prefix() {
		return new NGram(Arrays.copyOf(tokens, tokens.length - 1));
	}

	@Override
	public int compareTo(NGram other) {
		for (int i = 0; i < Math.min(tokens.length, other.tokens.length); i++) {
			int c = tokens[i].compareTo(other.tokens[i]);
			if (c != 0) {
				return c;
			}
		}
		return Integer.compare(tokens.length, other.tokens.length);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof NGram && Arrays.equals(tokens, ((NGram) o).tokens);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(tokens);
	}

	@Override
	public String toString() {
		return "(" + String.join(", ", tokens) + ")";
	}
}

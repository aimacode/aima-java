package aima.core.nlp.text;

import aima.core.probability.util.CountingProbDist;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1.3
 * (3rd Edition: Section 22.1.1).<br>
 * <br>
 * A unigram model of characters, the frequencies of the characters of the
 * words.
 *
 * @author Donato Meoli
 */
public class UnigramCharModel extends CountingProbDist<Character> {

	public UnigramCharModel(Iterable<String> words) {
		this(words, 0);
	}

	public UnigramCharModel(Iterable<String> words, double defaultCount) {
		super(null, defaultCount);
		if (words != null) {
			for (String word : words) {
				for (char c : word.toCharArray()) {
					add(c);
				}
			}
		}
	}
}

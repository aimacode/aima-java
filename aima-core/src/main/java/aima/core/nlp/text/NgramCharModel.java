package aima.core.nlp.text;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1.3
 * (3rd Edition: Section 22.1.1).<br>
 * <br>
 * An n-gram model of characters, trained on the characters of each word
 * preceded by a blank, which marks the beginning of the words; the n-grams
 * are made of one-character strings.
 *
 * @author Donato Meoli
 */
public class NgramCharModel extends NgramWordModel {

	public NgramCharModel(int n, List<String> words) {
		this(n, words, 0);
	}

	public NgramCharModel(int n, List<String> words, double defaultCount) {
		super(n, null, defaultCount);
		if (words != null) {
			addSequence(words);
		}
	}

	/**
	 * Adds the character n-grams of each word, preceded by a blank.
	 */
	@Override
	public void addSequence(List<String> words) {
		for (String word : words) {
			List<String> chars = new ArrayList<>();
			for (char c : (" " + word).toCharArray()) {
				chars.add(String.valueOf(c));
			}
			super.addSequence(chars);
		}
	}
}

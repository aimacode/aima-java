package aima.core.nlp.text;

import aima.core.probability.util.CountingProbDist;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1.1
 * (3rd Edition: Section 22.1.4).<br>
 * <br>
 * A unigram model of words, the frequencies of the words of a corpus, which
 * can generate random text.
 *
 * @author Donato Meoli
 */
public class UnigramWordModel extends CountingProbDist<String> {

	public UnigramWordModel(Iterable<String> observations) {
		this(observations, 0);
	}

	public UnigramWordModel(Iterable<String> observations, double defaultCount) {
		super(observations, defaultCount);
	}

	/**
	 * @return n words sampled from the model, separated by blanks.
	 */
	public String samples(int n, Random random) {
		List<String> words = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			words.add(sample(random));
		}
		return String.join(" ", words);
	}
}

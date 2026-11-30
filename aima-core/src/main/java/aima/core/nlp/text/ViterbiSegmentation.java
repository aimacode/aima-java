package aima.core.nlp.text;

import aima.core.probability.util.CountingProbDist;
import java.util.LinkedList;
import java.util.List;

import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1
 * (3rd Edition: Section 22.1, Exercise 22.2).<br>
 * <br>
 * Word segmentation with the Viterbi algorithm: best[i] is the probability of
 * the most likely segmentation of the first i characters by a unigram word
 * model, best[i] = max<sub>j</sub> P(text[j..i)) best[j], and the words are
 * read back from the end.
 *
 * @author Donato Meoli
 */
public class ViterbiSegmentation {

	private ViterbiSegmentation() {
	}

	/**
	 * @return the most likely sequence of words of the text and its
	 *         probability.
	 */
	public static Pair<List<String>, Double> segment(String text, CountingProbDist<String> P) {
		int n = text.length();
		// words[i] is the best word ending at position i
		String[] words = new String[n + 1];
		double[] best = new double[n + 1];
		best[0] = 1.0;
		words[0] = "";
		for (int i = 1; i <= n; i++) {
			words[i] = text.substring(i - 1, i);
		}
		for (int i = 0; i <= n; i++) {
			for (int j = 0; j < i; j++) {
				String w = text.substring(j, i);
				double score = P.probability(w) * best[i - w.length()];
				if (score >= best[i]) {
					best[i] = score;
					words[i] = w;
				}
			}
		}
		LinkedList<String> sequence = new LinkedList<>();
		for (int k = n; k > 0; k -= words[k].length()) {
			sequence.addFirst(words[k]);
		}
		return new Pair<>(sequence, best[n]);
	}
}

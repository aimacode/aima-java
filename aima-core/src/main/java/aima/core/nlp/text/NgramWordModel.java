package aima.core.nlp.text;

import aima.core.probability.util.CountingProbDist;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1.2
 * (3rd Edition: Section 22.1.4).<br>
 * <br>
 * An n-gram model of words: the distribution of the n-grams of a corpus,
 * taken with a sliding window, and the conditional distributions
 * P(w<sub>n</sub> | w<sub>1</sub>, ..., w<sub>n-1</sub>), with which it
 * generates random text as a Markov chain of order n - 1.
 *
 * @author Donato Meoli
 */
public class NgramWordModel extends CountingProbDist<NGram> {
	protected final int n;
	private final Map<NGram, CountingProbDist<String>> condProb = new HashMap<>();

	public NgramWordModel(int n, List<String> words) {
		this(n, words, 0);
	}

	public NgramWordModel(int n, List<String> words, double defaultCount) {
		super(null, defaultCount);
		this.n = n;
		if (words != null) {
			addSequence(words);
		}
	}

	public int getN() {
		return n;
	}

	/**
	 * Adds each n-gram of the words, with a sliding window.
	 */
	public void addSequence(List<String> words) {
		for (int i = 0; i + n <= words.size(); i++) {
			NGram t = new NGram(words.subList(i, i + n));
			add(t);
			addCondProb(t);
		}
	}

	/**
	 * Adds the n-gram to the conditional probability P(w<sub>n</sub> |
	 * w<sub>1</sub>, ..., w<sub>n-1</sub>).
	 */
	public void addCondProb(NGram ngram) {
		condProb.computeIfAbsent(ngram.prefix(), k -> new CountingProbDist<>()).add(ngram.get(ngram.size() - 1));
	}

	/**
	 * @return P(w<sub>n</sub> | w<sub>1</sub>, ..., w<sub>n-1</sub>), or null
	 *         if the prefix has never been seen.
	 */
	public CountingProbDist<String> getCondProb(String... prefix) {
		return condProb.get(new NGram(prefix));
	}

	/**
	 * @return nwords words generated from a random n-gram, each next one
	 *         sampled given the last n - 1 (at least n words; fewer if a prefix
	 *         has never been followed by a word).
	 */
	public String samples(int nwords, Random random) {
		List<String> output = sample(random).getTokens();
		for (int i = n; i < nwords; i++) {
			CountingProbDist<String> next = condProb.get(new NGram(output.subList(output.size() - n + 1, output.size())));
			if (next == null) {
				break;
			}
			output.add(next.sample(random));
		}
		return String.join(" ", output);
	}
}

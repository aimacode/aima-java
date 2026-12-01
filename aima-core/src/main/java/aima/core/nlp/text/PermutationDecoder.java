package aima.core.nlp.text;

import aima.core.probability.util.CountingProbDist;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedSet;
import java.util.TreeSet;

import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.framework.qsearch.GraphSearch;
import aima.core.search.informed.GreedyBestFirstSearch;
import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1
 * (3rd Edition: Section 22.1).<br>
 * <br>
 * Decoding a general permutation (substitution) cipher, an example
 * application of the n-gram models (from aima-python, not in the book). There
 * are 26! permutations, so they cannot all be tried: the decoder searches.
 * A state is a partial map from the letters of the ciphertext to the letters
 * of the plaintext; each action maps the most frequent (in the training
 * text) unmapped letter of the ciphertext to an unused letter, and the goal
 * is a map of all of them. Best-first graph search orders the states by the
 * opposite of the log-likelihood of the text they decode, the product of the
 * probabilities of its words, of its characters and of its character
 * bigrams, the letters not yet mapped standing for themselves (the
 * likelihood itself underflows to 0 on long texts).<br>
 * <br>
 * Note: aima-python looks up the bigrams of characters in a model of the
 * bigrams of words, where they are never found; here the bigrams are those
 * of the characters of the training words, as intended.
 *
 * @author Donato Meoli
 */
public class PermutationDecoder {
	private final UnigramWordModel Pwords;
	private final CountingProbDist<Character> P1;
	private final NgramCharModel P2;
	private String ciphertext;
	private SortedSet<Character> chardomain;

	public PermutationDecoder(String trainingText) {
		List<String> words = TextUtils.words(trainingText);
		Pwords = new UnigramWordModel(words);
		P1 = new CountingProbDist<>();
		for (char c : trainingText.toCharArray()) {
			P1.add(c);
		}
		P2 = new NgramCharModel(2, words);
	}

	/**
	 * @return a decoding of the ciphertext, canonicalized.
	 */
	public String decode(String ciphertext) {
		this.ciphertext = TextUtils.canonicalize(ciphertext);
		// the domain of the search: the letters of the ciphertext
		chardomain = new TreeSet<>();
		for (char c : this.ciphertext.toCharArray()) {
			if (c != ' ') {
				chardomain.add(c);
			}
		}
		Problem<Map<Character, Character>, Pair<Character, Character>> problem = new GeneralProblem<>(
				new HashMap<>(), this::actions, PermutationDecoder::result, s -> s.size() >= chardomain.size());
		GreedyBestFirstSearch<Map<Character, Character>, Pair<Character, Character>> search = new GreedyBestFirstSearch<>(
				new GraphSearch<>(), node -> score(node.getState()));
		Optional<Map<Character, Character>> solution = search.findState(problem);
		Map<Character, Character> code = solution.orElseThrow(IllegalStateException::new);
		return TextUtils.translate(this.ciphertext, c -> String.valueOf(code.getOrDefault(c, c)));
	}

	/**
	 * @return minus the log-probability of the text decoded by the (partial)
	 *         code (see {@link #score(String)}).
	 */
	public double score(Map<Character, Character> code) {
		return score(TextUtils.translate(ciphertext, c -> String.valueOf(code.getOrDefault(c, c))));
	}

	/**
	 * @return minus the log-probability of the text, as the product of the
	 *         probabilities of its words, of its characters and of its
	 *         bigrams, each increased by a small constant against log(0).
	 */
	public double score(String text) {
		double logP = 0;
		for (String w : TextUtils.words(text)) {
			logP += Math.log(Pwords.probability(w) + 1e-20);
		}
		for (char c : text.toCharArray()) {
			logP += Math.log(P1.probability(c) + 1e-5);
		}
		for (String b : TextUtils.bigrams(text)) {
			logP += Math.log(P2.probability(new NGram(b.substring(0, 1), b.substring(1))) + 1e-10);
		}
		return -logP;
	}

	private List<Pair<Character, Character>> actions(Map<Character, Character> state) {
		// the most frequent letter not yet mapped (the first in case of ties)
		Character plainChar = null;
		for (char c : chardomain) {
			if (!state.containsKey(c) && (plainChar == null || P1.probability(c) > P1.probability(plainChar))) {
				plainChar = c;
			}
		}
		List<Pair<Character, Character>> actions = new ArrayList<>();
		for (char cipherChar : ShiftDecoder.ALPHABET.toCharArray()) {
			if (!state.containsValue(cipherChar)) {
				actions.add(new Pair<>(plainChar, cipherChar));
			}
		}
		return actions;
	}

	private static Map<Character, Character> result(Map<Character, Character> state,
			Pair<Character, Character> action) {
		Map<Character, Character> next = new HashMap<>(state);
		next.put(action.getFirst(), action.getSecond());
		return next;
	}
}

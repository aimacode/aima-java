package aima.core.probability.programming;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 15.15.<br>
 * <br>
 *
 * <pre>
 * function GENERATE-MARKOV-LETTERS(&lambda;) returns a vector of letters
 *   n ~ Poisson(&lambda;)
 *   letters &lt;- [ ]
 *   letter_probs &lt;- MARKOV-INITIAL()
 *   for i = 1 to n do
 *       letters[i] ~ Categorical(letter_probs)
 *       letter_probs &lt;- MARKOV-TRANSITION(letters[i])
 *   return letters
 * </pre>
 *
 * Figure 15.15 Generative program for an improved optical character
 * recognition model that generates letters according to a letter bigram model
 * whose pairwise letter frequencies are estimated from a list of English
 * words.<br>
 * <br>
 * <b>Note:</b> after a letter with no recorded successor, the next letter is
 * drawn from MARKOV-INITIAL again.
 *
 * @author Donato Meoli
 */
public class GenerateMarkovLetters {

	private final Map<Character, Double> initial;
	private final Map<Character, Map<Character, Double>> transition = new HashMap<>();

	/**
	 * Estimate MARKOV-INITIAL, the distribution of the first letters, and
	 * MARKOV-TRANSITION, for each letter the distribution of the letter that
	 * follows it, from a list of words (the words that are not made of ASCII
	 * letters only are skipped).
	 */
	public GenerateMarkovLetters(Iterable<String> words) {
		Map<Character, Integer> initialCounts = new HashMap<>();
		Map<Character, Map<Character, Integer>> transitionCounts = new HashMap<>();
		for (String word : words) {
			if (word.isEmpty() || !word.chars().allMatch(c -> c < 128 && Character.isLetter(c))) {
				continue;
			}
			String w = word.toLowerCase();
			initialCounts.merge(w.charAt(0), 1, Integer::sum);
			for (int i = 0; i + 1 < w.length(); i++) {
				transitionCounts.computeIfAbsent(w.charAt(i), k -> new HashMap<>()).merge(w.charAt(i + 1), 1,
						Integer::sum);
			}
		}
		initial = normalize(initialCounts);
		for (Map.Entry<Character, Map<Character, Integer>> entry : transitionCounts.entrySet()) {
			transition.put(entry.getKey(), normalize(entry.getValue()));
		}
	}

	/**
	 * @return MARKOV-INITIAL(), the distribution of the first letter.
	 */
	public Map<Character, Double> markovInitial() {
		return initial;
	}

	/**
	 * @return MARKOV-TRANSITION(letter), the distribution of the letter after
	 *         the given one (MARKOV-INITIAL if it has no recorded successor).
	 */
	public Map<Character, Double> markovTransition(char letter) {
		return transition.getOrDefault(letter, initial);
	}

	// function GENERATE-MARKOV-LETTERS(lambda) returns a vector of letters
	public List<Character> generateMarkovLetters(double lambda, Random rng) {
		// n ~ Poisson(lambda)
		int n = Distributions.poisson(lambda, rng);
		// letters <- [ ]
		List<Character> letters = new ArrayList<>();
		// letter_probs <- MARKOV-INITIAL()
		Map<Character, Double> letterProbs = markovInitial();
		// for i = 1 to n do
		for (int i = 0; i < n; i++) {
			// letters[i] ~ Categorical(letter_probs)
			letters.add(Distributions.categorical(letterProbs, rng));
			// letter_probs <- MARKOV-TRANSITION(letters[i])
			letterProbs = markovTransition(letters.get(i));
		}
		return letters;
	}

	private static Map<Character, Double> normalize(Map<Character, Integer> counts) {
		double total = 0;
		for (int c : counts.values()) {
			total += c;
		}
		Map<Character, Double> probs = new HashMap<>();
		for (Map.Entry<Character, Integer> entry : counts.entrySet()) {
			probs.put(entry.getKey(), entry.getValue() / total);
		}
		return Collections.unmodifiableMap(probs);
	}
}

package aima.core.nlp.text;

import aima.core.probability.util.CountingProbDist;
import java.util.HashMap;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1.3
 * (3rd Edition: Section 22.1.1).<br>
 * <br>
 * Shift ciphers, an example application of the n-gram models (from
 * aima-python, not in the book): a shift cipher rotates the letters of the
 * alphabet by n, as rot13. Decoding tries the 26 shifts and keeps the most
 * likely one according to a bigram model of the characters of a training
 * text, with add-one smoothing.
 *
 * @author Donato Meoli
 */
public class ShiftDecoder {
	public static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz";

	private final CountingProbDist<String> P2;

	public ShiftDecoder(String trainingText) {
		P2 = new CountingProbDist<>(TextUtils.bigrams(TextUtils.canonicalize(trainingText)), 1);
	}

	/**
	 * @return the product of the probabilities of the bigrams of the text.
	 */
	public double score(String plaintext) {
		double s = 1.0;
		for (String bigram : TextUtils.bigrams(plaintext)) {
			s *= P2.probability(bigram);
		}
		return s;
	}

	/**
	 * @return the shift of the ciphertext of best score (the smallest shift in
	 *         case of ties).
	 */
	public String decode(String ciphertext) {
		String best = ciphertext;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (int i = 0; i < ALPHABET.length(); i++) {
			String candidate = shiftEncode(ciphertext, i);
			double s = score(candidate);
			if (s > bestScore) {
				best = candidate;
				bestScore = s;
			}
		}
		return best;
	}

	/**
	 * @return the text with each letter moved up by n letters, keeping its
	 *         case, e.g., "bcd a" for "abc z" and n = 1.
	 */
	public static String shiftEncode(String plaintext, int n) {
		return encode(plaintext, ALPHABET.substring(n) + ALPHABET.substring(0, n));
	}

	public static String rot13(String plaintext) {
		return shiftEncode(plaintext, 13);
	}

	/**
	 * @return the text encoded with a permutation of the alphabet, for
	 *         lowercase and uppercase letters.
	 */
	public static String encode(String plaintext, String code) {
		String from = ALPHABET + ALPHABET.toUpperCase();
		String to = code + code.toUpperCase();
		Map<Character, Character> table = new HashMap<>();
		for (int i = 0; i < from.length(); i++) {
			table.put(from.charAt(i), to.charAt(i));
		}
		return TextUtils.translate(plaintext, c -> String.valueOf(table.getOrDefault(c, c)));
	}
}

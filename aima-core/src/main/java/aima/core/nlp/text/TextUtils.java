package aima.core.nlp.text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.1
 * (3rd Edition: Section 22.1).<br>
 * <br>
 * The tokenization of aima-python: the words of a text are its maximal runs
 * of lowercase letters and digits, after lowering the case; with the bigrams
 * of a text and the translation of its characters.
 *
 * @author Donato Meoli
 */
public class TextUtils {
	private static final Pattern WORD = Pattern.compile("[a-z0-9]+");

	private TextUtils() {
	}

	/**
	 * @return the words of the text, e.g., [egad, edgar, cried] for
	 *         "``EGAD!'' Edgar cried.".
	 */
	public static List<String> words(String text) {
		List<String> words = new ArrayList<>();
		Matcher m = WORD.matcher(text.toLowerCase());
		while (m.find()) {
			words.add(m.group());
		}
		return words;
	}

	/**
	 * @return the words of the text separated by single blanks.
	 */
	public static String canonicalize(String text) {
		return String.join(" ", words(text));
	}

	/**
	 * @return the pairs of consecutive characters of the text.
	 */
	public static List<String> bigrams(String text) {
		List<String> bigrams = new ArrayList<>();
		for (int i = 0; i + 1 < text.length(); i++) {
			bigrams.add(text.substring(i, i + 2));
		}
		return bigrams;
	}

	/**
	 * @return the pairs of consecutive elements of the sequence.
	 */
	public static <T> List<List<T>> bigrams(List<T> seq) {
		List<List<T>> bigrams = new ArrayList<>();
		for (int i = 0; i + 1 < seq.size(); i++) {
			bigrams.add(new ArrayList<>(seq.subList(i, i + 2)));
		}
		return bigrams;
	}

	/**
	 * @return the text with each character replaced by the function.
	 */
	public static String translate(String text, Function<Character, String> function) {
		StringBuilder result = new StringBuilder();
		for (char c : text.toCharArray()) {
			result.append(function.apply(c));
		}
		return result.toString();
	}
}

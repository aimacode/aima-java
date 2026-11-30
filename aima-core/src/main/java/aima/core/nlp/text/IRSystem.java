package aima.core.nlp.text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.6
 * (3rd Edition: Section 22.3.1).<br>
 * <br>
 * A very simple information retrieval system: an inverted index from each
 * word, except the stopwords, to the number of its occurrences in each
 * document. A query returns the n documents of best score among those that
 * contain its rarest word, the score of a document being the sum over the
 * words of the query of log(1 + count) / log(1 + the number of words of the
 * document). The title of a document is its first line.<br>
 * <br>
 * Note: the "learn:" queries of aima-python, which index the output of a
 * shell command, are left out.
 *
 * @author Donato Meoli
 */
public class IRSystem {
	// word -> docid -> number of occurrences
	private final Map<String, Map<Integer, Integer>> index = new HashMap<>();
	private final Set<String> stopwords;
	private final List<Document> documents = new ArrayList<>();

	public IRSystem() {
		this("the a of");
	}

	/**
	 * @param stopwords
	 *            the words, separated by blanks, that are not indexed.
	 */
	public IRSystem(String stopwords) {
		this.stopwords = new HashSet<>(TextUtils.words(stopwords));
	}

	/**
	 * Indexes the text of a document.
	 */
	public void indexDocument(String text, String url) {
		int newline = text.indexOf('\n');
		String title = (newline >= 0 ? text.substring(0, newline) : text).trim();
		List<String> docwords = TextUtils.words(text);
		int docid = documents.size();
		documents.add(new Document(title, url, docwords.size()));
		for (String word : docwords) {
			if (!stopwords.contains(word)) {
				index.computeIfAbsent(word, w -> new HashMap<>()).merge(docid, 1, Integer::sum);
			}
		}
	}

	/**
	 * @return the (score, docid) pairs of the 10 best documents.
	 */
	public List<Pair<Double, Integer>> query(String queryText) {
		return query(queryText, 10);
	}

	/**
	 * @return the (score, docid) pairs of the n best documents, the best first
	 *         (the ties to the larger docid, as in aima-python).
	 */
	public List<Pair<Double, Integer>> query(String queryText, int n) {
		List<String> qwords = new ArrayList<>();
		for (String w : TextUtils.words(queryText)) {
			if (!stopwords.contains(w)) {
				qwords.add(w);
			}
		}
		List<Pair<Double, Integer>> results = new ArrayList<>();
		if (qwords.isEmpty()) {
			return results;
		}
		String shortest = qwords.get(0);
		for (String w : qwords) {
			if (postingsOf(w).size() < postingsOf(shortest).size()) {
				shortest = w;
			}
		}
		for (int docid : postingsOf(shortest).keySet()) {
			results.add(new Pair<>(totalScore(qwords, docid), docid));
		}
		results.sort(Comparator.comparing((Pair<Double, Integer> r) -> r.getFirst())
				.thenComparing(r -> r.getSecond()).reversed());
		return new ArrayList<>(results.subList(0, Math.min(n, results.size())));
	}

	/**
	 * @return the score of the word for the document.
	 */
	public double score(String word, int docid) {
		return Math.log(1 + postingsOf(word).getOrDefault(docid, 0))
				/ Math.log(1 + documents.get(docid).getNumberOfWords());
	}

	/**
	 * @return the sum of the scores of the words for the document.
	 */
	public double totalScore(List<String> words, int docid) {
		double sum = 0;
		for (String w : words) {
			sum += score(w, docid);
		}
		return sum;
	}

	public List<Document> getDocuments() {
		return new ArrayList<>(documents);
	}

	private Map<Integer, Integer> postingsOf(String word) {
		return index.getOrDefault(word, new HashMap<>());
	}

	@Override
	public String toString() {
		return "IRSystem(" + documents.size() + " documents)";
	}
}

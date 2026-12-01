package aima.test.core.unit.exercises;

import aima.core.nlp.text.NGram;
import aima.core.nlp.text.NgramWordModel;
import aima.core.nlp.text.TextUtils;
import aima.core.nlp.text.UnigramWordModel;
import aima.core.nlp.text.ViterbiSegmentation;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Tests for the exercises of chapter 22 (Natural Language Processing).
 */
public class Exercises22Test {

	// a small corpus in place of a bundled book
	private static final String CORPUS = "the cat sat on the mat and the dog sat on the log "
			+ "the cat saw the dog and the dog saw the cat on the mat "
			+ "a bird sat on the log and the cat saw the bird fly away "
			+ "choose spain for your holiday and see the sun on the beach";

	private static double perplexity(List<String> words, int n) {
		double logProb = 0;
		int count = 0;
		UnigramWordModel uni = new UnigramWordModel(words);
		NgramWordModel model = n > 1 ? new NgramWordModel(n, words) : null;
		for (int i = n - 1; i < words.size(); i++) {
			double p;
			if (n == 1)
				p = uni.probability(words.get(i));
			else {
				String[] prefix = words.subList(i - n + 1, i).toArray(new String[0]);
				p = model.getCondProb(prefix).probability(words.get(i));
			}
			logProb += Math.log(p);
			count++;
		}
		return Math.exp(-logProb / count);
	}

	// 22-Natural-Language-Processing/ex_1
	@Test
	public void testCh22Ex01() {
		List<String> words = TextUtils.words(CORPUS);
		Set<String> vocabulary = new HashSet<>(words);
		for (int n = 1; n <= 3; n++) {
			NgramWordModel model = new NgramWordModel(n, words);
			Assert.assertEquals(words.size() - n + 1, model.getTotal(), 1e-9);
		}
		NgramWordModel bigrams = new NgramWordModel(2, words);
		Random r = new Random(1);
		for (int i = 0; i < 10; i++)
			for (String w : bigrams.samples(12, r).split(" "))
				Assert.assertTrue(w, vocabulary.contains(w));
		double p1 = perplexity(words, 1), p2 = perplexity(words, 2), p3 = perplexity(words, 3);
		Assert.assertTrue(p1 > p2);
		Assert.assertTrue(p2 > p3);
		// the count of a bigram is the number of its occurrences in the text
		int onThe = 0;
		for (int i = 0; i + 1 < words.size(); i++)
			if (words.get(i).equals("on") && words.get(i + 1).equals("the"))
				onThe++;
		Assert.assertEquals(onThe, bigrams.count(new NGram("on", "the")), 0.0);
	}

	// 22-Natural-Language-Processing/ex_2
	@Test
	public void testCh22Ex02() {
		List<String> words = TextUtils.words(CORPUS);
		UnigramWordModel p = new UnigramWordModel(words);
		Set<String> vocabulary = new HashSet<>(words);
		String url = "choosespainforyourholiday";
		Pair<List<String>, Double> seg = ViterbiSegmentation.segment(url, p);
		Assert.assertEquals(url, String.join("", seg.getFirst()));
		for (String w : seg.getFirst())
			Assert.assertTrue(w, vocabulary.contains(w));
		Assert.assertTrue(seg.getSecond() > 0);
	}
}

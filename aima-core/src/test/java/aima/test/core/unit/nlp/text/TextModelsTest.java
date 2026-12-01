package aima.test.core.unit.nlp.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import org.junit.Test;

import aima.core.nlp.text.NGram;
import aima.core.nlp.text.NgramCharModel;
import aima.core.nlp.text.NgramWordModel;
import aima.core.nlp.text.TextUtils;
import aima.core.nlp.text.UnigramCharModel;
import aima.core.nlp.text.UnigramWordModel;
import aima.core.nlp.text.ViterbiSegmentation;
import aima.core.probability.util.CountingProbDist;
import aima.core.util.datastructure.Pair;

/**
 * Tests of the word and character models and of Viterbi segmentation, from
 * aima-python (with a small embedded corpus instead of flatland.txt).
 *
 * @author Donato Meoli
 */
public class TextModelsTest {
	private static final String CORPUS = "it is easy to read the words of a text without spaces "
			+ "but it is not easy to write words without spaces";

	@Test
	public void testWordModels() {
		List<String> wordseq = TextUtils.words(CORPUS);
		assertEquals(22, wordseq.size());
		UnigramWordModel P1 = new UnigramWordModel(wordseq);
		assertEquals(2.0 / 22, P1.probability("it"), 1e-12);
		// the ties to the greater word, as in aima-python
		assertEquals(Arrays.asList(new Pair<>("words", 2.0), new Pair<>("without", 2.0), new Pair<>("to", 2.0)),
				P1.top(3));
		assertEquals(5, P1.samples(5, new Random(0)).split(" ").length);

		NgramWordModel P2 = new NgramWordModel(2, wordseq);
		assertEquals(2.0 / 21, P2.probability(new NGram("it", "is")), 1e-12);
		assertEquals(Arrays.asList(new Pair<>(new NGram("without", "spaces"), 2.0),
				new Pair<>(new NGram("it", "is"), 2.0), new Pair<>(new NGram("easy", "to"), 2.0)), P2.top(3));
		assertEquals(2.0, P2.getCondProb("without").count("spaces"), 0);
		assertEquals(1, P2.getCondProb("without").getValues().size());
		assertNull(P2.getCondProb("went"));
		Random random = new Random(0);
		for (int i = 0; i < 10; i++) {
			String s = P2.samples(10, random);
			assertTrue(s.split(" ").length <= 10);
		}

		assertEquals(Arrays.asList("unigram"), new UnigramWordModel(TextUtils.words("unigram")).getValues());
		assertEquals(Arrays.asList(new NGram("bigram", "text")),
				new NgramWordModel(2, TextUtils.words("bigram text")).getValues());
		NgramWordModel P3 = new NgramWordModel(3, TextUtils.words("test trigram text here"));
		assertEquals(Arrays.asList(new NGram("test", "trigram", "text"), new NGram("trigram", "text", "here")),
				P3.getValues());
	}

	@Test
	public void testCharModels() {
		UnigramCharModel P1 = new UnigramCharModel(TextUtils.words("test unigram"));
		assertEquals(10, P1.getValues().size());
		assertEquals(2.0, P1.count('t'), 0);
		for (char c : "testunigram".toCharArray()) {
			assertTrue(P1.getValues().contains(c));
		}

		NgramCharModel unigrams = new NgramCharModel(1, TextUtils.words("alpha beta"));
		HashSet<Character> chars = new HashSet<>();
		for (char c : "alpha beta".toCharArray()) {
			chars.add(c);
			assertTrue(unigrams.getValues().contains(new NGram(String.valueOf(c))));
		}
		assertEquals(chars.size(), unigrams.getValues().size());

		for (int times = 1; times <= 2; times++) {
			String text = times == 1 ? "bigram" : "bigram bigram";
			NgramCharModel P2 = new NgramCharModel(2, TextUtils.words(text));
			assertEquals(6, P2.getValues().size());
			for (String bigram : new String[] { " b", "bi", "ig", "gr", "ra", "am" }) {
				assertEquals(times, P2.count(new NGram(bigram.substring(0, 1), bigram.substring(1))), 0);
			}
		}

		for (int times = 1; times <= 3; times += 2) {
			String text = times == 1 ? "trigram" : "trigram trigram trigram";
			NgramCharModel P3 = new NgramCharModel(3, TextUtils.words(text));
			assertEquals(6, P3.getValues().size());
			for (String trigram : new String[] { " tr", "tri", "rig", "igr", "gra", "ram" }) {
				assertEquals(times, P3.count(new NGram(trigram.substring(0, 1), trigram.substring(1, 2),
						trigram.substring(2))), 0);
			}
		}
	}

	@Test
	public void testViterbiSegmentation() {
		UnigramWordModel P = new UnigramWordModel(TextUtils.words(CORPUS));
		Pair<List<String>, Double> result = ViterbiSegmentation.segment("itiseasytoreadwordswithoutspaces", P);
		assertEquals(Arrays.asList("it", "is", "easy", "to", "read", "words", "without", "spaces"),
				result.getFirst());
		assertEquals(2.3325369010486675e-09, result.getSecond(), 1e-20);
	}

	@Test
	public void testCountingProbDist() {
		CountingProbDist<Character> D = new CountingProbDist<>();
		Random random = new Random(0);
		for (int i = 0; i < 10000; i++) {
			D.add("123456".charAt(random.nextInt(6)));
		}
		for (char c : "123456".toCharArray()) {
			assertTrue(D.probability(c) >= 1.0 / 7 && D.probability(c) <= 1.0 / 5);
		}
		// add-one smoothing: an unseen value counts once
		CountingProbDist<String> smoothed = new CountingProbDist<>(Arrays.asList("a", "a", "b"), 1);
		assertEquals(3.0 / 5, smoothed.probability("a"), 1e-12);
		assertEquals(1.0 / 6, smoothed.probability("z"), 1e-12);
	}

	@Test
	public void testTextUtils() {
		assertEquals(Arrays.asList("egad", "edgar", "cried"), TextUtils.words("``EGAD!'' Edgar cried."));
		assertEquals("egad edgar cried", TextUtils.canonicalize("``EGAD!'' Edgar cried."));
		assertEquals(Arrays.asList("th", "hi", "is"), TextUtils.bigrams("this"));
		assertEquals(Arrays.asList(Arrays.asList("this", "is"), Arrays.asList("is", "a"), Arrays.asList("a", "test")),
				TextUtils.bigrams(Arrays.asList("this", "is", "a", "test")));
		assertEquals("oranges  apples  lemons  ",
				TextUtils.translate("orange apple lemon ", c -> c == ' ' ? "s " + c : String.valueOf(c)));
	}

	// edge cases

	@Test
	public void testSegmentationOfTheEmptyText() {
		UnigramWordModel P = new UnigramWordModel(TextUtils.words(CORPUS));
		Pair<List<String>, Double> seg = ViterbiSegmentation.segment("", P);
		assertTrue(seg.getFirst().isEmpty());
		assertEquals(1.0, seg.getSecond(), 0.0);
	}

	@Test
	public void testSegmentationOfASingleWord() {
		UnigramWordModel P = new UnigramWordModel(TextUtils.words(CORPUS));
		assertEquals(Arrays.asList("easy"), ViterbiSegmentation.segment("easy", P).getFirst());
	}

	@Test
	public void testModelsOfAnEmptyText() {
		assertTrue(new UnigramWordModel(TextUtils.words("")).getValues().isEmpty());
		assertTrue(new NgramWordModel(2, TextUtils.words("single")).getValues().isEmpty());
	}
	@Test
	public void testSegmentationOfUnknownLetters() {
		UnigramWordModel P = new UnigramWordModel(Arrays.asList("a", "b"));
		Pair<List<String>, Double> ab = ViterbiSegmentation.segment("ab", P);
		assertEquals(Arrays.asList("a", "b"), ab.getFirst());
		assertEquals(0.25, ab.getSecond(), 1e-12);
		// no word of the model covers z: the probability is 0, and the
		// segmentation still covers the whole text
		Pair<List<String>, Double> zz = ViterbiSegmentation.segment("zz", P);
		assertEquals(0.0, zz.getSecond(), 0.0);
		assertEquals("zz", String.join("", zz.getFirst()));
	}

	@Test
	public void testUnknownWordsHaveProbabilityZero() {
		UnigramWordModel P = new UnigramWordModel(Arrays.asList("only"));
		assertEquals(1.0, P.probability("only"), 0.0);
		assertEquals(0.0, P.probability("other"), 0.0);
		assertEquals("only only only", P.samples(3, new Random(0)));
		NgramWordModel P2 = new NgramWordModel(2, TextUtils.words("the cat sat"));
		assertEquals(0.0, P2.probability(new NGram("the", "dog")), 0.0);
		assertNull(P2.getCondProb("dog"));
		assertEquals(1.0, P2.getCondProb("the").probability("cat"), 0.0);
	}

	@Test
	public void testCharModelsOfNoWordsOrOneLetter() {
		assertTrue(new NgramCharModel(2, new ArrayList<>()).getValues().isEmpty());
		assertTrue(new NgramCharModel(1, TextUtils.words("")).getValues().isEmpty());
		// the single bigram of the word a, preceded by a blank
		NgramCharModel single = new NgramCharModel(2, Arrays.asList("a"));
		assertEquals(Arrays.asList(new NGram(" ", "a")), single.getValues());
		assertEquals(1.0, single.probability(new NGram(" ", "a")), 0.0);
		// a trigram longer than " a" gives nothing
		assertTrue(new NgramCharModel(3, Arrays.asList("a")).getValues().isEmpty());
		// a bigram never seen has probability 0
		assertEquals(0.0, single.probability(new NGram("a", "b")), 0.0);
		assertEquals(0.0, single.count(new NGram("z", "z")), 0.0);
	}
}

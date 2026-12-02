package aima.test.core.unit.exercises;

import aima.core.nlp.text.NGram;
import aima.core.nlp.text.NgramWordModel;
import aima.core.nlp.text.TextUtils;
import aima.core.nlp.text.UnigramWordModel;
import aima.core.nlp.text.ViterbiSegmentation;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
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
	public void testCh22Ex02() throws Exception {
		List<String> words = TextUtils.words(CORPUS);
		UnigramWordModel p = new UnigramWordModel(words);
		Set<String> vocabulary = new HashSet<>(words);
		String url = "choosespainforyourholiday";
		Pair<List<String>, Double> seg = ViterbiSegmentation.segment(url, p);
		Assert.assertEquals(url, String.join("", seg.getFirst()));
		for (String w : seg.getFirst())
			Assert.assertTrue(w, vocabulary.contains(w));
		Assert.assertTrue(seg.getSecond() > 0);
		// as in the community answer, with the five novels and essays of EN-text
		List<String> books = new java.util.ArrayList<>();
		for (String name : new String[] { "flatland", "pride", "sense", "federalist", "zola" })
			books.addAll(textWords(name + ".txt"));
		p = new UnigramWordModel(books);
		String[][] expected = {
				{ "thelongestlistofthelongeststuffatthelongestdomainnameatlonglast",
						"the longest list of the longest stuff at the longest domain name at long last" },
				{ "itisatruthuniversallyacknowledged", "it is a truth universally acknowledged" },
				{ "wheninthecourseofhumanevents", "when in the course of human events" },
				{ "choosespain", "choose spain" } };
		for (String[] e : expected)
			Assert.assertEquals(e[1], String.join(" ", ViterbiSegmentation.segment(e[0], p).getFirst()));
	}

	// ---- parity with the other ports ----

	private static List<String> textWords(String name) throws java.io.IOException {
		try (java.io.InputStream in = Exercises22Test.class.getResourceAsStream("/aima-data/EN-text/" + name)) {
			return TextUtils.words(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
		}
	}

	// 22-Natural-Language-Processing/ex_3
	@Test
	public void testCh22Ex03() throws Exception {
		List<Pair<String, Double>> top = new UnigramWordModel(textWords("flatland.txt")).top(200);
		for (int r = 1; r < top.size(); r++)
			Assert.assertTrue(top.get(r).getSecond() <= top.get(r - 1).getSecond());
		// log f = c - alpha log r, by least squares
		int n = top.size();
		double[] xs = new double[n], ys = new double[n];
		double mx = 0, my = 0;
		for (int r = 0; r < n; r++) {
			mx += xs[r] = Math.log(r + 1.0);
			my += ys[r] = Math.log(top.get(r).getSecond());
		}
		mx /= n;
		my /= n;
		double sxy = 0, sxx = 0;
		for (int r = 0; r < n; r++) {
			sxy += (xs[r] - mx) * (ys[r] - my);
			sxx += (xs[r] - mx) * (xs[r] - mx);
		}
		double alpha = -sxy / sxx, meanX = mx, meanY = my;
		Assert.assertTrue(alpha > 0.5 && alpha < 1.5);
		java.util.function.DoubleUnaryOperator sse = a -> {
			double s = 0;
			for (int r = 0; r < n; r++)
				s += Math.pow(ys[r] - (meanY + a * meanX - a * xs[r]), 2);
			return s;
		};
		for (double d : new double[] { -0.2, -0.05, 0.05, 0.2 })
			Assert.assertTrue(sse.applyAsDouble(alpha) < sse.applyAsDouble(alpha + d));
		// as in the community answer, on Pride and Prejudice: the counts, and the constant alpha of f = alpha / r
		// fitted on the log-log graph over all ranks and over the ranks 10 to 1000
		List<Pair<String, Double>> ranked = new UnigramWordModel(textWords("pride.txt")).top(Integer.MAX_VALUE);
		double[] f = ranked.stream().mapToDouble(Pair::getSecond).toArray();
		Assert.assertEquals(122826, Arrays.stream(f).sum(), 0);
		Assert.assertEquals(6325, f.length);
		Assert.assertEquals(2425, Arrays.stream(f).filter(c -> c == 1).count());
		Assert.assertArrayEquals(new double[] { 4330, 4162, 3609, 3585, 2228 }, Arrays.copyOf(f, 5), 0);
		java.util.function.BiFunction<Integer, Integer, Double> constant = (from, to) -> {
			double mean = 0;
			for (int r = from; r < to; r++)
				mean += Math.log(f[r]) + Math.log(r + 1);
			return Math.exp(mean / (to - from));
		};
		Assert.assertEquals(7638, constant.apply(0, f.length), 0.5);
		double middle = constant.apply(9, 1000);
		Assert.assertEquals(14864, middle, 0.5);
		double low = Double.POSITIVE_INFINITY, high = 0, meanLogRank = 0, meanLogCount = 0;
		for (int r = 9; r < 1000; r++) {
			double ratio = f[r] / (middle / (r + 1));
			low = Math.min(low, ratio);
			high = Math.max(high, ratio);
			meanLogRank += Math.log(r + 1) / 991;
			meanLogCount += Math.log(f[r]) / 991;
		}
		Assert.assertEquals(0.79, low, 0.005);
		Assert.assertEquals(1.50, high, 0.005);
		double covariance = 0, variance = 0;
		for (int r = 9; r < 1000; r++) {
			covariance += (Math.log(r + 1) - meanLogRank) * (Math.log(f[r]) - meanLogCount);
			variance += Math.pow(Math.log(r + 1) - meanLogRank, 2);
		}
		Assert.assertEquals(-1.13, covariance / variance, 0.005);
	}

	/** The log probability of the words under the letter-bigram model, with add-one smoothing over 37 characters. */
	private static double logProbability(aima.core.nlp.text.NgramCharModel model, List<String> ws) {
		double lp = 0;
		for (String w : ws) {
			String text = " " + w;
			for (int i = 1; i < text.length(); i++) {
				aima.core.probability.util.CountingProbDist<String> dist = model.getCondProb(String.valueOf(text.charAt(i - 1)));
				double count = dist == null ? 0 : dist.count(String.valueOf(text.charAt(i)));
				double total = dist == null ? 0 : dist.getTotal();
				lp += Math.log((count + 1) / (total + 37));
			}
		}
		return lp;
	}

	// 22-Natural-Language-Processing/ex_4
	@Test
	public void testCh22Ex04() throws Exception {
		List<String> zola = textWords("zola.txt");
		List<List<String>> authors = java.util.Arrays.asList(textWords("flatland.txt"), zola.subList(500, zola.size()));
		List<aima.core.nlp.text.NgramCharModel> models = new java.util.ArrayList<>();
		for (List<String> ws : authors)
			models.add(new aima.core.nlp.text.NgramCharModel(2, ws.subList(0, 10000)));
		for (int a = 0; a < 2; a++)
			for (int k = 0; k < 3; k++) {
				List<String> held = authors.get(a).subList(12000 + 1000 * k, 12500 + 1000 * k);
				double s0 = logProbability(models.get(0), held), s1 = logProbability(models.get(1), held);
				Assert.assertEquals(a, s0 > s1 ? 0 : 1);
			}
		// as in the community answer: the correct chunks of 300, 30 and 10 words, for Austen and for Abbott,
		// with the models of characters n = 1, 2, 3 and of words trained on the first 15000 words and tested on
		// the last 3000 (an unseen character or word counts 1e-6)
		List<List<String>> books = Arrays.asList(textWords("pride.txt"), textWords("flatland.txt"));
		int[][][] expected = { { { 9, 7 }, { 71, 58 }, { 185, 163 } }, { { 10, 10 }, { 89, 82 }, { 232, 204 } },
				{ { 10, 10 }, { 90, 89 }, { 240, 215 } } };
		for (int n = 1; n <= 3; n++) {
			int order = n;
			List<aima.core.nlp.text.NgramCharModel> chars = new java.util.ArrayList<>();
			for (List<String> book : books)
				chars.add(new aima.core.nlp.text.NgramCharModel(n, book.subList(0, 15000)));
			Assert.assertArrayEquals(expected[n - 1], correctChunks(books, ws -> {
				double[] scores = new double[2];
				for (int m = 0; m < 2; m++)
					for (String w : ws) {
						String text = " " + w;
						for (int i = 0; i + order <= text.length(); i++) {
							aima.core.probability.util.CountingProbDist<String> dist = chars.get(m)
									.getCondProb(text.substring(i, i + order - 1).split("(?!^)"));
							if (order == 1)
								dist = chars.get(m).getCondProb();
							double count = dist == null ? 0 : dist.count(String.valueOf(text.charAt(i + order - 1)));
							scores[m] += Math.log(count > 0 ? count / dist.getTotal() : 1e-6);
						}
					}
				return scores;
			}));
		}
		List<UnigramWordModel> unigrams = Arrays.asList(new UnigramWordModel(books.get(0).subList(0, 15000)),
				new UnigramWordModel(books.get(1).subList(0, 15000)));
		Assert.assertArrayEquals(new int[][] { { 10, 10 }, { 95, 77 }, { 267, 197 } }, correctChunks(books, ws -> {
			double[] scores = new double[2];
			for (int m = 0; m < 2; m++)
				for (String w : ws) {
					double count = unigrams.get(m).count(w);
					scores[m] += Math.log(count > 0 ? count / unigrams.get(m).getTotal() : 1e-6);
				}
			return scores;
		}));
	}

	/**
	 * For chunks of 300, 30 and 10 words of the last 3000 words of each book, the number attributed to it
	 * by the scores of the two models (the first one on a tie).
	 */
	private static int[][] correctChunks(List<List<String>> books, java.util.function.Function<List<String>, double[]> score) {
		int[] sizes = { 300, 30, 10 };
		int[][] correct = new int[3][2];
		for (int k = 0; k < 3; k++)
			for (int a = 0; a < 2; a++) {
				List<String> book = books.get(a), held = book.subList(book.size() - 3000, book.size());
				for (int i = 0; i < 3000; i += sizes[k]) {
					double[] s = score.apply(held.subList(i, i + sizes[k]));
					correct[k][a] += (s[1] > s[0] ? 1 : 0) == a ? 1 : 0;
				}
			}
		return correct;
	}

	// 22-Natural-Language-Processing/ex_5
	@Test
	public void testCh22Ex05() {
		String[] spam = { "win money now", "cheap money offer", "win a free prize now", "free offer click now",
				"cheap prize win", "click for free money", "limited offer win cash", "cash prize click" };
		String[] ham = { "meeting at noon tomorrow", "lunch with the team", "project report attached",
				"see you at the meeting", "notes from the project meeting", "the report is ready", "team lunch at noon",
				"call me about the report", "agenda for tomorrow", "draft of the project notes" };
		java.util.TreeSet<String> vocabulary = new java.util.TreeSet<>();
		for (String[] texts : new String[][] { spam, ham })
			for (String t : texts)
				vocabulary.addAll(TextUtils.words(t));
		aima.core.learning.framework.DataSetSpecification spec = new aima.core.learning.framework.DataSetSpecification();
		for (String w : vocabulary)
			spec.defineStringAttribute(w, new String[] { "0", "1" });
		spec.defineStringAttribute("label", new String[] { "spam", "ham" });
		spec.setTarget("label");
		java.util.function.BiFunction<String, String, aima.core.learning.framework.Example> row = (text, label) -> {
			Set<String> ws = new HashSet<>(TextUtils.words(text));
			StringBuilder sb = new StringBuilder();
			for (String w : vocabulary)
				sb.append(ws.contains(w) ? "1," : "0,");
			return aima.core.learning.framework.DataSetFactory.exampleFromString(sb + label, spec, ",");
		};
		aima.core.learning.framework.DataSet train = new aima.core.learning.framework.DataSet(spec),
				test = new aima.core.learning.framework.DataSet(spec);
		for (int i = 0; i < spam.length; i++)
			(i < 6 ? train : test).add(row.apply(spam[i], "spam"));
		for (int i = 0; i < ham.length; i++)
			(i < 8 ? train : test).add(row.apply(ham[i], "ham"));
		test.add(row.apply("free cash now", "spam"));
		test.add(row.apply("report for the team meeting", "ham"));
		aima.core.learning.learners.NaiveBayesLearner naive = new aima.core.learning.learners.NaiveBayesLearner();
		naive.train(train);
		aima.core.learning.learners.MajorityLearner majority = new aima.core.learning.learners.MajorityLearner();
		majority.train(train);
		Assert.assertTrue(naive.test(test)[1] < majority.test(test)[1]);
		// as in the community answer: 30 spam and 20 ham messages of 3 words of their class and 1 of the
		// other, every other one for training; naive Bayes with add-one smoothing classifies the test
		// messages right (here at least 24 of the 25, as the messages come from java.util.Random) and the
		// majority class gets 0.6
		String[] spamWords = { "free", "money", "win", "offer", "click", "cash" },
				hamWords = { "meeting", "report", "lunch", "project", "tomorrow", "notes" };
		aima.core.learning.framework.DataSetSpecification words = new aima.core.learning.framework.DataSetSpecification();
		List<String> features = new java.util.ArrayList<>(Arrays.asList(spamWords));
		features.addAll(Arrays.asList(hamWords));
		for (String w : features)
			words.defineStringAttribute(w, new String[] { "0", "1" });
		words.defineStringAttribute("label", new String[] { "spam", "ham" });
		words.setTarget("label");
		aima.core.learning.framework.DataSet training = new aima.core.learning.framework.DataSet(words),
				testing = new aima.core.learning.framework.DataSet(words);
		Random random = new Random(5);
		for (int k = 0; k < 50; k++) {
			boolean isSpam = k < 30;
			List<String> own = new java.util.ArrayList<>(Arrays.asList(isSpam ? spamWords : hamWords)),
					other = new java.util.ArrayList<>(Arrays.asList(isSpam ? hamWords : spamWords));
			java.util.Collections.shuffle(own, random);
			java.util.Collections.shuffle(other, random);
			Set<String> message = new HashSet<>(own.subList(0, 3));
			message.add(other.get(0));
			StringBuilder sb = new StringBuilder();
			for (String w : features)
				sb.append(message.contains(w) ? "1," : "0,");
			(k % 2 == 0 ? training : testing).add(aima.core.learning.framework.DataSetFactory
					.exampleFromString(sb + (isSpam ? "spam" : "ham"), words, ","));
		}
		Assert.assertEquals(25, training.size());
		Assert.assertEquals(25, testing.size());
		Assert.assertEquals(15, testing.examples.stream().filter(e -> e.targetValue().equals("spam")).count());
		naive = new aima.core.learning.learners.NaiveBayesLearner(1);
		naive.train(training);
		majority = new aima.core.learning.learners.MajorityLearner();
		majority.train(training);
		Assert.assertTrue(naive.test(testing)[0] >= 24);
		Assert.assertEquals(15, majority.test(testing)[0]);
	}
}

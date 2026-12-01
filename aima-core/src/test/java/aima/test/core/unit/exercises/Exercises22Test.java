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
	}
}

package aima.test.core.unit.exercises;

import aima.core.probability.util.CountingProbDist;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Tests for the exercises new in the 4th edition, chapter 23 (Natural Language
 * Processing).
 */
public class Exercises4e23Test {

	// 4e23-Natural-Language-Processing/ex_1
	@Test
	public void testCh4e23Ex01() {
		// 4e/23/LPCS
		List<String> corpus = Arrays.asList("the cat sat on the mat and the dog sat on the log".split(" "));
		Set<String> vocabulary = new LinkedHashSet<>(corpus);
		vocabulary.addAll(Arrays.asList("bird", "tree"));
		int N = corpus.size(), d = vocabulary.size();
		for (int alpha : new int[] { 0, 1, 2, 5 }) {
			CountingProbDist<String> dist = new CountingProbDist<>(null, alpha);
			for (String w : vocabulary)
				dist.smoothFor(w);
			for (String w : corpus)
				dist.add(w);
			// CountingProbDist with default alpha gives (x_w + alpha) / (N + alpha d)
			for (String w : vocabulary)
				Assert.assertEquals((Collections.frequency(corpus, w) + alpha) / (double) (N + alpha * d),
						dist.probability(w), 1e-12);
		}
		// a larger alpha moves every estimate towards the uniform 1 / d
		for (String w : vocabulary) {
			double previous = Double.POSITIVE_INFINITY;
			for (int a : new int[] { 0, 1, 2, 5, 100 }) {
				double gap = Math.abs((Collections.frequency(corpus, w) + a) / (double) (N + a * d) - 1.0 / d);
				Assert.assertTrue(previous >= gap);
				previous = gap;
			}
		}
	}
}

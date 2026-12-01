package aima.test.core.unit.probability.util;

import java.util.Arrays;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.probability.util.CountingProbDist;
import aima.core.util.datastructure.Pair;

/**
 * @author Donato Meoli
 */
public class CountingProbDistTest {

	@Test
	public void testCountingProbDist() {
		CountingProbDist<Character> d = new CountingProbDist<>(Arrays.asList('a', 'a', 'b'));
		Assert.assertEquals(2.0 / 3, d.probability('a'), 1e-12);
		Assert.assertEquals(0, d.probability('z'), 1e-12);
		Assert.assertEquals(Arrays.asList(new Pair<>('a', 2.0), new Pair<>('b', 1.0)), d.top(2));
		Assert.assertEquals(Arrays.asList('a', 'b', 'z'), d.getValues());
		Random r = new Random(0);
		for (int i = 0; i < 10; i++) {
			Assert.assertTrue(Arrays.asList('a', 'b').contains(d.sample(r)));
		}
		Assert.assertEquals(new CountingProbDist<>(Arrays.asList('a', 'b')),
				new CountingProbDist<>(Arrays.asList('b', 'a')));
	}

	@Test
	public void testAddOneSmoothing() {
		// an unseen value counts once, and the first observation of a value
		// adds the default count too
		CountingProbDist<String> smoothed = new CountingProbDist<>(Arrays.asList("x", "x"), 1);
		Assert.assertEquals(1.0 / 4, smoothed.probability("y"), 1e-12);
		Assert.assertEquals(3.0 / 4, smoothed.probability("x"), 1e-12);
		Assert.assertEquals(4, smoothed.getTotal(), 1e-12);
		Assert.assertEquals(3, smoothed.count("x"), 1e-12);
	}

	// edge cases

	@Test
	public void testEmptyDistribution() {
		CountingProbDist<String> d = new CountingProbDist<>();
		Assert.assertEquals(0.0, d.getTotal(), 0.0);
		Assert.assertEquals(0.0, d.probability("a"), 0.0);
		Assert.assertEquals(0.0, d.count("a"), 0.0);
	}

	@Test
	public void testSingleObservation() {
		CountingProbDist<String> d = new CountingProbDist<>(java.util.Collections.singletonList("a"));
		Assert.assertEquals(1.0, d.probability("a"), 0.0);
		Assert.assertEquals("a", d.sample(new java.util.Random(0)));
	}
}

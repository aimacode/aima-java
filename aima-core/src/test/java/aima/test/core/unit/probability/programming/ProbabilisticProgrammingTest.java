package aima.test.core.unit.probability.programming;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.Test;

import aima.core.probability.programming.CitationWorld;
import aima.core.probability.programming.Distributions;
import aima.core.probability.programming.GenerateImage;
import aima.core.probability.programming.GenerateMarkovLetters;
import aima.core.probability.programming.RadarWorld;
import aima.core.probability.programming.SeismicWorld;

/**
 * @author Donato Meoli
 */
public class ProbabilisticProgrammingTest {

	private static void assertInRange(double value, double low, double high) {
		assertTrue(value + " not in [" + low + ", " + high + "]", value >= low && value <= high);
	}

	@Test
	public void testOrderOfMagnitudeIsAboutTenToTheA() {
		Random rng = new Random(0);
		List<Integer> samples = new ArrayList<>();
		for (int i = 0; i < 2001; i++) {
			samples.add(Distributions.om(3, 1, rng));
		}
		Collections.sort(samples);
		assertInRange(samples.get(1000), 500, 2000);
	}

	@Test
	public void testDistributionsHaveTheirMeans() {
		Random rng = new Random(1);
		int n = 20000;
		double poisson = 0, exponential = 0, laplace = 0, normal = 0;
		for (int i = 0; i < n; i++) {
			poisson += Distributions.poisson(4.0, rng);
			exponential += Distributions.exponential(2.0, rng);
			laplace += Distributions.laplace(1.0, 1.0, rng);
			normal += Distributions.normal(-2.0, 3.0, rng);
		}
		assertInRange(poisson / n, 3.9, 4.1);
		assertInRange(exponential / n, 0.48, 0.52);
		assertInRange(laplace / n, 0.95, 1.05);
		assertInRange(normal / n, -2.1, -1.9);
	}

	@Test
	public void testMultivariateNormalHasTheGivenCovariance() {
		Random rng = new Random(2);
		double[][] cov = { { 2.0, 1.0 }, { 1.0, 2.0 } };
		int n = 20000;
		double sxy = 0, sxx = 0;
		for (int i = 0; i < n; i++) {
			double[] x = Distributions.multivariateNormal(new double[] { 0, 0 }, cov, rng);
			sxy += x[0] * x[1];
			sxx += x[0] * x[0];
		}
		assertInRange(sxx / n, 1.9, 2.1);
		assertInRange(sxy / n, 0.9, 1.1);
	}

	@Test
	public void testCitationWorldIsConsistent() {
		CitationWorld world = CitationWorld.generate(20, new Random(1));
		assertEquals(20, world.citations.size());
		assertFalse(world.papers.isEmpty());
		for (CitationWorld.Citation c : world.citations) {
			assertTrue(world.papers.stream().anyMatch(p -> p == c.citedPaper));
			assertTrue(world.researchers.stream().anyMatch(r -> r == c.citedPaper.author));
			assertEquals(c.citedPaper.toString().length(), c.text.length());
		}
	}

	@Test
	public void testSeismicWorldIsConsistent() {
		List<double[]> stations = Arrays.asList(new double[] { 0.0, 0.0 }, new double[] { 45.0, 90.0 });
		SeismicWorld world = SeismicWorld.generate(stations, 36000.0, new Random(2));
		assertFalse(world.events.isEmpty());
		assertFalse(world.detections.isEmpty());
		for (SeismicWorld.Detection d : world.detections) {
			if (null != d.event) {
				// the wave needs time to travel, up to the Laplace noise
				assertTrue(d.onsetTime > d.event.time - 20);
			}
		}
		assertTrue(world.detections.stream().anyMatch(d -> null == d.event));
		assertEquals(Math.PI * 6371.0,
				SeismicWorld.greatCircleDistance(new double[] { 0, 0 }, new double[] { 0, 180 }), 1e-6);
	}

	@Test
	public void testRadarWorldIsConsistent() {
		int T = 30;
		RadarWorld world = RadarWorld.generate(T, new Random(3));
		assertFalse(world.aircraft.isEmpty());
		assertFalse(world.blips.isEmpty());
		for (RadarWorld.Blip b : world.blips) {
			assertInRange(b.time, 0, T - 1);
		}
		for (RadarWorld.Aircraft a : world.aircraft) {
			List<Integer> times = new ArrayList<>(a.track.keySet());
			assertEquals(a.entryTime, (int) times.get(0));
			for (int i = 0; i < times.size(); i++) {
				assertEquals(times.get(0) + i, (int) times.get(i));
			}
		}
		assertTrue(world.blips.stream().anyMatch(b -> null == b.source));
		assertTrue(world.blips.stream().anyMatch(b -> null != b.source));
		// a blip of an aircraft observes it when it is in flight
		for (RadarWorld.Blip b : world.blips) {
			if (null != b.source) {
				assertTrue(b.source.track.containsKey(b.time));
			}
		}
	}

	@Test
	public void testRenderAndNoisyImage() {
		double[][] clean = GenerateImage.render(Collections.singletonList('l'), 32, 128, 10, 10);
		assertEquals(32, clean.length);
		assertEquals(128, clean[0].length);
		long ones = GenerateImage.FONT.get('l').chars().filter(c -> c == '1').count();
		double inside = 0, total = 0;
		for (int row = 0; row < 32; row++) {
			for (int col = 0; col < 128; col++) {
				total += clean[row][col];
				if (row >= 10 && row < 15 && col >= 10 && col < 13) {
					inside += clean[row][col];
				}
			}
		}
		assertEquals(ones, inside, 0);
		assertEquals(ones, total, 0);

		GenerateImage.LettersImage lettersImage = GenerateImage.generateImage(new Random(4));
		double[][] image = lettersImage.image;
		assertEquals(32, image.length);
		assertEquals(128, image[0].length);
		// the noise has zero mean: the difference from the clean image
		// averages out
		double[][] rendered = GenerateImage.render(lettersImage.letters, 32, 128, 10, 10);
		double diff = 0;
		for (int row = 0; row < 32; row++) {
			for (int col = 0; col < 128; col++) {
				diff += image[row][col] - rendered[row][col];
			}
		}
		assertInRange(diff / (32 * 128), -0.05, 0.05);
	}

	@Test
	public void testMarkovLettersFollowTheBigrams() {
		GenerateMarkovLetters model = new GenerateMarkovLetters(Arrays.asList("ab", "ab", "a-b"));
		assertEquals(1, model.markovInitial().size());
		assertEquals(1.0, model.markovInitial().get('a'), 0);
		assertEquals(1, model.markovTransition('a').size());
		assertEquals(1.0, model.markovTransition('a').get('b'), 0);
		// 'b' has no successor, so the next letter is drawn from the initial
		// distribution
		assertSame(model.markovInitial(), model.markovTransition('b'));
		List<Character> letters = model.generateMarkovLetters(20, new Random(5));
		assertFalse(letters.isEmpty());
		for (int i = 0; i < letters.size(); i++) {
			assertEquals(i % 2 == 0 ? 'a' : 'b', (char) letters.get(i));
		}
	}

	@Test
	public void testMarkovLettersOfEnglishWords() {
		List<String> words = Arrays.asList("the", "quick", "brown", "fox", "jumps", "over", "the", "lazy", "dog");
		GenerateMarkovLetters model = new GenerateMarkovLetters(words);
		// P(first = 't') = 2/9 and P('h' | 't') = 1
		assertEquals(2.0 / 9, model.markovInitial().get('t'), 1e-12);
		assertEquals(1.0, model.markovTransition('t').get('h'), 0);
		Random rng = new Random(6);
		for (int k = 0; k < 50; k++) {
			List<Character> letters = model.generateMarkovLetters(8, rng);
			for (int i = 0; i + 1 < letters.size(); i++) {
				assertTrue(model.markovTransition(letters.get(i)).containsKey(letters.get(i + 1)));
			}
		}
	}
}

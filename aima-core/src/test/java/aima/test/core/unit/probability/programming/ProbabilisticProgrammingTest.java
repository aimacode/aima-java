package aima.test.core.unit.probability.programming;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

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
	// edge cases

	private static final double[] REGION = { 0, 100, 0, 100 };

	private static RadarWorld radar(int T, double aircraftRate, double exitProb, double falseAlarmRate,
			double detectionProb, long seed) {
		return RadarWorld.generate(T, aircraftRate, exitProb, falseAlarmRate, RadarWorld.DEFAULT_F,
				RadarWorld.DEFAULT_SIGMA_X, RadarWorld.DEFAULT_H, RadarWorld.DEFAULT_SIGMA_Z, REGION,
				x -> detectionProb, new Random(seed));
	}

	@Test
	public void testCitationWorldWithNoCitationOrOne() {
		// #Researcher is at least 1, and no citation asks for none
		CitationWorld none = CitationWorld.generate(0, new Random(7));
		assertFalse(none.researchers.isEmpty());
		assertTrue(none.citations.isEmpty());
		// a single citation cites one of the papers, if there is any
		for (int seed = 0; seed < 20; seed++) {
			CitationWorld one = CitationWorld.generate(1, new Random(seed));
			assertEquals(one.papers.isEmpty() ? 0 : 1, one.citations.size());
			for (CitationWorld.Citation c : one.citations)
				assertTrue(one.papers.contains(c.citedPaper));
		}
	}

	@Test
	public void testSeismicWorldWithoutEventsOrStations() {
		List<double[]> stations = Arrays.asList(new double[] { 0.0, 0.0 }, new double[] { 45.0, 90.0 });
		// rates of 0, or no time: no event and no detection
		SeismicWorld quiet = SeismicWorld.generate(stations, 36000.0, 0, 0, null, new Random(8));
		assertTrue(quiet.events.isEmpty());
		assertTrue(quiet.detections.isEmpty());
		assertTrue(SeismicWorld.generate(stations, 0, new Random(8)).detections.isEmpty());
		// no stations: events, but nothing detects them
		SeismicWorld unobserved = SeismicWorld.generate(Collections.emptyList(), 36000.0, new Random(9));
		assertFalse(unobserved.events.isEmpty());
		assertTrue(unobserved.detections.isEmpty());
		// a single station detects everything, and with no events only noise
		SeismicWorld noise = SeismicWorld.generate(Collections.singletonList(new double[] { 0.0, 0.0 }), 36000.0,
				0, 1.0 / 600, null, new Random(10));
		assertTrue(noise.events.isEmpty());
		assertFalse(noise.detections.isEmpty());
		for (SeismicWorld.Detection d : noise.detections) {
			assertEquals(0, d.station);
			assertTrue(null == d.event);
		}
	}

	@Test
	public void testRadarWorldWithNoTimeOrNoAircraft() {
		RadarWorld empty = RadarWorld.generate(0, new Random(11));
		assertTrue(empty.aircraft.isEmpty());
		assertTrue(empty.blips.isEmpty());
		RadarWorld quiet = radar(20, 0, 0.1, 0, 0.9, 12);
		assertTrue(quiet.aircraft.isEmpty());
		assertTrue(quiet.blips.isEmpty());
	}

	@Test
	public void testRadarWorldWithProbabilitiesZeroAndOne() {
		// an aircraft that exits with probability 1 is seen at its entry step
		// only, and a detection probability of 1 gives one blip per aircraft
		// per step
		RadarWorld world = radar(20, 0.5, 1, 0, 1, 13);
		assertFalse(world.aircraft.isEmpty());
		for (RadarWorld.Aircraft a : world.aircraft)
			assertEquals(1, a.track.size());
		assertEquals(world.aircraft.size(), world.blips.size());
		for (RadarWorld.Blip b : world.blips)
			assertEquals(b.source.entryTime, b.time);
		// with a detection probability of 0 and no false alarms nothing is seen
		RadarWorld unseen = radar(20, 0.5, 0, 0, 0, 14);
		assertFalse(unseen.aircraft.isEmpty());
		assertTrue(unseen.blips.isEmpty());
		// an aircraft that never exits stays until the end
		for (RadarWorld.Aircraft a : unseen.aircraft)
			assertEquals(20 - a.entryTime, a.track.size());
	}

	@Test
	public void testNoLetters() {
		// lambda = 0 gives no letters, and the image of no letters is blank
		assertTrue(GenerateImage.generateLetters(0, new Random(15)).isEmpty());
		for (double[] row : GenerateImage.render(Collections.emptyList(), 32, 128, 10, 10))
			for (double v : row)
				assertEquals(0, v, 0);
		GenerateMarkovLetters english = new GenerateMarkovLetters(Arrays.asList("the", "fox"));
		assertTrue(english.generateMarkovLetters(0, new Random(16)).isEmpty());
		// without words there is no initial distribution: no letters can be
		// generated, but asking for none is fine
		GenerateMarkovLetters nothing = new GenerateMarkovLetters(Collections.emptyList());
		assertTrue(nothing.markovInitial().isEmpty());
		assertTrue(nothing.generateMarkovLetters(0, new Random(17)).isEmpty());
		try {
			nothing.generateMarkovLetters(5, new Random(17));
			fail("letters drawn from an empty distribution");
		} catch (IllegalArgumentException expected) {
		}
	}

	@Test
	public void testMarkovLettersFromSingleLetterWords() {
		// words of one letter have no bigrams: every letter is drawn from the
		// initial distribution, which here has a single letter
		GenerateMarkovLetters model = new GenerateMarkovLetters(Arrays.asList("a", "a"));
		assertEquals(Collections.singletonMap('a', 1.0), model.markovInitial());
		assertSame(model.markovInitial(), model.markovTransition('a'));
		List<Character> letters = model.generateMarkovLetters(10, new Random(18));
		assertFalse(letters.isEmpty());
		for (char c : letters)
			assertEquals('a', c);
	}
}

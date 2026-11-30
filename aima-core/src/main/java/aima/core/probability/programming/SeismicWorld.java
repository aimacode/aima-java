package aima.core.probability.programming;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 15.6.<br>
 * <br>
 *
 * <pre>
 * #SeismicEvents ~ Poisson(T * &lambda;<sub>e</sub>)
 * Time(e) ~ UniformReal(0, T)
 * EarthQuake(e) ~ Boolean(0.999)
 * Location(e) ~ if Earthquake(e) then SpatialPrior() else UniformEarth()
 * Depth(e) ~ if Earthquake(e) then UniformReal(0, 700) else Exactly(0)
 * Magnitude(e) ~ Exponential(log(10))
 * Detected(e, p, s) ~ Logistic(weights(s, p), Magnitude(e), Depth(e), Dist(e, s))
 * #Detections(site = s) ~ Poisson(T * &lambda;<sub>f</sub>(s))
 * #Detections(event = e, phase = p, station = s) = if Detected(e, p, s) then 1 else 0
 * OnsetTime(a, s) if (event(a) = null) then ~ UniformReal(0, T)
 *     else = Time(event(a)) + GeoTT(Dist(event(a), s), Depth(event(a)), phase(a))
 *            + Laplace(&mu;<sub>t</sub>(s), &sigma;<sub>t</sub>(s))
 * Amplitude(a, s) if (event(a) = null) then ~ NoiseAmpModel(s)
 *     else = AmpModel(Magnitude(event(a)), Dist(event(a), s), Depth(event(a)), phase(a))
 * Azimuth(a, s) if (event(a) = null) then ~ UniformReal(0, 360)
 *     else = GeoAzimuth(Location(event(a)), Depth(event(a)), phase(a), Site(s))
 *            + Laplace(0, &sigma;<sub>a</sub>(s))
 * Slowness(a, s) if (event(a) = null) then ~ UniformReal(0, 20)
 *     else = GeoSlowness(Location(event(a)), Depth(event(a)), phase(a), Site(s))
 *            + Laplace(0, &sigma;<sub>s</sub>(s))
 * ObservedPhase(a, s) ~ CategoricalPhaseModel(phase(a))
 * </pre>
 *
 * Figure 15.6 A simplified version of the NET-VISA model (see text).<br>
 * <br>
 * <b>Note:</b> generate() samples one possible world of the model, with
 * further simplifications: one phase, a constant wave speed in place of the
 * travel-time model GeoTT, a fixed logistic detection model, and no azimuth or
 * slowness.
 *
 * @author Donato Meoli
 */
public class SeismicWorld {

	public static final double EARTH_RADIUS = 6371.0; // km
	// km/s, a single constant speed stands in for the travel-time model
	public static final double P_WAVE_SPEED = 8.0;

	public static class SeismicEvent {
		public final double time;
		public final boolean earthquake;
		// (latitude, longitude), in degrees
		public final double[] location;
		public final double depth;
		public final double magnitude;

		public SeismicEvent(double time, boolean earthquake, double[] location, double depth, double magnitude) {
			this.time = time;
			this.earthquake = earthquake;
			this.location = location;
			this.depth = depth;
			this.magnitude = magnitude;
		}

		@Override
		public String toString() {
			return (earthquake ? "earthquake" : "explosion") + " at t=" + time + " (" + location[0] + ", "
					+ location[1] + "), depth " + depth + ", magnitude " + magnitude;
		}
	}

	public static class Detection {
		public final int station;
		// null for a noise detection
		public final SeismicEvent event;
		public final double onsetTime;
		public final double amplitude;

		public Detection(int station, SeismicEvent event, double onsetTime, double amplitude) {
			this.station = station;
			this.event = event;
			this.onsetTime = onsetTime;
			this.amplitude = amplitude;
		}

		@Override
		public String toString() {
			return "station " + station + " at t=" + onsetTime + ", amplitude " + amplitude
					+ (null == event ? " (noise)" : "");
		}
	}

	public final List<SeismicEvent> events = new ArrayList<>();
	public final List<Detection> detections = new ArrayList<>();

	/**
	 * @return the great-circle distance in km between two (latitude,
	 *         longitude) points, in degrees.
	 */
	public static double greatCircleDistance(double[] loc1, double[] loc2) {
		double lat1 = Math.toRadians(loc1[0]), lon1 = Math.toRadians(loc1[1]);
		double lat2 = Math.toRadians(loc2[0]), lon2 = Math.toRadians(loc2[1]);
		double c = Math.sin(lat1) * Math.sin(lat2) + Math.cos(lat1) * Math.cos(lat2) * Math.cos(lon1 - lon2);
		return EARTH_RADIUS * Math.acos(Math.max(-1.0, Math.min(1.0, c)));
	}

	/**
	 * UniformEarth(): a point uniformly distributed on the surface of the
	 * earth.
	 */
	public static double[] uniformEarth(Random rng) {
		double latitude = Math.toDegrees(Math.asin(Distributions.uniformReal(-1, 1, rng)));
		return new double[] { latitude, Distributions.uniformReal(-180, 180, rng) };
	}

	/**
	 * Sample a world of NET-VISA over T seconds: #SeismicEvents ~ Poisson(T *
	 * eventRate) events, each an earthquake with probability 0.999, located by
	 * spatialPrior if so (uniformEarth if null) and anywhere otherwise, with an
	 * Exponential(log 10) magnitude; each station detects an event with a
	 * logistic probability in magnitude, depth and distance, and also records
	 * #Detections ~ Poisson(T * noiseRate) noise detections. A detection of an
	 * event has as onset time the time of the event plus the travel time plus
	 * Laplace noise.
	 *
	 * @param stations
	 *            the (latitude, longitude) of each station.
	 */
	public static SeismicWorld generate(List<double[]> stations, double T, double eventRate, double noiseRate,
			Function<Random, double[]> spatialPrior, Random rng) {
		if (null == spatialPrior) {
			spatialPrior = SeismicWorld::uniformEarth;
		}
		SeismicWorld world = new SeismicWorld();
		int nEvents = Distributions.poisson(T * eventRate, rng);
		for (int i = 0; i < nEvents; i++) {
			double time = Distributions.uniformReal(0, T, rng);
			boolean earthquake = Distributions.bool(0.999, rng);
			double[] location = earthquake ? spatialPrior.apply(rng) : uniformEarth(rng);
			double depth = earthquake ? Distributions.uniformReal(0, 700, rng) : 0.0;
			double magnitude = Distributions.exponential(Math.log(10), rng);
			world.events.add(new SeismicEvent(time, earthquake, location, depth, magnitude));
		}
		for (int s = 0; s < stations.size(); s++) {
			for (SeismicEvent e : world.events) {
				double dist = greatCircleDistance(e.location, stations.get(s));
				double pDetect = 1 / (1 + Math.exp(-(2.0 * e.magnitude - 0.001 * e.depth - 0.0005 * dist)));
				if (Distributions.bool(pDetect, rng)) {
					double onsetTime = e.time + dist / P_WAVE_SPEED + Distributions.laplace(0, 1, rng);
					double amplitude = Math.exp(e.magnitude - dist / 5000 + Distributions.normal(0, 0.5, rng));
					world.detections.add(new Detection(s, e, onsetTime, amplitude));
				}
			}
			int nNoise = Distributions.poisson(T * noiseRate, rng);
			for (int i = 0; i < nNoise; i++) {
				world.detections.add(new Detection(s, null, Distributions.uniformReal(0, T, rng),
						Math.exp(Distributions.normal(-1, 0.5, rng))));
			}
		}
		return world;
	}

	/**
	 * generate() with an event every 1800 seconds and a noise detection every
	 * 600 seconds on average, and events uniform on the earth.
	 */
	public static SeismicWorld generate(List<double[]> stations, double T, Random rng) {
		return generate(stations, T, 1.0 / 1800, 1.0 / 600, null, rng);
	}
}

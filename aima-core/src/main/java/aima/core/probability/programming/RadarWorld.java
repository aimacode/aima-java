package aima.core.probability.programming;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 15.9.<br>
 * <br>
 *
 * <pre>
 * #Aircraft(EntryTime = t) ~ Poisson(&lambda;<sub>a</sub>)
 * Exits(a, t) ~ if InFlight(a, t) then Boolean(&alpha;<sub>e</sub>)
 * InFlight(a, t) = (t = EntryTime(a)) &or; (InFlight(a, t - 1) &and; &not;Exits(a, t - 1))
 * X(a, t) ~ if t = EntryTime(a) then InitX()
 *     else if InFlight(a, t) then N(<b>F</b> X(a, t - 1), <b>&Sigma;</b><sub>x</sub>)
 * #Blip(Source = a, Time = t) ~ if InFlight(a, t) then Bernoulli(DetectionProb(X(a, t)))
 * #Blip(Time = t) ~ Poisson(&lambda;<sub>f</sub>)
 * Z(b) ~ if Source(b) = null then UniformZ(R) else N(<b>H</b> X(Source(b), Time(b)), <b>&Sigma;</b><sub>z</sub>)
 * </pre>
 *
 * Figure 15.9 An OUPM for radar tracking of multiple targets with false
 * alarms, detection failure, and entry and exit of aircraft. The rate at which
 * new aircraft enter the scene is &lambda;<sub>a</sub>, while the probability
 * per time step that an aircraft exits the scene is &alpha;<sub>e</sub>. False
 * alarm blips (i.e., ones not produced by an aircraft) appear uniformly in
 * space at a rate of &lambda;<sub>f</sub> per time step. The probability that
 * an aircraft is detected (i.e., produces a blip) depends on its current
 * position.<br>
 * <br>
 * <b>Note:</b> generate() samples one possible world over T time steps. The
 * state of an aircraft is (x, y, vx, vy); it enters at a uniform position of
 * the region with zero velocity, and the blips observe its position.
 *
 * @author Donato Meoli
 */
public class RadarWorld {

	public static class Aircraft {
		public final int entryTime;
		// the state X(a, t) for each time step t in flight
		public final SortedMap<Integer, double[]> track = new TreeMap<>();

		public Aircraft(int entryTime, double[] initialState) {
			this.entryTime = entryTime;
			track.put(entryTime, initialState);
		}

		@Override
		public String toString() {
			return "aircraft entered at " + entryTime + ", in flight for " + track.size() + " steps";
		}
	}

	public static class Blip {
		public final int time;
		// null for a false alarm
		public final Aircraft source;
		public final double[] z;

		public Blip(int time, Aircraft source, double[] z) {
			this.time = time;
			this.source = source;
			this.z = z;
		}

		@Override
		public String toString() {
			return "blip at t=" + time + " (" + z[0] + ", " + z[1] + ")" + (null == source ? " (false alarm)" : "");
		}
	}

	public final List<Aircraft> aircraft = new ArrayList<>();
	public final List<Blip> blips = new ArrayList<>();

	/**
	 * The linear-Gaussian motion model <b>F</b> of a state (x, y, vx, vy) with
	 * unit time steps.
	 */
	public static final double[][] DEFAULT_F = { { 1, 0, 1, 0 }, { 0, 1, 0, 1 }, { 0, 0, 1, 0 }, { 0, 0, 0, 1 } };
	public static final double[][] DEFAULT_SIGMA_X = { { 0.1, 0, 0, 0 }, { 0, 0.1, 0, 0 }, { 0, 0, 0.5, 0 },
			{ 0, 0, 0, 0.5 } };
	/**
	 * The observation model <b>H</b>, which observes the position.
	 */
	public static final double[][] DEFAULT_H = { { 1, 0, 0, 0 }, { 0, 1, 0, 0 } };
	public static final double[][] DEFAULT_SIGMA_Z = { { 1, 0 }, { 0, 1 } };

	/**
	 * Sample T time steps of the radar model: at each step #Aircraft ~
	 * Poisson(aircraftRate) aircraft enter, every aircraft in flight exits with
	 * probability exitProb or moves as X<sub>t</sub> ~ N(<b>F</b>
	 * X<sub>t-1</sub>, <b>&Sigma;</b><sub>x</sub>), and produces a blip with
	 * probability detectionProb(X), observed as Z ~ N(<b>H</b> X,
	 * <b>&Sigma;</b><sub>z</sub>); #Blip ~ Poisson(falseAlarmRate) false alarms
	 * per step appear uniformly in the region [x0, x1] * [y0, y1].
	 *
	 * @param region
	 *            the bounds {x0, x1, y0, y1} of the region.
	 */
	public static RadarWorld generate(int T, double aircraftRate, double exitProb, double falseAlarmRate,
			double[][] F, double[][] sigmaX, double[][] H, double[][] sigmaZ, double[] region,
			ToDoubleFunction<double[]> detectionProb, Random rng) {
		double x0 = region[0], x1 = region[1], y0 = region[2], y1 = region[3];
		RadarWorld world = new RadarWorld();
		List<Aircraft> inFlight = new ArrayList<>();
		for (int t = 0; t < T; t++) {
			for (Aircraft a : new ArrayList<>(inFlight)) {
				if (Distributions.bool(exitProb, rng)) {
					inFlight.remove(a);
				} else {
					a.track.put(t, Distributions.multivariateNormal(Distributions.times(F, a.track.get(t - 1)), sigmaX,
							rng));
				}
			}
			int nEntering = Distributions.poisson(aircraftRate, rng);
			for (int i = 0; i < nEntering; i++) {
				Aircraft a = new Aircraft(t, new double[] { Distributions.uniformReal(x0, x1, rng),
						Distributions.uniformReal(y0, y1, rng), 0.0, 0.0 });
				world.aircraft.add(a);
				inFlight.add(a);
			}
			for (Aircraft a : inFlight) {
				double[] x = a.track.get(t);
				if (Distributions.bool(detectionProb.applyAsDouble(x), rng)) {
					world.blips.add(
							new Blip(t, a, Distributions.multivariateNormal(Distributions.times(H, x), sigmaZ, rng)));
				}
			}
			int nFalseAlarms = Distributions.poisson(falseAlarmRate, rng);
			for (int i = 0; i < nFalseAlarms; i++) {
				world.blips.add(new Blip(t, null, new double[] { Distributions.uniformReal(x0, x1, rng),
						Distributions.uniformReal(y0, y1, rng) }));
			}
		}
		return world;
	}

	/**
	 * generate() with 0.3 aircraft entering and 1 false alarm per step, exit
	 * probability 0.1, detection probability 0.9, the default motion and
	 * observation models and the region [0, 100] * [0, 100].
	 */
	public static RadarWorld generate(int T, Random rng) {
		return generate(T, 0.3, 0.1, 1.0, DEFAULT_F, DEFAULT_SIGMA_X, DEFAULT_H, DEFAULT_SIGMA_Z,
				new double[] { 0, 100, 0, 100 }, x -> 0.9, rng);
	}
}

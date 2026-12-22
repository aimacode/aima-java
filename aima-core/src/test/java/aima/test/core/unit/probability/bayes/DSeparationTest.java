package aima.test.core.unit.probability.bayes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.DSeparation;
import aima.core.probability.bayes.model.FiniteBayesModel;
import aima.core.probability.example.BayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.proposition.Proposition;

/**
 * @author Donato Meoli
 */
public class DSeparationTest {

	private static final BayesianNetwork BURGLARY = BayesNetExampleFactory.constructBurglaryAlarmNetwork();
	private static final BayesianNetwork SPRINKLER = BayesNetExampleFactory
			.constructCloudySprinklerRainWetGrassNetwork();

	private static boolean dSeparated(BayesianNetwork bn, List<RandomVariable> X, List<RandomVariable> Y,
			RandomVariable... Z) {
		return DSeparation.isDSeparated(bn, X, Y, Arrays.asList(Z));
	}

	private static boolean dSeparated(BayesianNetwork bn, RandomVariable X, RandomVariable Y, RandomVariable... Z) {
		return dSeparated(bn, Collections.singletonList(X), Collections.singletonList(Y), Z);
	}

	@Test
	public void testBurglaryNetwork() {
		// [Figure 13.2] the causes of the alarm are independent until it, or a
		// call it makes, is observed
		Assert.assertTrue(dSeparated(BURGLARY, ExampleRV.BURGLARY_RV, ExampleRV.EARTHQUAKE_RV));
		Assert.assertFalse(dSeparated(BURGLARY, ExampleRV.BURGLARY_RV, ExampleRV.EARTHQUAKE_RV, ExampleRV.ALARM_RV));
		Assert.assertFalse(
				dSeparated(BURGLARY, ExampleRV.BURGLARY_RV, ExampleRV.EARTHQUAKE_RV, ExampleRV.MARY_CALLS_RV));
		Assert.assertFalse(dSeparated(BURGLARY, ExampleRV.JOHN_CALLS_RV, ExampleRV.MARY_CALLS_RV));
		Assert.assertTrue(dSeparated(BURGLARY, ExampleRV.JOHN_CALLS_RV, ExampleRV.MARY_CALLS_RV, ExampleRV.ALARM_RV));
		Assert.assertTrue(dSeparated(BURGLARY, Arrays.asList(ExampleRV.BURGLARY_RV, ExampleRV.EARTHQUAKE_RV),
				Arrays.asList(ExampleRV.JOHN_CALLS_RV, ExampleRV.MARY_CALLS_RV), ExampleRV.ALARM_RV));
	}

	@Test
	public void testSprinklerNetwork() {
		// [Figure 13.15a] Sprinkler and Rain have the common cause Cloudy and
		// the common effect WetGrass
		Assert.assertFalse(dSeparated(SPRINKLER, ExampleRV.SPRINKLER_RV, ExampleRV.RAIN_RV));
		Assert.assertTrue(dSeparated(SPRINKLER, ExampleRV.SPRINKLER_RV, ExampleRV.RAIN_RV, ExampleRV.CLOUDY_RV));
		Assert.assertFalse(dSeparated(SPRINKLER, ExampleRV.SPRINKLER_RV, ExampleRV.RAIN_RV, ExampleRV.CLOUDY_RV,
				ExampleRV.WET_GRASS_RV));
		Assert.assertTrue(dSeparated(SPRINKLER, ExampleRV.CLOUDY_RV, ExampleRV.WET_GRASS_RV, ExampleRV.SPRINKLER_RV,
				ExampleRV.RAIN_RV));
	}

	@Test
	public void testDSeparationImpliesIndependence() {
		// whenever X and Y are d-separated by Z, P(X | y, z) = P(X | z) for all
		// the values of positive probability
		for (BayesianNetwork bn : Arrays.asList(BURGLARY, SPRINKLER)) {
			FiniteBayesModel model = new FiniteBayesModel(bn);
			List<RandomVariable> vars = bn.getVariablesInTopologicalOrder();
			for (int i = 0; i < vars.size(); i++) {
				for (int j = i + 1; j < vars.size(); j++) {
					RandomVariable X = vars.get(i), Y = vars.get(j);
					List<RandomVariable> others = new ArrayList<>(vars);
					others.remove(X);
					others.remove(Y);
					for (int mask = 0; mask < 1 << others.size(); mask++) {
						List<RandomVariable> Z = new ArrayList<>();
						for (int k = 0; k < others.size(); k++) {
							if ((mask & 1 << k) != 0) {
								Z.add(others.get(k));
							}
						}
						if (!DSeparation.isDSeparated(bn, Collections.singletonList(X),
								Collections.singletonList(Y), Z)) {
							continue;
						}
						for (int values = 0; values < 1 << (Z.size() + 1); values++) {
							Proposition[] z = new Proposition[Z.size()];
							for (int k = 0; k < Z.size(); k++) {
								z[k] = new AssignmentProposition(Z.get(k), (values & 1 << k) != 0);
							}
							Proposition[] yz = Arrays.copyOf(z, z.length + 1);
							yz[z.length] = new AssignmentProposition(Y, (values & 1 << Z.size()) != 0);
							if (model.prior(yz) == 0) {
								// impossible evidence, e.g., wet grass with no
								// sprinkler and no rain
								continue;
							}
							AssignmentProposition x = new AssignmentProposition(X, Boolean.TRUE);
							double givenZ = z.length == 0 ? model.prior(x) : model.posterior(x, z);
							Assert.assertEquals(givenZ, model.posterior(x, yz), 1e-9);
						}
					}
				}
			}
		}
	}
}

package aima.test.core.unit.probability.bayes.impl;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.Node;
import aima.core.probability.example.BayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;

/**
 * @author Donato Meoli
 */
public class MarkovBlanketTest {

	private static Set<RandomVariable> blanket(BayesianNetwork bn, RandomVariable X) {
		Set<RandomVariable> rvs = new HashSet<>();
		for (Node n : bn.getNode(X).getMarkovBlanket()) {
			rvs.add(n.getRandomVariable());
		}
		return rvs;
	}

	private static Set<RandomVariable> set(RandomVariable... rvs) {
		return new HashSet<>(Arrays.asList(rvs));
	}

	@Test
	public void testMarkovBlanket() {
		// [Figure 13.2] the alarm screens the burglary from the calls
		BayesianNetwork burglary = BayesNetExampleFactory.constructBurglaryAlarmNetwork();
		Assert.assertEquals(set(ExampleRV.BURGLARY_RV, ExampleRV.EARTHQUAKE_RV, ExampleRV.JOHN_CALLS_RV,
				ExampleRV.MARY_CALLS_RV), blanket(burglary, ExampleRV.ALARM_RV));
		Assert.assertEquals(set(ExampleRV.EARTHQUAKE_RV, ExampleRV.ALARM_RV), blanket(burglary, ExampleRV.BURGLARY_RV));
		Assert.assertEquals(set(ExampleRV.ALARM_RV), blanket(burglary, ExampleRV.JOHN_CALLS_RV));
		// [Figure 13.15a] Rain is in the blanket of Sprinkler as the other
		// parent of WetGrass
		BayesianNetwork sprinkler = BayesNetExampleFactory.constructCloudySprinklerRainWetGrassNetwork();
		Assert.assertEquals(set(ExampleRV.CLOUDY_RV, ExampleRV.RAIN_RV, ExampleRV.WET_GRASS_RV),
				blanket(sprinkler, ExampleRV.SPRINKLER_RV));
	}
}

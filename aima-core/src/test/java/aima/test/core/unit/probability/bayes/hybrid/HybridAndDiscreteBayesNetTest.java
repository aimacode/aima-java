package aima.test.core.unit.probability.bayes.hybrid;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BIFReader;
import aima.core.probability.bayes.BayesInference;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.Node;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.hybrid.ContinuousBayesNode;
import aima.core.probability.bayes.hybrid.HybridDistribution;
import aima.core.probability.bayes.hybrid.LinearGaussianDistribution;
import aima.core.probability.bayes.hybrid.LogisticDistribution;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.domain.FiniteDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;

/**
 * @author Donato Meoli
 */
public class HybridAndDiscreteBayesNetTest {

	private static final double DELTA = 1e-12;

	@Test
	public void testGaussianProbability() {
		HybridDistribution d = new LinearGaussianDistribution(0.5, 1, Map.of("h", 0.5));
		assertEquals(0.6664492057835993, d.p(1.0, Map.of("h", 0.6)), DELTA);
		HybridDistribution d2 = new LinearGaussianDistribution(0.5, 1, Map.of("h1", 0.5, "h2", 1.5));
		assertEquals(0.2590351913317835, d2.p(1.0, Map.of("h1", 0.6, "h2", 0.3)), DELTA);
	}

	@Test
	public void testLogisticProbability() {
		HybridDistribution d = new LogisticDistribution(0.5, 0.1);
		Map<String, Double> e = Map.of("h", 0.6);
		assertEquals(0.16857376940725355, d.p(true, e), DELTA);
		assertEquals(0.8314262305927465, d.p(false, e), DELTA);
	}

	@Test
	public void testContinuousNodeSelectsTheDistributionOfItsDiscreteParents() {
		// Cost given Harvest (continuous) and Subsidy (discrete), Figure 13.5
		ContinuousBayesNode cost = new ContinuousBayesNode("Cost", List.of("Subsidy"), List.of("Harvest"),
				Map.of("true", new LinearGaussianDistribution(0.5, 1, Map.of("Harvest", 0.5)), "false",
						new LinearGaussianDistribution(0.5, 1, Map.of("Harvest", 1.5))));
		assertEquals(0.6664492057835993,
				cost.continuousP(1.0, Map.of("Harvest", 0.6), Map.<String, Object>of("Subsidy", true)), DELTA);
		assertEquals(List.of("Subsidy", "Harvest"), cost.getParents());

		ContinuousBayesNode buys = new ContinuousBayesNode("Buys", Collections.emptyList(), List.of("Cost"),
				Map.of("", new LogisticDistribution(0.5, 0.1)));
		assertEquals(0.16857376940725355,
				buys.continuousP(true, Map.of("Cost", 0.6), Collections.<String, Object>emptyMap()), DELTA);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testMissingDiscreteParentAssignment() {
		ContinuousBayesNode cost = new ContinuousBayesNode("Cost", List.of("Subsidy"), List.of("Harvest"),
				Map.of("true", new LinearGaussianDistribution(0.5, 1, Map.of("Harvest", 0.5))));
		cost.continuousP(1.0, Map.of("Harvest", 0.6), Map.<String, Object>of("Subsidy", false));
	}

	@Test
	public void testInferenceOnAMultiValuedNetwork() {
		RandVar rain = new RandVar("Rain", new ArbitraryTokenDomain("none", "light", "heavy"));
		RandVar traffic = new RandVar("Traffic", new ArbitraryTokenDomain("low", "high"));
		FiniteNode rainNode = new FullCPTNode(rain, new double[] { 0.6, 0.3, 0.1 });
		new FullCPTNode(traffic, new double[] { 0.9, 0.1, 0.6, 0.4, 0.2, 0.8 }, rainNode);
		BayesianNetwork net = new BayesNet(rainNode);
		double[] expected = { 0.06 / 0.26, 0.12 / 0.26, 0.08 / 0.26 };
		AssignmentProposition[] e = { new AssignmentProposition(traffic, "high") };
		for (BayesInference ask : new BayesInference[] { new EnumerationAsk(), new EliminationAsk() }) {
			double[] q = ask.ask(new RandomVariable[] { rain }, e, net).getValues();
			assertArrayEquals(expected, q, 1e-9);
		}
	}

	@Test
	public void testReadBIF() {
		String bif = "network n { }\n" //
				+ "variable A { type discrete [ 2 ] { yes, no }; }\n" //
				+ "variable B { type discrete [ 3 ] { lo, mid, hi }; }\n" //
				+ "probability ( B | A ) {\n" //
				+ "  (no)  0.1, 0.1, 0.8;\n" //
				+ "  (yes) 0.2, 0.3, 0.5;\n" //
				+ "}\n" //
				+ "probability ( A ) { table 0.3, 0.7; }\n";
		BayesianNetwork net = BIFReader.read(bif);
		List<RandomVariable> vars = net.getVariablesInTopologicalOrder();
		assertEquals(Arrays.asList("A", "B"), Arrays.asList(vars.get(0).getName(), vars.get(1).getName()));
		RandomVariable a = vars.get(0);
		RandomVariable b = vars.get(1);
		assertEquals(Arrays.asList("lo", "mid", "hi"),
				new ArrayList<Object>(((FiniteDomain) b.getDomain()).getPossibleValues()));
		List<RandomVariable> parents = new ArrayList<>();
		for (Node n : net.getNode(b).getParents()) {
			parents.add(n.getRandomVariable());
		}
		assertEquals(Arrays.asList(a), parents);
		assertEquals(0.3, net.getNode(a).getCPD().getValue("yes"), DELTA);
		assertEquals(0.8, net.getNode(b).getCPD().getValue("no", "hi"), DELTA);
		assertEquals(0.3, net.getNode(b).getCPD().getValue("yes", "mid"), DELTA);

		// P(A | B = hi) = alpha <0.3 * 0.5, 0.7 * 0.8>
		double[] q = new EnumerationAsk()
				.ask(new RandomVariable[] { a }, new AssignmentProposition[] { new AssignmentProposition(b, "hi") }, net)
				.getValues();
		assertEquals(0.15 / 0.71, q[0], 1e-9);
		assertEquals(0.56 / 0.71, q[1], 1e-9);
	}
}

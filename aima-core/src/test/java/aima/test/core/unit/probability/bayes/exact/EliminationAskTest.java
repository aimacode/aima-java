package aima.test.core.unit.probability.bayes.exact;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Before;

import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.example.BayesNetExampleFactory;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import aima.core.util.datastructure.Pair;
import aima.core.util.math.permute.PermutationGenerator;
import org.junit.Assert;
import org.junit.Test;

/**
 * 
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 */
public class EliminationAskTest extends BayesianInferenceTest {

	@Before
	public void setUp() {
		bayesInference = new EliminationAsk();
	}

	// edge cases

	/** X with P(x) = 0.3 and Y, an exact copy of X. */
	private static RandVar edgeX = new RandVar("EdgeX", new BooleanDomain());
	private static RandVar edgeY = new RandVar("EdgeY", new BooleanDomain());

	private static BayesianNetwork copyNetwork() {
		FiniteNode x = new FullCPTNode(edgeX, new double[] { 0.3, 0.7 });
		new FullCPTNode(edgeY, new double[] { 1, 0, 0, 1 }, x);
		return new BayesNet(x);
	}

	@Test
	public void testEdgeCaseNoEvidenceGivesThePrior() {
		CategoricalDistribution d = new EliminationAsk().ask(new RandomVariable[] { edgeX }, new AssignmentProposition[0],
				copyNetwork());
		Assert.assertEquals(0.3, d.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseDeterministicEvidence() {
		CategoricalDistribution d = new EliminationAsk().ask(new RandomVariable[] { edgeX },
				new AssignmentProposition[] { new AssignmentProposition(edgeY, Boolean.FALSE) }, copyNetwork());
		Assert.assertEquals(0.0, d.getValues()[0], 1e-12);
		Assert.assertEquals(1.0, d.getValues()[1], 1e-12);
	}

	@Test
	public void testEdgeCaseSingleNode() {
		BayesianNetwork single = new BayesNet(new FullCPTNode(edgeX, new double[] { 1.0, 0.0 }));
		Assert.assertEquals(1.0, new EliminationAsk().ask(new RandomVariable[] { edgeX }, new AssignmentProposition[0], single)
				.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseEvidenceOnTheQueryVariable() {
		// e extended with X = x_i contradicts the observation X = false for
		// x_i = true, so all the probability goes to the observed value
		AssignmentProposition[] e = { new AssignmentProposition(edgeX, Boolean.FALSE) };
		CategoricalDistribution d = new EliminationAsk().ask(new RandomVariable[] { edgeX }, e, copyNetwork());
		Assert.assertEquals(0.0, d.getValue(Boolean.TRUE), 1e-12);
		Assert.assertEquals(1.0, d.getValue(Boolean.FALSE), 1e-12);
	}

	// the order and the trace of the eliminations

	private static Pair<RandomVariable, Set<RandomVariable>> step(RandomVariable var, RandomVariable... scope) {
		return new Pair<RandomVariable, Set<RandomVariable>>(var, new HashSet<RandomVariable>(Arrays.asList(scope)));
	}

	@Test
	public void testEliminationOrderAndTrace() {
		BayesianNetwork bn = BayesNetExampleFactory.constructBurglaryAlarmNetwork();
		RandomVariable[] B = { ExampleRV.BURGLARY_RV };
		AssignmentProposition[] jm = { new AssignmentProposition(ExampleRV.JOHN_CALLS_RV, Boolean.TRUE),
				new AssignmentProposition(ExampleRV.MARY_CALLS_RV, Boolean.TRUE) };
		EliminationAsk ea = new EliminationAsk();
		// [Section 13.3.2] the default order sums out Alarm, which makes
		// f(B, E), and then Earthquake, which makes f(B)
		List<Pair<RandomVariable, Set<RandomVariable>>> trace = new ArrayList<>();
		Assert.assertEquals(0.2841718, ea.eliminationAsk(B, jm, bn, null, trace).getValue(Boolean.TRUE), 1e-6);
		Assert.assertEquals(Arrays.asList(step(ExampleRV.ALARM_RV, ExampleRV.BURGLARY_RV, ExampleRV.EARTHQUAKE_RV),
				step(ExampleRV.EARTHQUAKE_RV, ExampleRV.BURGLARY_RV)), trace);
		// summing out Earthquake first makes f(A, B) instead, with the same
		// answer
		trace.clear();
		Assert.assertEquals(0.2841718, ea.eliminationAsk(B, jm, bn,
				Arrays.<RandomVariable>asList(ExampleRV.EARTHQUAKE_RV, ExampleRV.ALARM_RV), trace)
				.getValue(Boolean.TRUE), 1e-6);
		Assert.assertEquals(Arrays.asList(step(ExampleRV.EARTHQUAKE_RV, ExampleRV.ALARM_RV, ExampleRV.BURGLARY_RV),
				step(ExampleRV.ALARM_RV, ExampleRV.BURGLARY_RV)), trace);
		// with no evidence the calls are hidden too: summed out first they
		// leave factors of Alarm alone, and every order gives the prior
		List<RandomVariable> hidden = Arrays.<RandomVariable>asList(ExampleRV.EARTHQUAKE_RV, ExampleRV.ALARM_RV,
				ExampleRV.JOHN_CALLS_RV, ExampleRV.MARY_CALLS_RV);
		for (List<RandomVariable> order : PermutationGenerator.generatePermutations(hidden, hidden.size())) {
			trace.clear();
			Assert.assertEquals(0.001, ea.eliminationAsk(B, new AssignmentProposition[0], bn, order, trace)
					.getValue(Boolean.TRUE), 1e-12);
			List<RandomVariable> eliminated = new ArrayList<>();
			for (Pair<RandomVariable, Set<RandomVariable>> p : trace) {
				eliminated.add(p.getFirst());
			}
			Assert.assertEquals(order, eliminated);
		}
		trace.clear();
		ea.eliminationAsk(B, new AssignmentProposition[0], bn, Arrays.<RandomVariable>asList(ExampleRV.JOHN_CALLS_RV,
				ExampleRV.MARY_CALLS_RV, ExampleRV.ALARM_RV, ExampleRV.EARTHQUAKE_RV), trace);
		Assert.assertEquals(Arrays.asList(step(ExampleRV.JOHN_CALLS_RV, ExampleRV.ALARM_RV),
				step(ExampleRV.MARY_CALLS_RV, ExampleRV.ALARM_RV),
				step(ExampleRV.ALARM_RV, ExampleRV.BURGLARY_RV, ExampleRV.EARTHQUAKE_RV),
				step(ExampleRV.EARTHQUAKE_RV, ExampleRV.BURGLARY_RV)), trace);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testEliminationOrderMustListTheHiddenVariables() {
		new EliminationAsk().eliminationAsk(new RandomVariable[] { ExampleRV.BURGLARY_RV },
				new AssignmentProposition[] { new AssignmentProposition(ExampleRV.JOHN_CALLS_RV, Boolean.TRUE) },
				BayesNetExampleFactory.constructBurglaryAlarmNetwork(),
				Arrays.<RandomVariable>asList(ExampleRV.ALARM_RV), null);
	}
}

package aima.test.core.unit.probability.bayes.exact;

import org.junit.Before;

import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import org.junit.Assert;
import org.junit.Test;

/**
 * 
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 */
public class EnumerationAskTest extends BayesianInferenceTest {

	@Before
	public void setUp() {
		bayesInference = new EnumerationAsk();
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
		CategoricalDistribution d = new EnumerationAsk().ask(new RandomVariable[] { edgeX }, new AssignmentProposition[0],
				copyNetwork());
		Assert.assertEquals(0.3, d.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseDeterministicEvidence() {
		CategoricalDistribution d = new EnumerationAsk().ask(new RandomVariable[] { edgeX },
				new AssignmentProposition[] { new AssignmentProposition(edgeY, Boolean.FALSE) }, copyNetwork());
		Assert.assertEquals(0.0, d.getValues()[0], 1e-12);
		Assert.assertEquals(1.0, d.getValues()[1], 1e-12);
	}

	@Test
	public void testEdgeCaseSingleNode() {
		BayesianNetwork single = new BayesNet(new FullCPTNode(edgeX, new double[] { 1.0, 0.0 }));
		Assert.assertEquals(1.0, new EnumerationAsk().ask(new RandomVariable[] { edgeX }, new AssignmentProposition[0], single)
				.getValues()[0], 1e-12);
	}

	@Test
	public void testEdgeCaseEvidenceOnTheQueryVariable() {
		// e extended with X = x_i contradicts the observation X = false for
		// x_i = true, so all the probability goes to the observed value
		AssignmentProposition[] e = { new AssignmentProposition(edgeX, Boolean.FALSE) };
		CategoricalDistribution d = new EnumerationAsk().ask(new RandomVariable[] { edgeX }, e, copyNetwork());
		Assert.assertEquals(0.0, d.getValue(Boolean.TRUE), 1e-12);
		Assert.assertEquals(1.0, d.getValue(Boolean.FALSE), 1e-12);
	}
}

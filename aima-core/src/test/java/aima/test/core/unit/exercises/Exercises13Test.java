package aima.test.core.unit.exercises;

import aima.core.probability.CategoricalDistribution;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.full.FullJointDistribution;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.ProbabilityTable;
import aima.core.probability.util.RandVar;
import org.junit.Assert;
import org.junit.Test;

/**
 * Tests for the exercises of chapter 13 (Quantifying Uncertainty).
 */
public class Exercises13Test {

	private static final double DELTA = 1e-9;

	private static RandVar bool(String name) {
		return new RandVar(name, new BooleanDomain());
	}

	private static AssignmentProposition is(RandomVariable rv, Object value) {
		return new AssignmentProposition(rv, value);
	}

	/** P(true) of the query variable given the evidence. */
	private static double askTrue(BayesianNetwork bn, RandomVariable x, AssignmentProposition... e) {
		CategoricalDistribution enumeration = new EnumerationAsk().ask(new RandomVariable[] { x }, e, bn);
		CategoricalDistribution elimination = new EliminationAsk().ask(new RandomVariable[] { x }, e, bn);
		Assert.assertEquals(enumeration.getValues()[0], elimination.getValues()[0], DELTA);
		return enumeration.getValues()[0];
	}

	// the dentist joint of Figure 13.3: Toothache, Cavity, Catch (true first)
	private static final double[] DENTIST = { 0.108, 0.012, 0.016, 0.064, 0.072, 0.008, 0.144, 0.576 };

	private static FullJointDistribution dentist() {
		return new FullJointDistribution(DENTIST, ExampleRV.TOOTHACHE_RV, ExampleRV.CAVITY_RV, ExampleRV.CATCH_RV);
	}

	/** Sum of the table entries for which the predicate on (toothache, cavity, catch) holds. */
	private static double sum(java.util.function.Predicate<boolean[]> event) {
		double s = 0;
		for (int i = 0; i < 8; i++) {
			boolean[] w = { (i & 4) == 0, (i & 2) == 0, (i & 1) == 0 };
			if (event.test(w))
				s += DENTIST[i];
		}
		return s;
	}

	private static void dentistQueries(RandomVariable second) {
		FullJointDistribution p = dentist();
		// P(toothache)
		Assert.assertEquals(sum(w -> w[0]), p.enumerateJoint(is(ExampleRV.TOOTHACHE_RV, true)), DELTA);
		// the marginal of the second variable
		int idx = second == ExampleRV.CAVITY_RV ? 1 : 2;
		Assert.assertEquals(sum(w -> w[idx]), p.enumerateJointAsk(second).getValues()[0], DELTA);
		// a conditional
		double toothacheGivenCavity = sum(w -> w[0] && w[1]) / sum(w -> w[1]);
		Assert.assertEquals(toothacheGivenCavity,
				p.enumerateJointAsk(ExampleRV.TOOTHACHE_RV, is(ExampleRV.CAVITY_RV, true)).getValues()[0], DELTA);
		double cavityGivenCatch = sum(w -> w[1] && w[2]) / sum(w -> w[2]);
		Assert.assertEquals(cavityGivenCatch,
				p.enumerateJointAsk(ExampleRV.CAVITY_RV, is(ExampleRV.CATCH_RV, true)).getValues()[0], DELTA);
		// P(Cavity | toothache or catch), by inclusion-exclusion over conjunctive queries
		AssignmentProposition t = is(ExampleRV.TOOTHACHE_RV, true), c = is(ExampleRV.CATCH_RV, true),
				cav = is(ExampleRV.CAVITY_RV, true);
		double evidence = p.enumerateJoint(t) + p.enumerateJoint(c) - p.enumerateJoint(t, c);
		double joint = p.enumerateJoint(cav, t) + p.enumerateJoint(cav, c) - p.enumerateJoint(cav, t, c);
		Assert.assertEquals(sum(w -> w[1] && (w[0] || w[2])) / sum(w -> w[0] || w[2]), joint / evidence, DELTA);
	}

	// 13-Quantifying-Uncertainity/ex_8
	@Test
	public void testCh13Ex08() {
		dentistQueries(ExampleRV.CAVITY_RV);
	}

	// 13-Quantifying-Uncertainity/ex_9
	@Test
	public void testCh13Ex09() {
		dentistQueries(ExampleRV.CATCH_RV);
	}

	/** Disease -> Test with the given prior, true positive and false positive rates. */
	private static double posteriorAfterPositive(double prior, double tpr, double fpr) {
		RandVar d = bool("Disease"), t = bool("Test");
		FiniteNode disease = new FullCPTNode(d, new double[] { prior, 1 - prior });
		new FullCPTNode(t, new double[] { tpr, 1 - tpr, fpr, 1 - fpr }, disease);
		double p = askTrue(new BayesNet(disease), d, is(t, true));
		Assert.assertEquals(tpr * prior / (tpr * prior + fpr * (1 - prior)), p, DELTA);
		return p;
	}

	// 13-Quantifying-Uncertainity/ex_16
	@Test
	public void testCh13Ex16() {
		double a = posteriorAfterPositive(0.01, 0.95, 0.10);
		double b = posteriorAfterPositive(0.01, 0.90, 0.05);
		Assert.assertTrue(b > a);
	}

	// 13-Quantifying-Uncertainity/ex_18
	@Test
	public void testCh13Ex18() {
		Assert.assertTrue(posteriorAfterPositive(1.0 / 10000, 0.99, 0.01) < 0.01);
	}

	// 13-Quantifying-Uncertainity/ex_19
	@Test
	public void testCh13Ex19() {
		Assert.assertTrue(posteriorAfterPositive(1.0 / 100000, 0.99, 0.01) < 0.001);
	}

	// 13-Quantifying-Uncertainity/ex_22
	@Test
	public void testCh13Ex22() {
		for (int n = 2; n <= 5; n++)
			for (int k = 1; k <= 4; k++) {
				RandVar fake = bool("Fake");
				FiniteNode root = new FullCPTNode(fake, new double[] { 1.0 / n, 1 - 1.0 / n });
				AssignmentProposition[] heads = new AssignmentProposition[k];
				for (int i = 0; i < k; i++) {
					RandVar flip = bool("Heads" + i);
					new FullCPTNode(flip, new double[] { 1, 0, 0.5, 0.5 }, root);
					heads[i] = is(flip, true);
				}
				double expected = (1.0 / n) / (1.0 / n + (n - 1.0) / n * Math.pow(0.5, k));
				Assert.assertEquals(expected, askTrue(new BayesNet(root), fake, heads), DELTA);
			}
	}

	// 13-Quantifying-Uncertainity/ex_23
	@Test
	public void testCh13Ex23() {
		RandVar m = bool("Meningitis");
		// P(s | m) P(m) and P(s | ~m) P(~m), unnormalised
		double a = 0.7 * (1.0 / 50000), b = 0.01 * (1 - 1.0 / 50000);
		ProbabilityTable t = new ProbabilityTable(new double[] { a, b }, m).normalize();
		Assert.assertEquals(1.0, t.getValues()[0] + t.getValues()[1], DELTA);
		Assert.assertEquals(a / b, t.getValues()[0] / t.getValues()[1], 1e-9 * a / b);
	}

	private static double taxi(double blueprior, double reliability) {
		RandVar blue = bool("Blue"), looksBlue = bool("LooksBlue");
		FiniteNode root = new FullCPTNode(blue, new double[] { blueprior, 1 - blueprior });
		new FullCPTNode(looksBlue, new double[] { reliability, 1 - reliability, 1 - reliability, reliability }, root);
		return askTrue(new BayesNet(root), blue, is(looksBlue, true));
	}

	// 13-Quantifying-Uncertainity/ex_26
	@Test
	public void testCh13Ex26() {
		Assert.assertEquals(0.75 * 0.1 / (0.75 * 0.1 + 0.25 * 0.9), taxi(0.1, 0.75), DELTA);
		Assert.assertTrue(taxi(0.1, 0.75) < 0.5); // green is more likely
		Assert.assertEquals(0.75, taxi(0.5, 0.75), DELTA);
	}

	// 13-Quantifying-Uncertainity/ex_27
	@Test
	public void testCh13Ex27() {
		RandVar cause = bool("Cause");
		FiniteNode root = new FullCPTNode(cause, new double[] { 0.3, 0.7 });
		double[][] likelihood = { { 0.8, 0.1 }, { 0.6, 0.4 }, { 0.9, 0.2 } }; // P(e_i | cause), P(e_i | ~cause)
		RandVar[] effects = new RandVar[3];
		for (int i = 0; i < 3; i++) {
			effects[i] = bool("Effect" + i);
			new FullCPTNode(effects[i], new double[] { likelihood[i][0], 1 - likelihood[i][0], likelihood[i][1],
					1 - likelihood[i][1] }, root);
		}
		// evidence on effects 0 (true) and 2 (false); effect 1 is not observed
		double yes = 0.3 * likelihood[0][0] * (1 - likelihood[2][0]);
		double no = 0.7 * likelihood[0][1] * (1 - likelihood[2][1]);
		Assert.assertEquals(yes / (yes + no),
				askTrue(new BayesNet(root), cause, is(effects[0], true), is(effects[2], false)), DELTA);
		// no evidence at all gives the prior
		Assert.assertEquals(0.3, askTrue(new BayesNet(root), cause), DELTA);
	}

	// 13-Quantifying-Uncertainity/ex_30
	@Test
	public void testCh13Ex30() {
		double q = 0.01;
		RandVar p13 = bool("P13"), p22 = bool("P22"), p31 = bool("P31"), b12 = bool("B12"), b21 = bool("B21");
		// joint over the frontier pits and the two breezes, which the pits determine
		double[] joint = new double[32];
		for (int i = 0; i < 32; i++) {
			boolean x13 = (i & 16) == 0, x22 = (i & 8) == 0, x31 = (i & 4) == 0, y12 = (i & 2) == 0, y21 = (i & 1) == 0;
			double prior = (x13 ? q : 1 - q) * (x22 ? q : 1 - q) * (x31 ? q : 1 - q);
			boolean ok = y12 == (x13 || x22) && y21 == (x22 || x31);
			joint[i] = ok ? prior : 0;
		}
		FullJointDistribution p = new FullJointDistribution(joint, p13, p22, p31, b12, b21);
		// the models consistent with both breezes, summed by hand
		double total = 0, with13 = 0, with22 = 0;
		for (int m = 0; m < 8; m++) {
			boolean x13 = (m & 4) != 0, x22 = (m & 2) != 0, x31 = (m & 1) != 0;
			if ((x13 || x22) && (x22 || x31)) {
				double w = (x13 ? q : 1 - q) * (x22 ? q : 1 - q) * (x31 ? q : 1 - q);
				total += w;
				if (x13)
					with13 += w;
				if (x22)
					with22 += w;
			}
		}
		AssignmentProposition[] breezes = { is(b12, true), is(b21, true) };
		double pr13 = p.enumerateJointAsk(p13, breezes).getValues()[0];
		double pr22 = p.enumerateJointAsk(p22, breezes).getValues()[0];
		Assert.assertEquals(with13 / total, pr13, DELTA);
		Assert.assertEquals(with22 / total, pr22, DELTA);
		// with a small prior the shared square [2,2] is by far the likelier pit
		Assert.assertTrue(pr22 > 0.9 && pr13 < 0.1);
	}
}

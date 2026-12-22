package aima.test.core.unit.probability.full;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import aima.core.probability.RandomVariable;
import aima.core.probability.domain.FiniteIntegerDomain;
import aima.core.probability.example.ExampleRV;
import aima.core.probability.full.FullJointDistribution;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;

/**
 * @author Donato Meoli
 */
public class FullJointDistributionTest {

	private static final double DELTA = 1e-9;

	private static final RandVar X = new RandVar("X", new FiniteIntegerDomain(0, 1, 2));
	private static final RandVar Y = new RandVar("Y", new FiniteIntegerDomain(0, 1));

	private static AssignmentProposition a(RandomVariable rv, Object value) {
		return new AssignmentProposition(rv, value);
	}

	// The full joint distribution of Figure 12.3 (3rd edition: 13.3)
	private static FullJointDistribution toothache() {
		return new FullJointDistribution(new double[] { 0.108, 0.012, 0.016, 0.064, 0.072, 0.008, 0.144, 0.576 },
				ExampleRV.TOOTHACHE_RV, ExampleRV.CAVITY_RV, ExampleRV.CATCH_RV);
	}

	// P[0,0] = 0.25, P[0,1] = 0.5, P[1,1] = P[2,1] = 0.125
	private static FullJointDistribution xy() {
		return new FullJointDistribution(new double[] { 0.25, 0.5, 0, 0.125, 0, 0.125 }, X, Y);
	}

	@Test
	public void testEnumerateJointSumsTheConsistentEntries() {
		FullJointDistribution P = xy();
		assertEquals(0.75, P.enumerateJoint(a(X, 0)), DELTA);
		assertEquals(0.75, P.enumerateJoint(a(Y, 1)), DELTA);
		assertEquals(0.5, P.getValue(0, 1), DELTA);

		RandVar W = new RandVar("W", new FiniteIntegerDomain(0, 1));
		RandVar X2 = new RandVar("X2", new FiniteIntegerDomain(0, 1));
		RandVar Y2 = new RandVar("Y2", new FiniteIntegerDomain(0, 1));
		RandVar Z = new RandVar("Z", new FiniteIntegerDomain(0, 1));
		double[] q = new double[16];
		q[0 * 8 + 1 * 4 + 1 * 2 + 0] = 0.12;
		q[1 * 8 + 0 * 4 + 1 * 2 + 1] = 0.4;
		q[0 * 8 + 0 * 4 + 1 * 2 + 1] = 0.5;
		q[0 * 8 + 0 * 4 + 1 * 2 + 0] = 0.05;
		q[0 * 8 + 0 * 4 + 0 * 2 + 0] = 0.675;
		q[1 * 8 + 1 * 4 + 1 * 2 + 0] = 0.3;
		FullJointDistribution Q = new FullJointDistribution(q, W, X2, Y2, Z);
		assertEquals(0, Q.enumerateJoint(a(X2, 0), a(Y2, 0), a(Z, 1)), DELTA);
		assertEquals(0.675, Q.enumerateJoint(a(X2, 0), a(Y2, 0), a(Z, 0)), DELTA);
		assertEquals(0.9, Q.enumerateJoint(a(X2, 0), a(Y2, 1), a(Z, 1)), DELTA);
		assertEquals(0.4, Q.enumerateJoint(a(W, 1), a(X2, 0), a(Z, 1)), DELTA);
		assertEquals(0.675, Q.enumerateJoint(a(W, 0), a(X2, 0), a(Y2, 0)), DELTA);
		assertEquals(0.3, Q.enumerateJoint(a(W, 1), a(X2, 1), a(Y2, 1)), DELTA);
	}

	@Test
	public void testEnumerateJointAsk() {
		double[] p = xy().enumerateJointAsk(X, a(Y, 1)).getValues();
		assertEquals(0.667, p[0], 1e-3);
		assertEquals(0.167, p[1], 1e-3);
		assertEquals(0.167, p[2], 1e-3);
	}

	@Test
	public void testQueryVariableInTheEvidence() {
		// P(X | X = 1, Y = 1) puts all the probability on the observed value
		assertArrayEquals(new double[] { 0, 1, 0 }, xy().enumerateJointAsk(X, a(X, 1), a(Y, 1)).getValues(), DELTA);
		// and P(X | X = 1, Y = 0) has evidence of probability 0: all zeros
		assertArrayEquals(new double[] { 0, 0, 0 }, xy().enumerateJointAsk(X, a(X, 1), a(Y, 0)).getValues(), DELTA);
	}

	@Test
	public void testInferenceOnTheToothacheDistribution() {
		FullJointDistribution P = toothache();
		// P(toothache) = 0.2 and P(cavity | toothache) = 0.6 (Section 12.3)
		assertEquals(0.2, P.enumerateJoint(a(ExampleRV.TOOTHACHE_RV, true)), DELTA);
		assertEquals(0.6, P.probabilityOf(new AssignmentProposition[] { a(ExampleRV.CAVITY_RV, true) },
				new AssignmentProposition[] { a(ExampleRV.TOOTHACHE_RV, true) }), DELTA);
		double[] cavity = P.enumerateJointAsk(ExampleRV.CAVITY_RV, a(ExampleRV.TOOTHACHE_RV, true)).getValues();
		assertEquals(0.6, cavity[0], DELTA);
		assertEquals(0.4, cavity[1], DELTA);
		// Toothache and Catch are independent given Cavity, but not absolutely
		assertFalse(P.isIndependent(ExampleRV.TOOTHACHE_RV, ExampleRV.CATCH_RV));
		assertFalse(P.isIndependent(ExampleRV.TOOTHACHE_RV, ExampleRV.CAVITY_RV));
	}

	@Test
	public void testIsIndependent() {
		FullJointDistribution uniform = new FullJointDistribution(new double[] { 0.25, 0.25, 0.25, 0.25 },
				ExampleRV.CAVITY_RV, ExampleRV.CATCH_RV);
		double[] p = uniform.enumerateJointAsk(ExampleRV.CAVITY_RV, a(ExampleRV.CATCH_RV, true)).getValues();
		assertEquals(0.5, p[0], DELTA);
		assertEquals(0.5, p[1], DELTA);
		assertTrue(uniform.isIndependent(ExampleRV.CAVITY_RV, ExampleRV.CATCH_RV));

		FullJointDistribution skewed = new FullJointDistribution(new double[] { 0.25, 0.5, 0.125, 0.125 },
				ExampleRV.CAVITY_RV, ExampleRV.CATCH_RV);
		assertFalse(skewed.isIndependent(ExampleRV.CAVITY_RV, ExampleRV.CATCH_RV));
	}

	@Test
	public void testIsIndependentWithATolerance() {
		// Weather is independent of Cavity [Section 12.4]: each entry of the
		// joint is a product such as 0.2 * 0.6, which the conditional
		// distributions match only up to rounding
		double[] cavity = { 0.2, 0.8 }, weather = { 0.6, 0.1, 0.29, 0.01 };
		double[] joint = new double[8];
		for (int c = 0; c < 2; c++) {
			for (int w = 0; w < 4; w++) {
				joint[4 * c + w] = cavity[c] * weather[w];
			}
		}
		assertTrue(new FullJointDistribution(joint.clone(), ExampleRV.CAVITY_RV, ExampleRV.WEATHER_RV)
				.isIndependent(ExampleRV.CAVITY_RV, ExampleRV.WEATHER_RV));
		joint[0] += 0.01;
		joint[1] -= 0.01;
		assertFalse(new FullJointDistribution(joint, ExampleRV.CAVITY_RV, ExampleRV.WEATHER_RV)
				.isIndependent(ExampleRV.CAVITY_RV, ExampleRV.WEATHER_RV));
	}

	@Test
	public void testEqualityOfDistributions() {
		assertEquals(toothache(), toothache());
		assertEquals(toothache().hashCode(), toothache().hashCode());
		assertNotEquals(xy(), toothache());
	}

	// edge cases

	@Test
	public void testNoEvidenceSumsToOne() {
		assertEquals(1.0, toothache().enumerateJoint(), DELTA);
		assertEquals(1.0, xy().enumerateJoint(), DELTA);
	}

	@Test
	public void testImpossibleEvidence() {
		// X = 1 and Y = 0 has probability zero
		assertEquals(0.0, xy().probabilityOf(new AssignmentProposition[] { a(X, 0) },
				new AssignmentProposition[] { a(X, 1), a(Y, 0) }), DELTA);
	}

	@Test
	public void testSingleVariable() {
		FullJointDistribution p = new FullJointDistribution(new double[] { 0.25, 0.75 }, Y);
		assertEquals(0.75, p.enumerateJointAsk(Y).getValues()[1], DELTA);
		assertTrue(p.isIndependent(Y));
	}
}

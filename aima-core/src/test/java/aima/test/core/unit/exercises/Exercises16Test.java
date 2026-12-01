package aima.test.core.unit.exercises;

import aima.core.probability.DecisionNetwork;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.EliminationAsk;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Tests for the exercises of chapter 16 (Making Simple Decisions).
 */
public class Exercises16Test {

	private static final double DELTA = 1e-9;

	private static RandVar bool(String name) {
		return new RandVar(name, new BooleanDomain());
	}

	private static AssignmentProposition is(RandomVariable rv, Object value) {
		return new AssignmentProposition(rv, value);
	}

	private static double askTrue(BayesianNetwork bn, RandomVariable x, AssignmentProposition... e) {
		return new EnumerationAsk().ask(new RandomVariable[] { x }, e, bn).getValues()[0];
	}

	private static void candy() {
		RandVar flavor = bool("Strawberry"), round = bool("Round"), red = bool("Red");
		double ps = 0.75, roundS = 0.7, roundA = 0.1, redS = 0.7, redA = 0.1;
		FiniteNode f = new FullCPTNode(flavor, new double[] { ps, 1 - ps });
		new FullCPTNode(round, new double[] { roundS, 1 - roundS, roundA, 1 - roundA }, f);
		new FullCPTNode(red, new double[] { redS, 1 - redS, redA, 1 - redA }, f);
		BayesianNetwork bn = new BayesNet(f);
		Assert.assertEquals(ps * redS + (1 - ps) * redA, askTrue(bn, red), DELTA);
		double yes = ps * roundS * redS, no = (1 - ps) * roundA * redA;
		Assert.assertEquals(yes / (yes + no), askTrue(bn, flavor, is(round, true), is(red, true)), DELTA);
		// the shape tells nothing about the wrapper once the flavor is known
		Assert.assertEquals(askTrue(bn, red, is(flavor, true)),
				askTrue(bn, red, is(flavor, true), is(round, false)), DELTA);
	}

	// 16-Making-Simple-Decisions/ex_6
	@Test
	public void testCh16Ex06() {
		candy();
	}

	// 16-Making-Simple-Decisions/ex_7
	@Test
	public void testCh16Ex07() {
		candy();
	}

	private static final RandVar B = bool("Buy"), M = bool("Mastered"), P = bool("Pass");

	/** The textbook decision of exercise 21: buying is a node of the network. */
	private static DecisionNetwork textbook() {
		FiniteNode b = new FullCPTNode(B, new double[] { 0.5, 0.5 });
		FiniteNode m = new FullCPTNode(M, new double[] { 0.9, 0.1, 0.7, 0.3 }, b);
		new FullCPTNode(P, new double[] { 0.9, 0.1, 0.5, 0.5, 0.8, 0.2, 0.3, 0.7 }, b, m);
		return new DecisionNetwork(new BayesNet(b), B, Collections.singletonList(P),
				w -> ((Boolean) w.get(B) ? -100 : 0) + ((Boolean) w.get(P) ? 2000 : 0), new EnumerationAsk());
	}

	// 16-Making-Simple-Decisions/ex_20
	@Test
	public void testCh16Ex20() {
		DecisionNetwork dn = textbook();
		List<AssignmentProposition> none = new ArrayList<>();
		Object best = dn.getBestAction(none);
		for (Object a : dn.getActions())
			Assert.assertTrue(dn.getExpectedUtility(best, none) >= dn.getExpectedUtility(a, none));
		// VPI of the chance variables that can be observed before deciding
		DecisionNetwork car = car();
		for (RandomVariable v : Arrays.asList(TEST, GOOD))
			for (List<AssignmentProposition> e : Arrays.asList(none, Collections.singletonList(is(TEST, false))))
				Assert.assertTrue(car.getValueOfPerfectInformation(v, e) >= -DELTA);
		Assert.assertTrue(car.getValueOfPerfectInformation(GOOD, none) >= car.getValueOfPerfectInformation(TEST, none));
	}

	// 16-Making-Simple-Decisions/ex_21
	@Test
	public void testCh16Ex21() {
		DecisionNetwork dn = textbook();
		List<AssignmentProposition> none = new ArrayList<>();
		double buy = -100 + 2000 * (0.9 * 0.9 + 0.1 * 0.5);
		double notBuy = 2000 * (0.7 * 0.8 + 0.3 * 0.3);
		Assert.assertEquals(buy, dn.getExpectedUtility(true, none), 1e-6);
		Assert.assertEquals(notBuy, dn.getExpectedUtility(false, none), 1e-6);
		Assert.assertEquals(buy > notBuy, dn.getBestAction(none));
	}

	private static final RandVar GOOD = bool("Good"), TEST = bool("PassTest"), BUY = bool("BuyC1");

	private static DecisionNetwork car() {
		FiniteNode q = new FullCPTNode(GOOD, new double[] { 0.7, 0.3 });
		new FullCPTNode(TEST, new double[] { 0.8, 0.2, 0.35, 0.65 }, q);
		return new DecisionNetwork(new BayesNet(q), BUY, Collections.singletonList(GOOD),
				w -> (Boolean) w.get(BUY) ? ((Boolean) w.get(GOOD) ? 500 : -200) : 0, new EliminationAsk());
	}

	// 16-Making-Simple-Decisions/ex_23
	@Test
	public void testCh16Ex23() {
		DecisionNetwork dn = car();
		BayesianNetwork bn = dn.getNetwork();
		double pass = 0.7 * 0.8 + 0.3 * 0.35;
		double goodIfPass = 0.7 * 0.8 / pass, goodIfFail = 0.7 * 0.2 / (1 - pass);
		Assert.assertEquals(goodIfPass, askTrue(bn, GOOD, is(TEST, true)), DELTA);
		Assert.assertEquals(goodIfFail, askTrue(bn, GOOD, is(TEST, false)), DELTA);
		List<AssignmentProposition> none = new ArrayList<>();
		double meu = Math.max(0, 0.7 * 500 + 0.3 * -200);
		Assert.assertEquals(meu, dn.getMaximumExpectedUtility(none), DELTA);
		double withTest = pass * Math.max(0, goodIfPass * 500 - (1 - goodIfPass) * 200)
				+ (1 - pass) * Math.max(0, goodIfFail * 500 - (1 - goodIfFail) * 200);
		Assert.assertEquals(withTest - meu, dn.getValueOfPerfectInformation(TEST, none), 1e-6);
	}
}

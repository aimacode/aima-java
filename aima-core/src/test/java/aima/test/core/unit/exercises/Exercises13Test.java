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
import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.DataSetSpecification;
import aima.core.learning.learners.NaiveBayesLearner;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import aima.core.environment.wumpusworld.OneCNFWumpusAgent;
import aima.core.environment.wumpusworld.ProbabilisticWumpusAgent;
import aima.core.environment.wumpusworld.Room;
import aima.core.environment.wumpusworld.WumpusCave;
import aima.core.environment.wumpusworld.WumpusEnvironment;
import java.util.Random;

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

	// ---- parity with the other ports ----

	/** The joint over A, B, C (true first) with the weights of the rows, normalized. */
	private static FullJointDistribution joint3(java.util.function.ToDoubleFunction<boolean[]> weight, RandVar... v) {
		double[] values = new double[8];
		double total = 0;
		for (int i = 0; i < 8; i++) {
			values[i] = weight.applyAsDouble(new boolean[] { (i & 4) == 0, (i & 2) == 0, (i & 1) == 0 });
			total += values[i];
		}
		for (int i = 0; i < 8; i++)
			values[i] /= total;
		return new FullJointDistribution(values, v);
	}

	private static double cond(FullJointDistribution p, RandomVariable x, AssignmentProposition... e) {
		return p.probabilityOf(new AssignmentProposition[] { is(x, true) }, e);
	}

	// 13-Quantifying-Uncertainity/ex_3
	@Test
	public void testCh13Ex03() {
		RandVar a = bool("A"), b = bool("B"), c = bool("C");
		java.util.Random r = new java.util.Random(133);
		for (int t = 0; t < 20; t++) {
			double[] w = new double[8];
			for (int i = 0; i < 8; i++)
				w[i] = r.nextDouble() + 0.01;
			FullJointDistribution p = joint3(row -> w[(row[0] ? 0 : 4) + (row[1] ? 0 : 2) + (row[2] ? 0 : 1)], a, b, c);
			// P(a | b, c) P(b | c) = P(b | a, c) P(a | c)
			double left = cond(p, a, is(b, true), is(c, true)) * cond(p, b, is(c, true));
			double right = cond(p, b, is(a, true), is(c, true)) * cond(p, a, is(c, true));
			Assert.assertEquals(left, right, 1e-12);
		}
		// A independent of B and C, but B = C: P(a | b, c) = P(a) does not give P(b | c) = P(b)
		FullJointDistribution p2 = joint3(row -> row[1] == row[2] ? 1 : 0, a, b, c);
		Assert.assertEquals(cond(p2, a), cond(p2, a, is(b, true), is(c, true)), 1e-12);
		Assert.assertNotEquals(cond(p2, b), cond(p2, b, is(c, true)), 1e-6);
		// A and B independent fair coins and C = A xor B: P(a | b) = P(a) does not give P(a | b, c) = P(a | c)
		FullJointDistribution p3 = joint3(row -> row[2] == (row[0] != row[1]) ? 1 : 0, a, b, c);
		Assert.assertEquals(cond(p3, a), cond(p3, a, is(b, true)), 1e-12);
		Assert.assertNotEquals(cond(p3, a, is(c, true)), cond(p3, a, is(b, true), is(c, true)), 1e-6);
	}

	// 13-Quantifying-Uncertainity/ex_28
	@Test
	public void testCh13Ex28() {
		String[] words = { "ball", "goal", "team", "vote", "law", "party" };
		DataSetSpecification spec = new DataSetSpecification();
		for (String w : words)
			spec.defineStringAttribute(w, new String[] { "0", "1" });
		spec.defineStringAttribute("topic", new String[] { "sport", "politics" });
		spec.setTarget("topic");
		DataSet ds = new DataSet(spec);
		String[] docs = { "1,1,0,0,0,0,sport", "1,0,1,0,0,0,sport", "0,1,1,0,0,1,sport", "1,1,1,0,0,0,sport",
				"0,0,0,1,1,0,politics", "0,0,0,1,0,1,politics", "1,0,0,0,1,1,politics", "0,0,0,1,1,1,politics" };
		for (String d : docs)
			ds.add(DataSetFactory.exampleFromString(d, spec, ","));
		NaiveBayesLearner nb = new NaiveBayesLearner();
		nb.train(ds);
		String[][] held = { { "1,1,0,0,0,0", "sport" }, { "0,0,1,0,0,0", "sport" }, { "0,0,0,1,1,0", "politics" },
				{ "0,0,0,0,0,1", "politics" } };
		for (String[] h : held)
			Assert.assertEquals(h[1], nb.predict(DataSetFactory.exampleFromString(h[0] + ",sport", spec, ",")));
	}

	// 13-Quantifying-Uncertainity/ex_29
	@Test
	public void testCh13Ex29() {
		List<String> squares = new ArrayList<>();
		for (int x = 1; x <= 4; x++)
			for (int y = 1; y <= 4; y++)
				if (!(x == 1 && y == 1) && !(x == 1 && y == 2) && !(x == 2 && y == 1))
					squares.add("P" + x + y);
		int n = squares.size();
		RandVar[] vars = new RandVar[n + 2];
		for (int i = 0; i < n; i++)
			vars[i] = bool(squares.get(i));
		vars[n] = bool("B12");
		vars[n + 1] = bool("B21");
		int i13 = squares.indexOf("P13"), i22 = squares.indexOf("P22"), i31 = squares.indexOf("P31");
		// exactly three pits, all such placements alike; the breezes follow from the pits (true is bit 0)
		double[] values = new double[1 << (n + 2)];
		int consistent = 0, with13 = 0, with22 = 0;
		for (int mask = 0; mask < 1 << n; mask++) {
			if (Integer.bitCount(mask) != 3)
				continue;
			boolean p13 = (mask >> i13 & 1) == 1, p22 = (mask >> i22 & 1) == 1, p31 = (mask >> i31 & 1) == 1;
			boolean b12 = p13 || p22, b21 = p22 || p31;
			int index = 0;
			for (int i = 0; i < n; i++)
				index = 2 * index + ((mask >> i & 1) == 1 ? 0 : 1);
			index = 4 * index + (b12 ? 0 : 2) + (b21 ? 0 : 1);
			values[index] = 1;
			if (b12 && b21) {
				consistent++;
				with13 += p13 ? 1 : 0;
				with22 += p22 ? 1 : 0;
			}
		}
		double total = Arrays.stream(values).sum();
		for (int i = 0; i < values.length; i++)
			values[i] /= total;
		FullJointDistribution joint = new FullJointDistribution(values, vars);
		AssignmentProposition[] breezes = { is(vars[n], true), is(vars[n + 1], true) };
		double pr13 = cond(joint, vars[i13], breezes), pr22 = cond(joint, vars[i22], breezes);
		Assert.assertEquals((double) with13 / consistent, pr13, 1e-12);
		Assert.assertEquals((double) with22 / consistent, pr22, 1e-12);
		Assert.assertEquals(pr13, cond(joint, vars[i31], breezes), 1e-12);
		// as in the community answer: 21/76 and 66/76
		Assert.assertEquals(21.0 / 76, pr13, 1e-12);
		Assert.assertEquals(66.0 / 76, pr22, 1e-12);
		// with a fixed number of pits they are not independent
		Assert.assertTrue(Math.abs(cond(joint, vars[i13], is(vars[i22], true)) - cond(joint, vars[i13])) > 1e-3);
		// and the answers differ from those of independent pits with prior 0.2: 0.31 and 0.86
		double[] independent = new double[2];
		double sum = 0;
		for (int m = 0; m < 8; m++) {
			boolean p13 = (m & 4) != 0, p22 = (m & 2) != 0, p31 = (m & 1) != 0;
			if (!((p13 || p22) && (p22 || p31)))
				continue;
			double w = (p13 ? 0.2 : 0.8) * (p22 ? 0.2 : 0.8) * (p31 ? 0.2 : 0.8);
			sum += w;
			independent[0] += p13 ? w : 0;
			independent[1] += p22 ? w : 0;
		}
		Assert.assertEquals(0.31, independent[0] / sum, 0.005);
		Assert.assertEquals(0.86, independent[1] / sum, 0.005);
		Assert.assertTrue(Math.abs(pr13 - independent[0] / sum) > 1e-3);
		Assert.assertTrue(Math.abs(pr22 - independent[1] / sum) > 1e-3);
	}

	private static List<Room> wumpusNeighbours(Room r) {
		return OneCNFWumpusAgent.neighbours(r, 4);
	}

	/**
	 * P(pit or wumpus) of each candidate room, from the full joint distribution of
	 * the pits of the frontier (Section 13.6) and by counting the wumpus rooms.
	 */
	private static java.util.Map<Room, Double> dangerByEnumeration(java.util.Map<Room, boolean[]> observations,
			List<Room> candidates) {
		java.util.Set<Room> frontierSet = new java.util.LinkedHashSet<>();
		for (Room s : observations.keySet())
			for (Room n : wumpusNeighbours(s))
				if (!observations.containsKey(n))
					frontierSet.add(n);
		List<Room> frontier = new ArrayList<>(frontierSet);
		double[] pitTrue = new double[frontier.size()];
		double total = 0;
		for (int m = 0; m < 1 << frontier.size(); m++) {
			java.util.Set<Room> holes = new java.util.HashSet<>();
			double p = 1;
			for (int i = 0; i < frontier.size(); i++) {
				boolean pit = (m >> i & 1) == 1;
				p *= pit ? 0.2 : 0.8;
				if (pit)
					holes.add(frontier.get(i));
			}
			boolean agrees = true;
			for (java.util.Map.Entry<Room, boolean[]> o : observations.entrySet())
				agrees &= o.getValue()[0] == wumpusNeighbours(o.getKey()).stream().anyMatch(holes::contains);
			if (!agrees)
				continue;
			total += p;
			for (int i = 0; i < frontier.size(); i++)
				if ((m >> i & 1) == 1)
					pitTrue[i] += p;
		}
		List<Room> wumpus = new ArrayList<>();
		for (Room w : OneCNFWumpusAgent.rooms(4)) {
			boolean ok = !w.equals(new Room(1, 1)) && !observations.containsKey(w);
			for (java.util.Map.Entry<Room, boolean[]> o : observations.entrySet())
				ok &= o.getValue()[1] == wumpusNeighbours(o.getKey()).contains(w);
			if (ok)
				wumpus.add(w);
		}
		java.util.Map<Room, Double> result = new java.util.HashMap<>();
		for (Room r : candidates) {
			int i = frontier.indexOf(r);
			double pit = i >= 0 ? pitTrue[i] / total : 0.2;
			result.put(r, 1 - (1 - pit) * (1 - (wumpus.contains(r) ? 1.0 / wumpus.size() : 0)));
		}
		return result;
	}

	// 13-Quantifying-Uncertainity/ex_31
	@Test
	public void testCh13Ex31() {
		int risks = 0;
		for (int seed = 0; seed < 30; seed++) {
			WumpusEnvironment env = new WumpusEnvironment(WumpusCave.createRandom(4, 4, 0.2, new Random(seed)));
			ProbabilisticWumpusAgent agent = new ProbabilisticWumpusAgent(4, 0.2);
			env.addAgent(agent);
			for (int step = 0; step < 200 && !env.isDone(); step++) {
				int taken = agent.getRisks().size();
				env.step();
				if (agent.getRisks().size() > taken) {
					// no unvisited room was provably safe
					risks++;
					for (Room r : OneCNFWumpusAgent.rooms(4))
						Assert.assertFalse(!agent.getVisited().contains(r) && agent.isSafe(r));
					Room target = agent.getRisks().get(taken);
					java.util.Map<Room, Double> danger = dangerByEnumeration(agent.getObservations(),
							agent.getRiskCandidates().get(taken));
					Assert.assertEquals(java.util.Collections.min(danger.values()), danger.get(target), 1e-9);
				}
			}
		}
		Assert.assertTrue(risks > 10);
	}
}

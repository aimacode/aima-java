package aima.test.core.unit.gametheory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import aima.core.gametheory.CooperativeGame;
import aima.core.gametheory.ExtensiveFormGame;
import aima.core.gametheory.Mechanisms;
import aima.core.gametheory.NormalFormGame;
import aima.core.gametheory.SocialChoice;
import aima.core.util.datastructure.Pair;

/**
 * @author Donato Meoli
 */
public class GameTheoryTest {

	private static final double DELTA = 1e-9;

	// the prisoner's dilemma, payoffs as minus the years in prison; 0 =
	// testify, 1 = refuse, indexed [Ali (row)][Bo (column)]
	private static final double[][] ALI = { { -5, 0 }, { -10, -1 } };
	private static final double[][] BO = { { -5, -10 }, { 0, -1 } };
	private static final double[][] PENNIES1 = { { 1, -1 }, { -1, 1 } };
	private static final double[][] PENNIES2 = { { -1, 1 }, { 1, -1 } };

	@Test
	public void testDominance() {
		Assert.assertTrue(NormalFormGame.dominates(ALI, 0, 1));
		Assert.assertFalse(NormalFormGame.dominates(ALI, 1, 0));
		Assert.assertEquals(Integer.valueOf(0), NormalFormGame.dominantStrategy(ALI));
		// Bo's strategies are the columns of its matrix
		double[][] boT = { { -5, 0 }, { -10, -1 } };
		Assert.assertEquals(Integer.valueOf(0), NormalFormGame.dominantStrategy(boT));
		Assert.assertNull(NormalFormGame.dominantStrategy(PENNIES1));
		double[][] weak = { { 1, 1 }, { 1, 0 } };
		Assert.assertTrue(NormalFormGame.dominates(weak, 0, 1, false));
		Assert.assertFalse(NormalFormGame.dominates(weak, 0, 1, true));
	}

	@Test
	public void testIteratedDominance() {
		Pair<List<Integer>, List<Integer>> survivors = NormalFormGame.iteratedDominance(ALI, BO);
		Assert.assertEquals(Arrays.asList(0), survivors.getFirst());
		Assert.assertEquals(Arrays.asList(0), survivors.getSecond());
		survivors = NormalFormGame.iteratedDominance(PENNIES1, PENNIES2);
		Assert.assertEquals(Arrays.asList(0, 1), survivors.getFirst());
		Assert.assertEquals(Arrays.asList(0, 1), survivors.getSecond());
	}

	@Test
	public void testPureNashEquilibria() {
		Assert.assertEquals(Arrays.asList(new Pair<>(0, 0)), NormalFormGame.pureNashEquilibria(ALI, BO));
		Assert.assertTrue(NormalFormGame.pureNashEquilibria(PENNIES1, PENNIES2).isEmpty());
		double[][] coordination = { { 2, 0 }, { 0, 1 } };
		List<Pair<Integer, Integer>> two = Arrays.asList(new Pair<>(0, 0), new Pair<>(1, 1));
		Assert.assertEquals(two, NormalFormGame.pureNashEquilibria(coordination, coordination));
		// the battle of the sexes and the stag hunt
		Assert.assertEquals(two, NormalFormGame.pureNashEquilibria(coordination, new double[][] { { 1, 0 }, { 0, 2 } }));
		Assert.assertEquals(two, NormalFormGame.pureNashEquilibria(new double[][] { { 3, 0 }, { 2, 2 } },
				new double[][] { { 3, 2 }, { 0, 2 } }));
	}

	@Test
	public void testSolveZeroSumGame() {
		// two-finger Morra: value -1/12, both play [7/12, 5/12]
		NormalFormGame.ZeroSumSolution morra = NormalFormGame.solveZeroSumGame(new double[][] { { 2, -3 }, { -3, 4 } });
		Assert.assertEquals(-1.0 / 12, morra.getValue(), DELTA);
		Assert.assertArrayEquals(new double[] { 7.0 / 12, 5.0 / 12 }, morra.getRowStrategy(), DELTA);
		Assert.assertArrayEquals(new double[] { 7.0 / 12, 5.0 / 12 }, morra.getColStrategy(), DELTA);

		NormalFormGame.ZeroSumSolution pennies = NormalFormGame.solveZeroSumGame(PENNIES1);
		Assert.assertEquals(0, pennies.getValue(), DELTA);
		Assert.assertArrayEquals(new double[] { 0.5, 0.5 }, pennies.getRowStrategy(), DELTA);
		Assert.assertArrayEquals(new double[] { 0.5, 0.5 }, pennies.getColStrategy(), DELTA);

		// rock, paper, scissors, fire, water: r = p = s = 1/9, f = w = 1/3
		NormalFormGame.ZeroSumSolution rpsfw = NormalFormGame.solveZeroSumGame(new double[][] {
				{ 0, -1, 1, -1, 1 }, { 1, 0, -1, -1, 1 }, { -1, 1, 0, -1, 1 }, { 1, 1, 1, 0, -1 },
				{ -1, -1, -1, 1, 0 } });
		Assert.assertEquals(0, rpsfw.getValue(), DELTA);
		double[] expected = { 1.0 / 9, 1.0 / 9, 1.0 / 9, 1.0 / 3, 1.0 / 3 };
		Assert.assertArrayEquals(expected, rpsfw.getRowStrategy(), DELTA);
		Assert.assertArrayEquals(expected, rpsfw.getColStrategy(), DELTA);

		// a saddle point: row 0 against column 1
		NormalFormGame.ZeroSumSolution saddle = NormalFormGame.solveZeroSumGame(new double[][] { { 4, 3 }, { 2, 1 } });
		Assert.assertEquals(3, saddle.getValue(), DELTA);
		Assert.assertArrayEquals(new double[] { 1, 0 }, saddle.getRowStrategy(), DELTA);
		Assert.assertArrayEquals(new double[] { 0, 1 }, saddle.getColStrategy(), DELTA);
	}

	// the glove market: players 1 and 2 hold a left glove, player 3 a right
	// one, and a coalition is worth the pairs it can make
	private static double gloves(Set<Integer> coalition) {
		int lefts = (coalition.contains(1) ? 1 : 0) + (coalition.contains(2) ? 1 : 0);
		int rights = coalition.contains(3) ? 1 : 0;
		return Math.min(lefts, rights);
	}

	@Test
	public void testShapleyValue() {
		CooperativeGame<Integer> game = new CooperativeGame<>(Arrays.asList(1, 2, 3), GameTheoryTest::gloves);
		Map<Integer, Double> phi = game.shapleyValue();
		Assert.assertEquals(1.0 / 6, phi.get(1), DELTA);
		Assert.assertEquals(1.0 / 6, phi.get(2), DELTA);
		Assert.assertEquals(2.0 / 3, phi.get(3), DELTA);
		double sum = 0;
		for (double x : phi.values()) {
			sum += x;
		}
		Assert.assertEquals(game.value(Arrays.asList(1, 2, 3)), sum, DELTA);
	}

	@Test
	public void testCore() {
		CooperativeGame<Integer> game = new CooperativeGame<>(Arrays.asList(1, 2, 3), GameTheoryTest::gloves);
		Assert.assertTrue(game.isInCore(payoff(0, 0, 1)));
		// the coalition {2, 3} can make a pair on its own
		Assert.assertFalse(game.isInCore(payoff(0.5, 0, 0.5)));
		Assert.assertFalse(game.isInCore(payoff(0, 0, 0.5)));
	}

	private static Map<Integer, Double> payoff(double x1, double x2, double x3) {
		Map<Integer, Double> payoff = new HashMap<>();
		payoff.put(1, x1);
		payoff.put(2, x2);
		payoff.put(3, x3);
		return payoff;
	}

	private static List<List<String>> ballots(Object... groups) {
		List<List<String>> ballots = new ArrayList<>();
		for (int g = 0; g < groups.length; g += 2) {
			for (int i = 0; i < (Integer) groups[g]; i++) {
				ballots.add(Arrays.asList(((String) groups[g + 1]).split(" ")));
			}
		}
		return ballots;
	}

	@Test
	public void testVoting() {
		// plurality, Borda and Condorcet disagree on this election
		List<List<String>> election = ballots(4, "a b c", 3, "b c a", 2, "c b a");
		Assert.assertEquals("a", SocialChoice.pluralityWinner(election));
		Assert.assertEquals("b", SocialChoice.bordaWinner(election));
		Assert.assertEquals(Optional.of("b"), SocialChoice.condorcetWinner(election));
		// Condorcet's paradox: the majority preference is cyclic
		List<List<String>> paradox = ballots(1, "a b c", 1, "c a b", 1, "b c a");
		Assert.assertFalse(SocialChoice.condorcetWinner(paradox).isPresent());
	}

	@Test
	public void testVickreyAuction() {
		Pair<String, Double> result = Mechanisms.vickreyAuction(
				Arrays.asList(new Pair<>("a", 10.0), new Pair<>("b", 8.0), new Pair<>("c", 5.0)));
		Assert.assertEquals("a", result.getFirst());
		Assert.assertEquals(8, result.getSecond(), DELTA);
		// a single bidder pays the reserve price, 0 by default
		Assert.assertEquals(0, Mechanisms.vickreyAuction(Arrays.asList(new Pair<>("a", 7.0))).getSecond(), DELTA);
	}

	@Test
	public void testVickreyAuctionWithReservePrice() {
		Assert.assertEquals(5, Mechanisms.vickreyAuction(Arrays.asList(new Pair<>("a", 10.0)), 5).getSecond(), DELTA);
		// a bid below the reserve price is not taken
		Assert.assertNull(Mechanisms.vickreyAuction(Arrays.asList(new Pair<>("a", 4.0)), 5));
		// the second highest bid is below the reserve price, which the winner pays
		Pair<String, Double> result = Mechanisms
				.vickreyAuction(Arrays.asList(new Pair<>("a", 10.0), new Pair<>("b", 3.0)), 5);
		Assert.assertEquals("a", result.getFirst());
		Assert.assertEquals(5, result.getSecond(), DELTA);
		Assert.assertEquals(8, Mechanisms
				.vickreyAuction(Arrays.asList(new Pair<>("a", 10.0), new Pair<>("b", 8.0)), 5).getSecond(), DELTA);
	}

	@Test
	public void testContractNet() {
		Map<String, Double> costs = new HashMap<>();
		costs.put("painter/paint", 10.0);
		costs.put("cheap_painter/paint", 7.0);
		costs.put("electrician/wire", 5.0);
		Map<String, Pair<String, Double>> allocation = Mechanisms.contractNet(Arrays.asList("paint", "wire"),
				Arrays.asList("painter", "cheap_painter", "electrician"),
				(agent, task) -> costs.get(agent + "/" + task));
		Assert.assertEquals(new Pair<>("cheap_painter", 7.0), allocation.get("paint"));
		Assert.assertEquals(new Pair<>("electrician", 5.0), allocation.get("wire"));
		Map<String, Pair<String, Double>> nobody = Mechanisms.contractNet(Arrays.asList("fly"),
				Arrays.asList("painter"), (agent, task) -> null);
		Assert.assertTrue(nobody.containsKey("fly"));
		Assert.assertNull(nobody.get("fly"));
		// with values instead of costs, the highest bid wins
		Map<String, Pair<String, Double>> values = Mechanisms.contractNet(Arrays.asList("paint"),
				Arrays.asList("painter", "cheap_painter"), (agent, task) -> costs.get(agent + "/" + task), false);
		Assert.assertEquals(new Pair<>("painter", 10.0), values.get("paint"));
	}

	@Test
	public void testAlternatingOffersBargaining() {
		double[] equal = Mechanisms.alternatingOffersBargaining(0.5, 0.5);
		Assert.assertEquals(1 / 1.5, equal[0], DELTA);
		Assert.assertEquals(0.5 / 1.5, equal[1], DELTA);
		double[] ultimatum = Mechanisms.alternatingOffersBargaining(0, 0);
		Assert.assertEquals(1, ultimatum[0], DELTA);
		Assert.assertEquals(0, ultimatum[1], DELTA);
		double[] patient = Mechanisms.alternatingOffersBargaining(0.9, 0.5);
		Assert.assertTrue(patient[0] > patient[1]);
		Assert.assertEquals(1, patient[0] + patient[1], DELTA);
	}

	// edge cases

	@Test
	public void testOneByOneGame() {
		double[][] p = { { 3 } };
		Assert.assertEquals(Integer.valueOf(0), NormalFormGame.dominantStrategy(p, false));
		Assert.assertEquals(Arrays.asList(new Pair<>(0, 0)), NormalFormGame.pureNashEquilibria(p, p));
		Assert.assertEquals(3, NormalFormGame.solveZeroSumGame(p).getValue(), DELTA);
	}

	@Test
	public void testZeroSumGameWithASaddlePoint() {
		// row 1 guarantees 2, and column 0 keeps the row player to 2
		double[][] p = { { 1, 5 }, { 2, 3 } };
		NormalFormGame.ZeroSumSolution s = NormalFormGame.solveZeroSumGame(p);
		Assert.assertEquals(2, s.getValue(), DELTA);
		Assert.assertEquals(1.0, s.getRowStrategy()[1], DELTA);
	}

	@Test
	public void testTiesAreNotStrictDominance() {
		double[][] p = { { 1, 1 }, { 1, 1 } };
		Assert.assertNull(NormalFormGame.dominantStrategy(p));
		Assert.assertEquals(4, NormalFormGame.pureNashEquilibria(p, p).size());
	}

	@Test
	public void testSinglePlayerCooperativeGame() {
		CooperativeGame<Integer> game = new CooperativeGame<>(Arrays.asList(3), GameTheoryTest::gloves);
		Assert.assertEquals(0.0, game.shapleyValue().get(3), DELTA);
	}

	@Test
	public void testSingleBallot() {
		List<List<String>> one = ballots(1, "c a b");
		Assert.assertEquals("c", SocialChoice.pluralityWinner(one));
		Assert.assertEquals("c", SocialChoice.bordaWinner(one));
		Assert.assertEquals(Optional.of("c"), SocialChoice.condorcetWinner(one));
	}

	@Test
	public void testIteratedDominanceOnOneStrategyAndOnTies() {
		double[][] one = { { 3 } };
		Pair<List<Integer>, List<Integer>> survivors = NormalFormGame.iteratedDominance(one, one);
		Assert.assertEquals(Arrays.asList(0), survivors.getFirst());
		Assert.assertEquals(Arrays.asList(0), survivors.getSecond());
		// equal payoffs: no strategy is strictly dominated, so none is removed
		double[][] ties = { { 1, 1 }, { 1, 1 } };
		survivors = NormalFormGame.iteratedDominance(ties, ties);
		Assert.assertEquals(Arrays.asList(0, 1), survivors.getFirst());
		Assert.assertEquals(Arrays.asList(0, 1), survivors.getSecond());
	}

	@Test
	public void testZeroSumGameWithEqualPayoffs() {
		// every strategy guarantees 2, so the value is 2 whatever the mix
		NormalFormGame.ZeroSumSolution s = NormalFormGame.solveZeroSumGame(new double[][] { { 2, 2 }, { 2, 2 } });
		Assert.assertEquals(2, s.getValue(), DELTA);
		Assert.assertEquals(1, s.getRowStrategy()[0] + s.getRowStrategy()[1], DELTA);
	}

	@Test
	public void testCoreOfASinglePlayerAndAnEmptyCore() {
		// a single player must get exactly the value of the grand coalition
		CooperativeGame<Integer> single = new CooperativeGame<>(Arrays.asList(1), c -> c.isEmpty() ? 0.0 : 4.0);
		Map<Integer, Double> all = new HashMap<>();
		all.put(1, 4.0);
		Assert.assertTrue(single.isInCore(all));
		all.put(1, 3.0);
		Assert.assertFalse(single.isInCore(all));
		// the majority game: any two players earn 1, so every split of 1 among
		// three leaves some pair with less than 1, and the core is empty
		CooperativeGame<Integer> majority = new CooperativeGame<>(Arrays.asList(1, 2, 3),
				c -> c.size() >= 2 ? 1.0 : 0.0);
		Assert.assertFalse(majority.isInCore(payoff(1.0 / 3, 1.0 / 3, 1.0 / 3)));
		Assert.assertFalse(majority.isInCore(payoff(0.5, 0.5, 0)));
		Assert.assertFalse(majority.isInCore(payoff(1, 0, 0)));
	}

	@Test
	public void testVotingWithNoBallotsAndWithTies() {
		List<List<String>> none = new ArrayList<>();
		Assert.assertNull(SocialChoice.pluralityWinner(none));
		Assert.assertNull(SocialChoice.bordaWinner(none));
		Assert.assertFalse(SocialChoice.condorcetWinner(none).isPresent());
		// a tie goes to the candidate met first in the ballots
		List<List<String>> tie = ballots(1, "b a", 1, "a b");
		Assert.assertEquals("b", SocialChoice.pluralityWinner(tie));
		Assert.assertEquals("b", SocialChoice.bordaWinner(tie));
		// and a tied pairwise vote is not a majority
		Assert.assertFalse(SocialChoice.condorcetWinner(tie).isPresent());
	}

	@Test
	public void testVickreyAuctionWithNoBidsAndWithTies() {
		Assert.assertNull(Mechanisms.vickreyAuction(new ArrayList<Pair<String, Double>>()));
		// the first of the highest bidders wins, and pays the other's equal bid
		Pair<String, Double> result = Mechanisms
				.vickreyAuction(Arrays.asList(new Pair<>("a", 5.0), new Pair<>("b", 9.0), new Pair<>("c", 9.0)));
		Assert.assertEquals("b", result.getFirst());
		Assert.assertEquals(9, result.getSecond(), DELTA);
	}

	@Test
	public void testContractNetWithNoAgentsAndWithTies() {
		Map<String, Pair<String, Double>> nobody = Mechanisms.contractNet(Arrays.asList("paint"),
				new ArrayList<String>(), (agent, task) -> 1.0);
		Assert.assertNull(nobody.get("paint"));
		Assert.assertTrue(Mechanisms.contractNet(new ArrayList<String>(), Arrays.asList("painter"),
				(agent, task) -> 1.0).isEmpty());
		// equal bids: the first agent keeps the task
		Map<String, Pair<String, Double>> tie = Mechanisms.contractNet(Arrays.asList("paint"),
				Arrays.asList("x", "y"), (agent, task) -> 3.0);
		Assert.assertEquals(new Pair<>("x", 3.0), tie.get("paint"));
	}

	@Test
	public void testMixedNashEquilibria() {
		// the prisoner's dilemma: only (testify, testify)
		List<Pair<double[], double[]>> equilibria = NormalFormGame.mixedNashEquilibria(ALI, BO);
		Assert.assertEquals(1, equilibria.size());
		Assert.assertArrayEquals(new double[] { 1, 0 }, equilibria.get(0).getFirst(), DELTA);
		Assert.assertArrayEquals(new double[] { 1, 0 }, equilibria.get(0).getSecond(), DELTA);
		// two-finger Morra as a general-sum game, with the payoff of O the
		// negation of that of E: the unique equilibrium is the maximin one,
		// [7/12, 5/12] for both
		equilibria = NormalFormGame.mixedNashEquilibria(new double[][] { { 2, -3 }, { -3, 4 } },
				new double[][] { { -2, 3 }, { 3, -4 } });
		Assert.assertEquals(1, equilibria.size());
		Assert.assertArrayEquals(new double[] { 7.0 / 12, 5.0 / 12 }, equilibria.get(0).getFirst(), DELTA);
		Assert.assertArrayEquals(new double[] { 7.0 / 12, 5.0 / 12 }, equilibria.get(0).getSecond(), DELTA);
		// the coordination game: the two pure equilibria and a mixed one, in
		// which each player is indifferent, 2 y_0 = y_1 and 2 x_0 = x_1
		double[][] coordination = { { 2, 0 }, { 0, 1 } };
		equilibria = NormalFormGame.mixedNashEquilibria(coordination, coordination);
		Assert.assertEquals(3, equilibria.size());
		Assert.assertArrayEquals(new double[] { 1, 0 }, equilibria.get(0).getFirst(), DELTA);
		Assert.assertArrayEquals(new double[] { 1, 0 }, equilibria.get(0).getSecond(), DELTA);
		Assert.assertArrayEquals(new double[] { 0, 1 }, equilibria.get(1).getFirst(), DELTA);
		Assert.assertArrayEquals(new double[] { 0, 1 }, equilibria.get(1).getSecond(), DELTA);
		Assert.assertArrayEquals(new double[] { 1.0 / 3, 2.0 / 3 }, equilibria.get(2).getFirst(), DELTA);
		Assert.assertArrayEquals(new double[] { 1.0 / 3, 2.0 / 3 }, equilibria.get(2).getSecond(), DELTA);
		// every equilibrium found is one: no pure deviation pays
		for (Pair<double[], double[]> e : equilibria) {
			double[] x = e.getFirst(), y = e.getSecond();
			double value = 0;
			for (int i = 0; i < 2; i++) {
				for (int j = 0; j < 2; j++) {
					value += x[i] * coordination[i][j] * y[j];
				}
			}
			for (int i = 0; i < 2; i++) {
				Assert.assertTrue(coordination[i][0] * y[0] + coordination[i][1] * y[1] <= value + DELTA);
				Assert.assertTrue(x[0] * coordination[0][i] + x[1] * coordination[1][i] <= value + DELTA);
			}
		}
	}

	// the three-player majority game: any two players can split 1 between
	// them
	private static double majority(Set<Integer> coalition) {
		return coalition.size() >= 2 ? 1 : 0;
	}

	@Test
	public void testCorePoint() {
		// in the glove market the core is the single point that gives
		// everything to 3
		CooperativeGame<Integer> gloves = new CooperativeGame<>(Arrays.asList(1, 2, 3), GameTheoryTest::gloves);
		Map<Integer, Double> x = gloves.corePoint();
		Assert.assertEquals(0, x.get(1), DELTA);
		Assert.assertEquals(0, x.get(2), DELTA);
		Assert.assertEquals(1, x.get(3), DELTA);
		Assert.assertTrue(gloves.isInCore(x));
		Assert.assertFalse(gloves.isCoreEmpty());
		// in the majority game some pair always gets less than 1, so the core
		// is empty
		CooperativeGame<Integer> majority = new CooperativeGame<>(Arrays.asList(1, 2, 3), GameTheoryTest::majority);
		Assert.assertNull(majority.corePoint());
		Assert.assertTrue(majority.isCoreEmpty());
		// a superadditive game with a large core: the point found is in it
		CooperativeGame<Character> squares = new CooperativeGame<>(Arrays.asList('a', 'b', 'c'),
				c -> (double) c.size() * c.size());
		Assert.assertTrue(squares.isInCore(squares.corePoint()));
	}

	private static <A> Map<A, ExtensiveFormGame<A>> moves(Object... actionsAndSubtrees) {
		Map<A, ExtensiveFormGame<A>> moves = new LinkedHashMap<>();
		for (int i = 0; i < actionsAndSubtrees.length; i += 2) {
			@SuppressWarnings("unchecked")
			A action = (A) actionsAndSubtrees[i];
			@SuppressWarnings("unchecked")
			ExtensiveFormGame<A> subtree = (ExtensiveFormGame<A>) actionsAndSubtrees[i + 1];
			moves.put(action, subtree);
		}
		return moves;
	}

	// a MIN node of Figure 5.2, with the utilities of MAX
	private static ExtensiveFormGame<String> min(String a1, double u1, String a2, double u2, String a3, double u3) {
		return ExtensiveFormGame.decision(1, GameTheoryTest.<String>moves(a1, ExtensiveFormGame.leaf(u1, -u1), a2,
				ExtensiveFormGame.leaf(u2, -u2), a3, ExtensiveFormGame.leaf(u3, -u3)));
	}

	@Test
	public void testBackwardInduction() {
		// [Figure 5.2] on a zero-sum game backward induction is minimax: MAX
		// plays a1 for the value 3, and MIN answers b1, c1 and d3
		ExtensiveFormGame<String> fig52 = ExtensiveFormGame.decision(0,
				GameTheoryTest.<String>moves("a1", min("b1", 3, "b2", 12, "b3", 8), "a2",
						min("c1", 2, "c2", 4, "c3", 6), "a3", min("d1", 14, "d2", 5, "d3", 2)));
		ExtensiveFormGame.Solution<String> solution = fig52.backwardInduction();
		Assert.assertArrayEquals(new double[] { 3, -3 }, solution.getPayoffs(), 0);
		Map<List<String>, String> expected = new HashMap<>();
		expected.put(Arrays.<String>asList(), "a1");
		expected.put(Arrays.asList("a1"), "b1");
		expected.put(Arrays.asList("a2"), "c1");
		expected.put(Arrays.asList("a3"), "d3");
		Assert.assertEquals(expected, solution.getStrategy());
		Assert.assertEquals(Arrays.asList("a1", "b1"), solution.getEquilibriumPath());
		// the prisoner's dilemma played in turn, Ali first: refusing never
		// pays
		ExtensiveFormGame<String> turns = ExtensiveFormGame.decision(0, GameTheoryTest.<String>moves("testify",
				ExtensiveFormGame.decision(1, GameTheoryTest.<String>moves("testify", ExtensiveFormGame.leaf(-5, -5),
						"refuse", ExtensiveFormGame.leaf(0, -10))),
				"refuse", ExtensiveFormGame.decision(1, GameTheoryTest.<String>moves("testify",
						ExtensiveFormGame.leaf(-10, 0), "refuse", ExtensiveFormGame.leaf(-1, -1)))));
		solution = turns.backwardInduction();
		Assert.assertArrayEquals(new double[] { -5, -5 }, solution.getPayoffs(), 0);
		expected.clear();
		expected.put(Arrays.<String>asList(), "testify");
		expected.put(Arrays.asList("testify"), "testify");
		expected.put(Arrays.asList("refuse"), "testify");
		Assert.assertEquals(expected, solution.getStrategy());
		// a leaf is its own solution
		solution = ExtensiveFormGame.<String>leaf(1, 2).backwardInduction();
		Assert.assertArrayEquals(new double[] { 1, 2 }, solution.getPayoffs(), 0);
		Assert.assertTrue(solution.getStrategy().isEmpty());
	}
}

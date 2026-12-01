package aima.test.core.unit.search.adversarial;

import aima.core.search.adversarial.ExpectiminimaxSearch;
import aima.core.search.adversarial.GamePlay;
import aima.core.search.adversarial.StochasticGame;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * @author Donato Meoli
 */
public class ExpectiminimaxSearchTest {

	/**
	 * The game trees of Figure 5.12 of the book (3rd and 4th Edition): MAX moves
	 * a1 or a2, a chance node follows with outcomes of probability 0.9 and 0.1,
	 * and then MIN chooses between two leaves. The leaves are given in the order
	 * a1/0.9, a1/0.1, a2/0.9, a2/0.1, two for each MIN node.
	 */
	static class Figure512Game implements StochasticGame<String, String, String, Integer> {
		static final String MAX = "MAX";
		static final String MIN = "MIN";
		static final String CHANCE = "CHANCE";

		private final double[] leaves;

		Figure512Game(double... leaves) {
			this.leaves = leaves;
		}

		@Override
		public String getInitialState() {
			return "A";
		}

		@Override
		public String[] getPlayers() {
			return new String[] { MAX, MIN };
		}

		@Override
		public String getPlayer(String state) {
			if (state.equals("A"))
				return MAX;
			return state.length() == 3 ? MIN : CHANCE;
		}

		@Override
		public List<String> getActions(String state) {
			if (state.equals("A"))
				return Arrays.asList("a1", "a2");
			return state.length() == 3 ? Arrays.asList("l", "r") : Collections.emptyList();
		}

		@Override
		public String getResult(String state, String action) {
			// A -> X1, X2 (chance nodes); Mij -> Mijl, Mijr (leaves)
			return state.equals("A") ? "X" + action.charAt(1) : state + action;
		}

		@Override
		public boolean isTerminal(String state) {
			return state.length() == 4;
		}

		@Override
		public double getUtility(String state, String player) {
			int i = state.charAt(1) - '1';
			int j = state.charAt(2) - '1';
			int k = state.charAt(3) == 'l' ? 0 : 1;
			double value = leaves[i * 4 + j * 2 + k];
			return player.equals(MAX) ? value : -value;
		}

		@Override
		public boolean isChanceNode(String state) {
			return state.equals("X1") || state.equals("X2");
		}

		@Override
		public List<Integer> getChances(String state) {
			return Arrays.asList(1, 2);
		}

		@Override
		public String getOutcome(String state, Integer chance) {
			return "M" + state.charAt(1) + chance;
		}

		@Override
		public double getProbability(String state, Integer chance) {
			return chance == 1 ? 0.9 : 0.1;
		}
	}

	@Test
	public void testFigure5_12Left() {
		Figure512Game left = new Figure512Game(2, 2, 3, 3, 1, 1, 4, 4);
		ExpectiminimaxSearch<String, String, String, Integer> search = new ExpectiminimaxSearch<>(left);
		Assert.assertEquals("a1", search.makeDecision("A"));
		Assert.assertEquals(2.1, search.expectiminimax("X1", Figure512Game.MAX), 1e-9);
		Assert.assertEquals(1.3, search.expectiminimax("X2", Figure512Game.MAX), 1e-9);
	}

	@Test
	public void testNotPreservedByAnOrderPreservingTransformation() {
		// the leaves of Figure 5.12 (right) are in the same order, but the best move changes
		Figure512Game right = new Figure512Game(20, 20, 30, 30, 1, 1, 400, 400);
		ExpectiminimaxSearch<String, String, String, Integer> search = new ExpectiminimaxSearch<>(right);
		Assert.assertEquals("a2", search.makeDecision("A"));
		Assert.assertEquals(21.0, search.expectiminimax("X1", Figure512Game.MAX), 1e-9);
		Assert.assertEquals(40.9, search.expectiminimax("X2", Figure512Game.MAX), 1e-9);
	}

	@Test
	public void testMinimizesInTheNodesOfMin() {
		Figure512Game game = new Figure512Game(2, 5, 3, 7, 1, 9, 4, 8);
		ExpectiminimaxSearch<String, String, String, Integer> search = new ExpectiminimaxSearch<>(game);
		Assert.assertEquals("a1", search.makeDecision("A"));
		Assert.assertEquals(2.1, search.expectiminimax("X1", Figure512Game.MAX), 1e-9);
		// MIN itself takes the leaf worth least to MAX
		Assert.assertEquals("l", search.makeDecision("M21"));
		try {
			search.makeDecision("X1");
			Assert.fail("a decision in a chance node must be refused");
		} catch (IllegalArgumentException e) {
			// expected
		}
	}

	@Test
	public void testPlayingAStochasticGame() {
		Figure512Game game = new Figure512Game(2, 5, 3, 7, 1, 9, 4, 8);
		Random random = new Random(7);
		for (int i = 0; i < 20; i++) {
			double utility = GamePlay.playStochasticGame(game, random, new ExpectiminimaxSearch<>(game),
					new ExpectiminimaxSearch<>(game));
			// MAX plays a1, and MIN then takes the least leaf of M11 or M12
			Assert.assertTrue(utility == 2.0 || utility == 3.0);
		}
	}

	// edge cases

	@Test
	public void testLeafValueIsItsUtility() {
		Figure512Game game = new Figure512Game(2, 5, 3, 7, 1, 9, 4, 8);
		ExpectiminimaxSearch<String, String, String, Integer> search = new ExpectiminimaxSearch<>(game);
		Assert.assertEquals(9.0, search.expectiminimax("M21r", Figure512Game.MAX), 0.0);
		Assert.assertEquals(-9.0, search.expectiminimax("M21r", Figure512Game.MIN), 0.0);
	}

	@Test
	public void testTiesKeepTheFirstMove() {
		// both chance nodes are worth the same
		Figure512Game game = new Figure512Game(1, 1, 1, 1, 1, 1, 1, 1);
		Assert.assertEquals("a1", new ExpectiminimaxSearch<>(game).makeDecision("A"));
	}
	@Test
	public void testChanceOutcomesOfProbabilityZeroAndOne() {
		// the first outcome is certain: the second, however large its
		// leaves, counts for nothing, and the game is plain minimax
		Figure512Game certain = new Figure512Game(2, 5, 1000, 1000, 1, 9, 1000, 1000) {
			@Override
			public double getProbability(String state, Integer chance) {
				return chance == 1 ? 1.0 : 0.0;
			}
		};
		ExpectiminimaxSearch<String, String, String, Integer> search = new ExpectiminimaxSearch<>(certain);
		Assert.assertEquals(2.0, search.expectiminimax("X1", Figure512Game.MAX), 0.0);
		Assert.assertEquals(1.0, search.expectiminimax("X2", Figure512Game.MAX), 0.0);
		Assert.assertEquals("a1", search.makeDecision("A"));
	}
}

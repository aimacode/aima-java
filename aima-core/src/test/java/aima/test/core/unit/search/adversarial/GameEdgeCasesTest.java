package aima.test.core.unit.search.adversarial;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.Assert;
import org.junit.Test;

import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.search.adversarial.AdversarialSearch;
import aima.core.search.adversarial.AlphaBetaSearch;
import aima.core.search.adversarial.ExpectiminimaxSearch;
import aima.core.search.adversarial.Game;
import aima.core.search.adversarial.GamePlay;
import aima.core.search.adversarial.IterativeDeepeningAlphaBetaSearch;
import aima.core.search.adversarial.MinimaxSearch;
import aima.core.search.adversarial.MonteCarloTreeSearch;
import aima.core.search.adversarial.RandomPlayer;
import aima.core.util.datastructure.XYLocation;

/**
 * The edge cases of the adversarial searches and of game play: ties, a
 * terminal state, a single legal move and no time for the search.
 *
 * @author Donato Meoli
 */
public class GameEdgeCasesTest {

	/**
	 * MAX moves to one of the given leaves, each of utility 1 for MAX: every
	 * move is as good as the others.
	 */
	private static class TiedGame implements Game<String, String, String> {
		private final List<String> moves;

		TiedGame(String... moves) {
			this.moves = Arrays.asList(moves);
		}

		@Override
		public String getInitialState() {
			return "";
		}

		@Override
		public String[] getPlayers() {
			return new String[] { "MAX", "MIN" };
		}

		@Override
		public String getPlayer(String state) {
			return state.isEmpty() ? "MAX" : "MIN";
		}

		@Override
		public List<String> getActions(String state) {
			return state.isEmpty() ? moves : Collections.emptyList();
		}

		@Override
		public String getResult(String state, String action) {
			return action;
		}

		@Override
		public boolean isTerminal(String state) {
			return !state.isEmpty();
		}

		@Override
		public double getUtility(String state, String player) {
			return player.equals("MAX") ? 1 : -1;
		}
	}

	private static TicTacToeState board(String rows, String toMove) {
		String[] cells = new String[9];
		for (int i = 0; i < 9; i++)
			cells[i] = String.valueOf(rows.charAt(i));
		return new TicTacToeState(cells, toMove);
	}

	/** Tic-tac-toe from the given position. */
	private static TicTacToeGame from(TicTacToeState start) {
		return new TicTacToeGame() {
			@Override
			public TicTacToeState getInitialState() {
				return start;
			}
		};
	}

	// X O X / X O O / O X -: X has the single move (2, 2), and the game is
	// then a draw
	private static final String ONE_MOVE_LEFT = "XOXXOOOX-";
	// X X X / O O - / - - -: X has won
	private static final String WON = "XXXOO----";

	@Test
	public void testMinimaxAndAlphaBetaBreakTiesTowardTheFirstMove() {
		for (String[] moves : new String[][] { { "a", "b", "c" }, { "c", "b", "a" } }) {
			TiedGame game = new TiedGame(moves);
			Assert.assertEquals(moves[0], MinimaxSearch.createFor(game).makeDecision(""));
			Assert.assertEquals(moves[0], AlphaBetaSearch.createFor(game).makeDecision(""));
		}
	}

	@Test
	public void testSearchesRejectATerminalState() {
		TicTacToeGame ttt = new TicTacToeGame();
		TicTacToeState won = board(WON, TicTacToeState.O);
		Assert.assertTrue(ttt.isTerminal(won));
		List<AdversarialSearch<TicTacToeState, XYLocation>> searches = Arrays.asList(
				new MonteCarloTreeSearch<>(ttt, 10), new RandomPlayer<>(ttt, new Random(0)),
				IterativeDeepeningAlphaBetaSearch.createFor(ttt, 0.0, 1.0, 1));
		for (AdversarialSearch<TicTacToeState, XYLocation> search : searches) {
			try {
				search.makeDecision(won);
				Assert.fail(search + " chose a move in a terminal state");
			} catch (IllegalArgumentException expected) {
			}
		}
	}

	@Test
	public void testSearchesWithoutTime() {
		// no playouts, or no time for a single level: a legal move is still
		// returned
		TicTacToeGame ttt = new TicTacToeGame();
		TicTacToeState start = ttt.getInitialState();
		Assert.assertTrue(ttt.getActions(start).contains(new MonteCarloTreeSearch<>(ttt, 0).makeDecision(start)));
		Assert.assertTrue(ttt.getActions(start)
				.contains(IterativeDeepeningAlphaBetaSearch.createFor(ttt, 0.0, 1.0, 0).makeDecision(start)));
		// with a single move left, that move
		TicTacToeState one = board(ONE_MOVE_LEFT, TicTacToeState.X);
		Assert.assertEquals(new XYLocation(2, 2), new MonteCarloTreeSearch<>(ttt, 0).makeDecision(one));
		Assert.assertEquals(new XYLocation(2, 2),
				IterativeDeepeningAlphaBetaSearch.createFor(ttt, 0.0, 1.0, 0).makeDecision(one));
	}

	@Test
	public void testMonteCarloTreeSearchCanBeReused() {
		// each decision has its own playouts: the second one is not left
		// without any
		TicTacToeGame ttt = new TicTacToeGame();
		MonteCarloTreeSearch<TicTacToeState, XYLocation, String> mcts = new MonteCarloTreeSearch<>(ttt, 200);
		// X X - / O O - / - - -: X wins at (2, 0)
		TicTacToeState state = board("XX-OO----", TicTacToeState.X);
		Assert.assertEquals(new XYLocation(2, 0), mcts.makeDecision(state));
		Assert.assertEquals(new XYLocation(2, 0), mcts.makeDecision(state));
	}

	@Test
	public void testRandomPlayerWithASingleMove() {
		TicTacToeGame ttt = new TicTacToeGame();
		RandomPlayer<TicTacToeState, XYLocation, String> random = new RandomPlayer<>(ttt, new Random(3));
		for (int i = 0; i < 10; i++)
			Assert.assertEquals(new XYLocation(2, 2), random.makeDecision(board(ONE_MOVE_LEFT, TicTacToeState.X)));
	}

	@Test
	public void testPlayGameFromATerminalStateAndWithASingleMove() {
		// a game over at the start is played with no move, and its utility is
		// that of the start
		TicTacToeGame won = from(board(WON, TicTacToeState.O));
		Assert.assertEquals(0.0, GamePlay.playGame(won, new RandomPlayer<>(won), new RandomPlayer<>(won)), 0.0);
		// a single move left: X plays it, and the game is a draw
		TicTacToeGame one = from(board(ONE_MOVE_LEFT, TicTacToeState.X));
		Assert.assertEquals(0.5, GamePlay.playGame(one, new RandomPlayer<>(one), new RandomPlayer<>(one)), 0.0);
	}

	@Test
	public void testExpectiminimaxWithASingleChanceOutcome() {
		// a chance node with a single outcome of probability 1 is worth the
		// MIN node it leads to: min(2, 5) = 2 and min(1, 9) = 1
		ExpectiminimaxSearchTest.Figure512Game single = new ExpectiminimaxSearchTest.Figure512Game(2, 5, 0, 0, 1,
				9, 0, 0) {
			@Override
			public List<Integer> getChances(String state) {
				return Collections.singletonList(1);
			}

			@Override
			public double getProbability(String state, Integer chance) {
				return 1.0;
			}
		};
		ExpectiminimaxSearch<String, String, String, Integer> search = new ExpectiminimaxSearch<>(single);
		Assert.assertEquals(2.0, search.expectiminimax("X1", ExpectiminimaxSearchTest.Figure512Game.MAX), 0.0);
		Assert.assertEquals(1.0, search.expectiminimax("X2", ExpectiminimaxSearchTest.Figure512Game.MAX), 0.0);
		Assert.assertEquals("a1", search.makeDecision("A"));
	}
}

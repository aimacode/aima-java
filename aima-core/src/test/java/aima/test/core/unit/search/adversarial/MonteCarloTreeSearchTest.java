package aima.test.core.unit.search.adversarial;

import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.search.adversarial.AlphaBetaSearch;
import aima.core.search.adversarial.Game;
import aima.core.search.adversarial.GamePlay;
import aima.core.search.adversarial.MonteCarloTreeSearch;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import aima.core.util.datastructure.XYLocation;

import java.util.Random;

/**
 * @author Suyash Jain
 * @author Donato Meoli
 */
public class MonteCarloTreeSearchTest {
	Game game;
	MonteCarloTreeSearch monteCarloTreeSearch;
	
	@Before
	public void setup() {
		this.game = new TicTacToeGame();
		this.monteCarloTreeSearch = new MonteCarloTreeSearch(game, 1000, new Random(0));
	}
	
	@Test
	public void testTicTacToeBoard() {
		String[] board = new String[]{TicTacToeState.X, TicTacToeState.O, TicTacToeState.O, TicTacToeState.O, TicTacToeState.X, TicTacToeState.X, TicTacToeState.X, TicTacToeState.O, TicTacToeState.X};
		TicTacToeState state = new TicTacToeState(board, TicTacToeState.O);
		Assert.assertTrue(game.isTerminal(state));
		Assert.assertEquals(1, game.getUtility(state, TicTacToeState.X), 0);
		
		board = new String[]{TicTacToeState.X, TicTacToeState.O, TicTacToeState.O, TicTacToeState.O, TicTacToeState.X, TicTacToeState.X, TicTacToeState.X, TicTacToeState.X, TicTacToeState.O};
		state = new TicTacToeState(board, TicTacToeState.O);
		Assert.assertTrue(game.isTerminal(state));
		Assert.assertEquals(0.5, game.getUtility(state, TicTacToeState.X), 0);
		
		board = new String[]{TicTacToeState.X, TicTacToeState.O, TicTacToeState.EMPTY, TicTacToeState.X, TicTacToeState.EMPTY, TicTacToeState.O, TicTacToeState.X, TicTacToeState.EMPTY, TicTacToeState.EMPTY};
		state = new TicTacToeState(board, TicTacToeState.O);
		Assert.assertTrue(game.isTerminal(state));
		Assert.assertEquals(1, game.getUtility(state, TicTacToeState.X), 0);
	}
	
	@Test
	public void testSecondPlayerDoesNotLose() {
		// the wins of a node are those of the player who moved into it, so each
		// player selects its own best moves, and as the second player against
		// an optimal first one the search draws
		TicTacToeGame ttt = new TicTacToeGame();
		for (long seed = 0; seed < 10; seed++) {
			MonteCarloTreeSearch<TicTacToeState, XYLocation, String> mcts = new MonteCarloTreeSearch<>(ttt, 3000,
					new Random(seed));
			Assert.assertEquals(0.5, GamePlay.playGame(ttt, AlphaBetaSearch.createFor(ttt), mcts), 0.0);
		}
	}

	@Test
	public void testMonteCarloTreeDecision() {
		// X threatens the middle column, and blocking it is the only move that
		// does not lose (in O X O / - X X / - - - every move of O loses)
		String[] board = new String[]{TicTacToeState.O, TicTacToeState.X, TicTacToeState.EMPTY, TicTacToeState.EMPTY, TicTacToeState.X, TicTacToeState.EMPTY, TicTacToeState.EMPTY, TicTacToeState.EMPTY, TicTacToeState.EMPTY};
		TicTacToeState state = new TicTacToeState(board, TicTacToeState.O);
		String[] expectedBoard = new String[]{TicTacToeState.O, TicTacToeState.X, TicTacToeState.EMPTY, TicTacToeState.EMPTY, TicTacToeState.X, TicTacToeState.EMPTY, TicTacToeState.EMPTY, TicTacToeState.O, TicTacToeState.EMPTY};
		TicTacToeState expectedState = new TicTacToeState(expectedBoard, TicTacToeState.X);
		Assert.assertEquals(expectedState, game.getResult(state, monteCarloTreeSearch.makeDecision(state)));
	}

	// edge cases

	private static TicTacToeState board(String rows, String toMove) {
		String[] cells = new String[9];
		for (int i = 0; i < 9; i++)
			cells[i] = String.valueOf(rows.charAt(i));
		return new TicTacToeState(cells, toMove);
	}

	@Test
	public void testEdgeCaseSingleLegalMove() {
		TicTacToeGame ttt = new TicTacToeGame();
		// X O X / X O O / O X -
		TicTacToeState state = board("XOXXOOOX-", TicTacToeState.X);
		Assert.assertFalse(ttt.isTerminal(state));
		Assert.assertEquals(new XYLocation(2, 2), new MonteCarloTreeSearch<>(ttt, 50).makeDecision(state));
	}
}

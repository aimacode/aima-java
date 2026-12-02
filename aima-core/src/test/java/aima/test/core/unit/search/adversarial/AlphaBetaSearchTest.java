package aima.test.core.unit.search.adversarial;

import aima.core.environment.twoply.TwoPlyGame;
import aima.core.environment.twoply.TwoPlyGameState;
import aima.core.search.adversarial.AlphaBetaSearch;
import aima.core.search.adversarial.Game;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.util.datastructure.XYLocation;

/**
 * @author Donato Meoli
 * @author Suyash Jain
 */
public class AlphaBetaSearchTest {
	Game game;
	AlphaBetaSearch alphaBetaSearch;
	
	@Before
	public void setup() {
		this.game = new TwoPlyGame();
		this.alphaBetaSearch = new AlphaBetaSearch(game);
	}
	
	@Test
	public void testUtilities() {
		TwoPlyGameState state = new TwoPlyGameState("E");
		Assert.assertEquals(3, game.getUtility(state, game.getPlayer(state)), 0);
		state = new TwoPlyGameState("I");
		Assert.assertEquals(4, game.getUtility(state, game.getPlayer(state)), 0);
		state = new TwoPlyGameState("K");
		Assert.assertEquals(14, game.getUtility(state, game.getPlayer(state)), 0);
		
	}
	
	@Test
	public void testMinimaxDecision() {
		Assert.assertEquals("A", game.getInitialState().toString());
		Assert.assertEquals("MAX", game.getPlayer(game.getInitialState()));
		Assert.assertEquals("Action[name=moveTo, location=B]", alphaBetaSearch.makeDecision(game.getInitialState()).toString());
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
		Assert.assertEquals(new XYLocation(2, 2), AlphaBetaSearch.createFor(ttt).makeDecision(state));
	}

	@Test
	public void testEdgeCaseImmediateWin() {
		TicTacToeGame ttt = new TicTacToeGame();
		// X X - / O O - / - - -: X completes the first row
		TicTacToeState state = board("XX-OO----", TicTacToeState.X);
		Assert.assertEquals(new XYLocation(2, 0), AlphaBetaSearch.createFor(ttt).makeDecision(state));
	}

	@Test
	public void testEdgeCaseTerminalState() {
		TicTacToeGame ttt = new TicTacToeGame();
		TicTacToeState won = board("XXXOO----", TicTacToeState.O);
		Assert.assertTrue(ttt.isTerminal(won));
		Assert.assertEquals(1.0, AlphaBetaSearch.createFor(ttt).maxValue(won, TicTacToeState.X, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY), 0.0);
		Assert.assertEquals(0.0, ttt.getUtility(won, TicTacToeState.O), 0.0);
	}
}

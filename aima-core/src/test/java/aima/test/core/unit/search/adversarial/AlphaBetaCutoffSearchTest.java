package aima.test.core.unit.search.adversarial;

import aima.core.environment.map.MoveToAction;
import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.environment.twoply.TwoPlyGame;
import aima.core.environment.twoply.TwoPlyGameState;
import aima.core.search.adversarial.AlphaBetaCutoffSearch;
import aima.core.search.adversarial.AlphaBetaSearch;
import aima.core.search.adversarial.GamePlay;
import aima.core.search.adversarial.RandomPlayer;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.Random;

/**
 * Tests of the alpha-beta search cut off at a depth (H-MINIMAX), of the random
 * player and of game play.
 *
 * @author Donato Meoli
 */
public class AlphaBetaCutoffSearchTest {

	private static TwoPlyGameState at(String location) {
		return new TwoPlyGameState(location);
	}

	@Test
	public void testDeepEnoughIsAlphaBetaSearch() {
		TwoPlyGame game = new TwoPlyGame();
		AlphaBetaCutoffSearch<TwoPlyGameState, MoveToAction, String> search = new AlphaBetaCutoffSearch<>(game, 3,
				(s, p) -> 0);
		AlphaBetaSearch<TwoPlyGameState, MoveToAction, String> alphaBeta = new AlphaBetaSearch<>(game);
		Assert.assertEquals(alphaBeta.makeDecision(at("A")), search.makeDecision(at("A")));
		Assert.assertEquals("B", search.makeDecision(at("A")).getToLocation());
	}

	@Test
	public void testEvaluatesTheStatesAtTheCutoff() {
		TwoPlyGame game = new TwoPlyGame();
		// at depth 0 the children of A are evaluated, and D looks best
		AlphaBetaCutoffSearch<TwoPlyGameState, MoveToAction, String> search = new AlphaBetaCutoffSearch<>(game, 0,
				(s, p) -> s.getLocation().equals("D") ? 10 : 0);
		Assert.assertEquals("D", search.makeDecision(at("A")).getToLocation());
		Assert.assertEquals(3, search.getMetrics().getInt(AlphaBetaCutoffSearch.METRICS_NODES_EXPANDED));
		// a cutoff test of its own replaces the depth limit
		AlphaBetaCutoffSearch<TwoPlyGameState, MoveToAction, String> custom = new AlphaBetaCutoffSearch<>(game,
				(s, d) -> game.isTerminal(s) || s.getLocation().equals("B"), (s, p) -> 100);
		Assert.assertEquals("B", custom.makeDecision(at("A")).getToLocation());
	}

	@Test
	public void testTicTacToe() {
		TicTacToeGame game = new TicTacToeGame();
		// X to move takes the centre, which wins the diagonal and blocks the column of O
		TicTacToeState state = game.getInitialState();
		state = game.getResult(state, new XYLocation(0, 0)); // X
		state = game.getResult(state, new XYLocation(1, 0)); // O
		state = game.getResult(state, new XYLocation(2, 2)); // X
		state = game.getResult(state, new XYLocation(1, 2)); // O
		for (int depth : new int[] { 1, 9 }) {
			AlphaBetaCutoffSearch<TicTacToeState, XYLocation, String> search = new AlphaBetaCutoffSearch<>(game,
					depth, (s, p) -> 0.5);
			Assert.assertEquals(new XYLocation(1, 1), search.makeDecision(state));
		}
	}

	@Test
	public void testRandomPlayerChoosesALegalMove() {
		TicTacToeGame game = new TicTacToeGame();
		RandomPlayer<TicTacToeState, XYLocation, String> player = new RandomPlayer<>(game, new Random(3));
		TicTacToeState state = game.getResult(game.getInitialState(), new XYLocation(1, 1));
		for (int i = 0; i < 20; i++)
			Assert.assertTrue(game.getActions(state).contains(player.makeDecision(state)));
	}

	@Test
	public void testAlphaBetaNeverLosesAtTicTacToe() {
		TicTacToeGame game = new TicTacToeGame();
		AlphaBetaSearch<TicTacToeState, XYLocation, String> alphaBeta = new AlphaBetaSearch<>(game);
		Assert.assertEquals(0.5, GamePlay.playGame(game, alphaBeta, alphaBeta), 0);
		Random random = new Random(11);
		for (int i = 0; i < 5; i++) {
			RandomPlayer<TicTacToeState, XYLocation, String> randomPlayer = new RandomPlayer<>(game, random);
			Assert.assertTrue(GamePlay.playGame(game, alphaBeta, randomPlayer) >= 0.5);
			Assert.assertTrue(GamePlay.playGame(game, randomPlayer, alphaBeta) <= 0.5);
		}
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
		Assert.assertEquals(new XYLocation(2, 2), new AlphaBetaCutoffSearch<>(ttt, 2, (s, p) -> 0.5).makeDecision(state));
	}

	@Test
	public void testEdgeCaseImmediateWin() {
		TicTacToeGame ttt = new TicTacToeGame();
		// X X - / O O - / - - -: X completes the first row
		TicTacToeState state = board("XX-OO----", TicTacToeState.X);
		Assert.assertEquals(new XYLocation(2, 0), new AlphaBetaCutoffSearch<>(ttt, 2, (s, p) -> 0.5).makeDecision(state));
	}

	@Test
	public void testEdgeCaseTerminalState() {
		TicTacToeGame ttt = new TicTacToeGame();
		TicTacToeState won = board("XXXOO----", TicTacToeState.O);
		Assert.assertTrue(ttt.isTerminal(won));
		Assert.assertEquals(1.0, new AlphaBetaCutoffSearch<>(ttt, 2, (s, p) -> 0.5).maxValue(won, TicTacToeState.X, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, 0), 0.0);
		Assert.assertEquals(0.0, ttt.getUtility(won, TicTacToeState.O), 0.0);
	}
}

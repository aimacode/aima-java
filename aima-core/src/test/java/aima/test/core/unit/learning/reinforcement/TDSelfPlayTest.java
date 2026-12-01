package aima.test.core.unit.learning.reinforcement;

import aima.core.environment.tictactoe.TicTacToeFeatures;
import aima.core.environment.tictactoe.TicTacToeGame;
import aima.core.environment.tictactoe.TicTacToeState;
import aima.core.learning.reinforcement.TDSelfPlay;
import aima.core.util.datastructure.XYLocation;
import org.junit.Assert;
import org.junit.Test;

import java.util.Random;

/**
 * @author Donato Meoli
 */
public class TDSelfPlayTest {

	private static TicTacToeState play(TicTacToeGame game, int... squares) {
		TicTacToeState state = game.getInitialState();
		for (int i = 0; i < squares.length; i += 2)
			state = game.getResult(state, new XYLocation(squares[i], squares[i + 1]));
		return state;
	}

	@Test
	public void testFeatures() {
		TicTacToeGame game = new TicTacToeGame();
		// X in the centre and in a corner, O in the opposite corner: no pairs yet
		Assert.assertArrayEquals(new double[] { 5, 2, 1, 0, 0, 0, 0, 0, 1 },
				TicTacToeFeatures.features(play(game, 1, 1, 0, 0, 2, 2)), 0);
		// a pair of X, with O to move
		Assert.assertEquals(1, TicTacToeFeatures.features(play(game, 1, 1, 0, 0, 2, 1))[6], 0);
	}

	@Test
	public void testSelfPlay() {
		TicTacToeGame game = new TicTacToeGame();
		TDSelfPlay<TicTacToeState, XYLocation, String> td = new TDSelfPlay<>(game, TicTacToeFeatures::features);
		double[] weights = td.train(new double[9], 20, 0.01, 0.1, new Random(0));
		Assert.assertEquals(9, weights.length);
		TicTacToeState state = play(game, 1, 1, 0, 0, 2, 1);
		Assert.assertTrue(game.getActions(state).contains(td.chooseMove(weights, state, 0)));
		Assert.assertTrue(game.getActions(state).contains(td.chooseMove(weights, state, 2)));
		// a terminal state is worth its utility
		TicTacToeState won = play(game, 0, 0, 1, 0, 0, 1, 1, 1, 0, 2);
		Assert.assertEquals(1, td.evaluate(weights, won), 0);
	}
}

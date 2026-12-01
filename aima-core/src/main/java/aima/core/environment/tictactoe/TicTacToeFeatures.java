package aima.core.environment.tictactoe;

/**
 * Features of a tic-tac-toe state for a linear evaluation from the point of
 * view of X (exercise 21.9): the number of lines holding one X and no O, and
 * one O and no X; who holds the centre; the number of lines holding two X and
 * no O, and two O and no X, counted separately when X and when O is to move (a
 * pair of the player to move wins at once); and a constant 1, the bias.
 *
 * @author Donato Meoli
 */
public class TicTacToeFeatures {

	private static final int[][][] LINES = new int[8][3][];

	static {
		for (int i = 0; i < 3; i++)
			for (int j = 0; j < 3; j++) {
				LINES[i][j] = new int[] { j, i };
				LINES[3 + i][j] = new int[] { i, j };
			}
		for (int i = 0; i < 3; i++) {
			LINES[6][i] = new int[] { i, i };
			LINES[7][i] = new int[] { i, 2 - i };
		}
	}

	public static double[] features(TicTacToeState state) {
		double[] f = new double[9];
		int turn = TicTacToeState.X.equals(state.getPlayerToMove()) ? 0 : 2;
		for (int[][] line : LINES) {
			int x = 0, o = 0;
			for (int[] square : line) {
				String v = state.getValue(square[0], square[1]);
				x += TicTacToeState.X.equals(v) ? 1 : 0;
				o += TicTacToeState.O.equals(v) ? 1 : 0;
			}
			if (x == 1 && o == 0)
				f[0]++;
			else if (x == 0 && o == 1)
				f[1]++;
			else if (x == 2 && o == 0)
				f[4 + turn]++;
			else if (x == 0 && o == 2)
				f[5 + turn]++;
		}
		f[2] = TicTacToeState.X.equals(state.getValue(1, 1)) ? 1 : 0;
		f[3] = TicTacToeState.O.equals(state.getValue(1, 1)) ? 1 : 0;
		f[8] = 1;
		return f;
	}
}

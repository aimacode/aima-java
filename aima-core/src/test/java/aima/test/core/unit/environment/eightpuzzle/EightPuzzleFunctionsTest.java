package aima.test.core.unit.environment.eightpuzzle;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.agent.Action;
import aima.core.environment.eightpuzzle.EightPuzzleBoard;
import aima.core.environment.eightpuzzle.EightPuzzleFunctions;
import aima.core.search.framework.Node;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ruediger Lunde
 * @author Ravi Mohan
 */
public class EightPuzzleFunctionsTest {
	EightPuzzleBoard board;

	@Before
	public void setUp() {
		board = new EightPuzzleBoard(new int[] { 1, 2, 5, 3, 4, 0, 6, 7, 8 });
	}

	@Test
	public void testGenerateCorrect3Successors() {
		List<Action> actions = new ArrayList<>(EightPuzzleFunctions.getActions(board));
		Assert.assertEquals(3, actions.size());

		// test first successor
		EightPuzzleBoard expectedFirst = new EightPuzzleBoard(new int[] { 1, 2,
				0, 3, 4, 5, 6, 7, 8 });
		EightPuzzleBoard actualFirst = (EightPuzzleBoard) EightPuzzleFunctions.getResult(board, actions.get(0));
		Assert.assertEquals(expectedFirst, actualFirst);
		Assert.assertEquals(EightPuzzleBoard.UP, actions.get(0));

		// test second successor
		EightPuzzleBoard expectedSecond = new EightPuzzleBoard(new int[] { 1,
				2, 5, 3, 4, 8, 6, 7, 0 });
		EightPuzzleBoard actualSecond = (EightPuzzleBoard) EightPuzzleFunctions.getResult(board, actions.get(1));
		Assert.assertEquals(expectedSecond, actualSecond);
		Assert.assertEquals(EightPuzzleBoard.DOWN, actions.get(1));

		// test third successor
		EightPuzzleBoard expectedThird = new EightPuzzleBoard(new int[] { 1, 2,
				5, 3, 0, 4, 6, 7, 8 });
		EightPuzzleBoard actualThird = (EightPuzzleBoard) EightPuzzleFunctions.getResult(board, actions.get(2));
		Assert.assertEquals(expectedThird, actualThird);
		Assert.assertEquals(EightPuzzleBoard.LEFT, actions.get(2));
	}

	@Test
	public void testGenerateCorrectWhenGapMovedRightward() {
		board.moveGapLeft();// gives { 1, 2, 5, 3, 0, 4, 6, 7, 8 }
		Assert.assertEquals(new EightPuzzleBoard(new int[] { 1, 2, 5, 3, 0, 4,
				6, 7, 8 }), board);

		List<Action> actions = new ArrayList<>(EightPuzzleFunctions.getActions(board));
		Assert.assertEquals(4, actions.size());

		EightPuzzleBoard expectedFourth = new EightPuzzleBoard(new int[] { 1,
				2, 5, 3, 4, 0, 6, 7, 8 });
		EightPuzzleBoard actualFourth = (EightPuzzleBoard) EightPuzzleFunctions.getResult(board, actions.get(3));
		Assert.assertEquals(expectedFourth, actualFourth);
		Assert.assertEquals(EightPuzzleBoard.RIGHT, actions.get(3));
	}

	@Test
	public void testSolvability() {
		Assert.assertTrue(EightPuzzleFunctions.isSolvable(EightPuzzleFunctions.GOAL_STATE));
		Assert.assertTrue(EightPuzzleFunctions.isSolvable(board));
		// a state from which every search exhausts the 9!/2
		// reachable states: it has an odd number of inversions
		Assert.assertFalse(EightPuzzleFunctions.isSolvable(
				new EightPuzzleBoard(new int[] { 1, 8, 7, 4, 3, 2, 6, 5, 0 })));
		// swapping two tiles always changes the parity
		Assert.assertFalse(EightPuzzleFunctions.isSolvable(
				new EightPuzzleBoard(new int[] { 0, 2, 1, 3, 4, 5, 6, 7, 8 })));
	}

	// edge cases

	@Test
	public void testGoalState() {
		EightPuzzleBoard goal = EightPuzzleFunctions.GOAL_STATE;
		Assert.assertEquals(0.0, EightPuzzleFunctions.getManhattanDistance(new Node<>(goal)), 0.0);
		Assert.assertEquals(0, EightPuzzleFunctions.getNumberOfMisplacedTiles(new Node<>(goal)));
		Assert.assertTrue(EightPuzzleFunctions.isSolvable(goal));
		// the gap in a corner can move in two directions only
		Assert.assertEquals(2, EightPuzzleFunctions.getActions(goal).size());
	}

	@Test
	public void testUnsolvableBoard() {
		// two tiles swapped: odd number of inversions
		Assert.assertFalse(EightPuzzleFunctions.isSolvable(new EightPuzzleBoard(new int[] { 0, 2, 1, 3, 4, 5, 6, 7, 8 })));
	}
}

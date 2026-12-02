package aima.test.core.unit.probability.mdp;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.probability.example.MDPFactory;
import aima.core.probability.mdp.MarkovDecisionProcess;

/**
 * 
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 *
 */
public class MarkovDecisionProcessTest {
	public static final double DELTA_THRESHOLD = 1e-3;

	private CellWorld<Double> cw = null;
	private MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = null;

	@Before
	public void setUp() {
		cw = CellWorldFactory.createCellWorldForFig17_1();
		mdp = MDPFactory.createMDPForFigure17_3(cw);
	}

	@Test
	public void testActions() {
		// Ensure all actions can be performed in each cell
		// except for the terminal states.
		for (Cell<Double> s : cw.getCells()) {
			if (4 == s.getX() && (3 == s.getY() || 2 == s.getY())) {
				Assert.assertEquals(0, mdp.actions(s).size());
			} else {
				Assert.assertEquals(4, mdp.actions(s).size());
			}
		}
	}

	@Test
	public void testMDPTransitionModel() {
		Assert.assertEquals(0.8, mdp.transitionProbability(cw.getCellAt(1, 2),
				cw.getCellAt(1, 1), CellWorldAction.Up), DELTA_THRESHOLD);
		Assert.assertEquals(0.1, mdp.transitionProbability(cw.getCellAt(1, 1),
				cw.getCellAt(1, 1), CellWorldAction.Up), DELTA_THRESHOLD);
		Assert.assertEquals(0.1, mdp.transitionProbability(cw.getCellAt(2, 1),
				cw.getCellAt(1, 1), CellWorldAction.Up), DELTA_THRESHOLD);
		Assert.assertEquals(0.0, mdp.transitionProbability(cw.getCellAt(1, 3),
				cw.getCellAt(1, 1), CellWorldAction.Up), DELTA_THRESHOLD);

		Assert.assertEquals(0.9, mdp.transitionProbability(cw.getCellAt(1, 1),
				cw.getCellAt(1, 1), CellWorldAction.Down), DELTA_THRESHOLD);
		Assert.assertEquals(0.1, mdp.transitionProbability(cw.getCellAt(2, 1),
				cw.getCellAt(1, 1), CellWorldAction.Down), DELTA_THRESHOLD);
		Assert.assertEquals(0.0, mdp.transitionProbability(cw.getCellAt(3, 1),
				cw.getCellAt(1, 1), CellWorldAction.Down), DELTA_THRESHOLD);
		Assert.assertEquals(0.0, mdp.transitionProbability(cw.getCellAt(1, 2),
				cw.getCellAt(1, 1), CellWorldAction.Down), DELTA_THRESHOLD);

		Assert.assertEquals(0.9, mdp.transitionProbability(cw.getCellAt(1, 1),
				cw.getCellAt(1, 1), CellWorldAction.Left), DELTA_THRESHOLD);
		Assert.assertEquals(0.0, mdp.transitionProbability(cw.getCellAt(2, 1),
				cw.getCellAt(1, 1), CellWorldAction.Left), DELTA_THRESHOLD);
		Assert.assertEquals(0.0, mdp.transitionProbability(cw.getCellAt(3, 1),
				cw.getCellAt(1, 1), CellWorldAction.Left), DELTA_THRESHOLD);
		Assert.assertEquals(0.1, mdp.transitionProbability(cw.getCellAt(1, 2),
				cw.getCellAt(1, 1), CellWorldAction.Left), DELTA_THRESHOLD);

		Assert.assertEquals(0.8, mdp.transitionProbability(cw.getCellAt(2, 1),
				cw.getCellAt(1, 1), CellWorldAction.Right), DELTA_THRESHOLD);
		Assert.assertEquals(0.1, mdp.transitionProbability(cw.getCellAt(1, 1),
				cw.getCellAt(1, 1), CellWorldAction.Right), DELTA_THRESHOLD);
		Assert.assertEquals(0.1, mdp.transitionProbability(cw.getCellAt(1, 2),
				cw.getCellAt(1, 1), CellWorldAction.Right), DELTA_THRESHOLD);
		Assert.assertEquals(0.0, mdp.transitionProbability(cw.getCellAt(1, 3),
				cw.getCellAt(1, 1), CellWorldAction.Right), DELTA_THRESHOLD);
	}

	@Test
	public void testRewardFunction() {
		// Ensure all actions can be performed in each cell.
		for (Cell<Double> s : cw.getCells()) {
			if (4 == s.getX() && 3 == s.getY()) {
				Assert.assertEquals(1.0, mdp.reward(s), DELTA_THRESHOLD);
			} else if (4 == s.getX() && 2 == s.getY()) {
				Assert.assertEquals(-1.0, mdp.reward(s), DELTA_THRESHOLD);
			} else {
				Assert.assertEquals(-0.04, mdp.reward(s), DELTA_THRESHOLD);
			}
		}
	}

	// edge cases

	@Test
	public void testTerminalStatesHaveNoActions() {
		Assert.assertTrue(mdp.actions(cw.getCellAt(4, 3)).isEmpty());
		Assert.assertTrue(mdp.actions(cw.getCellAt(4, 2)).isEmpty());
	}

	@Test
	public void testBumpingIntoAWallStaysPut() {
		// from (1,1) Down and Left both hit the wall: 0.8 + 0.1 of staying for Down
		Assert.assertEquals(0.9, mdp.transitionProbability(cw.getCellAt(1, 1), cw.getCellAt(1, 1),
				CellWorldAction.Down), 1e-12);
	}
	@Test
	public void testASquareOfZeroRewardIsAState() {
		// a reward of 0 is a reward like any other, not a missing square: the
		// world of Figure 17.1 with every reward 0 has the same 11 states and
		// the same transitions
		CellWorld<Double> zeros = new CellWorld<>(4, 3, 0.0);
		zeros.removeCell(2, 2);
		MarkovDecisionProcess<Cell<Double>, CellWorldAction> zero = MDPFactory.createMDPForFigure17_3(zeros);
		Assert.assertEquals(11, zero.states().size());
		Assert.assertTrue(zero.states().contains(zeros.getCellAt(1, 2)));
		Assert.assertEquals(0.0, zero.reward(zeros.getCellAt(1, 2)), 0);
		Assert.assertEquals(4, zero.actions(zeros.getCellAt(1, 2)).size());
		Assert.assertEquals(0.8, zero.transitionProbability(zeros.getCellAt(1, 2), zeros.getCellAt(1, 1),
				CellWorldAction.Up), 1e-12);
	}

	@Test
	public void testTheTransitionProbabilitiesAreADistribution() {
		// for each state and action, the outcomes sum to 1, and a deterministic
		// action (None) has a single outcome of probability 1
		for (Cell<Double> s : cw.getCells())
			for (CellWorldAction a : mdp.actions(s)) {
				double sum = 0;
				for (Cell<Double> t : cw.getCells())
					sum += mdp.transitionProbability(t, s, a);
				Assert.assertEquals(1, sum, 1e-12);
			}
		Assert.assertEquals(1, mdp.transitionProbability(cw.getCellAt(1, 1), cw.getCellAt(1, 1),
				CellWorldAction.None), 0);
		Assert.assertEquals(0, mdp.transitionProbability(cw.getCellAt(1, 2), cw.getCellAt(1, 1),
				CellWorldAction.None), 0);
	}
}

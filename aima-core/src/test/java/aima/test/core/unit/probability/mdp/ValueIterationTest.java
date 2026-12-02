package aima.test.core.unit.probability.mdp;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.environment.cellworld.Cell;
import aima.core.environment.cellworld.CellWorld;
import aima.core.environment.cellworld.CellWorldAction;
import aima.core.environment.cellworld.CellWorldFactory;
import aima.core.probability.example.MDPFactory;
import aima.core.probability.mdp.MarkovDecisionProcess;
import aima.core.probability.mdp.search.ValueIteration;
import aima.core.agent.impl.DynamicAction;
import aima.core.probability.mdp.impl.MDP;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 * 
 */
public class ValueIterationTest {
	public static final double DELTA_THRESHOLD = 1e-3;

	private CellWorld<Double> cw = null;
	private MarkovDecisionProcess<Cell<Double>, CellWorldAction> mdp = null;
	private ValueIteration<Cell<Double>, CellWorldAction> vi = null;

	@Before
	public void setUp() {
		cw = CellWorldFactory.createCellWorldForFig17_1();
		mdp = MDPFactory.createMDPForFigure17_3(cw);
		vi = new ValueIteration<Cell<Double>, CellWorldAction>(1.0);
	}

	@Test
	public void testValueIterationForFig17_3() {
		Map<Cell<Double>, Double> U = vi.valueIteration(mdp, 0.0001);

		Assert.assertEquals(0.705, U.get(cw.getCellAt(1, 1)), DELTA_THRESHOLD);
		Assert.assertEquals(0.762, U.get(cw.getCellAt(1, 2)), DELTA_THRESHOLD);
		Assert.assertEquals(0.812, U.get(cw.getCellAt(1, 3)), DELTA_THRESHOLD);

		Assert.assertEquals(0.655, U.get(cw.getCellAt(2, 1)), DELTA_THRESHOLD);
		Assert.assertEquals(0.868, U.get(cw.getCellAt(2, 3)), DELTA_THRESHOLD);

		Assert.assertEquals(0.611, U.get(cw.getCellAt(3, 1)), DELTA_THRESHOLD);
		Assert.assertEquals(0.660, U.get(cw.getCellAt(3, 2)), DELTA_THRESHOLD);
		Assert.assertEquals(0.918, U.get(cw.getCellAt(3, 3)), DELTA_THRESHOLD);

		Assert.assertEquals(0.388, U.get(cw.getCellAt(4, 1)), DELTA_THRESHOLD);
		Assert.assertEquals(-1.0, U.get(cw.getCellAt(4, 2)), DELTA_THRESHOLD);
		Assert.assertEquals(1.0, U.get(cw.getCellAt(4, 3)), DELTA_THRESHOLD);
	}

	// edge cases

	/** One nonterminal state with reward -1 and action Stay, and one terminal state with reward 2. */
	private static MarkovDecisionProcess<Integer, DynamicAction> twoStates() {
		DynamicAction stay = new DynamicAction("Stay"), go = new DynamicAction("Go");
		return new MDP<>(new LinkedHashSet<>(Arrays.asList(0, 1)), 0,
				s -> s == 1 ? Collections.<DynamicAction>emptySet() : new LinkedHashSet<>(Arrays.asList(stay, go)),
				(t, s, a) -> a.getName().equals("Stay") ? (t.equals(s) ? 1.0 : 0.0) : (t == 1 ? 1.0 : 0.0),
				s -> s == 1 ? 2.0 : -1.0);
	}

	@Test
	public void testTerminalStateUtilityIsItsReward() {
		Map<Integer, Double> u = new ValueIteration<Integer, DynamicAction>(0.9).valueIteration(twoStates(), 1e-9);
		Assert.assertEquals(2.0, u.get(1), 1e-6);
		// going to the terminal is better than staying forever at -1
		Assert.assertEquals(-1 + 0.9 * 2, u.get(0), 1e-6);
	}

	@Test(expected = IllegalArgumentException.class)
	public void testDiscountAboveOneIsRejected() {
		new ValueIteration<Integer, DynamicAction>(1.5);
	}
	@Test
	public void testZeroRewardsGiveZeroUtilities() {
		// no reward anywhere, not even at the terminal states: every utility
		// is 0
		CellWorld<Double> zeros = new CellWorld<>(4, 3, 0.0);
		zeros.removeCell(2, 2);
		Map<Cell<Double>, Double> u = new ValueIteration<Cell<Double>, CellWorldAction>(0.9)
				.valueIteration(MDPFactory.createMDPForFigure17_3(zeros), 1e-6);
		Assert.assertEquals(11, u.size());
		for (double v : u.values())
			Assert.assertEquals(0, v, 0);
	}
}

package aima.test.core.unit.probability.hmm;

import aima.core.probability.domain.ArbitraryTokenDomain;
import aima.core.probability.example.MazeHMMFactory;
import aima.core.probability.hmm.exact.HMMForwardBackward;
import aima.core.probability.hmm.impl.HMM;
import aima.core.probability.util.RandVar;
import aima.core.util.datastructure.Pair;
import aima.core.util.math.Matrix;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * @author Donato Meoli
 */
public class MazeHMMTest {

	private static HMM deterministic() {
		Map<Object, Matrix> sensor = new LinkedHashMap<>();
		sensor.put("x", new Matrix(new double[][] { { 1, 0 }, { 0, 0 } }));
		sensor.put("y", new Matrix(new double[][] { { 0, 0 }, { 0, 1 } }));
		return new HMM(new RandVar("AB", new ArbitraryTokenDomain(true, new Object[] { "A", "B" })),
				new Matrix(new double[][] { { 0, 1 }, { 1, 0 } }), sensor, new Matrix(new double[] { 1, 0 }, 2));
	}

	@Test
	public void testSampleAndMixture() {
		HMM hmm = deterministic();
		Pair<List<Object>, List<Object>> run = hmm.sample(4, new Random(0), null);
		Assert.assertEquals(Arrays.asList("B", "A", "B", "A"), run.getFirst());
		Assert.assertEquals(Arrays.asList("y", "x", "y", "x"), run.getSecond());
		HMM other = new HMM(new RandVar("C", new ArbitraryTokenDomain(true, new Object[] { "C" })), new Matrix(new double[][] { { 1 } }),
				Collections.singletonMap("z", new Matrix(new double[][] { { 1 } })), new Matrix(new double[] { 1 }, 1));
		HMM mix = HMM.mixture("Mix", Arrays.asList(hmm, other), new double[] { 0.25, 0.75 });
		Assert.assertEquals(Arrays.asList(Arrays.asList(0, "A"), Arrays.asList(0, "B"), Arrays.asList(1, "C")),
				mix.getStates());
		Assert.assertArrayEquals(new double[] { 0.25, 0, 0.75 }, mix.getPrior().getRowPackedCopy(), 1e-12);
		Assert.assertArrayEquals(new double[] { 0, 1, 0, 1, 0, 0, 0, 0, 1 },
				mix.getTransitionModel().getRowPackedCopy(), 1e-12);
		Assert.assertEquals(1, mix.getSensorModel().get("z").get(2, 2), 0);
		Assert.assertEquals(0, mix.getSensorModel().get("z").get(0, 0), 0);
		// the filtered mass of each block is the posterior of its model
		Matrix f = new HMMForwardBackward(mix).forward(mix.getPrior(), mix.getSensorModel().get("y"));
		Assert.assertEquals(1, f.get(1, 0), 1e-12);
	}

	@Test
	public void testMazeHMM() {
		String[] maze = { "#####", "#...#", "#.#.#", "#####" };
		HMM walk = MazeHMMFactory.create(maze, 0.1, MazeHMMFactory.Policy.RANDOM, 0);
		Assert.assertEquals(Arrays.asList(Arrays.asList(1, 1), Arrays.asList(1, 2), Arrays.asList(1, 3),
				Arrays.asList(2, 1), Arrays.asList(2, 3)), walk.getStates());
		Matrix t = walk.getTransitionModel();
		for (int i = 0; i < 5; i++) {
			double sum = 0;
			for (int j = 0; j < 5; j++)
				sum += t.get(i, j);
			Assert.assertEquals(1, sum, 1e-12);
		}
		// (1, 2) has two neighbours
		Assert.assertEquals(0.5, t.get(1, 0), 1e-12);
		// (2, 1) has walls south, west and east: that reading is right on all four bits there
		Assert.assertEquals(Math.pow(0.9, 4),
				walk.getSensorModel().get(Arrays.asList(false, true, true, true)).get(3, 3), 1e-12);
		for (int i = 0; i < 5; i++) {
			double sum = 0;
			for (Matrix o : walk.getSensorModel().values())
				sum += o.get(i, i);
			Assert.assertEquals(1, sum, 1e-12);
		}
		HMM southeast = MazeHMMFactory.create(maze, 0.1, MazeHMMFactory.Policy.SOUTHEAST, 1);
		Assert.assertEquals(1, southeast.getTransitionModel().get(0, 1) + southeast.getTransitionModel().get(0, 3), 1e-12);
		// only east is south or east of (1, 2)
		Assert.assertEquals(1, southeast.getTransitionModel().get(1, 2), 1e-12);
		HMM bump = MazeHMMFactory.create(maze, 0.1, MazeHMMFactory.Policy.BUMP, 0);
		List<Object> states = bump.getStates();
		int i = states.indexOf(Arrays.asList(Arrays.asList(1, 2), "E"));
		Assert.assertEquals(1, bump.getTransitionModel().get(i, states.indexOf(Arrays.asList(Arrays.asList(1, 3), "E"))), 0);
		// blocked: west or south at random
		i = states.indexOf(Arrays.asList(Arrays.asList(1, 3), "E"));
		Assert.assertEquals(0.5, bump.getTransitionModel().get(i, states.indexOf(Arrays.asList(Arrays.asList(2, 3), "S"))),
				1e-12);
		Assert.assertEquals(Arrays.asList(1, 3), MazeHMMFactory.cell(states.get(i)));
		Assert.assertEquals(Arrays.asList(1, 3), MazeHMMFactory.cell(Arrays.asList(2, states.get(i))));
	}
}

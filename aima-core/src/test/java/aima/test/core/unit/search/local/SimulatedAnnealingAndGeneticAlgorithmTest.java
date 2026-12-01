package aima.test.core.unit.search.local;

import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.local.FitnessFunction;
import aima.core.search.local.GeneticAlgorithm;
import aima.core.search.local.Individual;
import aima.core.search.local.Scheduler;
import aima.core.search.local.SimulatedAnnealingSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.*;

/**
 * Tests SIMULATED-ANNEALING (Figure 4.5) and GENETIC-ALGORITHM (Figure 4.8).
 *
 * @author Donato Meoli
 */
public class SimulatedAnnealingAndGeneticAlgorithmTest {

	/** States 0..20 on a line, the minimum of the energy |x - 13| is the goal. */
	private static Problem<Integer, Integer> lineProblem() {
		return new GeneralProblem<>(0,
				s -> s == 0 ? Collections.singletonList(1)
						: s == 20 ? Collections.singletonList(-1) : Arrays.asList(-1, 1),
				(s, a) -> s + a, s -> s == 13);
	}

	@Test
	public void testSimulatedAnnealingReachesTheMinimum() {
		// the temperature drops quickly, so the search ends as a descent
		SimulatedAnnealingSearch<Integer, Integer> search = new SimulatedAnnealingSearch<>(
				n -> Math.abs(n.getState() - 13), new Scheduler(1, 0.1, 400));
		Optional<Integer> state = search.findState(lineProblem());
		Assert.assertEquals(Optional.of(13), state);
		Assert.assertEquals(13, (int) search.getLastState());
	}

	@Test
	public void testSimulatedAnnealingStopsAtTemperatureZero() {
		// with a limit of 0 the temperature is 0 at once, and Figure 4.5 returns
		// current without a goal test: the initial state 0, which is not the goal 13
		SimulatedAnnealingSearch<Integer, Integer> search = new SimulatedAnnealingSearch<>(
				n -> Math.abs(n.getState() - 13), new Scheduler(1, 0.1, 0));
		Assert.assertEquals(Optional.of(0), search.findState(lineProblem()));
		Assert.assertEquals(0, (int) search.getLastState());
	}

	@Test
	public void testGeneticAlgorithmOnOneMax() {
		final int length = 10;
		Random random = new Random(0);
		FitnessFunction<Integer> ones = ind -> ind.getRepresentation().stream().mapToInt(i -> i).sum() + 0.01;
		List<Individual<Integer>> population = new ArrayList<>();
		for (int i = 0; i < 20; i++) {
			List<Integer> bits = new ArrayList<>();
			for (int j = 0; j < length; j++)
				bits.add(random.nextInt(2));
			population.add(new Individual<>(bits));
		}
		GeneticAlgorithm<Integer> ga = new GeneticAlgorithm<>(length, Arrays.asList(0, 1), 0.2, random);
		Individual<Integer> best = ga.geneticAlgorithm(population, ones,
				ind -> ones.apply(ind) > length || ga.getIterations() >= 2000, 0L);
		Assert.assertEquals(Collections.nCopies(length, 1), best.getRepresentation());
		Assert.assertEquals(20, ga.getPopulationSize());
		Assert.assertTrue(ga.getIterations() < 2000);
	}

	@Test
	public void testGeneticAlgorithmReturnsTheFittest() {
		GeneticAlgorithm<Integer> ga = new GeneticAlgorithm<>(3, Arrays.asList(0, 1), 0.0, new Random(1));
		List<Individual<Integer>> population = Arrays.asList(new Individual<>(Arrays.asList(0, 0, 1)),
				new Individual<>(Arrays.asList(1, 1, 0)), new Individual<>(Arrays.asList(0, 1, 0)));
		Individual<Integer> best = ga.retrieveBestIndividual(population,
				ind -> ind.getRepresentation().stream().mapToInt(i -> i).sum());
		Assert.assertEquals(Arrays.asList(1, 1, 0), best.getRepresentation());
		// without mutation, crossover of equal parents gives the same individual
		List<Individual<Integer>> clones = Collections.nCopies(4, new Individual<>(Arrays.asList(1, 0, 1)));
		Individual<Integer> child = ga.geneticAlgorithm(clones, ind -> 1.0, 5);
		Assert.assertEquals(Arrays.asList(1, 0, 1), child.getRepresentation());
	}

	// edge cases

	@Test
	public void testSimulatedAnnealingStartingAtTheGoal() {
		Problem<Integer, Integer> atGoal = new GeneralProblem<>(13, s -> Arrays.asList(-1, 1), (s, a) -> s + a,
				s -> s == 13);
		// with temperature zero at once, the start is returned and it is a goal
		SimulatedAnnealingSearch<Integer, Integer> search = new SimulatedAnnealingSearch<>(
				n -> Math.abs(n.getState() - 13), new Scheduler(1, 0.1, 0));
		Assert.assertEquals(Optional.of(13), search.findState(atGoal));
	}

	@Test
	public void testGeneticAlgorithmWithAGoalInTheInitialPopulation() {
		GeneticAlgorithm<Integer> ga = new GeneticAlgorithm<>(3, Arrays.asList(0, 1), 0.0, new Random(2));
		List<Individual<Integer>> population = Arrays.asList(new Individual<>(Arrays.asList(1, 1, 1)),
				new Individual<>(Arrays.asList(0, 0, 0)));
		FitnessFunction<Integer> ones = ind -> ind.getRepresentation().stream().mapToInt(i -> i).sum() + 0.01;
		Individual<Integer> best = ga.geneticAlgorithm(population, ones, ind -> ones.apply(ind) > 3, 0L);
		Assert.assertEquals(Arrays.asList(1, 1, 1), best.getRepresentation());
	}

	@Test
	public void testSimulatedAnnealingOnAStateWithoutSuccessors() {
		// no successor to move to: current stays the start until T = 0
		Problem<Integer, Integer> stuck = new GeneralProblem<>(7, s -> Collections.<Integer>emptyList(),
				(s, a) -> s + a, s -> s == 13);
		SimulatedAnnealingSearch<Integer, Integer> search = new SimulatedAnnealingSearch<>(
				n -> Math.abs(n.getState() - 13), new Scheduler(1, 0.1, 5));
		Assert.assertEquals(Optional.of(7), search.findState(stuck));
	}

	@Test
	public void testGeneticAlgorithmRunsAtLeastOneGeneration() {
		// 'repeat ... until' makes one generation even with no iterations allowed
		GeneticAlgorithm<Integer> ga = new GeneticAlgorithm<>(3, Arrays.asList(0, 1), 0.0, new Random(4));
		List<Individual<Integer>> population = Arrays.asList(new Individual<>(Arrays.asList(0, 1, 0)),
				new Individual<>(Arrays.asList(1, 0, 1)));
		FitnessFunction<Integer> ones = ind -> ind.getRepresentation().stream().mapToInt(i -> i).sum() + 0.01;
		Assert.assertNotNull(ga.geneticAlgorithm(population, ones, 0));
		Assert.assertEquals(1, ga.getIterations());
	}

	@Test
	public void testGeneticAlgorithmOnASingleIndividual() {
		// both parents are the only individual, so with no mutation the
		// children are copies of it
		GeneticAlgorithm<Integer> ga = new GeneticAlgorithm<>(4, Arrays.asList(0, 1), 0.0, new Random(5));
		List<Individual<Integer>> population = Collections.singletonList(new Individual<>(Arrays.asList(1, 0, 0, 1)));
		FitnessFunction<Integer> ones = ind -> ind.getRepresentation().stream().mapToInt(i -> i).sum() + 0.01;
		Individual<Integer> best = ga.geneticAlgorithm(population, ones, 3);
		Assert.assertEquals(Arrays.asList(1, 0, 0, 1), best.getRepresentation());
		Assert.assertEquals(1, ga.getPopulationSize());
	}
}

package aima.test.core.unit.exercises;

import aima.core.agent.Action;
import aima.core.agent.Agent;
import aima.core.agent.Environment;
import aima.core.agent.EnvironmentListener;
import aima.core.agent.impl.SimpleAgent;
import aima.core.environment.vacuum.ModelBasedReflexVacuumAgent;
import aima.core.environment.vacuum.ReflexVacuumAgent;
import aima.core.environment.vacuum.VacuumEnvironment;
import aima.core.environment.vacuum.VacuumEnvironment.LocationState;
import aima.core.environment.vacuum.VacuumPercept;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * Tests for the exercises of chapter 2 (Intelligent Agents).
 */
public class Exercises02Test {

	private static final String A = VacuumEnvironment.LOCATION_A;
	private static final String B = VacuumEnvironment.LOCATION_B;
	private static final LocationState CLEAN = LocationState.Clean;
	private static final LocationState DIRTY = LocationState.Dirty;

	/** One recorded step: the action and the state after it. */
	private static class Step {
		Action action;
		boolean dirtyBefore;
		String location;
		LocationState a, b;
	}

	/** Runs the agent for at most t steps and records the history. */
	private static List<Step> run(VacuumEnvironment env, Agent<VacuumPercept, Action> agent, int t) {
		List<Step> history = new ArrayList<>();
		env.addEnvironmentListener(new EnvironmentListener<VacuumPercept, Action>() {
			@Override
			public void notify(String msg) {
			}

			@Override
			public void agentAdded(Agent<?, ?> ag, Environment<?, ?> source) {
			}

			@Override
			public void agentActed(Agent<?, ?> ag, VacuumPercept percept, Action action, Environment<?, ?> source) {
				Step s = new Step();
				s.action = action;
				s.dirtyBefore = percept.getCurrState() == DIRTY;
				s.location = env.getAgentLocation(ag);
				s.a = env.getLocationState(A);
				s.b = env.getLocationState(B);
				history.add(s);
			}
		});
		for (int i = 0; i < t && !env.isDone(); i++)
			env.step();
		return history;
	}

	/** The library's measure: +10 for sucking dirt, -1 for each move. */
	private static double libraryScore(List<Step> history) {
		double score = 0;
		for (Step s : history) {
			if (s.action == VacuumEnvironment.ACTION_SUCK && s.dirtyBefore)
				score += 10;
			else if (s.action == VacuumEnvironment.ACTION_MOVE_LEFT || s.action == VacuumEnvironment.ACTION_MOVE_RIGHT)
				score -= 1;
		}
		return score;
	}

	/** The book's measure: one point per clean square after each step. */
	private static int cleanSquaresScore(List<Step> history) {
		int score = 0;
		for (Step s : history)
			score += (s.a == CLEAN ? 1 : 0) + (s.b == CLEAN ? 1 : 0);
		return score;
	}

	/** The clean-squares score of an agent run for t steps from the given configuration. */
	private static int cleanSquaresScore(Agent<VacuumPercept, Action> agent, LocationState a, LocationState b,
			String start, int t) {
		VacuumEnvironment env = new VacuumEnvironment(a, b);
		env.addAgent(agent, start);
		return cleanSquaresScore(run(env, agent, t));
	}

	/** The scores of the reflex agent over 1000 steps in the 8 configurations, in the order of aima-python. */
	private static List<Integer> reflexScores() {
		List<Integer> scores = new ArrayList<>();
		for (LocationState a : new LocationState[] { CLEAN, DIRTY })
			for (LocationState b : new LocationState[] { CLEAN, DIRTY })
				for (String start : new String[] { A, B })
					scores.add(cleanSquaresScore(new ReflexVacuumAgent(), a, b, start, 1000));
		return scores;
	}

	// 2-Intelligent-Agent/ex_11
	@Test
	public void testCh02Ex11() {
		VacuumEnvironment env = new VacuumEnvironment(DIRTY, DIRTY);
		ReflexVacuumAgent agent = new ReflexVacuumAgent();
		env.addAgent(agent, A);
		List<Step> history = run(env, agent, 10);
		Assert.assertEquals(10, history.size());
		Assert.assertEquals(libraryScore(history), env.getPerformanceMeasure(agent), 0.0);
		// Suck, Right, Suck: from then on both squares are clean
		Assert.assertEquals(1 + 1 + 2 * 8, cleanSquaresScore(history));
		// the reflex agent averages 1999.25 over the 8 configurations, as in the community answer
		Assert.assertEquals(1999.25, reflexScores().stream().mapToInt(Integer::intValue).sum() / 8.0, 0.0);
	}

	// 2-Intelligent-Agent/ex_12
	@Test
	public void testCh02Ex12() {
		int t = 1000;
		double total = 0, recomputed = 0;
		for (String start : new String[] { A, B })
			for (LocationState a : LocationState.values())
				for (LocationState b : LocationState.values()) {
					VacuumEnvironment env = new VacuumEnvironment(a, b);
					ReflexVacuumAgent agent = new ReflexVacuumAgent();
					env.addAgent(agent, start);
					List<Step> history = run(env, agent, t);
					Assert.assertEquals(CLEAN, env.getLocationState(A));
					Assert.assertEquals(CLEAN, env.getLocationState(B));
					total += env.getPerformanceMeasure(agent);
					recomputed += libraryScore(history);
				}
		Assert.assertEquals(recomputed / 8, total / 8, 1e-9);
		// both squares are clean after at most three steps, so the agent then only moves
		Assert.assertTrue(total / 8 < 0);
		// as in the community answer
		Assert.assertEquals(Arrays.asList(2000, 2000, 1999, 2000, 2000, 1999, 1998, 1998), reflexScores());
	}

	// ---- partial exercises ----

	/** Best clean-squares score over every action sequence of length t. */
	private static int bestScore(String loc, LocationState a, LocationState b, int t) {
		if (t == 0)
			return 0;
		int best = Integer.MIN_VALUE;
		for (int act = 0; act < 3; act++) {
			String l = loc;
			LocationState na = a, nb = b;
			if (act == 0) {
				if (loc.equals(A))
					na = CLEAN;
				else
					nb = CLEAN;
			} else if (act == 1)
				l = A;
			else
				l = B;
			int now = (na == CLEAN ? 1 : 0) + (nb == CLEAN ? 1 : 0);
			best = Math.max(best, now + bestScore(l, na, nb, t - 1));
		}
		return best;
	}

	// 2-Intelligent-Agent/ex_2
	@Test
	public void testCh02Ex02() {
		int t = 7;
		for (String start : new String[] { A, B })
			for (LocationState a : LocationState.values())
				for (LocationState b : LocationState.values()) {
					VacuumEnvironment env = new VacuumEnvironment(a, b);
					ReflexVacuumAgent agent = new ReflexVacuumAgent();
					env.addAgent(agent, start);
					Assert.assertEquals(bestScore(start, a, b, t), cleanSquaresScore(run(env, agent, t)));
				}
		// over 1000 steps, starting in A, as in the community answer
		Assert.assertEquals(2000, cleanSquaresScore(new ReflexVacuumAgent(), CLEAN, CLEAN, A, 1000));
		Assert.assertEquals(2000, cleanSquaresScore(new ReflexVacuumAgent(), DIRTY, CLEAN, A, 1000));
		Assert.assertEquals(1999, cleanSquaresScore(new ReflexVacuumAgent(), CLEAN, DIRTY, A, 1000));
		Assert.assertEquals(1998, cleanSquaresScore(new ReflexVacuumAgent(), DIRTY, DIRTY, A, 1000));
		// going to B first when both are dirty scores 1996, as in the community answer
		List<Action> plan = new ArrayList<>(Arrays.asList(VacuumEnvironment.ACTION_MOVE_RIGHT,
				VacuumEnvironment.ACTION_SUCK, VacuumEnvironment.ACTION_MOVE_LEFT, VacuumEnvironment.ACTION_SUCK));
		// after the plan both squares are clean, and the reflex agent only moves
		ReflexVacuumAgent reflex = new ReflexVacuumAgent();
		Agent<VacuumPercept, Action> planned = new SimpleAgent<>(
				percept -> plan.isEmpty() ? reflex.act(percept) : Optional.of(plan.remove(0)));
		Assert.assertEquals(1996, cleanSquaresScore(planned, DIRTY, DIRTY, A, 1000));
	}

	// 2-Intelligent-Agent/ex_13
	@Test
	public void testCh02Ex13() {
		int t = 20;
		for (String start : new String[] { A, B })
			for (LocationState a : LocationState.values())
				for (LocationState b : LocationState.values()) {
					VacuumEnvironment env1 = new VacuumEnvironment(a, b);
					ModelBasedReflexVacuumAgent model = new ModelBasedReflexVacuumAgent();
					env1.addAgent(model, start);
					List<Step> h = run(env1, model, t);
					// the agent stops once it has seen both squares clean
					Assert.assertTrue(h.size() <= 4);
					Assert.assertTrue(env1.isDone());
					VacuumEnvironment env2 = new VacuumEnvironment(a, b);
					ReflexVacuumAgent reflex = new ReflexVacuumAgent();
					env2.addAgent(reflex, start);
					run(env2, reflex, t);
					Assert.assertTrue(env1.getPerformanceMeasure(model) >= env2.getPerformanceMeasure(reflex));
				}
	}

	// ---- parity with the other ports ----

	/** The directions right, down, left and up: turning right is the next one. */
	private static final int[][] HEADINGS = { { 1, 0 }, { 0, 1 }, { -1, 0 }, { 0, -1 } };

	/**
	 * A square room with walls all around, obstacles and dirt; the agent starts at (1, 1) facing right and
	 * perceives whether its square is dirty and whether its last move bumped.
	 */
	private static class Room {
		final int width, height;
		final Set<List<Integer>> obstacles;
		final Set<List<Integer>> dirt;
		List<Integer> position = Arrays.asList(1, 1);
		int heading = 0;
		boolean bumped = false;

		Room(int size, Set<List<Integer>> obstacles, Set<List<Integer>> dirt) {
			this(size, size, obstacles, dirt);
		}

		Room(int width, int height, Set<List<Integer>> obstacles, Set<List<Integer>> dirt) {
			this.width = width;
			this.height = height;
			this.obstacles = obstacles;
			this.dirt = new HashSet<>(dirt);
		}

		boolean blocked(int x, int y) {
			return x <= 0 || y <= 0 || x >= width - 1 || y >= height - 1 || obstacles.contains(Arrays.asList(x, y));
		}

		void step(BiFunction<Boolean, Boolean, String> program) {
			String action = program.apply(dirt.contains(position), bumped);
			bumped = false;
			if (action.equals("Suck"))
				dirt.remove(position);
			else if (action.equals("TurnLeft"))
				heading = (heading + 3) % 4;
			else if (action.equals("TurnRight"))
				heading = (heading + 1) % 4;
			else if (!action.equals("NoOp")) {
				int x = position.get(0) + HEADINGS[heading][0], y = position.get(1) + HEADINGS[heading][1];
				bumped = blocked(x, y);
				if (!bumped)
					position = Arrays.asList(x, y);
			}
		}

		/** The squares reachable from (1, 1). */
		Set<List<Integer>> reachable() {
			Set<List<Integer>> seen = new HashSet<>(Collections.singleton(Arrays.asList(1, 1)));
			ArrayDeque<List<Integer>> frontier = new ArrayDeque<>(seen);
			while (!frontier.isEmpty()) {
				List<Integer> c = frontier.poll();
				for (int[] d : HEADINGS) {
					List<Integer> n = Arrays.asList(c.get(0) + d[0], c.get(1) + d[1]);
					if (!blocked(n.get(0), n.get(1)) && seen.add(n))
						frontier.add(n);
				}
			}
			return seen;
		}
	}

	private static String turn(Random random) {
		return random.nextDouble() < 0.5 ? "TurnLeft" : "TurnRight";
	}

	/** Sucks the dirt, turns at random after a bump, and otherwise moves forward or turns at random. */
	private static BiFunction<Boolean, Boolean, String> randomizedReflex(Random random) {
		return (dirty, bump) -> {
			if (dirty)
				return "Suck";
			if (bump)
				return turn(random);
			double r = random.nextDouble();
			return r < 0.7 ? "Forward" : r < 0.85 ? "TurnLeft" : "TurnRight";
		};
	}

	private static Set<List<Integer>> cells(int... xy) {
		Set<List<Integer>> result = new HashSet<>();
		for (int i = 0; i < xy.length; i += 2)
			result.add(Arrays.asList(xy[i], xy[i + 1]));
		return result;
	}

	// 2-Intelligent-Agent/ex_14
	@Test
	public void testCh02Ex14() {
		Object[][] layouts = { { 6, cells(), Arrays.asList(Arrays.asList(2, 2), Arrays.asList(3, 3), Arrays.asList(4, 1)) },
				{ 7, cells(3, 2, 3, 3),
						Arrays.asList(Arrays.asList(2, 3), Arrays.asList(4, 3), Arrays.asList(5, 5), Arrays.asList(2, 5)) } };
		for (Object[] layout : layouts) {
			int size = (Integer) layout[0];
			@SuppressWarnings("unchecked")
			Set<List<Integer>> obstacles = (Set<List<Integer>>) layout[1];
			@SuppressWarnings("unchecked")
			List<List<Integer>> dirt = (List<List<Integer>>) layout[2];
			Random random = new Random(14);
			Room cleaner = new Room(size, obstacles, new HashSet<>(dirt));
			BiFunction<Boolean, Boolean, String> randomized = randomizedReflex(random);
			for (int t = 0; t < 5000 && !cleaner.dirt.isEmpty(); t++)
				cleaner.step(randomized);
			Assert.assertTrue(cleaner.dirt.isEmpty());
			// a deterministic reflex agent only follows the walls and never reaches the first dirty square
			Room looping = new Room(size, obstacles, new HashSet<>(dirt));
			Set<List<Integer>> seen = new HashSet<>();
			for (int t = 0; t < 500; t++) {
				looping.step((dirty, bump) -> dirty ? "Suck" : bump ? "TurnRight" : "Forward");
				seen.add(looping.position);
			}
			Assert.assertFalse(looping.dirt.isEmpty());
			Assert.assertFalse(seen.contains(dirt.get(0)));
		}
	}

	// 2-Intelligent-Agent/ex_15
	@Test
	public void testCh02Ex15() {
		Room room = new Room(7, cells(3, 2, 3, 3, 2, 4), new HashSet<>());
		Set<List<Integer>> reachable = room.reachable();
		Assert.assertEquals(25 - 3, reachable.size());
		Random random = new Random(15);
		BiFunction<Boolean, Boolean, String> randomized = randomizedReflex(random);
		Set<List<Integer>> visited = new HashSet<>(Collections.singleton(room.position));
		// the agent perceives only the bumps
		for (int t = 0; t < 3000 && visited.size() < reachable.size(); t++) {
			room.step((dirty, bump) -> bump ? turn(random) : randomized.apply(false, false));
			visited.add(room.position);
		}
		Assert.assertEquals(reachable, visited);
		// the bump-only explorer on the three rooms of aima-python: every reachable square is entered and
		// every dirty one cleaned, and the step at which this first happens is as in the community answer
		Object[][] rooms = { { 6, 6, cells(), cells(2, 2, 3, 3, 1, 4) },
				{ 7, 5, cells(3, 1, 3, 2), cells(4, 1, 2, 3, 5, 3) },
				{ 8, 6, cells(2, 2, 3, 2, 5, 3, 5, 4), cells(4, 3, 6, 1, 1, 4) } };
		List<List<Integer>> finished = new ArrayList<>();
		for (Object[] r : rooms) {
			@SuppressWarnings("unchecked")
			Room explored = new Room((Integer) r[0], (Integer) r[1], (Set<List<Integer>>) r[2],
					(Set<List<Integer>>) r[3]);
			Set<List<Integer>> cells = explored.reachable();
			Set<List<Integer>> entered = new HashSet<>(Collections.singleton(explored.position));
			BiFunction<Boolean, Boolean, String> explorer = bumpOnlyExplorer();
			int done = -1;
			for (int t = 1; t <= 16 * cells.size(); t++) {
				explored.step(explorer);
				entered.add(explored.position);
				if (done < 0 && entered.equals(cells) && explored.dirt.isEmpty())
					done = t;
			}
			Assert.assertEquals(cells, entered);
			Assert.assertTrue(explored.dirt.isEmpty());
			finished.add(Arrays.asList(cells.size(), done));
		}
		// as in the community answer
		Assert.assertEquals(Arrays.asList(Arrays.asList(16, 36), Arrays.asList(13, 35), Arrays.asList(20, 79)),
				finished);
	}

	/**
	 * A reflex agent with state that uses only the dirt and bump percepts: it keeps its position relative
	 * to the start by dead reckoning and explores depth first, trying right, left, up and down in turn, and
	 * it stops once it has backtracked to the start.
	 */
	private static BiFunction<Boolean, Boolean, String> bumpOnlyExplorer() {
		int[] order = { 0, 2, 3, 1 };
		return new BiFunction<Boolean, Boolean, String>() {
			List<Integer> position = Arrays.asList(0, 0);
			int heading = 0, pending = -1;
			boolean backtracking;
			final Set<List<Integer>> visited = new HashSet<>(Collections.singleton(position));
			final Set<List<Integer>> blocked = new HashSet<>();
			final ArrayDeque<List<Integer>> path = new ArrayDeque<>();
			final ArrayDeque<String> plan = new ArrayDeque<>();

			List<Integer> next(int d) {
				return Arrays.asList(position.get(0) + HEADINGS[d][0], position.get(1) + HEADINGS[d][1]);
			}

			void go(int d, boolean back) {
				int k = (d - heading + 4) % 4;
				if (k == 3)
					plan.add("TurnLeft");
				else
					for (int i = 0; i < k; i++)
						plan.add("TurnRight");
				plan.add("Forward");
				pending = d;
				backtracking = back;
			}

			@Override
			public String apply(Boolean dirty, Boolean bump) {
				if (dirty)
					return "Suck";
				if (!plan.isEmpty()) {
					String action = plan.poll();
					if (action.equals("TurnRight"))
						heading = (heading + 1) % 4;
					else if (action.equals("TurnLeft"))
						heading = (heading + 3) % 4;
					return action;
				}
				if (pending >= 0) {
					List<Integer> target = next(pending);
					pending = -1;
					if (bump)
						blocked.add(target);
					else {
						if (!backtracking)
							path.push(position);
						position = target;
						visited.add(target);
					}
				}
				for (int d : order) {
					List<Integer> n = next(d);
					if (!visited.contains(n) && !blocked.contains(n)) {
						go(d, false);
						return apply(dirty, bump);
					}
				}
				if (path.isEmpty())
					return "NoOp";
				List<Integer> back = path.pop();
				for (int d = 0; d < 4; d++)
					if (next(d).equals(back))
						go(d, true);
				return apply(dirty, bump);
			}
		};
	}
}

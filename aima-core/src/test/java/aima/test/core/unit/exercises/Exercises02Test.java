package aima.test.core.unit.exercises;

import aima.core.agent.Action;
import aima.core.agent.Agent;
import aima.core.agent.Environment;
import aima.core.agent.EnvironmentListener;
import aima.core.environment.vacuum.ModelBasedReflexVacuumAgent;
import aima.core.environment.vacuum.ReflexVacuumAgent;
import aima.core.environment.vacuum.VacuumEnvironment;
import aima.core.environment.vacuum.VacuumEnvironment.LocationState;
import aima.core.environment.vacuum.VacuumPercept;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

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
}

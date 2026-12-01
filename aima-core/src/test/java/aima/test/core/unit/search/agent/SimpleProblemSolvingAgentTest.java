package aima.test.core.unit.search.agent;

import aima.core.search.agent.SimpleProblemSolvingAgent;
import aima.core.search.framework.problem.GeneralProblem;
import aima.core.search.framework.problem.Problem;
import aima.core.search.uninformed.BreadthFirstSearch;
import org.junit.Assert;
import org.junit.Test;

import java.util.*;

/**
 * Tests SIMPLE-PROBLEM-SOLVING-AGENT (Figure 3.1) on a line of squares 0..5,
 * where the agent moves one square at a time and visits two goals in turn.
 *
 * @author Donato Meoli
 */
public class SimpleProblemSolvingAgentTest {

	private static class LineAgent extends SimpleProblemSolvingAgent<Integer, Integer, String> {
		private final Deque<Integer> goals;
		private int state;
		int searches = 0;

		LineAgent(Integer... goals) {
			this.goals = new ArrayDeque<>(Arrays.asList(goals));
		}

		@Override
		protected void updateState(Integer percept) {
			state = percept;
		}

		@Override
		protected Optional<Object> formulateGoal() {
			return Optional.ofNullable(goals.poll());
		}

		@Override
		protected Problem<Integer, String> formulateProblem(Object goal) {
			return new GeneralProblem<>(state,
					s -> s == 0 ? Collections.singletonList("Right")
							: s == 5 ? Collections.singletonList("Left") : Arrays.asList("Left", "Right"),
					(s, a) -> a.equals("Left") ? s - 1 : s + 1, s -> s.equals(goal));
		}

		@Override
		protected Optional<List<String>> search(Problem<Integer, String> problem) {
			searches++;
			return new BreadthFirstSearch<Integer, String>().findActions(problem);
		}
	}

	@Test
	public void testFollowsPlansAndFormulatesNewGoals() {
		LineAgent agent = new LineAgent(3, 1);
		List<String> actions = new ArrayList<>();
		int position = 0;
		Optional<String> action;
		while ((action = agent.act(position)).isPresent()) {
			actions.add(action.get());
			position += action.get().equals("Left") ? -1 : 1;
		}
		Assert.assertEquals(Arrays.asList("Right", "Right", "Right", "Left", "Left"), actions);
		Assert.assertEquals(1, position);
		// one search per goal: the plan is followed without searching again
		Assert.assertEquals(2, agent.searches);
		// no goal is left, so the agent dies
		Assert.assertFalse(agent.isAlive());
	}

	// edge cases

	@Test
	public void testNoGoalNoAction() {
		LineAgent agent = new LineAgent();
		Assert.assertFalse(agent.act(2).isPresent());
		Assert.assertEquals(0, agent.searches);
		Assert.assertFalse(agent.isAlive());
	}

	@Test
	public void testGoalAlreadyReached() {
		LineAgent agent = new LineAgent(2);
		// the plan is empty: no move is needed for the goal
		Optional<String> action = agent.act(2);
		Assert.assertFalse(action.isPresent());
		Assert.assertEquals(1, agent.searches);
	}
	@Test
	public void testUnreachableGoalGivesTheNullAction() {
		// square 9 is not on the line: SEARCH fails and the agent does nothing
		LineAgent agent = new LineAgent(9);
		Assert.assertFalse(agent.act(2).isPresent());
		Assert.assertEquals(1, agent.searches);
		Assert.assertTrue(agent.isAlive());
	}
}

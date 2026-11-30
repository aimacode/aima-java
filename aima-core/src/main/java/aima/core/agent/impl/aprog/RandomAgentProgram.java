package aima.core.agent.impl.aprog;

import aima.core.agent.AgentProgram;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 2.4.2.<br>
 * <br>
 * An agent program that ignores its percepts and chooses one of the given
 * actions at random (RandomAgentProgram of aima-python).
 *
 * @param <P> Type which is used to represent percepts
 * @param <A> Type which is used to represent actions
 * @author Donato Meoli
 */
public class RandomAgentProgram<P, A> implements AgentProgram<P, A> {
	private final List<A> actions;
	private final Random random;

	public RandomAgentProgram(List<A> actions) {
		this(actions, new Random());
	}

	public RandomAgentProgram(List<A> actions, Random random) {
		if (actions.isEmpty())
			throw new IllegalArgumentException("At least one action is needed.");
		this.actions = new ArrayList<>(actions);
		this.random = random;
	}

	@Override
	public Optional<A> apply(P percept) {
		return Optional.of(actions.get(random.nextInt(actions.size())));
	}
}

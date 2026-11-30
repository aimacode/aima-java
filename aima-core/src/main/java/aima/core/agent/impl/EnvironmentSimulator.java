package aima.core.agent.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import aima.core.agent.Agent;
import aima.core.agent.Environment;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): page 45-46.<br>
 * <br>
 * A general-purpose environment simulator, which places an agent in a
 * simulated environment, observes its behavior over time, and evaluates it
 * according to the performance measure of the environment. Since an agent is
 * judged on an environment class rather than on a single environment, the
 * environments are drawn from an environment generator, and the result is the
 * average performance (test_agent and compare_agents of aima-python).
 *
 * @author Donato Meoli
 */
public class EnvironmentSimulator {

	private EnvironmentSimulator() {
	}

	/**
	 * Runs a new agent in each of the first n environments of the generator,
	 * for at most the specified number of steps (or until the environment is
	 * done), and returns the average performance measure.
	 *
	 * @param environments
	 *            the environment generator: environments.apply(i) returns a new
	 *            copy of the i-th environment of the class, so that every
	 *            agent is tested on the same environments.
	 * @param agentFactory
	 *            returns a new agent for each environment.
	 */
	public static <P, A> double testAgent(IntFunction<? extends Environment<P, A>> environments,
			Supplier<? extends Agent<? super P, ? extends A>> agentFactory, int n, int steps) {
		double total = 0;
		for (int i = 0; i < n; i++) {
			Environment<P, A> env = environments.apply(i);
			Agent<? super P, ? extends A> agent = agentFactory.get();
			env.addAgent(agent);
			for (int s = 0; s < steps && !env.isDone(); s++)
				env.step();
			total += env.getPerformanceMeasure(agent);
		}
		return total / n;
	}

	/**
	 * Returns the average performance measure of each agent on the same n
	 * environments of the generator, in the order of the agent factories.
	 */
	public static <P, A> List<Double> compareAgents(IntFunction<? extends Environment<P, A>> environments,
			List<Supplier<? extends Agent<? super P, ? extends A>>> agentFactories, int n, int steps) {
		List<Double> result = new ArrayList<>();
		for (Supplier<? extends Agent<? super P, ? extends A>> agentFactory : agentFactories)
			result.add(testAgent(environments, agentFactory, n, steps));
		return result;
	}
}
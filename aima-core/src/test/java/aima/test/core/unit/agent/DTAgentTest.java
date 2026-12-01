package aima.test.core.unit.agent;

import aima.core.agent.DTAgent;
import aima.core.probability.BeliefState;
import org.junit.Assert;
import org.junit.Test;

import java.util.*;

/**
 * Tests DT-AGENT (Figure 12.1) on the umbrella decision: the belief state is
 * P(Rain), updated by Bayes' rule with a forecast that says rain with
 * probability 0.7 when it rains and 0.2 when it does not.
 *
 * @author Donato Meoli
 */
public class DTAgentTest {

	/** P(Rain), and the actions it was told about. */
	private static class RainBelief implements BeliefState<String, Boolean> {
		double pRain = 0.3;
		final List<String> actions = new ArrayList<>();

		@Override
		public void update(String action, Boolean forecastOfRain) {
			actions.add(action);
			if (forecastOfRain != null) {
				double rain = pRain * (forecastOfRain ? 0.7 : 0.3);
				double sun = (1 - pRain) * (forecastOfRain ? 0.2 : 0.8);
				pRain = rain / (rain + sun);
			}
		}
	}

	private static class UmbrellaAgent extends DTAgent<Boolean, String, String> {
		UmbrellaAgent(RainBelief belief) {
			super(belief);
		}

		@Override
		protected List<String> getActions() {
			return Arrays.asList("Take", "Leave");
		}

		@Override
		protected Map<String, Double> outcomeProbabilities(String action) {
			double p = ((RainBelief) beliefState).pRain;
			Map<String, Double> outcomes = new HashMap<>();
			outcomes.put("Rain" + action, p);
			outcomes.put("Sun" + action, 1 - p);
			return outcomes;
		}

		@Override
		protected double utility(String outcome) {
			switch (outcome) {
			case "RainTake":
				return 70;
			case "SunTake":
				return 20;
			case "SunLeave":
				return 100;
			default:
				return 0;
			}
		}
	}

	@Test
	public void testSelectsTheActionWithMaximumExpectedUtility() {
		RainBelief belief = new RainBelief();
		UmbrellaAgent agent = new UmbrellaAgent(belief);
		// EU(Take) = 0.3 * 70 + 0.7 * 20 = 35, EU(Leave) = 0.7 * 100 = 70
		Assert.assertEquals(Optional.of("Leave"), agent.act(null));
		Assert.assertEquals(35, agent.expectedUtility("Take"), 1e-9);
		// after a forecast of rain P(Rain) = 0.6: EU(Take) = 50, EU(Leave) = 40
		Assert.assertEquals(Optional.of("Take"), agent.act(true));
		Assert.assertEquals(0.6, belief.pRain, 1e-9);
		Assert.assertEquals(50, agent.expectedUtility("Take"), 1e-9);
		// the belief state is updated with the previous action of the agent
		Assert.assertEquals(Arrays.asList(null, "Leave"), belief.actions);
	}
	/** An agent whose actions all lead to the same outcome, of utility 1. */
	private static class IndifferentAgent extends DTAgent<Boolean, String, String> {
		private final List<String> actions;

		IndifferentAgent(List<String> actions) {
			super(new RainBelief());
			this.actions = actions;
		}

		@Override
		protected List<String> getActions() {
			return actions;
		}

		@Override
		protected Map<String, Double> outcomeProbabilities(String action) {
			return Collections.singletonMap("Same", 1.0);
		}

		@Override
		protected double utility(String outcome) {
			return 1;
		}
	}

	@Test
	public void testTiesGoToTheFirstAction() {
		// the expected utilities are all 1: the first action listed is kept
		Assert.assertEquals(Optional.of("Take"), new IndifferentAgent(Arrays.asList("Take", "Leave")).act(true));
		Assert.assertEquals(Optional.of("Leave"), new IndifferentAgent(Arrays.asList("Leave", "Take")).act(true));
	}

	@Test
	public void testASingleActionIsAlwaysSelected() {
		IndifferentAgent agent = new IndifferentAgent(Collections.singletonList("Wait"));
		Assert.assertEquals(Optional.of("Wait"), agent.act(null));
		Assert.assertEquals(Optional.of("Wait"), agent.act(false));
		// and with no action there is nothing to select
		Assert.assertEquals(Optional.empty(), new IndifferentAgent(Collections.emptyList()).act(true));
	}
}

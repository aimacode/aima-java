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
}

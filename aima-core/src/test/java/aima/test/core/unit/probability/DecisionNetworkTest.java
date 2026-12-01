package aima.test.core.unit.probability;

import aima.core.probability.DecisionNetwork;
import aima.core.probability.InformationGatheringAgent;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.BayesianNetwork;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.domain.FiniteDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import aima.core.probability.domain.ArbitraryTokenDomain;

/**
 * Tests the decision network of section 16.5 and INFORMATION-GATHERING-AGENT
 * (Figure 16.9) on the umbrella decision: P(Rain) = 0.3, a forecast that says
 * rain with probability 0.7 when it rains and 0.2 when it does not, and the
 * utilities U(rain, take) = 70, U(rain, leave) = 0, U(sun, take) = 20, U(sun,
 * leave) = 100.
 *
 * @author Donato Meoli
 */
public class DecisionNetworkTest {

	private static final RandVar RAIN = new RandVar("Rain", new BooleanDomain());
	private static final RandVar FORECAST = new RandVar("Forecast", new BooleanDomain());
	private static final RandVar UMBRELLA = new RandVar("Umbrella", new BooleanDomain());
	private static final double EPSILON = 1e-9;

	private static DecisionNetwork umbrellaNetwork() {
		FiniteNode rain = new FullCPTNode(RAIN, new double[] { 0.3, 0.7 });
		new FullCPTNode(FORECAST, new double[] { 0.7, 0.3, 0.2, 0.8 }, rain);
		BayesianNetwork network = new BayesNet(rain);
		return new DecisionNetwork(network, UMBRELLA, Collections.singletonList(RAIN), DecisionNetworkTest::utility,
				new EnumerationAsk());
	}

	private static double utility(Map<RandomVariable, Object> world) {
		boolean raining = (Boolean) world.get(RAIN);
		boolean take = (Boolean) world.get(UMBRELLA);
		return raining ? (take ? 70 : 0) : (take ? 20 : 100);
	}

	private static List<AssignmentProposition> forecast(boolean value) {
		List<AssignmentProposition> evidence = new ArrayList<>();
		evidence.add(new AssignmentProposition(FORECAST, value));
		return evidence;
	}

	@Test
	public void testExpectedUtilityAndBestAction() {
		DecisionNetwork dn = umbrellaNetwork();
		List<AssignmentProposition> none = new ArrayList<>();
		// EU(take) = 0.3 * 70 + 0.7 * 20, EU(leave) = 0.7 * 100
		Assert.assertEquals(35, dn.getExpectedUtility(true, none), EPSILON);
		Assert.assertEquals(70, dn.getExpectedUtility(false, none), EPSILON);
		Assert.assertEquals(false, dn.getBestAction(none));
		// P(Rain | forecast of rain) = 0.21 / 0.35 = 0.6
		Assert.assertEquals(0.6 * 70 + 0.4 * 20, dn.getExpectedUtility(true, forecast(true)), EPSILON);
		Assert.assertEquals(0.4 * 100, dn.getExpectedUtility(false, forecast(true)), EPSILON);
		Assert.assertEquals(true, dn.getBestAction(forecast(true)));
		Assert.assertEquals(50, dn.getMaximumExpectedUtility(forecast(true)), EPSILON);
	}

	@Test
	public void testValueOfPerfectInformation() {
		DecisionNetwork dn = umbrellaNetwork();
		// 0.35 * MEU(rainy) + 0.65 * MEU(sunny) - MEU() = 0.35 * 50 + 0.65 *
		// (0.56 / 0.65) * 100 - 70
		Assert.assertEquals(3.5, dn.getValueOfPerfectInformation(FORECAST, new ArrayList<>()), 1e-6);
		// information is never worth less than nothing, and once known it is
		// worth nothing more
		Assert.assertTrue(dn.getValueOfPerfectInformation(RAIN, new ArrayList<>()) >= 3.5);
		Assert.assertEquals(0, dn.getValueOfPerfectInformation(FORECAST, forecast(true)), EPSILON);
	}

	private static class UmbrellaAgent extends InformationGatheringAgent<Boolean, String> {
		private final double cost;

		UmbrellaAgent(double cost) {
			this(umbrellaNetwork(), Collections.singletonList(FORECAST), cost);
		}

		UmbrellaAgent(DecisionNetwork network, List<RandomVariable> observable, double cost) {
			super(network, observable);
			this.cost = cost;
		}

		@Override
		protected String request(RandomVariable var) {
			return "Request(" + var.getName() + ")";
		}

		@Override
		protected double getCost(RandomVariable var) {
			return cost;
		}

		@Override
		protected List<AssignmentProposition> integratePercept(List<AssignmentProposition> evidence,
				Boolean percept) {
			// the percept is the forecast, or null when there is none
			List<AssignmentProposition> result = new ArrayList<>(evidence);
			if (percept != null)
				result.add(new AssignmentProposition(FORECAST, percept));
			return result;
		}

		@Override
		protected String toAction(Object decision) {
			return (Boolean) decision ? "TakeUmbrella" : "LeaveUmbrella";
		}
	}

	@Test
	public void testInformationGatheringAgent() {
		// the forecast is worth 3.5: it is requested when it costs less
		UmbrellaAgent cheap = new UmbrellaAgent(1);
		Assert.assertEquals(Optional.of("Request(Forecast)"), cheap.act(null));
		Assert.assertEquals(Optional.of("TakeUmbrella"), cheap.act(true));
		Assert.assertEquals(1, cheap.getObservedEvidence().size());
		// and the agent acts at once when it costs more
		Assert.assertEquals(Optional.of("LeaveUmbrella"), new UmbrellaAgent(5).act(null));
	}

	// edge cases

	@Test
	public void testDecisionWithASingleAction() {
		RandVar only = new RandVar("Only", new ArbitraryTokenDomain("go"));
		FiniteNode rain = new FullCPTNode(RAIN, new double[] { 0.3, 0.7 });
		DecisionNetwork dn = new DecisionNetwork(new BayesNet(rain), only, Collections.singletonList(RAIN),
				world -> (Boolean) world.get(RAIN) ? 10 : 0, new EnumerationAsk());
		List<AssignmentProposition> none = new ArrayList<>();
		Assert.assertEquals("go", dn.getBestAction(none));
		Assert.assertEquals(3.0, dn.getMaximumExpectedUtility(none), EPSILON);
		// with one action nothing is worth knowing
		Assert.assertEquals(0.0, dn.getValueOfPerfectInformation(RAIN, none), EPSILON);
	}

	@Test
	public void testCertainEvidenceMakesTheUtilityKnown() {
		DecisionNetwork dn = umbrellaNetwork();
		List<AssignmentProposition> rain = new ArrayList<>();
		rain.add(new AssignmentProposition(RAIN, true));
		Assert.assertEquals(70, dn.getExpectedUtility(true, rain), EPSILON);
		Assert.assertEquals(0, dn.getValueOfPerfectInformation(FORECAST, rain), EPSILON);
	}
	@Test
	public void testTiesGoToTheFirstAction() {
		// both actions have utility 5: the first value of the decision
		// variable is chosen
		FiniteNode rain = new FullCPTNode(RAIN, new double[] { 0.3, 0.7 });
		DecisionNetwork dn = new DecisionNetwork(new BayesNet(rain), UMBRELLA, Collections.singletonList(RAIN),
				world -> 5, new EnumerationAsk());
		Assert.assertEquals(((FiniteDomain) UMBRELLA.getDomain()).getValueAt(0), dn.getBestAction(new ArrayList<>()));
		Assert.assertEquals(5, dn.getMaximumExpectedUtility(new ArrayList<>()), EPSILON);
	}

	@Test
	public void testInformationGatheringAgentWithNothingToObserve() {
		// no observable variable: the agent acts at once
		UmbrellaAgent agent = new UmbrellaAgent(umbrellaNetwork(), new ArrayList<>(), 1);
		Assert.assertEquals(Optional.of("LeaveUmbrella"), agent.act(null));
	}

	@Test
	public void testInformationGatheringAgentOnTiedObservations() {
		// two forecasts of the same quality have the same VPI / Cost: the first
		// one listed is requested
		RandVar second = new RandVar("SecondForecast", new BooleanDomain());
		FiniteNode rain = new FullCPTNode(RAIN, new double[] { 0.3, 0.7 });
		new FullCPTNode(FORECAST, new double[] { 0.7, 0.3, 0.2, 0.8 }, rain);
		new FullCPTNode(second, new double[] { 0.7, 0.3, 0.2, 0.8 }, rain);
		DecisionNetwork dn = new DecisionNetwork(new BayesNet(rain), UMBRELLA, Collections.singletonList(RAIN),
				DecisionNetworkTest::utility, new EnumerationAsk());
		Assert.assertEquals(Optional.of("Request(SecondForecast)"),
				new UmbrellaAgent(dn, Arrays.asList(second, FORECAST), 1).act(null));
		Assert.assertEquals(Optional.of("Request(Forecast)"),
				new UmbrellaAgent(dn, Arrays.asList(FORECAST, second), 1).act(null));
	}
}

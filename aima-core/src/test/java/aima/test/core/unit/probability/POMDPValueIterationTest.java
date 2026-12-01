package aima.test.core.unit.probability;

import aima.core.agent.impl.DynamicAction;
import aima.core.probability.mdp.search.POMDPValueIteration;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * @author samagra
 * @author Ruediger Lunde
 */
public class POMDPValueIterationTest {
    @Test
    public void test() {
        POMDP pomdp = new POMDP();
        HashMap<List<POMDP.Action>, List<Double>> plans = new POMDPValueIteration<>(pomdp, 0.01, 2)
                .pomdpValueIteration();
        // the plans of two actions, in the order they are executed
        Assert.assertEquals(4, plans.size());
        List<POMDP.State> states = new ArrayList<>(pomdp.states());
        int zero = states.indexOf(POMDP.State.ZERO), one = states.indexOf(POMDP.State.ONE);
        // alpha_[STAY] = (0 + 0.1 * 1, 1 + 0.9 * 1) = (0.1, 1.9), then
        // alpha_[STAY, STAY](s) = R(s) + sum_s' P(s' | s, STAY) alpha_[STAY](s')
        List<Double> stayStay = plans.get(Arrays.asList(POMDP.Action.STAY, POMDP.Action.STAY));
        Assert.assertEquals(0.9 * 0.1 + 0.1 * 1.9, stayStay.get(zero), 1e-12);
        Assert.assertEquals(1 + 0.1 * 0.1 + 0.9 * 1.9, stayStay.get(one), 1e-12);
        // alpha_[GO] = (0 + 0.9 * 1, 1 + 0.1 * 1) = (0.9, 1.1), and GO first, then STAY
        List<Double> goStay = plans.get(Arrays.asList(POMDP.Action.GO, POMDP.Action.STAY));
        Assert.assertEquals(0.1 * 0.1 + 0.9 * 1.9, goStay.get(zero), 1e-12);
        Assert.assertEquals(1 + 0.9 * 0.1 + 0.1 * 1.9, goStay.get(one), 1e-12);
    }
    // edge cases

    /**
     * A POMDP with states 0 ... n - 1, deterministic actions (an action k
     * moves from s to (s + k) mod n) and a perfect sensor, i.e., only
     * probabilities 0 and 1; the reward of state s is s + 1.
     */
    public static class DeterministicPOMDP implements aima.core.probability.mdp.POMDP<Integer, DynamicAction> {
        private final int n;
        private final double gamma;
        private final Set<DynamicAction> actions = new LinkedHashSet<>();

        public DeterministicPOMDP(int n, double gamma, String... moves) {
            this.n = n;
            this.gamma = gamma;
            for (String move : moves)
                actions.add(new DynamicAction(move));
        }

        private int move(DynamicAction a) {
            return new ArrayList<>(actions).indexOf(a);
        }

        @Override
        public Set<Integer> states() {
            Set<Integer> states = new LinkedHashSet<>();
            for (int s = 0; s < n; s++)
                states.add(s);
            return states;
        }

        @Override
        public Integer getInitialState() {
            return 0;
        }

        @Override
        public Set<DynamicAction> actions(Integer s) {
            return getAllActions();
        }

        @Override
        public Set<DynamicAction> getAllActions() {
            return actions;
        }

        @Override
        public double transitionProbability(Integer sDelta, Integer s, DynamicAction a) {
            return sDelta == (s + move(a)) % n ? 1 : 0;
        }

        @Override
        public double reward(Integer s) {
            return s + 1;
        }

        @Override
        public double sensorModel(Integer observedState, Integer actualState) {
            return observedState.equals(actualState) ? 1 : 0;
        }

        @Override
        public double getDiscount() {
            return gamma;
        }
    }

    @Test
    public void testASingleStateAndASingleAction() {
        // alpha_[]= R = 1, and each step adds gamma times the previous vector:
        // alpha_[a, a] = 1 + 0.5 (1 + 0.5 * 1)
        DeterministicPOMDP pomdp = new DeterministicPOMDP(1, 0.5, "Stay");
        HashMap<List<DynamicAction>, List<Double>> plans = new POMDPValueIteration<>(pomdp, 0, 2)
                .pomdpValueIteration();
        Assert.assertEquals(1, plans.size());
        List<DynamicAction> plan = plans.keySet().iterator().next();
        Assert.assertEquals(2, plan.size());
        Assert.assertEquals(Collections.singletonList(1.75), plans.get(plan));
    }

    @Test
    public void testDeterministicTransitionsAndAPerfectSensor() {
        // with probabilities 0 and 1 a plan has the utility of the states it
        // visits: from 0, Stay gives 1 + 1 and Flip 1 + 2; from 1, Stay gives
        // 2 + 2 and Flip 2 + 1
        DeterministicPOMDP pomdp = new DeterministicPOMDP(2, 1.0, "Stay", "Flip");
        HashMap<List<DynamicAction>, List<Double>> plans = new POMDPValueIteration<>(pomdp, 0, 1)
                .pomdpValueIteration();
        Assert.assertEquals(2, plans.size());
        Assert.assertEquals(Arrays.asList(2.0, 4.0),
                plans.get(Collections.singletonList(new DynamicAction("Stay"))));
        Assert.assertEquals(Arrays.asList(3.0, 3.0),
                plans.get(Collections.singletonList(new DynamicAction("Flip"))));
    }
}

package aima.test.core.unit.probability;

import aima.core.agent.impl.DynamicAction;
import aima.core.probability.mdp.search.POMDPValueIteration;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * @author Donato Meoli
 * @author Samagra Sharma
 * @author Ruediger Lunde
 */
public class POMDPValueIterationTest {
    @Test
    public void test() {
        POMDP pomdp = new POMDP();
        List<POMDPValueIteration.Plan<POMDP.State, POMDP.Action>> plans = new POMDPValueIteration<>(pomdp, 0.01, 2)
                .pomdpValueIteration();
        List<POMDP.State> states = new ArrayList<>(pomdp.states());
        int one = states.indexOf(POMDP.State.ONE);
        // the conditional plans of two actions, each the best one on some belief state, and their upper
        // envelope is the maximum over all the 8 plans of two actions (an action, then one for each percept)
        Assert.assertFalse(plans.isEmpty());
        for (POMDPValueIteration.Plan<POMDP.State, POMDP.Action> p : plans)
            Assert.assertEquals(2, p.getDepth());
        for (int k = 0; k <= 20; k++) {
            double[] b = new double[2];
            b[one] = k / 20.0;
            b[1 - one] = 1 - b[one];
            double best = Double.NEGATIVE_INFINITY, all = Double.NEGATIVE_INFINITY;
            for (POMDPValueIteration.Plan<POMDP.State, POMDP.Action> p : plans)
                best = Math.max(best, dot(p.getUtilities(), b));
            for (POMDP.Action first : POMDP.Action.values())
                for (POMDP.Action ifZero : POMDP.Action.values())
                    for (POMDP.Action ifOne : POMDP.Action.values())
                        all = Math.max(all, dot(twoSteps(pomdp, states, first, ifZero, ifOne), b));
            Assert.assertEquals(all, best, 1e-12);
        }
    }

    private static double dot(double[] alpha, double[] b) {
        return alpha[0] * b[0] + alpha[1] * b[1];
    }

    /**
     * The utility vector of the plan [first, ZERO: [ifZero], ONE: [ifOne]] by Equation 17.18 with
     * R(s, a, s') = R(s) and gamma = 1: alpha_[a](s) = R(s) + sum_s' P(s' | s, a) R(s'), then
     * alpha(s) = R(s) + sum_s' P(s' | s, first) sum_e P(e | s') alpha_[a_e](s').
     */
    private static double[] twoSteps(POMDP pomdp, List<POMDP.State> states, POMDP.Action first, POMDP.Action ifZero,
            POMDP.Action ifOne) {
        double[][] last = new double[2][2];
        for (int a = 0; a < 2; a++)
            for (int i = 0; i < 2; i++) {
                last[a][i] = pomdp.reward(states.get(i));
                for (int j = 0; j < 2; j++)
                    last[a][i] += pomdp.transitionProbability(states.get(j), states.get(i), a == 0 ? ifZero : ifOne)
                            * pomdp.reward(states.get(j));
            }
        double[] alpha = new double[2];
        for (int i = 0; i < 2; i++) {
            alpha[i] = pomdp.reward(states.get(i));
            for (int j = 0; j < 2; j++)
                for (int e = 0; e < 2; e++) {
                    int chosen = states.get(e) == POMDP.State.ZERO ? 0 : 1;
                    alpha[i] += pomdp.transitionProbability(states.get(j), states.get(i), first)
                            * pomdp.sensorModel(states.get(e), states.get(j)) * last[chosen][j];
                }
        }
        return alpha;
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
        List<POMDPValueIteration.Plan<Integer, DynamicAction>> plans = new POMDPValueIteration<>(pomdp, 0, 2)
                .pomdpValueIteration();
        Assert.assertEquals(1, plans.size());
        Assert.assertEquals(2, plans.get(0).getDepth());
        Assert.assertArrayEquals(new double[] { 1.75 }, plans.get(0).getUtilities(), 1e-12);
    }

    @Test
    public void testDeterministicTransitionsAndAPerfectSensor() {
        // with probabilities 0 and 1 a plan has the utility of the states it
        // visits: from 0, Stay gives 1 + 1 and Flip 1 + 2; from 1, Stay gives
        // 2 + 2 and Flip 2 + 1
        DeterministicPOMDP pomdp = new DeterministicPOMDP(2, 1.0, "Stay", "Flip");
        List<POMDPValueIteration.Plan<Integer, DynamicAction>> plans = new POMDPValueIteration<>(pomdp, 0, 1)
                .pomdpValueIteration();
        // by decreasing utility in state 0
        Assert.assertEquals(2, plans.size());
        Assert.assertEquals(new DynamicAction("Flip"), plans.get(0).getAction());
        Assert.assertArrayEquals(new double[] { 3, 3 }, plans.get(0).getUtilities(), 1e-12);
        Assert.assertEquals(new DynamicAction("Stay"), plans.get(1).getAction());
        Assert.assertArrayEquals(new double[] { 2, 4 }, plans.get(1).getUtilities(), 1e-12);
    }
}

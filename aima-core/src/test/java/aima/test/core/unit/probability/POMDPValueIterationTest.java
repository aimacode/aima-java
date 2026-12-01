package aima.test.core.unit.probability;

import aima.core.probability.mdp.search.POMDPValueIteration;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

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
}

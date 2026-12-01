package aima.core.environment.map;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 4.23,
 * section 4.5.3.<br>
 * <br>
 * The one-dimensional state space of the LRTA* example: six states in a row,
 * each step costs 1, and each state carries the estimate of the cost to reach
 * the goal that LRTA* starts from (one_dim_state_space of aima-python).
 *
 * @author Donato Meoli
 */
public class OneDimensionalStateSpace extends ExtendableMap {

	public static final String STATE_1 = "State_1";
	public static final String STATE_2 = "State_2";
	public static final String STATE_3 = "State_3";
	public static final String STATE_4 = "State_4";
	public static final String STATE_5 = "State_5";
	public static final String STATE_6 = "State_6";

	private static final java.util.Map<String, Double> LEAST_COSTS = new HashMap<>();

	static {
		LEAST_COSTS.put(STATE_1, 8.0);
		LEAST_COSTS.put(STATE_2, 9.0);
		LEAST_COSTS.put(STATE_3, 2.0);
		LEAST_COSTS.put(STATE_4, 2.0);
		LEAST_COSTS.put(STATE_5, 4.0);
		LEAST_COSTS.put(STATE_6, 3.0);
	}

	public OneDimensionalStateSpace() {
		initMap(this);
	}

	/** Initializes a map with the six states, from left to right, 1 apart. */
	public static void initMap(ExtendableMap map) {
		map.clear();
		String[] states = { STATE_1, STATE_2, STATE_3, STATE_4, STATE_5, STATE_6 };
		for (int i = 0; i + 1 < states.length; i++)
			map.addBidirectionalLink(states[i], states[i + 1], 1.0);
		for (int i = 0; i < states.length; i++)
			map.setPosition(states[i], i, 0);
	}

	/**
	 * Returns the neighbors of a state with the right one first, as the actions
	 * Right and Left of aima-python; LRTA* takes the first of the actions of
	 * equal cost, so at State_3, where both neighbors are still unexplored and
	 * cost h(State_3), it moves right as in Figure 4.23.
	 */
	@Override
	public List<String> getPossibleNextLocations(String location) {
		List<String> result = super.getPossibleNextLocations(location);
		Collections.reverse(result);
		return result;
	}

	/** The estimate of the cost to the goal of a state, as in Figure 4.23. */
	public static double leastCost(String state) {
		return LEAST_COSTS.get(state);
	}
}

package aima.core.environment.wumpusworld;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Exercise 13.31.<br>
 * <br>
 * A hybrid wumpus agent that, when no unvisited room is provably safe, takes
 * the risk with the least probability of death, computed as in Section 13.6:
 * the pits are independent a priori, each with probability pitProbability
 * (except in [1,1]), the wumpus is equally likely in every room but [1,1], and
 * the posterior of a pit sums the prior of the pit configurations of the
 * frontier that agree with the breezes perceived, while that of the wumpus
 * counts the rooms that agree with the stenches. The logical part is that of
 * {@link OneCNFWumpusAgent} with the extra symbols, i.e., everything the
 * percepts entail.
 *
 * @author Donato Meoli
 */
public class ProbabilisticWumpusAgent extends OneCNFWumpusAgent {
	private final double pitProbability;

	public ProbabilisticWumpusAgent(int dim, double pitProbability) {
		super(dim, true);
		this.pitProbability = pitProbability;
	}

	/** P(pit or wumpus) for every room, given the percepts. */
	public Map<Room, Double> danger() {
		Models models = models(dim, belief);
		double[] weights = new double[models.pitModels.size()];
		double total = 0;
		for (int k = 0; k < weights.length; k++) {
			weights[k] = 1;
			for (boolean v : models.pitModels.get(k))
				weights[k] *= v ? pitProbability : 1 - pitProbability;
			total += weights[k];
		}
		Map<Room, Double> result = new LinkedHashMap<>();
		for (Room r : rooms(dim)) {
			double pit;
			int i = models.pits.indexOf(r);
			if (i >= 0) {
				pit = 0;
				for (int k = 0; k < weights.length; k++)
					if (models.pitModels.get(k)[i])
						pit += weights[k];
				pit /= total;
			} else {
				Boolean known = belief.pits.get(r);
				pit = known == null ? pitProbability : known ? 1 : 0;
			}
			double wumpus = models.wumpusRooms.contains(r) ? 1.0 / models.wumpusRooms.size() : 0;
			result.put(r, 1 - (1 - pit) * (1 - wumpus));
		}
		return result;
	}

	@Override
	protected Room chooseRisk(List<Room> candidates) {
		Map<Room, Double> danger = danger();
		Room best = candidates.get(0);
		for (Room r : candidates)
			if (danger.get(r) < danger.get(best))
				best = r;
		return best;
	}
}

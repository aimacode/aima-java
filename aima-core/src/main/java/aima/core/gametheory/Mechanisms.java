package aima.core.gametheory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 18.4.<br>
 * <br>
 * Mechanisms for multiagent interaction: the sealed-bid second-price
 * (Vickrey) auction, in which bidding one's true value is a dominant strategy;
 * the contract net protocol for the allocation of tasks (Section 18.4.1), in
 * which a manager announces each task and awards it to the best bidder; and
 * Rubinstein's alternating offers bargaining (Section 18.4.4) over the split
 * of a pie of size 1.
 *
 * @author Donato Meoli
 */
public class Mechanisms {

	private Mechanisms() {
	}

	/**
	 * The Vickrey auction with no reserve price.
	 *
	 * @see #vickreyAuction(List, double)
	 */
	public static <B> Pair<B, Double> vickreyAuction(List<Pair<B, Double>> bids) {
		return vickreyAuction(bids, 0);
	}

	/**
	 * A sealed-bid second-price auction (Section 18.4): a bid below the reserve
	 * price of the seller is not taken, and the highest bidder wins and pays the
	 * second highest bid, but never less than the reserve; so a single bidder
	 * pays the reserve price.
	 *
	 * @param bids
	 *            the pairs (bidder, bid).
	 * @param reserve
	 *            the reserve price of the seller.
	 * @return the highest bidder (the first one in case of ties) and the price
	 *         it pays, or null if no bid reaches the reserve price, i.e.,
	 *         nothing is sold.
	 */
	public static <B> Pair<B, Double> vickreyAuction(List<Pair<B, Double>> bids, double reserve) {
		Pair<B, Double> winner = null;
		List<Double> ranked = new ArrayList<>();
		for (Pair<B, Double> b : bids) {
			if (b.getSecond() < reserve) {
				continue;
			}
			if (winner == null || b.getSecond() > winner.getSecond()) {
				winner = b;
			}
			ranked.add(b.getSecond());
		}
		if (winner == null) {
			return null;
		}
		ranked.sort(Collections.reverseOrder());
		double price = ranked.size() > 1 ? Math.max(reserve, ranked.get(1)) : reserve;
		return new Pair<>(winner.getFirst(), price);
	}

	/**
	 * The contract net protocol with bids as costs: the lowest bid wins.
	 *
	 * @see #contractNet(List, List, BiFunction, boolean)
	 */
	public static <T, A> Map<T, Pair<A, Double>> contractNet(List<T> tasks, List<A> agents,
			BiFunction<A, T, Double> bid) {
		return contractNet(tasks, agents, bid, true);
	}

	/**
	 * The contract net protocol: for each task every agent bids (null if it
	 * cannot or will not do it), and the task goes to the best bid, the lowest
	 * if the bids are costs, the highest otherwise (the first agent in case of
	 * ties).
	 *
	 * @return for each task, the agent awarded and its bid, or null if nobody
	 *         bid.
	 */
	public static <T, A> Map<T, Pair<A, Double>> contractNet(List<T> tasks, List<A> agents,
			BiFunction<A, T, Double> bid, boolean costs) {
		Map<T, Pair<A, Double>> allocation = new LinkedHashMap<>();
		for (T task : tasks) {
			Pair<A, Double> award = null;
			for (A agent : agents) {
				Double b = bid.apply(agent, task);
				if (b != null && (award == null
						|| (costs ? b < award.getSecond() : b > award.getSecond()))) {
					award = new Pair<>(agent, b);
				}
			}
			allocation.put(task, award);
		}
		return allocation;
	}

	/**
	 * @return the shares of the first proposer A and of B in the unique
	 *         subgame perfect equilibrium of the alternating offers game, with
	 *         discount factors in [0, 1): A keeps (1 - &gamma;<sub>B</sub>) /
	 *         (1 - &gamma;<sub>A</sub> &gamma;<sub>B</sub>).
	 */
	public static double[] alternatingOffersBargaining(double discountA, double discountB) {
		double shareA = (1 - discountB) / (1 - discountA * discountB);
		return new double[] { shareA, 1 - shareA };
	}
}

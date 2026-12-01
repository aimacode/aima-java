package aima.core.gametheory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 18.4.<br>
 * <br>
 * Voting procedures, which make a collective decision from the preferences of
 * the voters, each a ballot ranking the candidates from the most to the least
 * preferred: plurality voting, the Borda count and the Condorcet winner, which
 * beats every other candidate in a pairwise majority vote and may not exist
 * (Condorcet's paradox). Ties go to the candidate that appears first in the
 * ballots, and no ballots elect nobody (null, or empty for the Condorcet
 * winner), a case the book does not discuss.
 *
 * @author Donato Meoli
 */
public class SocialChoice {

	private SocialChoice() {
	}

	/**
	 * @return the candidate ranked first by the most voters.
	 */
	public static <T> T pluralityWinner(List<List<T>> preferences) {
		List<T> candidates = new ArrayList<>();
		Map<T, Integer> firsts = new HashMap<>();
		for (List<T> ballot : preferences) {
			T first = ballot.get(0);
			if (!firsts.containsKey(first)) {
				candidates.add(first);
			}
			firsts.merge(first, 1, Integer::sum);
		}
		return best(candidates, firsts);
	}

	/**
	 * @return the winner of the Borda count: with k candidates, each voter
	 *         gives k points to its first choice, k - 1 to the second, down to
	 *         1 to the last.
	 */
	public static <T> T bordaWinner(List<List<T>> preferences) {
		List<T> candidates = new ArrayList<>();
		Map<T, Integer> scores = new HashMap<>();
		for (List<T> ballot : preferences) {
			for (int rank = 0; rank < ballot.size(); rank++) {
				T c = ballot.get(rank);
				if (!scores.containsKey(c)) {
					candidates.add(c);
				}
				scores.merge(c, ballot.size() - rank, Integer::sum);
			}
		}
		return best(candidates, scores);
	}

	/**
	 * @return the candidate that beats every other one in a pairwise majority
	 *         vote, or empty if there is none.
	 */
	public static <T> Optional<T> condorcetWinner(List<List<T>> preferences) {
		if (preferences.isEmpty()) {
			return Optional.empty();
		}
		List<T> candidates = preferences.get(0);
		for (T a : candidates) {
			boolean beatsAll = true;
			for (T b : candidates) {
				if (!a.equals(b)) {
					int votes = 0;
					for (List<T> ballot : preferences) {
						if (ballot.indexOf(a) < ballot.indexOf(b)) {
							votes++;
						}
					}
					if (votes <= preferences.size() / 2.0) {
						beatsAll = false;
						break;
					}
				}
			}
			if (beatsAll) {
				return Optional.of(a);
			}
		}
		return Optional.empty();
	}

	private static <T> T best(List<T> candidates, Map<T, Integer> scores) {
		if (candidates.isEmpty()) {
			return null;
		}
		T winner = candidates.get(0);
		for (T c : candidates) {
			if (scores.get(c) > scores.get(winner)) {
				winner = c;
			}
		}
		return winner;
	}
}

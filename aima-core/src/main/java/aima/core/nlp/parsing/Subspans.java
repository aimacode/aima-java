package aima.core.nlp.parsing;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 23.5.<br>
 * <br>
 * SUBSPANS(N) of the 4th-edition CYK-PARSE: the triples (i, j, k) that split
 * a span of the words i..k, 1-based, into i..j and j+1..k, from the shorter
 * spans to the longer, so that the probabilities of the parts are known
 * before those of the whole.
 *
 * @author Donato Meoli
 */
public class Subspans {

	private Subspans() {
	}

	/**
	 * @return the triples (i, j, k) covering a span (i, k) with i &lt;= j &lt;
	 *         k, for the spans of length 2 to N, e.g., (1, 1, 2), (2, 2, 3),
	 *         (1, 1, 3), (1, 2, 3) for N = 3.
	 */
	public static List<int[]> subspan(int N) {
		List<int[]> spans = new ArrayList<>();
		for (int length = 2; length <= N; length++) {
			for (int i = 1; i <= N + 1 - length; i++) {
				int k = i + length - 1;
				for (int j = i; j < k; j++) {
					spans.add(new int[] { i, j, k });
				}
			}
		}
		return spans;
	}
}

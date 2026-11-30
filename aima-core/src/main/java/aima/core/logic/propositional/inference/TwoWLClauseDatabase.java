package aima.core.logic.propositional.inference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * The clause database of {@link CDCL}, with the lazy data structure of the two
 * watched literals (M. W. Moskewicz, C. F. Madigan, Y. Zhao, L. Zhang and S.
 * Malik, "Chaff: Engineering an Efficient SAT Solver", DAC 2001), as
 * TwoWLClauseDatabase of aima-python. Each clause of two or more literals
 * watches two of them, kept in its first two positions, and is visited only
 * when one of the two becomes false: until then at most n - 2 of its literals
 * are false, so it can be neither unit nor in conflict.<br>
 * <br>
 * A literal is an int, 2 v for the positive literal of the variable v and 2 v
 * + 1 for the negative one; the value of a literal is 1 (true), 0 (false) or -1
 * (unassigned).
 *
 * @author Donato Meoli
 */
public class TwoWLClauseDatabase {

	/** The callback through which propagate assigns a literal. */
	public interface Assigner {
		/**
		 * @param literal
		 *            the literal made true.
		 * @param clause
		 *            the index of the unit clause that forces it.
		 */
		void assign(int literal, int clause);
	}

	private final List<int[]> clauses = new ArrayList<>();
	// watches.get(l): the clauses watching the literal l
	private final List<List<Integer>> watches = new ArrayList<>();

	public TwoWLClauseDatabase(int numberOfVariables) {
		for (int l = 0; l < 2 * numberOfVariables; l++)
			watches.add(new ArrayList<>());
	}

	public static int literal(int variable, boolean positive) {
		return 2 * variable + (positive ? 0 : 1);
	}

	public static int variable(int literal) {
		return literal >> 1;
	}

	public static boolean isPositive(int literal) {
		return (literal & 1) == 0;
	}

	public static int negate(int literal) {
		return literal ^ 1;
	}

	/**
	 * Adds a clause (with no repeated literals), whose first two literals
	 * become the watched ones, and returns its index. A clause of one literal
	 * is stored but not watched: the solver assigns it at level 0.
	 */
	public int add(int[] clause) {
		int index = clauses.size();
		clauses.add(clause);
		if (clause.length >= 2) {
			watches.get(clause[0]).add(index);
			watches.get(clause[1]).add(index);
		}
		return index;
	}

	public int[] getClause(int index) {
		return clauses.get(index);
	}

	public int size() {
		return clauses.size();
	}

	/** The indices of the clauses watching the literal. */
	public List<Integer> getWatching(int literal) {
		return Collections.unmodifiableList(watches.get(literal));
	}

	public int getFirstWatched(int index) {
		return clauses.get(index)[0];
	}

	public int getSecondWatched(int index) {
		int[] c = clauses.get(index);
		return c.length >= 2 ? c[1] : c[0];
	}

	/**
	 * Visits the clauses watching the literal that has just become false: each
	 * of them either finds a new literal to watch, not false, or is unit, and
	 * then its other watched literal is assigned through the assigner, or is in
	 * conflict.
	 *
	 * @param falsified
	 *            the literal that has just become false.
	 * @param value
	 *            the value of a literal: 1, 0 or -1.
	 * @param assigner
	 *            called for every literal forced by a unit clause.
	 * @return the index of a clause in conflict, or -1.
	 */
	public int propagate(int falsified, IntUnaryOperator value, Assigner assigner) {
		List<Integer> ws = watches.get(falsified);
		int i = 0;
		int j = 0;
		int conflict = -1;
		while (i < ws.size()) {
			int ci = ws.get(i++);
			int[] c = clauses.get(ci);
			// keep the falsified literal in the second position
			if (c[0] == falsified) {
				c[0] = c[1];
				c[1] = falsified;
			}
			// the clause is already true
			if (value.applyAsInt(c[0]) == 1) {
				ws.set(j++, ci);
				continue;
			}
			// look for a new literal to watch, not false
			boolean found = false;
			for (int k = 2; k < c.length; k++) {
				if (value.applyAsInt(c[k]) != 0) {
					c[1] = c[k];
					c[k] = falsified;
					watches.get(c[1]).add(ci);
					found = true;
					break;
				}
			}
			if (found)
				continue;
			ws.set(j++, ci);
			if (value.applyAsInt(c[0]) == 0) {
				// every literal is false: a conflict
				conflict = ci;
				while (i < ws.size())
					ws.set(j++, ws.get(i++));
				break;
			}
			// the clause is unit
			assigner.assign(c[0], ci);
		}
		ws.subList(j, ws.size()).clear();
		return conflict;
	}
}

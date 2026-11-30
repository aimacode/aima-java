package aima.core.logic.propositional.inference;

import java.util.List;

/**
 * The restart policy of {@link CDCL}: after each conflict it decides whether
 * the solver abandons its current assignments (keeping the learnt clauses and
 * the VSIDS scores) and starts again from decision level 0. The strategies of
 * aima-python are in {@link RestartStrategies}.
 *
 * @author Donato Meoli
 */
public interface RestartStrategy {

	/**
	 * @param conflicts
	 *            the number of conflicts found so far.
	 * @param restarts
	 *            the number of restarts so far, plus 1.
	 * @param queueLbd
	 *            the literal block distances of the clauses learnt since the
	 *            last restart.
	 * @param sumLbd
	 *            the sum of the literal block distances of all the learnt
	 *            clauses.
	 * @return true if the solver has to restart.
	 */
	boolean restart(int conflicts, int restarts, List<Integer> queueLbd, int sumLbd);
}

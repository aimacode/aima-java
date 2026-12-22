package aima.core.search.csp.solver.inference;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import aima.core.search.csp.*;

/**
 * 
 * Artificial Intelligence A Modern Approach (3rd Ed.): Figure 6.3, Page 209.<br>
 * <br>
 * 
 * <pre>
 * <code>
 * function AC-3(csp) returns false if an inconsistency is found and true otherwise
 *    inputs: csp, a binary CSP with components (X, D, C)
 *    local variables: queue, a queue of arcs, initially all the arcs in csp
 *    while queue is not empty do
 *       (Xi, Xj) = REMOVE-FIRST(queue)
 *       if REVISE(csp, Xi, Xj) then
 *          if size of Di = 0 then return false
 *             for each Xk in Xi.NEIGHBORS - {Xj} do
 *                add (Xk, Xi) to queue
 *    return true
 * 
 * function REVISE(csp, Xi, Xj) returns true iff we revise the domain of Xi
 *    revised = false
 *    for each x in Di do
 *       if no value y in Dj allows (x ,y) to satisfy the constraint between Xi and Xj then
 *          delete x from Di
 *          revised = true
 *    return revised
 * </code>
 * </pre>
 * 
 * Figure 6.3 The arc-consistency algorithm AC-3. After applying AC-3, either
 * every arc is arc-consistent, or some variable has an empty domain, indicating
 * that the CSP cannot be solved. The name "AC-3" was used by the algorithm's
 * inventor (Mackworth, 1977) because it's the third version developed in the
 * paper.<br>
 * <br>
 * In the 4th edition the algorithm is Figure 6.3 too. Used as inference of
 * {@link aima.core.search.csp.solver.FlexibleBacktrackingSolver}, the strategy
 * is MAC (maintaining arc consistency, 4th edition Section 6.3.2, mac in
 * aima-python): after each assignment Xi = x the domain of Xi is reduced to
 * {x} and AC-3 is run starting from the arcs (Xj, Xi), see
 * {@link #apply(CSP, Assignment, Variable)}.<br>
 * <br>
 * The queue holds variables instead of arcs: when a variable Xj is taken from
 * the queue, all the arcs (Xi, Xj) are revised. An {@link ArcHeuristic}
 * chooses the variable to pop among the queued ones (by default in FIFO order,
 * dom_j_up as in aima-python is also available), and {@link #getChecks()}
 * counts the consistency checks, as aima-python does to compare AC-3 with
 * AC-3b and AC-4.
 * 
 * @author Ruediger Lunde
 * @author Donato Meoli
 */
public class AC3Strategy<VAR extends Variable, VAL> implements InferenceStrategy<VAR, VAL> {

	private final ArcHeuristic<VAR, VAL> heuristic;
	private int checks;

	/** Creates an AC-3 strategy which pops the variables in FIFO order. */
	public AC3Strategy() {
		this(ArcHeuristic.noArcHeuristic());
	}

	/** Creates an AC-3 strategy which pops the variables as the heuristic says. */
	public AC3Strategy(ArcHeuristic<VAR, VAL> heuristic) {
		this.heuristic = heuristic;
	}

	/** Returns the number of consistency checks performed since the creation of this strategy. */
	public int getChecks() {
		return checks;
	}

	/**
	 * Makes a CSP consisting of binary constraints arc-consistent.
	 * 
	 * @return An object which indicates success/failure and contains data to
	 *         undo the operation.
	 */
	public InferenceLog<VAR, VAL> apply(CSP<VAR, VAL> csp) {
		VariableQueue queue = new VariableQueue();
		csp.getVariables().forEach(queue::add);
		DomainLog<VAR, VAL> log = new DomainLog<>();
		reduceDomains(queue, csp, log);
		return log.compactify();
	}

	/**
	 * Reduces the domain of the specified variable to the specified value and
	 * reestablishes arc-consistency. It is assumed that the provided CSP was
	 * arc-consistent before the call.
	 * 
	 * @return An object which indicates success/failure and contains data to
	 *         undo the operation.
	 */
	public InferenceLog<VAR, VAL> apply(CSP<VAR, VAL> csp, Assignment<VAR, VAL> assignment, VAR var) {
		Domain<VAL> domain = csp.getDomain(var);
		VAL value = assignment.getValue(var);
		assert domain.contains(value);
		DomainLog<VAR, VAL> log = new DomainLog<>();
		if (domain.size() > 1) {
			VariableQueue queue = new VariableQueue();
			queue.add(var);
			log.storeDomainFor(var, domain);
			csp.setDomain(var, new Domain<>(value));
			reduceDomains(queue, csp, log);
		}
		return log.compactify();
	}

	/**
	 * For efficiency reasons the queue manages updated variables vj whereas the original AC3
	 * manages neighbor arcs (vi, vj). Constraints which are not binary are ignored.
	 */
	private void reduceDomains(VariableQueue queue, CSP<VAR, VAL> csp, DomainLog<VAR, VAL> log) {
		while (!queue.isEmpty()) {
			VAR var = queue.remove(csp);
			for (Constraint<VAR, VAL> constraint : csp.getConstraints(var)) {
				VAR neighbor = csp.getNeighbor(var, constraint);
				if (neighbor != null && revise(neighbor, var, constraint, csp, log)) {
					if (csp.getDomain(neighbor).isEmpty()) {
						log.setEmptyDomainFound(true);
						log.addConflictSet(var, log.getConflictSet(neighbor));
						return;
					}
					log.addConflict(neighbor, var);
					queue.add(neighbor);
				}
			}
		}
	}

	/**
	 * REVISE of AC-3 on its own: removes from the domain of xi the values with no
	 * support in the domain of xj under the binary constraints between them, and
	 * leaves the domain of xj as it is.
	 *
	 * @return true if the domain of xi was reduced.
	 */
	public boolean revise(CSP<VAR, VAL> csp, VAR xi, VAR xj) {
		boolean revised = false;
		for (Constraint<VAR, VAL> constraint : csp.getConstraints(xi)) {
			if (xj.equals(csp.getNeighbor(xi, constraint)))
				revised |= revise(xi, xj, constraint, csp, new DomainLog<>());
		}
		return revised;
	}

	/**
	 * Establishes arc-consistency for (xi, xj).
	 * @return value true if the domain of xi was reduced.
	 */
	private boolean revise(VAR xi, VAR xj, Constraint<VAR, VAL> constraint,
			CSP<VAR, VAL> csp, DomainLog<VAR, VAL> log) {
		Domain<VAL> currDomain = csp.getDomain(xi);
		List<VAL> newValues = new ArrayList<>(currDomain.size());
		Assignment<VAR, VAL> assignment = new Assignment<>();
		for (VAL vi : currDomain) {
			assignment.add(xi, vi);
			for (VAL vj : csp.getDomain(xj)) {
				assignment.add(xj, vj);
				checks++;
				if (constraint.isSatisfiedWith(assignment)) {
					newValues.add(vi);
					break;
				}
			}
		}
		if (newValues.size() < currDomain.size()) {
			log.storeDomainFor(xi, csp.getDomain(xi));
			csp.setDomain(xi, new Domain<>(newValues));
			return true;
		}
		return false;
	}

	/** A queue of variables without duplicates, popped as the heuristic says. */
	private class VariableQueue {
		private final List<VAR> queue = new ArrayList<>();
		private final Set<VAR> elements = new HashSet<>();

		void add(VAR var) {
			if (elements.add(var))
				queue.add(var);
		}

		VAR remove(CSP<VAR, VAL> csp) {
			VAR result = queue.remove(heuristic.select(csp, queue));
			elements.remove(result);
			return result;
		}

		boolean isEmpty() {
			return queue.isEmpty();
		}
	}
}

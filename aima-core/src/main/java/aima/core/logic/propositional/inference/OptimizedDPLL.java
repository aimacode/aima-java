package aima.core.logic.propositional.inference;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.util.Tasks;
import aima.core.util.datastructure.Pair;

/**
 * A version of DPLL (Figure 7.17) that drops the clauses already true in the
 * model on each call and updates the model in place.
 * 
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ruediger Lunde
 */
public class OptimizedDPLL extends DPLL {

	/** DPLL as in the book: it branches on the first symbol, tried true. */
	public OptimizedDPLL() {
		super();
	}

	/** DPLL branching with the given heuristic (see {@link BranchingHeuristics}). */
	public OptimizedDPLL(BranchingHeuristic branchingHeuristic) {
		super(branchingHeuristic);
	}

	/**
	 * DPLL(clauses, symbols, model)<br>
	 * 
	 * @param clauses
	 *            the set of clauses.
	 * @param symbols
	 *            a list of unassigned symbols.
	 * @param model
	 *            contains the values for assigned symbols.
	 * @return true if the model is satisfiable under current assignments, false
	 *         otherwise.
	 */
	@Override
	public boolean dpll(Set<Clause> clauses, List<PropositionSymbol> symbols, Model model) {
		// if every clause in clauses is true in model then return true
		// if some clause in clauses is false in model then return false
		// NOTE: for optimization reasons we only want to determine the
		// values of clauses once on each call to dpll
		boolean allTrue = true;			
		Set<Clause> unknownClauses = new LinkedHashSet<>();
		for (Clause c : clauses) {
			Boolean value = model.determineValue(c);
			if (!Boolean.TRUE.equals(value)) {
				allTrue = false;
				if (Boolean.FALSE.equals(value)) {					
					return false;
				}				
				unknownClauses.add(c);
			}
		}
		if (allTrue) {
			satisfyingModel = copyOf(model);
			return true;
		} else if (Tasks.currIsCancelled())
			return false;
		
		// NOTE: Performance Optimization -
		// Going forward, algorithm can ignore clauses that are already 
		// known to be true (reduces overhead on recursive calls and simplifies
		// findPureSymbols() and findUnitClauses() logic as they can
		// always assume unknown).
		clauses = unknownClauses;

		// P, value <- FIND-PURE-SYMBOL(symbols, clauses, model)
		Pair<PropositionSymbol, Boolean> pAndValue = findPureSymbol(symbols, clauses, model);
		// if P is non-null then
		if (pAndValue != null) {
			// return DPLL(clauses, symbols - P, model U {P = value})
			return callDPLL(clauses, minus(symbols, pAndValue.getFirst()), model, 
					pAndValue.getFirst(), pAndValue.getSecond()); 
		}

		// P, value <- FIND-UNIT-CLAUSE(clauses, model)
		pAndValue = findUnitClause(clauses, model);
		// if P is non-null then
		if (pAndValue != null) {
			// return DPLL(clauses, symbols - P, model U {P = value})
			return callDPLL(clauses, minus(symbols, pAndValue.getFirst()), model, 
					pAndValue.getFirst(), pAndValue.getSecond());
		}

		// P <- FIRST(symbols); rest <- REST(symbols)
		// (P and the value tried first come from the branching heuristic;
		// the clauses left here are all unknown)
		pAndValue = branchingHeuristic.choose(symbols, clauses);
		PropositionSymbol p = pAndValue.getFirst();
		boolean value = pAndValue.getSecond();
		List<PropositionSymbol> rest = minus(symbols, p);
		// return DPLL(clauses, rest, model U {P = true}) or
		// ...... DPLL(clauses, rest, model U {P = false})
		return callDPLL(clauses, rest, model, p, value)
				|| callDPLL(clauses, rest, model, p, !value);
	}

	
	//
	// PROTECTED
	//
	
	protected boolean callDPLL(Set<Clause> clauses, List<PropositionSymbol> symbols,
			Model model, PropositionSymbol p, boolean value) {
		// We update the model in place with the assignment p=value,
		boolean result = dpll(clauses, symbols, model.unionInPlace(p, value));
		// as backtracking can occur during the recursive calls we
		// need to remove the assigned value before we pop back out from this
		// call.
		model.remove(p);
		return result;
	}

	/**
	 * AIMA3e p.g. 260:<br>
	 * <quote><i>Pure symbol heuristic:</i> A <b>pure symbol</b> is a symbol
	 * that always appears with the same "sign" in all clauses. For example, in
	 * the three clauses (A | ~B), (~B | ~C), and (C | A), the symbol A is pure
	 * because only the positive literal appears, B is pure because only the
	 * negative literal appears, and C is impure. It is easy to see that if a
	 * sentence has a model, then it has a model with the pure symbols assigned
	 * so as to make their literals true, because doing so can never make a
	 * clause false. Note that, in determining the purity of a symbol, the
	 * algorithm can ignore clauses that are already known to be true in the
	 * model constructed so far. For example, if the model contains B=false,
	 * then the clause (~B | ~C) is already true, and in the remaining clauses C
	 * appears only as a positive literal; therefore C becomes pure.</quote>
	 * 
	 * @param symbols
	 *            a list of currently unassigned symbols in the model (to be
	 *            checked if pure or not).
	 * @return a proposition symbol and value pair identifying a pure symbol and
	 *         a value to be assigned to it, otherwise null if no pure symbol
	 *         can be identified.
	 */
	protected Pair<PropositionSymbol, Boolean> findPureSymbol(
			List<PropositionSymbol> symbols, Set<Clause> clauses, Model model) {
		Pair<PropositionSymbol, Boolean> result = null;

		Set<PropositionSymbol> symbolsToKeep = new HashSet<>(symbols);
		// Collect up possible positive and negative candidate sets of pure
		// symbols
		Set<PropositionSymbol> candidatePurePositiveSymbols = new HashSet<>();
		Set<PropositionSymbol> candidatePureNegativeSymbols = new HashSet<>();
		for (Clause c : clauses) {
			// Algorithm can ignore clauses that are already known to be true
			// NOTE: no longer need to do this here as we remove, true clauses
			// up front in the dpll call (as an optimization)

			// Collect possible candidates, removing all candidates that are
			// not part of the input list of symbols to be considered.
			for (PropositionSymbol p : c.getPositiveSymbols()) {
				if (symbolsToKeep.contains(p)) {
					candidatePurePositiveSymbols.add(p);
				}
			}
			for (PropositionSymbol n : c.getNegativeSymbols()) {
				if (symbolsToKeep.contains(n)) {
					candidatePureNegativeSymbols.add(n);
				}
			}
		}

		// Determine the overlap/intersection between the positive and negative
		// candidates
		for (PropositionSymbol s : symbolsToKeep) {
			// Remove the non-pure symbols
			if (candidatePurePositiveSymbols.contains(s) && candidatePureNegativeSymbols.contains(s)) {
				candidatePurePositiveSymbols.remove(s);
				candidatePureNegativeSymbols.remove(s);
			}
		}

		// We have an implicit preference for positive pure symbols
		if (candidatePurePositiveSymbols.size() > 0) {
			result = new Pair<>(candidatePurePositiveSymbols.iterator().next(), true);
		} // We have a negative pure symbol
		else if (candidatePureNegativeSymbols.size() > 0) {
			result = new Pair<>(candidatePureNegativeSymbols.iterator().next(), false);
		}

		return result;
	}

	/**
	 * AIMA3e p.g. 260:<br>
	 * <quote><i>Unit clause heuristic:</i> A <b>unit clause</b> was defined
	 * earlier as a clause with just one literal. In the context of DPLL, it
	 * also means clauses in which all literals but one are already assigned
	 * false by the model. For example, if the model contains B = true, then (~B
	 * | ~C) simplifies to ~C, which is a unit clause. Obviously, for this
	 * clause to be true, C must be set to false. The unit clause heuristic
	 * assigns all such symbols before branching on the remainder. One important
	 * consequence of the heuristic is that any attempt to prove (by refutation)
	 * a literal that is already in the knowledge base will succeed immediately.
	 * Notice also that assigning one unit clause can create another unit clause
	 * - for example, when C is set to false, (C | A) becomes a unit clause,
	 * causing true to be assigned to A. This "cascade" of forced assignments is
	 * called <b>unit propagation</b>. It resembles the process of forward
	 * chaining with definite clauses, and indeed, if the CNF expression
	 * contains only definite clauses then DPLL essentially replicates forward
	 * chaining.</quote>
	 *
	 * @return a proposition symbol and value pair identifying a unit clause and
	 *         a value to be assigned to it, otherwise null if no unit clause
	 *         can be identified.
	 */
	protected Pair<PropositionSymbol, Boolean> findUnitClause(
			Set<Clause> clauses, Model model) {
		Pair<PropositionSymbol, Boolean> result = null;

		for (Clause c : clauses) {
			// if clauses value is currently unknown
			// (i.e. means known literals are false)
			// NOTE: no longer need to perform this check
			// as only clauses with unknown values will
			// be passed to this routine from dpll as it
			// removes known ones up front.
			Literal unassigned = null;
			// Default definition of a unit clause is a clause
			// with just one literal
			if (c.isUnitClause()) {
				unassigned = c.getLiterals().iterator().next();
			} else {
				// Also, a unit clause in the context of DPLL, also means a
				// clauseF in which all literals but one are already
				// assigned false by the model.
				// Note: at this point we already know the clause is not
				// true, so just need to determine if the clause has a
				// single unassigned literal
				for (Literal l : c.getLiterals()) {
					Boolean value = model.getValue(l.getAtomicSentence());
					if (value == null) {
						// The first unassigned literal encountered.
						if (unassigned == null) {
							unassigned = l;
						} else {
							// This means we have more than 1 unassigned
							// literal so lets skip
							unassigned = null;
							break;
						}
					}
				}
			}

			// if a value assigned it means we have a single
			// unassigned literal and all the assigned literals
			// are not true under the current model as we were
			// unable to determine a value.
			if (unassigned != null) {
				result = new Pair<>(
						unassigned.getAtomicSentence(),
						unassigned.isPositiveLiteral());
				break;
			}
		}

		return result;
	}
}

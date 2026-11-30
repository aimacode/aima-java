package aima.core.logic.propositional.inference;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import aima.core.logic.propositional.kb.KnowledgeBase;
import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.ast.ComplexSentence;
import aima.core.logic.propositional.parsing.ast.Connective;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses;
import aima.core.logic.propositional.transformations.SymbolCollector;
import aima.core.util.Tasks;
import aima.core.util.datastructure.Pair;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): page 261.<br>
 * <br>
 * 
 * <pre>
 * <code>
 * function DPLL-SATISFIABLE?(s) returns true or false
 *   inputs: s, a sentence in propositional logic.
 *   
 *   clauses &larr; the set of clauses in the CNF representation of s
 *   symbols &larr; a list of the proposition symbols in s
 *   return DPLL(clauses, symbols, {})
 * 
 * --------------------------------------------------------------------------------
 * 
 * function DPLL(clauses, symbols, model) returns true or false
 *   
 *   if every clause in clauses is true in model then return true
 *   if some clause in clauses is false in model then return false
 *   P, value &larr; FIND-PURE-SYMBOL(symbols, clauses, model)
 *   if P is non-null then return DPLL(clauses, symbols - P, model &cup; {P = value})
 *   P, value &larr; FIND-UNIT-CLAUSE(clauses, model)
 *   if P is non-null then return DPLL(clauses, symbols - P, model &cup; {P = value})
 *   P &larr; FIRST(symbols); rest &larr; REST(symbols)
 *   return DPLL(clauses, rest, model &cup; {P = true}) or
 *          DPLL(clauses, rest, model &cup; {P = false})
 * </code>
 * </pre>
 * 
 * Figure 7.17 The DPLL algorithm for checking satisfiability of a sentence in
 * propositional logic. The ideas behind FIND-PURE-SYMBOL and FIND-UNIT-CLAUSE
 * are described in the test; each returns a symbol (or null) and the truth
 * value to assign to that symbol. Like TT-ENTAILS?, DPLL operates over partial
 * models.
 * 
 * <br>
 * The symbol P on which DPLL branches, and the value tried first, are chosen
 * by a {@link BranchingHeuristic}; the default one is the rule of the book
 * (FIRST(symbols), tried true), the others are in {@link BranchingHeuristics}.
 * As a {@link SATSolver}, DPLL returns a (possibly partial) satisfying model.
 * 
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 * @author Mike Stampone
 * @author Ruediger Lunde
 * @author Donato Meoli
 */
public class DPLL implements SatisfiabilityChecker, EntailmentChecker, SATSolver {

	// The rule choosing the symbol P to branch on and the value tried first.
	protected final BranchingHeuristic branchingHeuristic;

	// The model under which the last successful call of dpll found every
	// clause true (used by solve).
	protected Model satisfyingModel = null;

	/** DPLL as in the book: it branches on the first symbol, tried true. */
	public DPLL() {
		this(BranchingHeuristics.NO_BRANCHING);
	}

	/**
	 * DPLL branching with the given heuristic (see
	 * {@link BranchingHeuristics}), which picks the symbol P and the value tried
	 * first among the unassigned symbols, given the clauses whose value is still
	 * unknown.
	 */
	public DPLL(BranchingHeuristic branchingHeuristic) {
		this.branchingHeuristic = branchingHeuristic;
	}

	/**
	 * DPLL-SATISFIABLE?(s)<br>
	 * Checks the satisfiability of a sentence in propositional logic.
	 * 
	 * @param s
	 *            a sentence in propositional logic.
	 * @return true if the sentence is satisfiable, false otherwise.
	 */
	public boolean isSatisfiable(Sentence s) {
		// clauses <- the set of clauses in the CNF representation of s
		Set<Clause> clauses = ConvertToConjunctionOfClauses.apply(s)
				.getClauses();
		// symbols <- a list of the proposition symbols in s
		List<PropositionSymbol> symbols = getPropositionSymbolsInSentence(s);

		// return DPLL(clauses, symbols, {})
		return dpll(clauses, symbols, new Model());
	}

	/**
	 * Determine if KB |= &alpha;, i.e. alpha is entailed by KB.
	 *
	 * @param kb
	 *            a Knowledge Base in propositional logic.
	 * @param alpha
	 *            a propositional sentence.
	 * @return true, if &alpha; is entailed by KB, false otherwise.
	 */
	public boolean isEntailed(KnowledgeBase kb, Sentence alpha) {
		// AIMA3e p.g. 260: kb |= alpha, can be done by testing
		// unsatisfiability of kb & ~alpha.
		Set<Clause>             kbAndNotAlpha = new LinkedHashSet<>();
		Sentence                notQuery      = new ComplexSentence(Connective.NOT, alpha);
		Set<PropositionSymbol>  symbols       = new LinkedHashSet<>();
		List<PropositionSymbol> querySymbols  = new ArrayList<>(SymbolCollector.getSymbolsFrom(notQuery));

		kbAndNotAlpha.addAll(kb.asCNF());
		kbAndNotAlpha.addAll(ConvertToConjunctionOfClauses.apply(notQuery).getClauses());
		symbols.addAll(querySymbols);
		symbols.addAll(kb.getSymbols());

		return !dpll(kbAndNotAlpha, new ArrayList<>(symbols), new Model());
	}

	/**
	 * Solve a given problem in CNF format.
	 * 
	 * @param cnf
	 *            a CNF representation of the problem to be solved.
	 * @return a satisfying (possibly partial) model, or null if the clauses
	 *         cannot be satisfied.
	 */
	@Override
	public Model solve(Set<Clause> cnf) {
		Set<PropositionSymbol> symbols = new LinkedHashSet<>();
		for (Clause c : cnf)
			for (PropositionSymbol p : c.getSymbols())
				if (!p.isAlwaysTrue() && !p.isAlwaysFalse())
					symbols.add(p);
		satisfyingModel = null;
		return dpll(cnf, new ArrayList<>(symbols), new Model()) ? satisfyingModel : null;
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
	public boolean dpll(Set<Clause> clauses, List<PropositionSymbol> symbols,
			Model model) {
		// if every clause in clauses is true in model then return true
		if (everyClauseTrue(clauses, model)) {
			satisfyingModel = copyOf(model);
			return true;
		}

		// if some clause in clauses is false in model then return false
		if (someClauseFalse(clauses, model) || Tasks.currIsCancelled())
			return false;

		// P, value <- FIND-PURE-SYMBOL(symbols, clauses, model)
		Pair<PropositionSymbol, Boolean> pAndValue = findPureSymbol(symbols, clauses, model);
		// if P is non-null then
		if (pAndValue != null) {
			// return DPLL(clauses, symbols - P, model U {P = value})
			return dpll(clauses, minus(symbols, pAndValue.getFirst()),
					model.union(pAndValue.getFirst(), pAndValue.getSecond()));
		}

		// P, value <- FIND-UNIT-CLAUSE(clauses, model)
		pAndValue = findUnitClause(clauses, model);
		// if P is non-null then
		if (pAndValue != null) {
			// return DPLL(clauses, symbols - P, model U {P = value})
			return dpll(clauses, minus(symbols, pAndValue.getFirst()),
					model.union(pAndValue.getFirst(), pAndValue.getSecond()));
		}

		// P <- FIRST(symbols); rest <- REST(symbols)
		// (here P, and the value tried first, come from the branching
		// heuristic, whose default is FIRST and true)
		pAndValue = branch(symbols, clauses, model);
		PropositionSymbol p = pAndValue.getFirst();
		boolean value = pAndValue.getSecond();
		List<PropositionSymbol> rest = minus(symbols, p);
		// return DPLL(clauses, rest, model U {P = true}) or
		// ...... DPLL(clauses, rest, model U {P = false})
		return dpll(clauses, rest, model.union(p, value))
				|| dpll(clauses, rest, model.union(p, !value));
	}

	//
	// PROTECTED:
	//

	// The symbol to branch on, and the value to try first, chosen by the
	// branching heuristic among the clauses whose value is still unknown.
	protected Pair<PropositionSymbol, Boolean> branch(List<PropositionSymbol> symbols,
			Set<Clause> clauses, Model model) {
		// the rule of the book does not look at the clauses
		if (branchingHeuristic == BranchingHeuristics.NO_BRANCHING)
			return branchingHeuristic.choose(symbols, clauses);
		List<Clause> unknownClauses = clauses.stream().filter(c -> model.determineValue(c) == null)
				.collect(Collectors.toList());
		return branchingHeuristic.choose(symbols, unknownClauses);
	}

	// A copy of the model, which dpll may later change in place.
	protected static Model copyOf(Model model) {
		Model copy = new Model();
		for (PropositionSymbol p : model.getAssignedSymbols())
			copy.unionInPlace(p, model.getValue(p));
		return copy;
	}

	// Note: Override this method if you wish to change the initial variable
	// ordering when dpllSatisfiable is called.
	protected List<PropositionSymbol> getPropositionSymbolsInSentence(Sentence s) {
		return new ArrayList<>(SymbolCollector.getSymbolsFrom(s));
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
			if (Boolean.TRUE.equals(model.determineValue(c))) {
				continue;
			}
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
			// Algorithm can ignore clauses that are already known to be true
			if (Boolean.TRUE.equals(model.determineValue(c))) {
				continue;
			}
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
				result = new Pair<>(unassigned.getAtomicSentence(), unassigned.isPositiveLiteral());
				break;
			}
		}

		return result;
	}
	
	protected boolean everyClauseTrue(Set<Clause> clauses, Model model) {
		return model.satisfies(clauses);
	}

	protected boolean someClauseFalse(Set<Clause> clauses, Model model) {
		for (Clause c : clauses) {
			// Only 1 needs to be false
			if (Boolean.FALSE.equals(model.determineValue(c))) {
				return true;
			}
		}
		return false;
	}

	// symbols - P
	protected List<PropositionSymbol> minus(List<PropositionSymbol> symbols,
			PropositionSymbol p) {
		return symbols.stream().filter(sym -> !p.equals(sym)).collect(Collectors.toList());
	}
}
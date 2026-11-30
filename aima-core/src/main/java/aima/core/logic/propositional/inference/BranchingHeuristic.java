package aima.core.logic.propositional.inference;

import java.util.Collection;
import java.util.List;

import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.util.datastructure.Pair;

/**
 * The branching rule of DPLL (Figure 7.17): the symbol on which DPLL branches,
 * once neither a pure symbol nor a unit clause is left, and the value it tries
 * first. The implementations of aima-python are in {@link BranchingHeuristics}.
 *
 * @author Donato Meoli
 */
public interface BranchingHeuristic {

	/**
	 * @param symbols
	 *            the symbols not yet assigned (never empty).
	 * @param clauses
	 *            the clauses whose value is still unknown in the model.
	 * @return the symbol to branch on and the value to try first.
	 */
	Pair<PropositionSymbol, Boolean> choose(List<PropositionSymbol> symbols, Collection<Clause> clauses);
}

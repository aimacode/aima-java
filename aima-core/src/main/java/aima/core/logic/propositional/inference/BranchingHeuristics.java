package aima.core.logic.propositional.inference;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;

import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.util.datastructure.Pair;

/**
 * The branching heuristics of aima-python for DPLL (Figure 7.17), all
 * literal-counting rules from the SAT literature (see, e.g., J. P.
 * Marques-Silva, "The Impact of Branching Heuristics in Propositional
 * Satisfiability Algorithms", EPIA 1999):
 * <ul>
 * <li>NO_BRANCHING: the first symbol, tried true (the rule of the book);</li>
 * <li>MOMS: Maximum Occurrences in clauses of Minimum Size;</li>
 * <li>MOMSF: the variant of MOMS maximizing (f(x) + f(~x)) 2^k + f(x) f(~x);</li>
 * <li>POSIT: Freeman's version of MOMS, J. W. Freeman, "Improvements to
 * Propositional Satisfiability Search Algorithms", PhD thesis, 1995;</li>
 * <li>ZM: Zabih and McAllester's version of MOMS, which counts only the
 * negative occurrences;</li>
 * <li>DLIS and DLCS: Dynamic Largest Individual (Combined) Sum;</li>
 * <li>JW and JW2: the one- and two-sided Jeroslow-Wang rules, R. G. Jeroslow
 * and J. Wang, "Solving propositional satisfiability problems", Annals of
 * Mathematics and Artificial Intelligence 1, 1990.</li>
 * </ul>
 * As in aima-python, the clauses of minimum size of the MOMS rules count a unit
 * clause as a clause of size 2, and ties go to the symbol that comes first in
 * the list of symbols.
 *
 * @author Donato Meoli
 */
public final class BranchingHeuristics {

	public static final BranchingHeuristic NO_BRANCHING = named("no_branching_heuristic",
			(symbols, clauses) -> new Pair<>(symbols.get(0), true));

	public static final BranchingHeuristic MOMS = named("moms", (symbols, clauses) -> {
		// occurrences of the symbol, whatever its sign
		Map<PropositionSymbol, Double> scores = new HashMap<>();
		for (Clause c : minClauses(clauses))
			for (PropositionSymbol p : c.getSymbols())
				scores.merge(p, 1.0, Double::sum);
		return new Pair<>(argmax(symbols, p -> scores.getOrDefault(p, 0.0)), true);
	});

	public static final BranchingHeuristic MOMSF = momsf(0);

	public static final BranchingHeuristic POSIT = named("posit", (symbols, clauses) -> {
		Map<Literal, Double> scores = literalScores(minClauses(clauses), false);
		return signed(symbols, scores, p -> score(scores, p, true) + score(scores, p, false));
	});

	public static final BranchingHeuristic ZM = named("zm", (symbols, clauses) -> {
		Map<Literal, Double> scores = literalScores(minClauses(clauses), false);
		return new Pair<>(argmax(symbols, p -> score(scores, p, false)), true);
	});

	public static final BranchingHeuristic DLIS = named("dlis", (symbols, clauses) -> {
		Map<Literal, Double> scores = literalScores(clauses, false);
		return signed(symbols, scores, p -> score(scores, p, true));
	});

	public static final BranchingHeuristic DLCS = named("dlcs", (symbols, clauses) -> {
		Map<Literal, Double> scores = literalScores(clauses, false);
		return signed(symbols, scores, p -> score(scores, p, true) + score(scores, p, false));
	});

	public static final BranchingHeuristic JW = named("jw", (symbols, clauses) -> {
		Map<PropositionSymbol, Double> scores = new HashMap<>();
		for (Clause c : clauses)
			for (PropositionSymbol p : c.getSymbols())
				scores.merge(p, Math.pow(2, -c.getNumberLiterals()), Double::sum);
		return new Pair<>(argmax(symbols, p -> scores.getOrDefault(p, 0.0)), true);
	});

	public static final BranchingHeuristic JW2 = named("jw2", (symbols, clauses) -> {
		Map<Literal, Double> scores = literalScores(clauses, true);
		return signed(symbols, scores, p -> score(scores, p, true) + score(scores, p, false));
	});

	private BranchingHeuristics() {
	}

	/** All the heuristics above, in this order. */
	public static List<BranchingHeuristic> all() {
		return Arrays.asList(NO_BRANCHING, MOMS, MOMSF, POSIT, ZM, DLIS, DLCS, JW, JW2);
	}

	/** The MOMSF rule with the given exponent k. */
	public static BranchingHeuristic momsf(int k) {
		return named("momsf(k=" + k + ")", (symbols, clauses) -> {
			Map<Literal, Double> scores = literalScores(minClauses(clauses), false);
			return signed(symbols, scores,
					p -> (score(scores, p, true) + score(scores, p, false)) * Math.pow(2, k)
							+ score(scores, p, true) * score(scores, p, false));
		});
	}

	/** The clauses of minimum size, a unit clause counting as one of size 2. */
	public static List<Clause> minClauses(Collection<Clause> clauses) {
		int minLen = clauses.stream().mapToInt(Clause::getNumberLiterals).min().orElse(2);
		int size = Math.max(minLen, 2);
		return clauses.stream().filter(c -> c.getNumberLiterals() == size).collect(Collectors.toList());
	}

	//
	// PRIVATE
	//

	// The (weighted) number of occurrences of each literal in clauses.
	private static Map<Literal, Double> literalScores(Collection<Clause> clauses, boolean jeroslowWang) {
		Map<Literal, Double> scores = new HashMap<>();
		for (Clause c : clauses) {
			double weight = jeroslowWang ? Math.pow(2, -c.getNumberLiterals()) : 1.0;
			for (Literal l : c.getLiterals())
				scores.merge(l, weight, Double::sum);
		}
		return scores;
	}

	private static double score(Map<Literal, Double> scores, PropositionSymbol p, boolean positive) {
		return scores.getOrDefault(new Literal(p, positive), 0.0);
	}

	// The first symbol with the highest key.
	private static PropositionSymbol argmax(List<PropositionSymbol> symbols,
			ToDoubleFunction<PropositionSymbol> key) {
		PropositionSymbol best = symbols.get(0);
		double bestKey = key.applyAsDouble(best);
		for (PropositionSymbol p : symbols) {
			double k = key.applyAsDouble(p);
			if (k > bestKey) {
				best = p;
				bestKey = k;
			}
		}
		return best;
	}

	// The symbol maximizing the key, tried true if f(x) >= f(~x).
	private static Pair<PropositionSymbol, Boolean> signed(List<PropositionSymbol> symbols,
			Map<Literal, Double> scores, ToDoubleFunction<PropositionSymbol> key) {
		PropositionSymbol p = argmax(symbols, key);
		return new Pair<>(p, score(scores, p, true) >= score(scores, p, false));
	}

	// A heuristic whose toString is the name of aima-python.
	private static BranchingHeuristic named(String name, BranchingHeuristic h) {
		return new BranchingHeuristic() {
			@Override
			public Pair<PropositionSymbol, Boolean> choose(List<PropositionSymbol> symbols,
					Collection<Clause> clauses) {
				return h.choose(symbols, clauses);
			}

			@Override
			public String toString() {
				return name;
			}
		};
	}
}

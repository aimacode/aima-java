package aima.core.logic.propositional.inference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): section 7.6.1.<br>
 * <br>
 * Conflict-Driven Clause Learning, the SAT solver that the book mentions as the
 * descendant of DPLL used by modern solvers (J. P. Marques-Silva and K. A.
 * Sakallah, "GRASP: A Search Algorithm for Propositional Satisfiability", IEEE
 * Transactions on Computers 48, 1999), as cdcl_satisfiable of aima-python:
 * 
 * <pre>
 * <code>
 * function CDCL(clauses) returns a model or failure
 *   clauses &larr; SIMPLIFY-CLAUSES(clauses)
 *   dl &larr; 0
 *   loop
 *     if UNIT-PROPAGATION(clauses, model) finds a conflict then
 *       if dl = 0 then return failure
 *       dl, learnt, lbd &larr; CONFLICT-ANALYSIS(conflict)
 *       BACKJUMP(dl); add learnt to clauses; update the VSIDS scores
 *       if RESTART?(conflicts, restarts, lbds) then BACKJUMP(0)
 *     else
 *       if every symbol is assigned then return model
 *       dl &larr; dl + 1; assign the decision literal with the highest score
 * </code>
 * </pre>
 * 
 * SIMPLIFY-CLAUSES drops the repeated literals of each clause and the
 * tautologies, since two watched literals on the same symbol would never see
 * the clause become unit. Unit propagation uses the two watched literals of
 * {@link TwoWLClauseDatabase}; the conflict analysis resolves the conflict
 * clause backwards along the implication graph (here the trail of the
 * assignments, each with its decision level and its antecedent clause) until a
 * single literal of the current decision level is left, the first unique
 * implication point (1UIP), and backjumps to the second highest level of the
 * learnt clause; the decisions follow the VSIDS scores of Chaff (each literal
 * of a learnt clause gains 1, then every score decays), taking the symbol x
 * maximizing S(x) + S(~x), true if S(x) &gt;= S(~x), ties going to the symbol
 * met first; the restarts follow a {@link RestartStrategy}, and the literal
 * block distance (lbd) of a learnt clause is its number of distinct decision
 * levels.<br>
 * <br>
 * Unlike DPLL, the model returned assigns every symbol of the clauses.
 *
 * @author Donato Meoli
 */
public class CDCL implements SatisfiabilityChecker, SATSolver {

	private final double vsidsDecay;
	private final RestartStrategy restartStrategy;

	// the state of the last search
	private int numberOfConflicts;
	private int numberOfRestarts;

	// the state of the current search
	private TwoWLClauseDatabase db;
	private int[] assignment; // per variable: -1 unassigned, 1 true, 0 false
	private int[] level;
	private int[] reason; // antecedent clause, -1 for a decision
	private double[] scores; // per literal
	private List<Integer> trail;
	private List<Integer> trailLimits; // trail position where each level starts
	private int propagated;
	private int decisionLevel;
	// the results of the last conflict analysis
	private int backjumpLevel;
	private int lbd;

	/** CDCL with a VSIDS decay of 0.95 and no restarts. */
	public CDCL() {
		this(0.95, RestartStrategies.NO_RESTART);
	}

	/** CDCL with a VSIDS decay of 0.95 and the given restart strategy. */
	public CDCL(RestartStrategy restartStrategy) {
		this(0.95, restartStrategy);
	}

	public CDCL(double vsidsDecay, RestartStrategy restartStrategy) {
		this.vsidsDecay = vsidsDecay;
		this.restartStrategy = restartStrategy;
	}

	@Override
	public boolean isSatisfiable(Sentence s) {
		return solve(ConvertToConjunctionOfClauses.apply(s).getClauses()) != null;
	}

	/** The number of conflicts met by the last call of solve. */
	public int getConflicts() {
		return numberOfConflicts;
	}

	/** The number of restarts made by the last call of solve. */
	public int getRestarts() {
		return numberOfRestarts - 1;
	}

	/**
	 * SIMPLIFY-CLAUSES: the clauses without their repeated literals (which a
	 * {@link Clause}, a set of literals, never holds) and without the
	 * tautologies.
	 */
	public static Set<Clause> simplifyClauses(Set<Clause> clauses) {
		Set<Clause> result = new LinkedHashSet<>();
		for (Clause c : clauses)
			if (!c.isTautology())
				result.add(c);
		return result;
	}

	/**
	 * @return a model of the clauses, which assigns all their symbols, or null
	 *         if they are unsatisfiable.
	 */
	@Override
	public Model solve(Set<Clause> cnf) {
		Set<Clause> clauses = simplifyClauses(cnf);
		// number the symbols, in the order they are met (those of the
		// tautologies too, so that the model assigns them)
		List<PropositionSymbol> symbols = new ArrayList<>();
		Map<PropositionSymbol, Integer> index = new HashMap<>();
		for (Clause c : cnf)
			for (PropositionSymbol p : c.getSymbols())
				if (!p.isAlwaysTrue() && !p.isAlwaysFalse() && !index.containsKey(p)) {
					index.put(p, symbols.size());
					symbols.add(p);
				}
		int n = symbols.size();
		db = new TwoWLClauseDatabase(n);
		assignment = new int[n];
		Arrays.fill(assignment, -1);
		level = new int[n];
		reason = new int[n];
		scores = new double[2 * n];
		trail = new ArrayList<>();
		trailLimits = new ArrayList<>();
		propagated = 0;
		decisionLevel = 0;
		numberOfConflicts = 0;
		numberOfRestarts = 1;

		List<Integer> units = new ArrayList<>();
		for (Clause c : clauses) {
			if (c.isFalse())
				return null;
			int[] lits = new int[c.getNumberLiterals()];
			int i = 0;
			for (Literal l : c.getLiterals())
				lits[i++] = TwoWLClauseDatabase.literal(index.get(l.getAtomicSentence()), l.isPositiveLiteral());
			int ci = db.add(lits);
			if (lits.length == 1)
				units.add(ci);
		}
		for (int ci : units) {
			int l = db.getClause(ci)[0];
			int v = value(l);
			if (v == 0)
				return null;
			if (v == -1)
				enqueue(l, ci);
		}

		int sumLbd = 0;
		List<Integer> queueLbd = new ArrayList<>();
		while (true) {
			int conflict = unitPropagation();
			if (conflict >= 0) {
				if (decisionLevel == 0)
					return null;
				numberOfConflicts++;
				int[] learnt = conflictAnalysis(conflict);
				queueLbd.add(lbd);
				sumLbd += lbd;
				backjump(backjumpLevel);
				int li = db.add(learnt);
				enqueue(learnt[0], li);
				for (int l : learnt)
					scores[l] += 1;
				for (int l = 0; l < scores.length; l++)
					scores[l] *= vsidsDecay;
				if (restartStrategy.restart(numberOfConflicts, numberOfRestarts, queueLbd, sumLbd)) {
					backjump(0);
					queueLbd.clear();
					numberOfRestarts++;
				}
			} else {
				int decision = decisionLiteral();
				if (decision < 0) {
					Model model = new Model();
					for (int v = 0; v < n; v++)
						model.unionInPlace(symbols.get(v), assignment[v] == 1);
					return model;
				}
				decisionLevel++;
				trailLimits.add(trail.size());
				enqueue(decision, -1);
			}
		}
	}

	//
	// PRIVATE
	//

	private int value(int literal) {
		int a = assignment[TwoWLClauseDatabase.variable(literal)];
		if (a == -1)
			return -1;
		return TwoWLClauseDatabase.isPositive(literal) ? a : 1 - a;
	}

	private void enqueue(int literal, int antecedent) {
		int v = TwoWLClauseDatabase.variable(literal);
		assignment[v] = TwoWLClauseDatabase.isPositive(literal) ? 1 : 0;
		level[v] = decisionLevel;
		reason[v] = antecedent;
		trail.add(literal);
	}

	// UNIT-PROPAGATION: the index of a clause in conflict, or -1.
	private int unitPropagation() {
		while (propagated < trail.size()) {
			int p = trail.get(propagated++);
			int conflict = db.propagate(TwoWLClauseDatabase.negate(p), this::value, this::enqueue);
			if (conflict >= 0)
				return conflict;
		}
		return -1;
	}

	// The unassigned literal with the highest VSIDS score, or -1.
	private int decisionLiteral() {
		int best = -1;
		double bestScore = Double.NEGATIVE_INFINITY;
		for (int v = 0; v < assignment.length; v++) {
			if (assignment[v] != -1)
				continue;
			double s = scores[TwoWLClauseDatabase.literal(v, true)] + scores[TwoWLClauseDatabase.literal(v, false)];
			if (s > bestScore) {
				bestScore = s;
				best = v;
			}
		}
		if (best < 0)
			return -1;
		boolean positive = scores[TwoWLClauseDatabase.literal(best, true)] >= scores[TwoWLClauseDatabase
				.literal(best, false)];
		return TwoWLClauseDatabase.literal(best, positive);
	}

	/**
	 * CONFLICT-ANALYSIS, by the 1UIP scheme: resolves the conflict clause with
	 * the antecedents of its literals of the current level, latest first, until
	 * one literal of this level is left. The learnt clause has the negation of
	 * the UIP first and a literal of the backjump level second, its watched
	 * literals after the backjump; the backjump level and the lbd are left in
	 * the fields backjumpLevel and lbd.
	 */
	private int[] conflictAnalysis(int conflict) {
		boolean[] seen = new boolean[assignment.length];
		List<Integer> learnt = new ArrayList<>();
		learnt.add(-1);
		int pathCount = 0;
		int p = -1;
		int next = trail.size() - 1;
		int clause = conflict;
		do {
			for (int q : db.getClause(clause)) {
				int v = TwoWLClauseDatabase.variable(q);
				if (p != -1 && v == TwoWLClauseDatabase.variable(p))
					continue;
				if (!seen[v] && level[v] > 0) {
					seen[v] = true;
					if (level[v] >= decisionLevel)
						pathCount++;
					else
						learnt.add(q);
				}
			}
			// the latest assigned literal taking part in the resolution
			while (!seen[TwoWLClauseDatabase.variable(trail.get(next))])
				next--;
			p = trail.get(next);
			next--;
			clause = reason[TwoWLClauseDatabase.variable(p)];
			seen[TwoWLClauseDatabase.variable(p)] = false;
			pathCount--;
		} while (pathCount > 0);
		learnt.set(0, TwoWLClauseDatabase.negate(p));

		// BACKJUMP to the second highest level, kept in the second position
		backjumpLevel = 0;
		int second = 1;
		for (int i = 1; i < learnt.size(); i++) {
			int li = level[TwoWLClauseDatabase.variable(learnt.get(i))];
			if (li > backjumpLevel) {
				backjumpLevel = li;
				second = i;
			}
		}
		if (learnt.size() > 1) {
			int tmp = learnt.get(1);
			learnt.set(1, learnt.get(second));
			learnt.set(second, tmp);
		}
		Set<Integer> levels = new HashSet<>();
		for (int lit : learnt)
			levels.add(level[TwoWLClauseDatabase.variable(lit)]);
		lbd = levels.size();
		return learnt.stream().mapToInt(Integer::intValue).toArray();
	}

	// BACKJUMP: undoes the assignments of the levels above the given one.
	private void backjump(int toLevel) {
		if (decisionLevel <= toLevel)
			return;
		int start = trailLimits.get(toLevel);
		for (int i = trail.size() - 1; i >= start; i--)
			assignment[TwoWLClauseDatabase.variable(trail.get(i))] = -1;
		trail.subList(start, trail.size()).clear();
		trailLimits.subList(toLevel, trailLimits.size()).clear();
		propagated = trail.size();
		decisionLevel = toLevel;
	}
}

package aima.core.logic.fol;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import aima.core.logic.fol.parsing.ast.FOLNode;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;
import aima.core.util.datastructure.Pair;

/**
 * The rule-based unification algorithm of A. Martelli and U. Montanari, "An
 * Efficient Unification Algorithm", ACM Transactions on Programming Languages
 * and Systems 4(2), 1982, as unify_mm of aima-python: an alternative to UNIFY
 * (Figure 9.1, see {@link Unifier}) that rewrites a set of equations until it
 * is in solved form, by the rules
 * 
 * <pre>
 * <code>
 * function UNIFY-MM(x, y, theta) returns a substitution to make x and y identical
 *   equations &larr; {x = y} &cup; {v = t : v/t in theta}; solved &larr; { }
 *   while equations is not empty do
 *     s = t &larr; POP(equations), with solved applied to s and t
 *     if s = t then continue                                        (b) delete
 *     if t is a variable and s is not then swap s and t             (a) orient
 *     if s is a variable then
 *       if OCCUR-CHECK?(s, t) then return failure
 *       replace s by t in solved; add s/t to solved                (d) eliminate
 *     else if s.OP = t.OP and |s.ARGS| = |t.ARGS| then
 *       push the equations s.ARGS[i] = t.ARGS[i]           (c) term reduction
 *     else return failure
 *   return solved
 * </code>
 * </pre>
 * 
 * The solved form, returned as a substitution, is idempotent: no variable it
 * binds occurs in a term it binds.
 * 
 * @author Donato Meoli
 */
public class MartelliMontanariUnifier {

	private static final SubstVisitor substVisitor = new SubstVisitor();
	private final VariableCollector variableCollector = new VariableCollector();

	public MartelliMontanariUnifier() {
	}

	/**
	 * @return the most general unifier of x and y, or null if they do not
	 *         unify.
	 */
	public Map<Variable, Term> unify(FOLNode x, FOLNode y) {
		return unify(x, y, new LinkedHashMap<>());
	}

	/**
	 * @return the most general unifier of x and y that extends theta (whose
	 *         bindings are taken as further equations), or null.
	 */
	public Map<Variable, Term> unify(FOLNode x, FOLNode y, Map<Variable, Term> theta) {
		if (theta == null)
			return null;
		Deque<Pair<FOLNode, FOLNode>> equations = new ArrayDeque<>();
		for (Map.Entry<Variable, Term> e : theta.entrySet())
			equations.push(new Pair<>(e.getKey(), e.getValue()));
		equations.push(new Pair<>(x, y));
		Map<Variable, Term> solved = new LinkedHashMap<>();
		while (!equations.isEmpty()) {
			Pair<FOLNode, FOLNode> eq = equations.pop();
			FOLNode s = apply(solved, eq.getFirst());
			FOLNode t = apply(solved, eq.getSecond());
			// (b) delete
			if (s.equals(t))
				continue;
			// (a) orient
			if (!(s instanceof Variable) && t instanceof Variable) {
				FOLNode tmp = s;
				s = t;
				t = tmp;
			}
			if (s instanceof Variable) {
				Variable v = (Variable) s;
				// (d) occur check and variable elimination
				if (!(t instanceof Term) || occurs(v, (Term) t))
					return null;
				eliminate(solved, v, (Term) t);
				continue;
			}
			// (c) term reduction, or failure on different symbols
			if (!s.isCompound() || !t.isCompound() || !s.getSymbolicName().equals(t.getSymbolicName())
					|| s.getClass() != t.getClass())
				return null;
			List<? extends FOLNode> sArgs = s.getArgs();
			List<? extends FOLNode> tArgs = t.getArgs();
			if (sArgs.size() != tArgs.size())
				return null;
			for (int i = sArgs.size() - 1; i >= 0; i--)
				equations.push(new Pair<>(sArgs.get(i), tArgs.get(i)));
		}
		return solved;
	}

	//
	// PRIVATE
	//

	private static FOLNode apply(Map<Variable, Term> theta, FOLNode x) {
		if (!theta.isEmpty() && x instanceof Term)
			return substVisitor.subst(theta, (Term) x);
		return x;
	}

	private boolean occurs(Variable v, Term t) {
		return variableCollector.collectAllVariables(t).contains(v);
	}

	// x = t replaces x by t in the solved equations, and joins them.
	private static void eliminate(Map<Variable, Term> solved, Variable x, Term t) {
		Map<Variable, Term> binding = Collections.singletonMap(x, t);
		for (Map.Entry<Variable, Term> e : solved.entrySet())
			e.setValue(substVisitor.subst(binding, e.getValue()));
		solved.put(x, t);
	}
}

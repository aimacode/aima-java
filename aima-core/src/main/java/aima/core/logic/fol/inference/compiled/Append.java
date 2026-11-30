package aima.core.logic.fol.inference.compiled;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th and 3rd Edition): Figure
 * 9.8.<br>
 * <br>
 *
 * <pre>
 * <code>
 * procedure APPEND(ax, y, az, continuation)
 *
 *   trail &larr; GLOBAL-TRAIL-POINTER()
 *   if ax = [ ] and UNIFY(y, az) then CALL(continuation)
 *   RESET-TRAIL(trail)
 *   a, x, z &larr; NEW-VARIABLE(), NEW-VARIABLE(), NEW-VARIABLE()
 *   if UNIFY(ax, [a] + x) and UNIFY(az, [a | z]) then APPEND(x, y, z, continuation)
 * </code>
 * </pre>
 *
 * Figure 9.8 Pseudocode representing the result of compiling the Append
 * predicate. The function NEW-VARIABLE returns a new variable, distinct from
 * all other variables used so far. The procedure CALL(continuation) continues
 * execution with the specified continuation.<br>
 * <br>
 * This is the compiled form of the Prolog predicate
 *
 * <pre>
 * append([], Y, Y).
 * append([A | X], Y, [A | Z]) :- append(X, Y, Z).
 * </pre>
 *
 * which calls the continuation once for every way of satisfying Append(ax, y,
 * az). The terms are Prolog lists built with {@link Cons}, {@link LogicVariable}s,
 * and any other object as a constant. The test ax = [ ] is the unification of
 * ax with [ ], so that ax can be a variable. The trail is not global but
 * belongs to the Append object.
 *
 * @author Donato Meoli
 */
public class Append {

	private final Trail trail = new Trail();

	public Trail getTrail() {
		return trail;
	}

	/**
	 * procedure APPEND(ax, y, az, continuation)
	 *
	 * @param ax
	 *            the first list.
	 * @param y
	 *            the second list.
	 * @param az
	 *            the concatenation of the two lists.
	 * @param continuation
	 *            called once for every way of satisfying Append(ax, y, az),
	 *            with the variables bound accordingly.
	 */
	public void append(Object ax, Object y, Object az, Runnable continuation) {
		// trail <- GLOBAL-TRAIL-POINTER()
		int mark = trail.pointer();
		// if ax = [ ] and UNIFY(y, az) then CALL(continuation)
		if (trail.unify(ax, Cons.NIL) && trail.unify(y, az))
			continuation.run();
		// RESET-TRAIL(trail)
		trail.reset(mark);
		// a, x, z <- NEW-VARIABLE(), NEW-VARIABLE(), NEW-VARIABLE()
		LogicVariable a = new LogicVariable();
		LogicVariable x = new LogicVariable();
		LogicVariable z = new LogicVariable();
		// if UNIFY(ax, [a] + x) and UNIFY(az, [a | z]) then APPEND(x, y, z,
		// continuation)
		if (trail.unify(ax, new Cons(a, x)) && trail.unify(az, new Cons(a, z)))
			append(x, y, z, continuation);
	}

	/**
	 * All the solutions of Append(ax, y, az), the bindings being undone at the
	 * end.
	 *
	 * @param ax
	 *            the first list, a java.util.List of items or a term.
	 * @param y
	 *            the second list, a java.util.List of items or a term.
	 * @param az
	 *            the concatenation, a java.util.List of items or a term.
	 * @return a triple [ax, y, az] of resolved terms (see
	 *         {@link Trail#resolve}) for each solution, in the order in which
	 *         they are found.
	 */
	public List<Object[]> appendSolutions(Object ax, Object y, Object az) {
		Object pax = toTerm(ax);
		Object py = toTerm(y);
		Object paz = toTerm(az);
		List<Object[]> solutions = new ArrayList<>();
		int mark = trail.pointer();
		append(pax, py, paz,
				() -> solutions.add(new Object[] { Trail.resolve(pax), Trail.resolve(py), Trail.resolve(paz) }));
		trail.reset(mark);
		return solutions;
	}

	//
	// PRIVATE
	//

	private static Object toTerm(Object o) {
		if (o instanceof List)
			return Cons.list((List<?>) o, Cons.NIL);
		return o;
	}
}

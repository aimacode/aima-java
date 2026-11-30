package aima.core.logic.fol.inference.compiled;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Artificial Intelligence A Modern Approach (4th and 3rd Edition): section
 * 9.4, efficient implementation of logic programs.<br>
 * <br>
 * The trail of a compiled logic program: the stack of the variables bound so
 * far, so that the bindings made after a point can be undone when the program
 * backtracks to it. Unification binds variables in place and records them on
 * the trail.
 *
 * @author Donato Meoli
 */
public class Trail {

	private final List<LogicVariable> boundVariables = new ArrayList<>();

	/**
	 * GLOBAL-TRAIL-POINTER()
	 *
	 * @return the current length of the trail.
	 */
	public int pointer() {
		return boundVariables.size();
	}

	/**
	 * RESET-TRAIL(mark): undo the bindings made since the trail had the given
	 * length.
	 */
	public void reset(int mark) {
		while (boundVariables.size() > mark)
			boundVariables.remove(boundVariables.size() - 1).binding = null;
	}

	/**
	 * Follow the bindings of a variable to the term it stands for.
	 */
	public static Object deref(Object term) {
		while (term instanceof LogicVariable && ((LogicVariable) term).binding != null)
			term = ((LogicVariable) term).binding;
		return term;
	}

	/**
	 * UNIFY(x, y): unify two terms by binding variables in place, recording
	 * each binding on the trail. On failure some bindings may remain: the
	 * caller resets the trail.
	 *
	 * @return true if the terms unify.
	 */
	public boolean unify(Object x, Object y) {
		x = deref(x);
		y = deref(y);
		if (x == y || (!(x instanceof LogicVariable) && !(x instanceof Cons) && Objects.equals(x, y)))
			return true;
		if (x instanceof LogicVariable) {
			bind((LogicVariable) x, y);
			return true;
		}
		if (y instanceof LogicVariable) {
			bind((LogicVariable) y, x);
			return true;
		}
		if (x instanceof Cons && y instanceof Cons) {
			Cons cx = (Cons) x;
			Cons cy = (Cons) y;
			return unify(cx.getHead(), cy.getHead()) && unify(cx.getTail(), cy.getTail());
		}
		return false;
	}

	/**
	 * @return the term with every bound variable replaced by its value, and
	 *         every proper list turned into a List of its resolved items.
	 */
	public static Object resolve(Object term) {
		term = deref(term);
		if (term == Cons.NIL)
			return new ArrayList<Object>();
		if (term instanceof Cons) {
			List<Object> items = new ArrayList<>();
			while (term instanceof Cons) {
				items.add(resolve(((Cons) term).getHead()));
				term = deref(((Cons) term).getTail());
			}
			if (term != Cons.NIL)
				// an improper list: its last item is its unresolved tail
				items.add(resolve(term));
			return items;
		}
		return term;
	}

	//
	// PRIVATE
	//

	private void bind(LogicVariable variable, Object value) {
		variable.binding = value;
		boundVariables.add(variable);
	}
}

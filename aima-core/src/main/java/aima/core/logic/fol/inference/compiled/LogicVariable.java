package aima.core.logic.fol.inference.compiled;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Artificial Intelligence A Modern Approach (4th and 3rd Edition): section
 * 9.4, efficient implementation of logic programs.<br>
 * <br>
 * A variable of compiled logic programs: binding it is destructive, and the
 * {@link Trail} records the binding so that backtracking can undo it.
 *
 * @author Donato Meoli
 */
public class LogicVariable {

	private static final AtomicInteger count = new AtomicInteger();

	private final int id;

	/**
	 * The term the variable is bound to, null while it is unbound.
	 */
	Object binding = null;

	/**
	 * NEW-VARIABLE(): a new variable, distinct from all other variables used so
	 * far.
	 */
	public LogicVariable() {
		id = count.incrementAndGet();
	}

	/** The term the variable is bound to, null while it is unbound. */
	public Object getBinding() {
		return binding;
	}

	@Override
	public String toString() {
		return "_G" + id;
	}
}

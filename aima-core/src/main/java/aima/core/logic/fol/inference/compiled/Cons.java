package aima.core.logic.fol.inference.compiled;

import java.util.Arrays;
import java.util.List;

/**
 * A cell [head | tail] of the lists of compiled logic programs; the empty list
 * is {@link #NIL}.
 *
 * @author Donato Meoli
 */
public class Cons {

	/**
	 * The empty list [ ].
	 */
	public static final Object NIL = new Object() {
		@Override
		public String toString() {
			return "[]";
		}
	};

	private final Object head;
	private final Object tail;

	public Cons(Object head, Object tail) {
		this.head = head;
		this.tail = tail;
	}

	public Object getHead() {
		return head;
	}

	public Object getTail() {
		return tail;
	}

	/**
	 * @return the list of the given items, ending with the given tail (NIL for
	 *         a proper list).
	 */
	public static Object list(List<?> items, Object tail) {
		Object result = tail;
		for (int i = items.size() - 1; i >= 0; i--)
			result = new Cons(items.get(i), result);
		return result;
	}

	/**
	 * @return the proper list of the given items.
	 */
	public static Object list(Object... items) {
		return list(Arrays.asList(items), NIL);
	}

	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder("[").append(head);
		Object rest = tail;
		while (rest instanceof Cons) {
			Cons cell = (Cons) rest;
			sb.append(", ").append(cell.head);
			rest = cell.tail;
		}
		if (rest != NIL)
			sb.append(" | ").append(rest);
		return sb.append("]").toString();
	}
}

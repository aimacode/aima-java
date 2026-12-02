package aima.core.logic.symbolic;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A symbolic mathematical expression, as the Expr of aima-python: a number, a
 * symbol (an operator without arguments), or an operator (+, -, *, /, **, or a
 * function name such as log) applied to its arguments. The arithmetic methods
 * build expressions, except that two numbers give their number, and two
 * expressions are equal when they have the same structure.
 *
 * @author Donato Meoli
 */
public final class Expr {

	private final double number;
	private final String op;
	private final List<Expr> args;

	private Expr(double number) {
		this.number = number;
		this.op = null;
		this.args = Collections.emptyList();
	}

	public Expr(String op, Expr... args) {
		if (op == null)
			throw new IllegalArgumentException("The operator cannot be null.");
		this.number = 0;
		this.op = op;
		this.args = Collections.unmodifiableList(Arrays.asList(args.clone()));
	}

	public static Expr num(double number) {
		return new Expr(number);
	}

	/** The symbol of the given name, such as x. */
	public static Expr symbol(String name) {
		return new Expr(name);
	}

	/** The function of the given name, such as log, applied to the argument. */
	public static Expr function(String name, Expr argument) {
		return new Expr(name, argument);
	}

	public static Expr log(Expr argument) {
		return new Expr("log", argument);
	}

	public boolean isNumber() {
		return op == null;
	}

	/** Whether the expression is the given number. */
	public boolean is(double n) {
		return isNumber() && number == n;
	}

	public double getNumber() {
		if (!isNumber())
			throw new IllegalStateException(this + " is not a number");
		return number;
	}

	/** The operator, or null for a number. */
	public String getOp() {
		return op;
	}

	public List<Expr> getArgs() {
		return args;
	}

	public Expr plus(Expr b) {
		return isNumber() && b.isNumber() ? num(number + b.number) : new Expr("+", this, b);
	}

	public Expr plus(double b) {
		return plus(num(b));
	}

	public Expr minus(Expr b) {
		return isNumber() && b.isNumber() ? num(number - b.number) : new Expr("-", this, b);
	}

	public Expr minus(double b) {
		return minus(num(b));
	}

	public Expr negate() {
		return isNumber() ? num(-number) : new Expr("-", this);
	}

	public Expr times(Expr b) {
		return isNumber() && b.isNumber() ? num(number * b.number) : new Expr("*", this, b);
	}

	public Expr times(double b) {
		return times(num(b));
	}

	public Expr div(Expr b) {
		return isNumber() && b.isNumber() ? num(number / b.number) : new Expr("/", this, b);
	}

	public Expr div(double b) {
		return div(num(b));
	}

	/** this ** b, this raised to the power b. */
	public Expr pow(Expr b) {
		return isNumber() && b.isNumber() ? num(Math.pow(number, b.number)) : new Expr("**", this, b);
	}

	public Expr pow(double b) {
		return pow(num(b));
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (!(obj instanceof Expr))
			return false;
		Expr other = (Expr) obj;
		if (isNumber() || other.isNumber())
			return isNumber() && other.isNumber() && number == other.number;
		return op.equals(other.op) && args.equals(other.args);
	}

	@Override
	public int hashCode() {
		if (isNumber())
			return Double.hashCode(number == 0 ? 0.0 : number);
		return 31 * op.hashCode() + args.hashCode();
	}

	/**
	 * The expression as aima-python writes it: the binary operators in
	 * parentheses, such as ((2 * x) - 1), a unary minus before its argument,
	 * the functions as log(x), and the integral numbers without decimals.
	 */
	@Override
	public String toString() {
		if (isNumber())
			return number == Math.rint(number) && !Double.isInfinite(number) ? Long.toString((long) number)
					: Double.toString(number);
		if (Character.isLetter(op.charAt(0)) || op.charAt(0) == '_')
			return args.isEmpty() ? op
					: op + "(" + args.stream().map(Expr::toString).collect(Collectors.joining(", ")) + ")";
		if (args.size() == 1)
			return op + args.get(0);
		return "(" + args.stream().map(Expr::toString).collect(Collectors.joining(" " + op + " ")) + ")";
	}
}

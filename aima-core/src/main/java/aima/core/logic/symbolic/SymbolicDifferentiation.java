package aima.core.logic.symbolic;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): exercise 9.21 (4th
 * Edition: exercise 9.LOGP).<br>
 * <br>
 * Symbolic differentiation, as the example application at the end of logic.py
 * of aima-python: the rules of the derivatives of sums, differences, products,
 * quotients, powers and logarithms, and the simplification of their results.
 *
 * @author Donato Meoli
 */
public class SymbolicDifferentiation {

	/**
	 * @return the symbolic derivative dy/dx, which simp simplifies; for
	 *         instance diff(x * x, x) is ((x * 1) + (x * 1)).
	 */
	public static Expr diff(Expr y, Expr x) {
		if (y.equals(x))
			return Expr.num(1);
		if (y.isNumber() || y.getArgs().isEmpty())
			return Expr.num(0);
		Expr u = y.getArgs().get(0), v = y.getArgs().get(y.getArgs().size() - 1);
		switch (y.getOp()) {
		case "+":
			return diff(u, x).plus(diff(v, x));
		case "-":
			return y.getArgs().size() == 1 ? diff(u, x).negate() : diff(u, x).minus(diff(v, x));
		case "*":
			return u.times(diff(v, x)).plus(v.times(diff(u, x)));
		case "/":
			return v.times(diff(u, x)).minus(u.times(diff(v, x))).div(v.times(v));
		case "**":
			if (v.isNumber())
				return v.times(u.pow(v.minus(1))).times(diff(u, x));
			return v.times(u.pow(v.minus(1))).times(diff(u, x)).plus(u.pow(v).times(Expr.log(u)).times(diff(v, x)));
		case "log":
			return diff(u, x).div(u);
		default:
			throw new IllegalArgumentException("Unknown op: " + y.getOp() + " in diff(" + y + ", " + x + ")");
		}
	}

	/** @return the expression simplified by the rules of 0 and 1 and of equal arguments. */
	public static Expr simp(Expr x) {
		if (x.isNumber() || x.getArgs().isEmpty())
			return x;
		List<Expr> args = new ArrayList<>();
		for (Expr a : x.getArgs())
			args.add(simp(a));
		Expr u = args.get(0), v = args.get(args.size() - 1);
		String op = x.getOp();
		switch (op) {
		case "+":
			if (v.is(0))
				return u;
			if (u.is(0))
				return v;
			if (u.equals(v))
				return Expr.num(2).times(u);
			if (u.equals(v.negate()) || v.equals(u.negate()))
				return Expr.num(0);
			break;
		case "-":
			if (args.size() == 1) {
				if (u.isNumber())
					return u.negate();
				if (u.getOp().equals("-") && u.getArgs().size() == 1)
					return u.getArgs().get(0); // --y ==> y
				break;
			}
			if (v.is(0))
				return u;
			if (u.is(0))
				return v.negate();
			if (u.equals(v))
				return Expr.num(0);
			if (u.equals(v.negate()) || v.equals(u.negate()))
				return Expr.num(2).times(u); // u - (-u)
			break;
		case "*":
			if (u.is(0) || v.is(0))
				return Expr.num(0);
			if (u.is(1))
				return v;
			if (v.is(1))
				return u;
			if (u.equals(v))
				return u.pow(2);
			break;
		case "/":
			if (u.is(0))
				return Expr.num(0);
			if (v.is(0))
				return Expr.symbol("Undefined");
			if (u.equals(v))
				return Expr.num(1);
			if (u.equals(v.negate()) || v.equals(u.negate()))
				return Expr.num(-1);
			break;
		case "**":
			if (u.is(0))
				return Expr.num(0);
			if (v.is(0))
				return Expr.num(1);
			if (u.is(1))
				return Expr.num(1);
			if (v.is(1))
				return u;
			break;
		case "log":
			if (u.is(1))
				return Expr.num(0);
			break;
		default:
			throw new IllegalArgumentException("Unknown op: " + op);
		}
		// if we fall through to here, we can not simplify further
		return new Expr(op, args.toArray(new Expr[0]));
	}

	/** @return the derivative dy/dx simplified; for instance d(x * x - x, x) is ((2 * x) - 1). */
	public static Expr d(Expr y, Expr x) {
		return simp(diff(y, x));
	}
}

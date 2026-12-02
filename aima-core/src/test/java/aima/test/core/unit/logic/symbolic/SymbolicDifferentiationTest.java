package aima.test.core.unit.logic.symbolic;

import static aima.core.logic.symbolic.SymbolicDifferentiation.d;
import static aima.core.logic.symbolic.SymbolicDifferentiation.diff;
import static aima.core.logic.symbolic.SymbolicDifferentiation.simp;

import org.junit.Assert;
import org.junit.Test;

import aima.core.logic.symbolic.Expr;

/**
 * @author Donato Meoli
 */
public class SymbolicDifferentiationTest {

	private static final Expr x = Expr.symbol("x");

	@Test
	public void testDiff() {
		Assert.assertEquals("((x * 1) + (x * 1))", diff(x.times(x), x).toString());
		Assert.assertEquals(Expr.num(1), diff(x, x));
		Assert.assertEquals(Expr.num(0), diff(Expr.symbol("y"), x));
		Assert.assertEquals(Expr.num(0), diff(Expr.num(5), x));
	}

	@Test
	public void testD() {
		Assert.assertEquals("((2 * x) - 1)", d(x.times(x).minus(x), x).toString());
		Assert.assertEquals(Expr.num(2).times(x).minus(1), d(x.times(x).minus(x), x));
		Assert.assertEquals("((3 * (x ** 2)) + 2)", d(x.pow(3).plus(Expr.num(2).times(x)), x).toString());
		Assert.assertEquals("((x * (x ** (x - 1))) + ((x ** x) * log(x)))", d(x.pow(x), x).toString());
		Assert.assertEquals("((2 * x) / (x ** 2))", d(Expr.log(x.times(x)), x).toString());
	}

	@Test
	public void testSimp() {
		Assert.assertEquals(x, simp(x.plus(0)));
		Assert.assertEquals(x, simp(Expr.num(1).times(x)));
		Assert.assertEquals(Expr.num(0), simp(x.minus(x)));
		Assert.assertEquals(x, simp(x.negate().negate()));
		Assert.assertEquals(Expr.num(2).times(x), simp(x.minus(x.negate())));
		Assert.assertEquals(Expr.num(-1), simp(x.div(x.negate())));
		Assert.assertEquals(Expr.symbol("Undefined"), simp(x.div(0)));
		Assert.assertEquals(Expr.num(0), simp(Expr.log(Expr.num(1))));
		Assert.assertEquals(x.pow(2), simp(x.times(x)));
	}

	@Test
	public void testToString() {
		Assert.assertEquals("-x", x.negate().toString());
		Assert.assertEquals("log(x)", Expr.log(x).toString());
		Assert.assertEquals("2.5", Expr.num(2.5).toString());
		Assert.assertEquals("(x ** 2)", x.pow(2).toString());
	}
}

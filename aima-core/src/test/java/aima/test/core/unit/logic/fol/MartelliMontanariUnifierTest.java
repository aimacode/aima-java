package aima.test.core.unit.logic.fol;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.logic.fol.MartelliMontanariUnifier;
import aima.core.logic.fol.Unifier;
import aima.core.logic.fol.domain.FOLDomain;
import aima.core.logic.fol.parsing.FOLParser;
import aima.core.logic.fol.parsing.ast.Constant;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;

/**
 * The Martelli-Montanari unification of aima-python's test_unify_mm, and the
 * UNIFY of Figure 9.1 on the same atoms.
 * 
 * @author Donato Meoli
 */
public class MartelliMontanariUnifierTest {

	private FOLParser parser;
	private MartelliMontanariUnifier mm;

	@Before
	public void setUp() {
		FOLDomain domain = new FOLDomain();
		for (String c : new String[] { "A", "B", "John", "Four", "Six", "Three" })
			domain.addConstant(c);
		for (String p : new String[] { "P", "Q", "American", "Weapon", "Knows" })
			domain.addPredicate(p);
		for (String f : new String[] { "F", "G", "Mother" })
			domain.addFunction(f);
		parser = new FOLParser(domain);
		mm = new MartelliMontanariUnifier();
	}

	// expected as "x=G(u,a) z=a", or "" for the empty substitution
	private static void assertSubstitution(String expected, Map<Variable, Term> theta) {
		Assert.assertNotNull(theta);
		String[] pairs = expected.isEmpty() ? new String[0] : expected.split(" ");
		Assert.assertEquals(pairs.length, theta.size());
		for (String pair : pairs) {
			String[] kv = pair.split("=");
			Term value = theta.get(new Variable(kv[0]));
			Assert.assertNotNull("no binding for " + kv[0], value);
			Assert.assertEquals(kv[1], value.toString());
		}
	}

	private void assertUnifies(String s1, String s2, String expected) {
		assertSubstitution(expected, mm.unify(parser.parse(s1), parser.parse(s2)));
	}

	@Test
	public void testUnifiesVariablesAndConstants() {
		Variable x = new Variable("x");
		assertSubstitution("", mm.unify(x, new Variable("x")));
		assertSubstitution("x=Three", mm.unify(x, new Constant("Three")));
		assertSubstitution("x=Three", mm.unify(new Constant("Three"), x));
	}

	@Test
	public void testUnifiesCompoundExpressions() {
		assertUnifies("P(x,Four,y)", "P(Six,y,Four)", "x=Six y=Four");
		assertUnifies("Q(x)", "Q(B)", "x=B");
		assertUnifies("(American(x) AND Weapon(B))", "(American(A) AND Weapon(y))", "x=A y=B");
		assertUnifies("P(F(x,z),G(u,z))", "P(F(y,a),y)", "x=G(u,a) z=a y=G(u,a)");
		// aima-python issue 1053: x is bound to F(A), not to F(z)
		assertUnifies("P(A,x,F(G(y)))", "P(z,F(z),F(u))", "z=A x=F(A) u=G(y)");
		assertUnifies("P(x,A,F(G(y)))", "P(F(z),z,F(u))", "x=F(A) z=A u=G(y)");
		assertUnifies("Knows(John,x)", "Knows(y,Mother(y))", "y=John x=Mother(John)");
	}

	@Test
	public void testFailsOnClashesAndOccurChecks() {
		String[][] pairs = { { "Q(A)", "Q(B)" }, { "P(x,y)", "Q(x,y)" }, { "P(x)", "P(x,y)" },
				{ "Q(x)", "Q(F(x))" }, { "P(x,F(x))", "P(F(y),y)" }, { "Knows(John,x)", "Knows(x,Mother(x))" } };
		for (String[] p : pairs)
			Assert.assertNull(p[0] + " " + p[1], mm.unify(parser.parse(p[0]), parser.parse(p[1])));
	}

	@Test
	public void testExtendsTheGivenSubstitution() {
		Map<Variable, Term> theta = new LinkedHashMap<>();
		theta.put(new Variable("x"), new Constant("A"));
		assertSubstitution("x=A y=A", mm.unify(parser.parse("Q(x)"), parser.parse("Q(y)"), theta));
		Assert.assertNull(mm.unify(parser.parse("Q(x)"), parser.parse("Q(B)"), theta));
		Assert.assertNull(mm.unify(parser.parse("Q(x)"), parser.parse("Q(B)"), null));
	}

	@Test
	public void testUnifyOfFigure91AgreesOnTheBookExamples() {
		Unifier unifier = new Unifier();
		assertSubstitution("x=B", unifier.unify(parser.parse("Q(x)"), parser.parse("Q(B)")));
		assertSubstitution("x=Six y=Four", unifier.unify(parser.parse("P(x,Four,y)"), parser.parse("P(Six,y,Four)")));
		Assert.assertNull(unifier.unify(parser.parse("Q(A)"), parser.parse("Q(B)")));
		Assert.assertNull(unifier.unify(parser.parse("Knows(John,x)"), parser.parse("Knows(x,Mother(x))")));
	}

	// edge cases

	@Test
	public void testIdenticalTermsAndDifferentSymbols() {
		assertUnifies("P(A,B)", "P(A,B)", "");
		Assert.assertNull(mm.unify(parser.parse("P(A)"), parser.parse("Q(A)")));
		Assert.assertNull(mm.unify(parser.parse("P(A)"), parser.parse("P(B)")));
	}
}

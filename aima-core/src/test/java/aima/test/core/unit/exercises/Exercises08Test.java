package aima.test.core.unit.exercises;

import aima.core.logic.fol.SubstVisitor;
import aima.core.logic.fol.domain.FOLDomain;
import aima.core.logic.fol.inference.FOLBCAsk;
import aima.core.logic.fol.inference.FOLFCAsk;
import aima.core.logic.fol.kb.FOLKnowledgeBase;
import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.FOLParser;
import aima.core.logic.fol.parsing.ast.AtomicSentence;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tests for the exercises of chapter 8 (First-Order Logic).
 */
public class Exercises08Test {

	/** The conjunction of the atoms, parenthesized as the parser wants it. */
	private static String conj(String... atoms) {
		String s = atoms[0];
		for (int i = 1; i < atoms.length; i++)
			s = "(" + s + " AND " + atoms[i] + ")";
		return s;
	}

	/** Follows the chains of bindings to the final term. */
	private static Term resolve(Map<Variable, Term> theta, Term t) {
		SubstVisitor subst = new SubstVisitor();
		for (int i = 0; i < 100; i++) {
			Term next = subst.subst(theta, t);
			if (next.equals(t))
				return t;
			t = next;
		}
		return t;
	}

	private static List<HashMap<Variable, Term>> bc(FOLKnowledgeBase kb, String query) {
		return new FOLBCAsk().folBcAsk(kb, new Literal((AtomicSentence) new FOLParser(kb.domain).parse(query)));
	}

	private static final String[][] PARENTS = { { "George", "Elizabeth" }, { "George", "Margaret" }, { "Mum", "Elizabeth" },
			{ "Mum", "Margaret" }, { "Elizabeth", "Charles" }, { "Elizabeth", "Anne" }, { "Elizabeth", "Andrew" },
			{ "Elizabeth", "Edward" }, { "Philip", "Charles" }, { "Philip", "Anne" }, { "Philip", "Andrew" },
			{ "Philip", "Edward" }, { "Spencer", "Diana" }, { "Kydd", "Diana" }, { "Diana", "William" },
			{ "Diana", "Harry" }, { "Charles", "William" }, { "Charles", "Harry" }, { "Anne", "Peter" },
			{ "Anne", "Zara" }, { "Mark", "Peter" }, { "Mark", "Zara" }, { "Andrew", "Beatrice" },
			{ "Andrew", "Eugenie" }, { "Sarah", "Beatrice" }, { "Sarah", "Eugenie" }, { "Edward", "Louise" },
			{ "Edward", "James" }, { "Sophie", "Louise" }, { "Sophie", "James" } };

	private static FOLKnowledgeBase family(boolean forward) {
		FOLDomain d = new FOLDomain();
		for (String[] pc : PARENTS) {
			d.addConstant(pc[0]);
			d.addConstant(pc[1]);
		}
		for (String p : new String[] { "Parent", "Grandparent", "GreatGrandparent", "Ancestor" })
			d.addPredicate(p);
		FOLKnowledgeBase kb = forward ? new FOLKnowledgeBase(d, new FOLFCAsk()) : new FOLKnowledgeBase(d);
		for (String[] pc : PARENTS)
			kb.tell("Parent(" + pc[0] + "," + pc[1] + ")");
		kb.tell("(" + conj("Parent(x,y)", "Parent(y,z)") + " => Grandparent(x,z))");
		kb.tell("(" + conj("Parent(x,y)", "Grandparent(y,z)") + " => GreatGrandparent(x,z))");
		kb.tell("(Parent(x,y) => Ancestor(x,y))");
		kb.tell("(" + conj("Parent(x,y)", "Ancestor(y,z)") + " => Ancestor(x,z))");
		return kb;
	}

	/** The answers by backward chaining, each confirmed by forward chaining, and three non-answers rejected. */
	private static Set<String> answers(String predicate, boolean variableFirst, String constant) {
		FOLKnowledgeBase bc = family(false), fc = family(true);
		String query = variableFirst ? predicate + "(v," + constant + ")" : predicate + "(" + constant + ",v)";
		Set<String> result = new TreeSet<>();
		for (HashMap<Variable, Term> theta : bc(bc, query))
			result.add(resolve(theta, new Variable("v")).toString());
		Set<String> people = new LinkedHashSet<>();
		for (String[] pc : PARENTS)
			people.addAll(Arrays.asList(pc));
		int rejected = 0;
		for (String p : people) {
			String ground = variableFirst ? predicate + "(" + p + "," + constant + ")"
					: predicate + "(" + constant + "," + p + ")";
			boolean entailed = fc.ask(ground).isTrue();
			if (result.contains(p))
				Assert.assertTrue(ground, entailed);
			else if (rejected++ < 3)
				Assert.assertFalse(ground, entailed);
		}
		return result;
	}

	// 8-First-Order-Logic/ex_17
	@Test
	public void testCh08Ex17() {
		Assert.assertEquals(
				new TreeSet<>(Arrays.asList("Beatrice", "Eugenie", "Harry", "James", "Louise", "Peter", "William", "Zara")),
				answers("Grandparent", false, "Elizabeth"));
		Assert.assertEquals(new TreeSet<>(Arrays.asList("George", "Mum")), answers("GreatGrandparent", true, "Zara"));
		Assert.assertEquals(new TreeSet<>(Arrays.asList("Andrew", "Elizabeth", "George", "Mum", "Philip", "Sarah")),
				answers("Ancestor", true, "Eugenie"));
	}

	private static String bit(int b) {
		return b == 1 ? "I" : "O";
	}

	/** The truth tables of the gates, and the full adder and the four-bit adder built from them. */
	private static FOLKnowledgeBase adder() {
		FOLDomain d = new FOLDomain();
		d.addConstant("O");
		d.addConstant("I");
		for (String p : new String[] { "And", "Or", "Xor", "FullAdder", "Add4" })
			d.addPredicate(p);
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d);
		for (int p = 0; p <= 1; p++)
			for (int q = 0; q <= 1; q++) {
				kb.tell("And(" + bit(p) + "," + bit(q) + "," + bit(p & q) + ")");
				kb.tell("Or(" + bit(p) + "," + bit(q) + "," + bit(p | q) + ")");
				kb.tell("Xor(" + bit(p) + "," + bit(q) + "," + bit(p ^ q) + ")");
			}
		kb.tell("(" + conj("Xor(a,b,x)", "Xor(x,c,s)", "And(a,b,y)", "And(x,c,z)", "Or(y,z,co)")
				+ " => FullAdder(a,b,c,s,co))");
		kb.tell("(" + conj("FullAdder(a0,b0,O,s0,c1)", "FullAdder(a1,b1,c1,s1,c2)", "FullAdder(a2,b2,c2,s2,c3)",
				"FullAdder(a3,b3,c3,s3,c4)") + " => Add4(a3,a2,a1,a0,b3,b2,b1,b0,c4,s3,s2,s1,s0))");
		return kb;
	}

	private static int value(Map<Variable, Term> theta, String... bits) {
		int n = 0;
		for (String b : bits)
			n = 2 * n + (resolve(theta, new Variable(b)).toString().equals("I") ? 1 : 0);
		return n;
	}

	private static int add4(FOLKnowledgeBase kb, int x, int y) {
		StringBuilder q = new StringBuilder("Add4(");
		for (int i = 3; i >= 0; i--)
			q.append(bit(x >> i & 1)).append(',');
		for (int i = 3; i >= 0; i--)
			q.append(bit(y >> i & 1)).append(',');
		q.append("c4,s3,s2,s1,s0)");
		List<HashMap<Variable, Term>> thetas = bc(kb, q.toString());
		Assert.assertFalse(thetas.isEmpty());
		return value(thetas.get(0), "c4", "s3", "s2", "s1", "s0");
	}

	// 8-First-Order-Logic/ex_33
	@Test
	public void testCh08Ex33() {
		FOLKnowledgeBase kb = adder();
		for (int x = 0; x < 16; x++)
			for (int y = 0; y < 16; y++)
				Assert.assertEquals(x + y, add4(kb, x, y));
	}

	// 8-First-Order-Logic/ex_34
	@Test
	public void testCh08Ex34() {
		FOLKnowledgeBase kb = adder();
		for (int x = 0; x <= 1; x++)
			for (int y = 0; y <= 1; y++)
				for (int z = 0; z <= 1; z++) {
					List<HashMap<Variable, Term>> thetas = bc(kb,
							"FullAdder(" + bit(x) + "," + bit(y) + "," + bit(z) + ",s,co)");
					Assert.assertFalse(thetas.isEmpty());
					Assert.assertEquals(x + y + z, value(thetas.get(0), "co", "s"));
				}
		int[][] pairs = { { 0, 0 }, { 5, 9 }, { 15, 15 }, { 7, 8 }, { 12, 6 }, { 3, 14 } };
		for (int[] p : pairs)
			Assert.assertEquals(p[0] + p[1], add4(kb, p[0], p[1]));
	}
}

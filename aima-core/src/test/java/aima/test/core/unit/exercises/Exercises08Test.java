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
		// as in the community answer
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
		// as in the community answer: 11 + 6 = 17
		Assert.assertEquals(17, add4(kb, 11, 6));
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

	/** The number of models of the formula of the community answer, D^c prod_k 2^(p_k D^k) (D + 1)^(f_k D^k). */
	private static long formula(int domain, int constants, int[] predicates, int[] functions) {
		long n = (long) Math.pow(domain, constants);
		for (int k = 1; k < predicates.length; k++)
			n *= (long) Math.pow(2, predicates[k] * Math.pow(domain, k))
					* (long) Math.pow(domain + 1, functions[k] * Math.pow(domain, k));
		return n;
	}

	/**
	 * The number of models counted one by one: an object for each constant, a truth value for each tuple of each
	 * predicate, and an object or no value for each tuple of each (partial) function, where predicates[k] and
	 * functions[k] are the numbers of symbols of arity k.
	 */
	private static long enumerateModels(int domain, int constants, int[] predicates, int[] functions) {
		List<Integer> choices = new ArrayList<>();
		for (int i = 0; i < constants; i++)
			choices.add(domain);
		for (int k = 1; k < predicates.length; k++)
			for (int i = 0; i < predicates[k] * (int) Math.pow(domain, k); i++)
				choices.add(2);
		for (int k = 1; k < functions.length; k++)
			for (int i = 0; i < functions[k] * (int) Math.pow(domain, k); i++)
				choices.add(domain + 1);
		int[] digits = new int[choices.size()];
		long count = 0;
		while (true) {
			count++;
			int i = 0;
			while (i < digits.length && ++digits[i] == choices.get(i))
				digits[i++] = 0;
			if (i == digits.length)
				return count;
		}
	}

	// 8-First-Order-Logic/ex_6
	@Test
	public void testCh08Ex06() {
		// domain size, constants, predicates and functions by arity (index 0 unused)
		int[][][] cases = { { { 2, 1 }, { 0, 1 }, { 0, 1 } }, { { 2, 2 }, { 0, 1, 1 }, { 0, 0, 0 } },
				{ { 3, 1 }, { 0, 1 }, { 0, 1 } }, { { 2, 0 }, { 0, 0, 1 }, { 0, 1, 0 } } };
		for (int[][] c : cases)
			// as in the community answer
			Assert.assertEquals(formula(c[0][0], c[0][1], c[1], c[2]), enumerateModels(c[0][0], c[0][1], c[1], c[2]));
	}

	// 8-First-Order-Logic/ex_13
	@Test
	public void testCh08Ex13() {
		// as in the community answer: the one-directional sentence (b) gives understanding both ways, and with
		// mutual understanding leading to friendship and transitivity, friendship propagates
		String[] queries = { "Understands(Bob,Ann)", "Understands(Ann,Bob)", "Friend(Ann,Cid)", "Understands(Ann,Cid)" };
		boolean[] entailed = { true, true, true, false };
		for (int i = 0; i < queries.length; i++) {
			FOLDomain d = new FOLDomain();
			for (String c : new String[] { "Ann", "Bob", "Cid", "Italian", "Greek" })
				d.addConstant(c);
			for (String p : new String[] { "SpeaksLanguage", "Understands", "Friend" })
				d.addPredicate(p);
			FOLKnowledgeBase kb = new FOLKnowledgeBase(d, new FOLFCAsk());
			kb.tell("(" + conj("SpeaksLanguage(x,l)", "SpeaksLanguage(y,l)") + " => Understands(x,y))");
			kb.tell("(" + conj("Understands(x,y)", "Understands(y,x)") + " => Friend(x,y))");
			kb.tell("(" + conj("Friend(x,y)", "Friend(y,z)") + " => Friend(x,z))");
			kb.tell("SpeaksLanguage(Ann,Italian)");
			kb.tell("SpeaksLanguage(Bob,Italian)");
			kb.tell("SpeaksLanguage(Bob,Greek)");
			kb.tell("SpeaksLanguage(Cid,Greek)");
			Assert.assertEquals(queries[i], entailed[i], kb.ask(queries[i]).isTrue());
		}
	}

	// 8-First-Order-Logic/ex_18
	@Test
	public void testCh08Ex18() {
		// the counter-model of the community answer, restricted to a finite slice: naturals {0, k} and extra
		// numbers {1, k}, all NatNum; S adds one to k, and x + y is x for an extra x, y + k otherwise
		int n = 12;
		java.util.function.UnaryOperator<List<Integer>> s = x -> Arrays.asList(x.get(0), x.get(1) + 1);
		java.util.function.BinaryOperator<List<Integer>> plus = (x, y) -> {
			if (x.get(0) == 1)
				return x;
			for (int i = 0; i < x.get(1); i++)
				y = s.apply(y);
			return y;
		};
		List<List<Integer>> domain = new ArrayList<>();
		for (int kind = 0; kind <= 1; kind++)
			for (int k = 0; k < n; k++)
				domain.add(Arrays.asList(kind, k));
		List<Integer> zero = Arrays.asList(0, 0);
		for (List<Integer> x : domain) {
			Assert.assertNotEquals(zero, s.apply(x));
			Assert.assertEquals(x, plus.apply(zero, x));
			for (List<Integer> y : domain) {
				if (!x.equals(y))
					Assert.assertNotEquals(s.apply(x), s.apply(y));
				Assert.assertEquals(s.apply(plus.apply(x, y)), plus.apply(s.apply(x), y));
			}
		}
		// as in the community answer: a0 + 1 = a0 but 1 + a0 = a1
		List<Integer> one = Arrays.asList(0, 1), a0 = Arrays.asList(1, 0);
		Assert.assertEquals(a0, plus.apply(a0, one));
		Assert.assertEquals(Arrays.asList(1, 1), plus.apply(one, a0));
	}
}

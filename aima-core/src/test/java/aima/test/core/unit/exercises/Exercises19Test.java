package aima.test.core.unit.exercises;

import aima.core.learning.knowledge.FOIL;
import aima.core.logic.fol.domain.FOLDomain;
import aima.core.logic.fol.inference.FOLFCAsk;
import aima.core.logic.fol.inference.FOLOTTERLikeTheoremProver;
import aima.core.logic.fol.inference.InferenceProcedure;
import aima.core.logic.fol.inference.InferenceResult;
import aima.core.logic.fol.inference.proof.Proof;
import aima.core.logic.fol.kb.FOLKnowledgeBase;
import aima.core.logic.fol.kb.data.Clause;
import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.ast.Constant;
import aima.core.logic.fol.parsing.ast.Predicate;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tests for the exercises of chapter 19 (Knowledge in Learning).
 */
public class Exercises19Test {

	// 19-Knowledge-In-Learning/ex_1
	@Test
	public void testCh19Ex01() {
		// resolution (with the clauses of the CNF of the determination) and forward chaining
		for (InferenceProcedure ip : Arrays.<InferenceProcedure>asList(new FOLOTTERLikeTheoremProver(10000, false),
				new FOLFCAsk())) {
			FOLDomain d = new FOLDomain();
			for (String c : new String[] { "Fernando", "Pedro", "Brazil", "Portuguese" })
				d.addConstant(c);
			d.addPredicate("Nationality");
			d.addPredicate("Language");
			FOLKnowledgeBase kb = new FOLKnowledgeBase(d, ip);
			// nationality determines language
			kb.tell("(((Nationality(x,n) AND Nationality(y,n)) AND Language(x,l)) => Language(y,l))");
			kb.tell("Nationality(Fernando,Brazil)");
			kb.tell("Nationality(Pedro,Brazil)");
			kb.tell("Language(Pedro,Portuguese)");
			Assert.assertTrue(kb.ask("Language(Fernando,Portuguese)").isTrue());
		}
		// as in the community answer: Fernando speaks Portuguese, S is the Skolem constant of the negated
		// conclusion, and the refutation takes four binary resolution steps
		FOLDomain d = new FOLDomain();
		for (String c : new String[] { "Fernando", "S", "Brazil", "Portuguese", "Spanish" })
			d.addConstant(c);
		d.addPredicate("Nationality");
		d.addPredicate("Language");
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d, new FOLOTTERLikeTheoremProver(2000, false));
		kb.tell("(((Nationality(x,n) AND Nationality(y,n)) AND Language(x,l)) => Language(y,l))");
		kb.tell("Nationality(Fernando,Brazil)");
		kb.tell("Language(Fernando,Portuguese)");
		kb.tell("Nationality(S,Brazil)");
		Assert.assertTrue(kb.ask("Language(S,Portuguese)").isTrue());
		Assert.assertFalse(kb.ask("Language(S,Spanish)").isTrue());
		java.util.function.Function<String, Clause> clause = clauseParser(d);
		Clause determination = clause.apply("(NOT(Nationality(x,n)) OR (NOT(Nationality(y,n)) OR (NOT(Language(x,l)) OR Language(y,l))))");
		Set<Clause> step = clause.apply("NOT(Language(S,Portuguese))").binaryResolvents(determination);
		Assert.assertEquals(1, step.size());
		Clause first = step.iterator().next();
		Assert.assertEquals(clause.apply("(NOT(Nationality(x,n)) OR (NOT(Nationality(S,n)) OR NOT(Language(x,Portuguese))))")
				.getEqualityIdentity(), first.getEqualityIdentity());
		Clause second = clause.apply("(NOT(Nationality(x,Brazil)) OR NOT(Language(x,Portuguese)))");
		Assert.assertTrue(first.binaryResolvents(clause.apply("Nationality(S,Brazil)")).stream()
				.anyMatch(c -> c.getEqualityIdentity().equals(second.getEqualityIdentity())));
		step = second.binaryResolvents(clause.apply("Nationality(Fernando,Brazil)"));
		Assert.assertEquals(1, step.size());
		Clause third = step.iterator().next();
		Assert.assertEquals(clause.apply("NOT(Language(Fernando,Portuguese))").getEqualityIdentity(),
				third.getEqualityIdentity());
		step = third.binaryResolvents(clause.apply("Language(Fernando,Portuguese)"));
		Assert.assertEquals(1, step.size());
		Assert.assertTrue(step.iterator().next().isEmpty());
	}

	/** A parser of the sentences of the domain into their first clause in CNF. */
	private static java.util.function.Function<String, Clause> clauseParser(FOLDomain domain) {
		aima.core.logic.fol.parsing.FOLParser parser = new aima.core.logic.fol.parsing.FOLParser(domain);
		aima.core.logic.fol.CNFConverter cnf = new aima.core.logic.fol.CNFConverter(parser);
		return s -> cnf.convertToCNF(parser.parse(s)).getConjunctionOfClauses().get(0);
	}

	private static final String[][] PARENTS = { { "Ann", "Bob" }, { "Bob", "Cid" }, { "Cid", "Dan" },
			{ "Ann", "Eve" }, { "Eve", "Fay" } };

	private static Set<List<String>> ancestors() {
		Set<List<String>> result = new HashSet<>();
		for (String[] p : PARENTS)
			result.add(Arrays.asList(p[0], p[1]));
		boolean grown = true;
		while (grown) {
			grown = false;
			for (List<String> a : new ArrayList<>(result))
				for (String[] p : PARENTS)
					if (a.get(1).equals(p[0]))
						grown |= result.add(Arrays.asList(a.get(0), p[1]));
		}
		return result;
	}

	/**
	 * The least fixpoint of the learned clauses over the ground facts, each fact as the list of its predicate
	 * and its constants: a clause adds its head for every binding that makes its body true.
	 */
	private static Set<List<String>> derived(Set<Clause> clauses, Literal target, Set<List<String>> facts) {
		Set<List<String>> all = new HashSet<>(facts);
		for (boolean grown = true; grown;) {
			grown = false;
			for (Clause c : clauses) {
				List<Literal> body = new ArrayList<>(c.getLiterals());
				body.remove(target);
				List<Map<String, String>> bindings = new ArrayList<>();
				bindings.add(new HashMap<>());
				for (Literal l : body) {
					List<Map<String, String>> next = new ArrayList<>();
					for (Map<String, String> theta : bindings)
						for (List<String> fact : all) {
							List<Term> args = l.getAtomicSentence().getArgs();
							if (!fact.get(0).equals(l.getAtomicSentence().getSymbolicName()) || fact.size() != args.size() + 1)
								continue;
							Map<String, String> extended = new HashMap<>(theta);
							boolean ok = true;
							for (int i = 0; i < args.size() && ok; i++) {
								String name = args.get(i).toString(), value = fact.get(i + 1);
								ok = extended.getOrDefault(name, value).equals(value);
								extended.put(name, value);
							}
							if (ok)
								next.add(extended);
						}
					bindings = next;
				}
				for (Map<String, String> theta : bindings) {
					List<String> head = new ArrayList<>(Collections.singletonList(target.getAtomicSentence().getSymbolicName()));
					for (Term t : target.getAtomicSentence().getArgs())
						head.add(theta.get(t.toString()));
					grown |= all.add(head);
				}
			}
		}
		return all;
	}

	// 19-Knowledge-In-Learning/ex_8
	@Test
	public void testCh19Ex08() {
		FOLDomain d = new FOLDomain();
		Set<String> people = new HashSet<>();
		for (String[] p : PARENTS)
			people.addAll(Arrays.asList(p));
		for (String c : people)
			d.addConstant(c);
		d.addPredicate("Parent");
		d.addPredicate("Ancestor");
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d);
		for (String[] p : PARENTS)
			kb.tell("Parent(" + p[0] + "," + p[1] + ")");
		Variable x = new Variable("x"), y = new Variable("y");
		Set<List<String>> positive = ancestors();
		List<HashMap<Variable, Constant>> pos = new ArrayList<>(), neg = new ArrayList<>();
		for (String a : people)
			for (String b : people) {
				HashMap<Variable, Constant> m = new HashMap<>();
				m.put(x, new Constant(a));
				m.put(y, new Constant(b));
				(positive.contains(Arrays.asList(a, b)) ? pos : neg).add(m);
			}
		FOIL foil = new FOIL(kb);
		Set<Clause> clauses = foil.apply(Arrays.asList(pos, neg),
				new Literal(new Predicate("Ancestor", Arrays.<Term>asList(x, y))));
		Assert.assertFalse(clauses.isEmpty());
		Set<List<String>> known = new HashSet<>();
		for (String[] p : PARENTS)
			known.add(Arrays.asList("Parent", p[0], p[1]));
		Set<List<String>> closure = derived(clauses, new Literal(new Predicate("Ancestor", Arrays.<Term>asList(x, y))), known);
		for (HashMap<Variable, Constant> m : pos)
			Assert.assertTrue(m.toString(), closure.contains(Arrays.asList("Ancestor", m.get(x).getValue(), m.get(y).getValue())));
		for (HashMap<Variable, Constant> m : neg)
			Assert.assertFalse(m.toString(), closure.contains(Arrays.asList("Ancestor", m.get(x).getValue(), m.get(y).getValue())));
		// as in the community answer: on the family of the answer, 20 positive and 80 negative pairs,
		// Parent(x, y) first (gain 27.86); in the second clause four literals tie at 7.00, and after
		// Parent(x, z) the gain prefers Parent(z, w) (25.36) to Parent(z, y) (20.68)
		String[][] family = { { "Elizabeth", "Anne" }, { "Elizabeth", "Andrew" }, { "Philip", "Anne" },
				{ "Philip", "Andrew" }, { "Anne", "Peter" }, { "Anne", "Zara" }, { "Mark", "Peter" }, { "Mark", "Zara" },
				{ "Andrew", "Beatrice" }, { "Andrew", "Eugenie" }, { "Sarah", "Beatrice" }, { "Sarah", "Eugenie" } };
		FOLDomain royal = new FOLDomain();
		Set<String> names = new java.util.TreeSet<>();
		for (String[] p : family)
			names.addAll(Arrays.asList(p));
		for (String c : names)
			royal.addConstant(c);
		royal.addPredicate("Parent");
		royal.addPredicate("Ancestor");
		// FOIL tells the knowledge base the examples its clauses cover, so it learns on a copy of the facts
		FOLKnowledgeBase facts = new FOLKnowledgeBase(royal), learning = new FOLKnowledgeBase(royal);
		Set<List<String>> parents = new HashSet<>(), descendants = new HashSet<>();
		for (String[] p : family) {
			facts.tell("Parent(" + p[0] + "," + p[1] + ")");
			learning.tell("Parent(" + p[0] + "," + p[1] + ")");
			parents.add(Arrays.asList(p[0], p[1]));
		}
		descendants.addAll(parents);
		for (boolean grown = true; grown;) {
			grown = false;
			for (List<String> a : new ArrayList<>(descendants))
				for (List<String> p : parents)
					if (a.get(1).equals(p.get(0)))
						grown |= descendants.add(Arrays.asList(a.get(0), p.get(1)));
		}
		List<HashMap<Variable, Constant>> positives = new ArrayList<>(), negatives = new ArrayList<>(),
				grand = new ArrayList<>();
		for (String a : names)
			for (String b : names) {
				HashMap<Variable, Constant> m = new HashMap<>();
				m.put(x, new Constant(a));
				m.put(y, new Constant(b));
				(descendants.contains(Arrays.asList(a, b)) ? positives : negatives).add(m);
				if (descendants.contains(Arrays.asList(a, b)) && !parents.contains(Arrays.asList(a, b)))
					grand.add(m);
			}
		Assert.assertEquals(10, names.size());
		Assert.assertEquals(20, positives.size());
		Assert.assertEquals(80, negatives.size());
		Literal target = new Literal(new Predicate("Ancestor", Arrays.<Term>asList(x, y)));
		Set<Clause> learned = new FOIL(learning).apply(Arrays.asList(new ArrayList<>(positives), new ArrayList<>(negatives)),
				target);
		Assert.assertEquals(2, learned.size());
		Assert.assertTrue(learned.toString(), learned.stream().anyMatch(c -> c.getNumberLiterals() == 2
				&& c.getLiterals().contains(new Literal(new Predicate("Parent", Arrays.<Term>asList(x, y))))));
		// the tie of the second clause is broken in the order of NEW-LITERALS: with the new variables named
		// z, w, u in the order of their first occurrence, the clause is
		// Ancestor(x, y) <= Ancestor(x, z) and Ancestor(z, w) and Ancestor(u, y)
		Clause second = learned.stream().filter(c -> c.getNumberLiterals() > 2).findFirst().get();
		Map<String, String> renaming = new HashMap<>();
		renaming.put("x", "x");
		renaming.put("y", "y");
		List<String> body = new ArrayList<>();
		for (Literal l : second.getLiterals())
			if (!l.equals(target)) {
				List<String> args = new ArrayList<>();
				for (Term t : l.getAtomicSentence().getArgs()) {
					renaming.computeIfAbsent(t.toString(), k -> String.valueOf("zwu".charAt(renaming.size() - 2)));
					args.add(renaming.get(t.toString()));
				}
				body.add(l.getAtomicSentence().getSymbolicName() + "(" + String.join(",", args) + ")");
			}
		Assert.assertEquals(Arrays.asList("Ancestor(x,z)", "Ancestor(z,w)", "Ancestor(u,y)"), body);
		FOIL foil2 = new FOIL(facts);
		Variable z = new Variable("z"), w = new Variable("w");
		java.util.function.BiFunction<String, List<Term>, Literal> literal = (p, args) -> new Literal(new Predicate(p, args));
		Assert.assertEquals(-12 * Math.log(0.2) / Math.log(2),
				foil2.gain(literal.apply("Parent", Arrays.asList(x, y)), Arrays.asList(positives, negatives)), 1e-9);
		Assert.assertEquals(14.7393, foil2.gain(literal.apply("Parent", Arrays.asList(x, z)), Arrays.asList(positives, negatives)),
				14.7393e-4);
		for (List<String> p : parents)
			facts.tell("Ancestor(" + p.get(0) + "," + p.get(1) + ")");
		for (Literal l : Arrays.asList(literal.apply("Parent", Arrays.asList(x, z)), literal.apply("Parent", Arrays.asList(z, y)),
				literal.apply("Ancestor", Arrays.asList(x, z)), literal.apply("Ancestor", Arrays.asList(z, y))))
			Assert.assertEquals(l.toString(), 6.9963, foil2.gain(l, Arrays.asList(grand, negatives)), 6.9963e-4);
		List<List<HashMap<Variable, Constant>>> extended = Arrays.asList(new ArrayList<>(), new ArrayList<>());
		for (HashMap<Variable, Constant> e : grand)
			extended.get(0).addAll(foil2.extendExample(e, literal.apply("Parent", Arrays.asList(x, z))));
		for (HashMap<Variable, Constant> e : negatives)
			extended.get(1).addAll(foil2.extendExample(e, literal.apply("Parent", Arrays.asList(x, z))));
		double log6 = Math.log(6) / Math.log(2);
		Assert.assertEquals(8 * log6, foil2.gain(literal.apply("Parent", Arrays.asList(z, y)), extended), 1e-9);
		Assert.assertEquals(16 * (log6 - 1), foil2.gain(literal.apply("Parent", Arrays.asList(z, w)), extended), 1e-9);
	}

	// ---- parity with the other ports ----

	private static java.util.function.Function<String, Clause> pqrClauses() {
		FOLDomain domain = new FOLDomain();
		domain.addConstant("A");
		domain.addConstant("B");
		domain.addFunction("F");
		for (String p : new String[] { "P", "Q", "R" })
			domain.addPredicate(p);
		return clauseParser(domain);
	}

	private static boolean resolvesTo(String c1, String c2, String expected) {
		java.util.function.Function<String, Clause> clause = pqrClauses();
		Clause a = clause.apply(c1), b = clause.apply(c2), want = clause.apply(expected);
		for (Clause r : a.binaryResolvents(b))
			if (r.getEqualityIdentity().equals(want.getEqualityIdentity()))
				return true;
		return false;
	}

	// 19-Knowledge-In-Learning/ex_5
	@Test
	public void testCh19Ex05() {
		Assert.assertTrue(resolvesTo("(P(A,B) OR R(z))", "NOT(R(w))", "P(A,B)"));
		Assert.assertTrue(resolvesTo("Q(A,B)", "(NOT(Q(x,y)) OR P(x,y))", "P(A,B)"));
		Assert.assertTrue(resolvesTo("(NOT(P(x,y)) OR Q(x,F(y)))", "(NOT(Q(u,v)) OR P(u,v))", "(NOT(P(x,y)) OR P(x,F(y)))"));
		// as in the community answer
		// a. no C2 exists for C1 = P(x, y) => Q(x, y): a literal of C1 always survives
		java.util.function.Function<String, Clause> clause = pqrClauses();
		Clause c1 = clause.apply("(NOT(P(x,y)) OR Q(x,y))"), target = clause.apply("P(A,B)");
		for (String c2 : new String[] { "P(A,B)", "NOT(Q(A,B))", "(NOT(Q(u,v)) OR P(u,v))", "(Q(A,B) OR P(A,B))",
				"(P(u,v) OR NOT(Q(u,v)))" })
			for (Clause r : c1.binaryResolvents(clause.apply(c2))) {
				Assert.assertFalse(r.isEmpty());
				Assert.assertNotEquals(target.getEqualityIdentity(), r.getEqualityIdentity());
				Assert.assertTrue(r.getLiterals().stream().anyMatch(l -> l.getAtomicSentence().getSymbolicName().equals("Q")
						&& l.isPositiveLiteral() || l.getAtomicSentence().getSymbolicName().equals("P") && l.isNegativeLiteral()));
			}
		// with the implication reversed, C2 = Q(A, B) works; b. and c.: one example of each kind
		String[][] cases = { { "(NOT(Q(x,y)) OR P(x,y))", "Q(A,B)", "P(A,B)" }, { "(NOT(Q(z)) OR P(A,B))", "Q(w)", "P(A,B)" },
				{ "(P(A,B) OR Q(z))", "NOT(Q(w))", "P(A,B)" }, { "(NOT(Q(z)) OR P(A,B))", "(Q(w) OR P(A,B))", "P(A,B)" },
				{ "(NOT(P(x,y)) OR Q(x,y))", "(NOT(Q(u,v)) OR P(u,F(v)))", "(NOT(P(x,y)) OR P(x,F(y)))" },
				{ "(NOT(P(x,y)) OR Q(x,F(y)))", "(NOT(Q(u,v)) OR P(u,v))", "(NOT(P(x,y)) OR P(x,F(y)))" },
				{ "(NOT(P(x,y)) OR (NOT(Q(z)) OR P(x,F(y))))", "Q(w)", "(NOT(P(x,y)) OR P(x,F(y)))" } };
		for (String[] c : cases)
			Assert.assertTrue(Arrays.toString(c), resolvesTo(c[0], c[1], c[2]));
	}

	// 19-Knowledge-In-Learning/ex_7
	@Test
	public void testCh19Ex07() {
		FOLDomain domain = new FOLDomain();
		domain.addConstant("A");
		domain.addConstant("B");
		domain.addPredicate("P");
		domain.addPredicate("Target");
		FOLKnowledgeBase kb = new FOLKnowledgeBase(domain);
		kb.tell("P(A,B)");
		List<Term> head = new ArrayList<>();
		for (String v : new String[] { "a", "b", "c", "d", "e" })
			head.add(new Variable(v));
		List<Literal> literals = new FOIL(kb).newLiterals(new Clause(Arrays.asList(new Literal(new Predicate("Target", head)))));
		// 6 * 6 pairs over the 5 variables and a new one, less the one with only the new variable
		Assert.assertEquals(35, literals.size());
		for (Literal l : literals)
			Assert.assertTrue(l.getAtomicSentence().getArgs().stream().anyMatch(head::contains));
		// as in the community answer: sum over k < r of C(r, k) n^(r - k) B_k, with B_k the Bell numbers
		int[] bell = { 1, 1, 2, 5 };
		java.util.function.IntBinaryOperator count = (n, r) -> {
			int sum = 0;
			for (int k = 0; k < r; k++) {
				int binomial = 1;
				for (int i = 0; i < k; i++)
					binomial = binomial * (r - i) / (i + 1);
				sum += binomial * (int) Math.pow(n, r - k) * bell[k];
			}
			return sum;
		};
		Assert.assertEquals(35, count.applyAsInt(5, 2));
		Assert.assertEquals(230, count.applyAsInt(5, 3));
		// one literal for each renaming of the new variables
		domain.addConstant("C");
		domain.addPredicate("R");
		FOLKnowledgeBase ternary = new FOLKnowledgeBase(domain);
		ternary.tell("R(A,B,C)");
		literals = new FOIL(ternary).newLiterals(new Clause(Arrays.asList(new Literal(new Predicate("Target", head)))));
		Assert.assertEquals(count.applyAsInt(5, 3), literals.size());
	}
}

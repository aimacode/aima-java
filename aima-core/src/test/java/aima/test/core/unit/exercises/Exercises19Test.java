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

	/** True if the body of the clause, other than the target literal, holds for the bindings. */
	private static boolean covers(FOLKnowledgeBase kb, Clause c, Map<Variable, Constant> example, String target) {
		List<Map<Variable, Constant>> extended = new ArrayList<>();
		extended.add(example);
		for (Literal l : c.getLiterals()) {
			if (l.getAtomicSentence().getSymbolicName().equals(target))
				continue;
			List<Map<Variable, Constant>> next = new ArrayList<>();
			for (Map<Variable, Constant> m : extended) {
				InferenceResult r = kb.ask(kb.subst(new HashMap<Variable, Term>(m), l).toString());
				if (r.isTrue())
					for (Proof p : r.getProofs()) {
						Map<Variable, Constant> h = new HashMap<>(m);
						for (Map.Entry<Variable, Term> e : p.getAnswerBindings().entrySet())
							h.put(e.getKey(), new Constant(e.getValue().toString()));
						next.add(h);
					}
			}
			extended = next;
		}
		return !extended.isEmpty();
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
		for (HashMap<Variable, Constant> m : pos)
			Assert.assertTrue(m.toString(), clauses.stream().anyMatch(c -> covers(kb, c, m, "Ancestor")));
		for (HashMap<Variable, Constant> m : neg)
			Assert.assertFalse(m.toString(), clauses.stream().anyMatch(c -> covers(kb, c, m, "Ancestor")));
	}

	// ---- parity with the other ports ----

	private static boolean resolvesTo(String c1, String c2, String expected) {
		FOLDomain domain = new FOLDomain();
		domain.addConstant("A");
		domain.addConstant("B");
		domain.addFunction("F");
		for (String p : new String[] { "P", "Q", "R" })
			domain.addPredicate(p);
		aima.core.logic.fol.parsing.FOLParser parser = new aima.core.logic.fol.parsing.FOLParser(domain);
		aima.core.logic.fol.CNFConverter cnf = new aima.core.logic.fol.CNFConverter(parser);
		java.util.function.Function<String, Clause> clause = s -> cnf.convertToCNF(parser.parse(s)).getConjunctionOfClauses().get(0);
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
	}
}

package aima.test.core.unit.exercises;

import aima.core.logic.fol.SubstVisitor;
import aima.core.logic.fol.Unifier;
import aima.core.logic.fol.domain.FOLDomain;
import aima.core.logic.fol.inference.FOLBCAsk;
import aima.core.logic.fol.inference.FOLFCAsk;
import aima.core.logic.fol.inference.FOLTFMResolution;
import aima.core.logic.fol.inference.InferenceResult;
import aima.core.logic.fol.inference.proof.Proof;
import aima.core.logic.fol.kb.FOLKnowledgeBase;
import aima.core.logic.fol.kb.FOLKnowledgeBaseFactory;
import aima.core.logic.fol.kb.data.CNF;
import aima.core.logic.fol.kb.data.Literal;
import aima.core.logic.fol.parsing.FOLParser;
import aima.core.logic.fol.parsing.ast.AtomicSentence;
import aima.core.logic.fol.parsing.ast.Constant;
import aima.core.logic.fol.parsing.ast.Sentence;
import aima.core.logic.fol.parsing.ast.Term;
import aima.core.logic.fol.parsing.ast.Variable;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tests for the exercises of chapter 9 (Inference in First-Order Logic).
 */
public class Exercises09Test {

	private static FOLDomain domain(String[] constants, String[] functions, String[] predicates) {
		FOLDomain d = new FOLDomain();
		for (String c : constants)
			d.addConstant(c);
		for (String f : functions)
			d.addFunction(f);
		for (String p : predicates)
			d.addPredicate(p);
		return d;
	}

	private static void unifyPairs(String john) {
		FOLDomain d = domain(new String[] { "A", "B", john }, new String[] { "G", "Father" },
				new String[] { "P", "Q", "Older", "Knows" });
		FOLParser parser = new FOLParser(d);
		String[][] pairs = { { "P(A,B,B)", "P(x,y,z)" }, { "P(A,A,B)", "P(x,y,z)" }, { "Q(y,G(A,B))", "Q(G(x,x),y)" },
				{ "Older(Father(y),y)", "Older(Father(x)," + john + ")" }, { "Knows(Father(y),y)", "Knows(x,x)" } };
		SubstVisitor subst = new SubstVisitor();
		for (int i = 0; i < pairs.length; i++) {
			Sentence s1 = parser.parse(pairs[i][0]), s2 = parser.parse(pairs[i][1]);
			Map<Variable, Term> theta = new Unifier().unify(s1, s2);
			if (i == 2 || i == 4) {
				// G(x,x) = G(A,B) needs x = A and x = B; y = Father(y) fails the occurs check
				Assert.assertNull(pairs[i][0], theta);
				continue;
			}
			Assert.assertNotNull(pairs[i][0], theta);
			Assert.assertEquals(subst.subst(theta, s1), subst.subst(theta, s2));
		}
	}

	// 9-Inference-In-First-Order-Logic/ex_4
	@Test
	public void testCh09Ex04() {
		unifyPairs("John");
	}

	// 9-Inference-In-First-Order-Logic/ex_5
	@Test
	public void testCh09Ex05() {
		unifyPairs("Jerry");
	}

	private static FOLKnowledgeBase hornKB(FOLKnowledgeBase kb) {
		kb.tell("(P(F(x)) => P(x))");
		kb.tell("(Q(x) => P(F(x)))");
		kb.tell("P(A)");
		kb.tell("Q(B)");
		return kb;
	}

	private static FOLDomain hornDomain() {
		return domain(new String[] { "A", "B" }, new String[] { "F" }, new String[] { "P", "Q" });
	}

	// 9-Inference-In-First-Order-Logic/ex_9
	@Test
	public void testCh09Ex09() throws InterruptedException {
		FOLKnowledgeBase fc = hornKB(new FOLKnowledgeBase(hornDomain(), new FOLFCAsk()));
		Assert.assertTrue(fc.ask("P(B)").isTrue());
		Assert.assertFalse(fc.ask("Q(A)").isTrue());
		// depth-first backward chaining on P(B) keeps proving P(F(B)), P(F(F(B))), ...
		FOLKnowledgeBase bc = hornKB(new FOLKnowledgeBase(hornDomain()));
		Throwable[] thrown = { null };
		Thread t = new Thread(null, () -> {
			try {
				new FOLBCAsk().folBcAsk(bc, new Literal((AtomicSentence) new FOLParser(bc.domain).parse("P(B)")));
			} catch (StackOverflowError e) {
				thrown[0] = e;
			}
		}, "bc", 1 << 17);
		t.setDaemon(true);
		t.start();
		t.join(60000);
		Assert.assertFalse(t.isAlive());
		Assert.assertTrue(thrown[0] instanceof StackOverflowError);
	}

	// 9-Inference-In-First-Order-Logic/ex_17
	@Test
	public void testCh09Ex17() {
		for (FOLKnowledgeBase kb : Arrays.asList(FOLKnowledgeBaseFactory.createWeaponsKnowledgeBase(new FOLBCAsk()),
				FOLKnowledgeBaseFactory.createWeaponsKnowledgeBase(new FOLFCAsk()))) {
			InferenceResult answer = kb.ask("Criminal(x)");
			Assert.assertTrue(answer.isTrue());
			Set<Term> bindings = new HashSet<>();
			for (Proof p : answer.getProofs())
				bindings.add(resolve(p.getAnswerBindings(), new Variable("x")));
			Assert.assertEquals(new HashSet<>(Arrays.asList(new Constant("West"))), bindings);
		}
	}

	/** Follows chains of variable bindings to the final term. */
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

	private static FOLKnowledgeBase memberKB() {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(domain(new String[] { "One", "Two", "Three", "Nil" },
				new String[] { "Cons" }, new String[] { "P" }));
		kb.tell("P(x,Cons(x,y))");
		kb.tell("(P(x,z) => P(x,Cons(y,z)))");
		return kb;
	}

	private static Set<Term> answers(FOLKnowledgeBase kb, String query, String var) {
		List<HashMap<Variable, Term>> thetas = new FOLBCAsk()
				.folBcAsk(kb, new Literal((AtomicSentence) new FOLParser(kb.domain).parse(query)));
		Set<Term> result = new HashSet<>();
		for (HashMap<Variable, Term> theta : thetas)
			result.add(resolve(theta, new Variable(var)));
		return result;
	}

	private static Set<Term> constants(String... names) {
		Set<Term> result = new HashSet<>();
		for (String n : names)
			result.add(new Constant(n));
		return result;
	}

	// 9-Inference-In-First-Order-Logic/ex_18
	@Test
	public void testCh09Ex18() {
		FOLKnowledgeBase kb = memberKB();
		Assert.assertEquals(constants("Two", "One", "Three"),
				answers(kb, "P(a,Cons(Two,Cons(One,Cons(Three,Nil))))", "a"));
		Assert.assertEquals(constants("Two"), answers(kb, "P(Two,Cons(One,Cons(a,Cons(Three,Nil))))", "a"));
	}

	// 9-Inference-In-First-Order-Logic/ex_19
	@Test
	public void testCh09Ex19() {
		FOLKnowledgeBase kb = memberKB();
		Assert.assertEquals(constants("One", "Two", "Three"),
				answers(kb, "P(a,Cons(One,Cons(Two,Cons(Three,Nil))))", "a"));
		Assert.assertEquals(constants("Two"), answers(kb, "P(Two,Cons(One,Cons(a,Cons(Three,Nil))))", "a"));
	}

	// 9-Inference-In-First-Order-Logic/ex_24
	@Test
	public void testCh09Ex24() {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(domain(new String[] { "C" }, new String[] {},
				new String[] { "S", "Unrelated" }), new FOLTFMResolution(10000));
		Sentence barber = kb.tell("EXISTS p FORALL q (S(p,q) <=> NOT(S(q,q)))");
		CNF cnf = kb.convertToCNF(barber);
		Assert.assertEquals(2, cnf.getConjunctionOfClauses().size());
		// the clauses are inconsistent, so they entail even an unrelated fact
		Assert.assertTrue(kb.ask("Unrelated(C)").isTrue());
	}

	private static void headOf(String kind) {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(domain(new String[] {}, new String[] {},
				new String[] { kind, "Animal", "HeadOf" }), new FOLTFMResolution(10000));
		kb.tell("FORALL x (" + kind + "(x) => Animal(x))");
		InferenceResult r = kb.ask("FORALL h (EXISTS y (" + kind + "(y) AND HeadOf(h,y)) => EXISTS z (Animal(z) AND HeadOf(h,z)))");
		Assert.assertTrue(r.isTrue());
	}

	// 9-Inference-In-First-Order-Logic/ex_27
	@Test
	public void testCh09Ex27() {
		headOf("Horse");
	}

	// 9-Inference-In-First-Order-Logic/ex_28
	@Test
	public void testCh09Ex28() {
		headOf("Sheep");
	}
}

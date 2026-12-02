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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import aima.core.logic.fol.inference.FOLOTTERLikeTheoremProver;
import aima.core.logic.fol.inference.Demodulation;
import aima.core.logic.fol.parsing.ast.TermEquality;
import aima.core.logic.fol.parsing.ast.Function;
import aima.core.logic.fol.parsing.ast.Predicate;
import aima.core.logic.symbolic.Expr;
import aima.core.logic.symbolic.SymbolicDifferentiation;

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
		// as in the community answer
		Assert.assertEquals(bindings("x", "A", "y", "B", "z", "B"), mgu("P(A,B,B)", "P(x,y,z)", "John"));
		Assert.assertEquals(bindings("x", "John", "y", "John"), mgu("Older(Father(y),y)", "Older(Father(x),John)", "John"));
	}

	/** The most general unifier of the two sentences, each variable mapped to its final term. */
	private static Map<String, String> mgu(String a, String b, String john) {
		FOLDomain d = domain(new String[] { "A", "B", john, "Richard", "IBM", "X", "Y" }, new String[] { "G", "F", "Father", "Mother" },
				new String[] { "P", "Q", "Older", "Knows", "Employs", "Geq" });
		FOLParser parser = new FOLParser(d);
		Map<Variable, Term> theta = new Unifier().unify(parser.parse(a), parser.parse(b));
		if (theta == null)
			return null;
		Map<String, String> result = new java.util.TreeMap<>();
		for (Variable v : theta.keySet())
			result.put(v.getValue(), resolve(theta, v).toString());
		return result;
	}

	private static Map<String, String> bindings(String... pairs) {
		Map<String, String> result = new java.util.TreeMap<>();
		for (int i = 0; i < pairs.length; i += 2)
			result.put(pairs[i], pairs[i + 1]);
		return result;
	}

	// 9-Inference-In-First-Order-Logic/ex_5
	@Test
	public void testCh09Ex05() {
		unifyPairs("Jerry");
		// as in the community answer: the most general unifiers
		Assert.assertEquals(bindings("x", "A", "y", "A", "z", "B"), mgu("P(A,A,B)", "P(x,y,z)", "Jerry"));
		Assert.assertEquals(bindings("x", "Jerry", "y", "Jerry"), mgu("Older(Father(y),y)", "Older(Father(x),Jerry)", "Jerry"));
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
		// as in the community answer: FC stops with these facts
		Set<String> facts = new java.util.TreeSet<>();
		for (aima.core.logic.fol.kb.data.Clause c : fc.getAllClauses())
			if (c.isUnitClause() && c.getNumberPositiveLiterals() == 1)
				facts.add(c.getPositiveLiterals().get(0).toString());
		Assert.assertEquals(new java.util.TreeSet<>(Arrays.asList("P(A)", "Q(B)", "P(F(B))", "P(B)")), facts);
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
		// as in the community answer: the nonempty values of goals up to the first answer, in order, with the
		// variables of the rules shown as _
		FOLKnowledgeBase kb = FOLKnowledgeBaseFactory.createWeaponsKnowledgeBase(new FOLBCAsk());
		List<String> log = new ArrayList<>();
		bcOr(kb, atom(kb, "Criminal(x)"), new HashMap<>(), (goals, theta) -> {
			List<String> shown = new ArrayList<>();
			for (AtomicSentence g : goals)
				shown.add(substAll(theta, g).toString().replaceAll("\\bv+\\d+\\b", "_"));
			log.add(shown.toString());
		}, theta -> true);
		Assert.assertEquals(Arrays.asList("[American(x), Weapon(_), Sells(x,_,_), Hostile(_)]",
				"[Weapon(_), Sells(West,_,_), Hostile(_)]", "[Missile(_)]", "[Sells(West,M1,_), Hostile(_)]",
				"[Missile(M1), Owns(Nono,M1)]", "[Owns(Nono,M1)]", "[Hostile(Nono)]", "[Enemy(Nono,America)]"), log);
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
		// as in the community answer: the solutions in order, and none for the empty list
		Assert.assertEquals(Arrays.asList(), orderedAnswers(kb, "P(a,Nil)", "a"));
		Assert.assertEquals(Arrays.asList("Two", "One", "Three"),
				orderedAnswers(kb, "P(a,Cons(Two,Cons(One,Cons(Three,Nil))))", "a"));
		Assert.assertEquals(Arrays.asList("Two"), orderedAnswers(kb, "P(Two,Cons(One,Cons(a,Cons(Three,Nil))))", "a"));
	}

	// 9-Inference-In-First-Order-Logic/ex_19
	@Test
	public void testCh09Ex19() {
		FOLKnowledgeBase kb = memberKB();
		Assert.assertEquals(constants("One", "Two", "Three"),
				answers(kb, "P(a,Cons(One,Cons(Two,Cons(Three,Nil))))", "a"));
		Assert.assertEquals(constants("Two"), answers(kb, "P(Two,Cons(One,Cons(a,Cons(Three,Nil))))", "a"));
		// as in the community answer: the solutions in order, and none for the empty list
		Assert.assertEquals(Arrays.asList(), orderedAnswers(kb, "P(a,Nil)", "a"));
		Assert.assertEquals(Arrays.asList("One", "Two", "Three"),
				orderedAnswers(kb, "P(a,Cons(One,Cons(Two,Cons(Three,Nil))))", "a"));
		Assert.assertEquals(Arrays.asList("Two"), orderedAnswers(kb, "P(Two,Cons(One,Cons(a,Cons(Three,Nil))))", "a"));
	}

	/**
	 * Depth-first backward chaining in the order of FOL-BC-ASK (Figure 9.6), as the generators of aima-python run it:
	 * the clauses in the order of the KB, the goals of a body from left to right. Each call of the AND step on goals
	 * and on bindings is passed to the trace, and onAnswer gets each answer and returns true to stop.
	 */
	private static boolean bcAnd(FOLKnowledgeBase kb, List<AtomicSentence> goals, Map<Variable, Term> theta,
			java.util.function.BiConsumer<List<AtomicSentence>, Map<Variable, Term>> trace,
			java.util.function.Predicate<Map<Variable, Term>> onAnswer) {
		if (theta == null)
			return false;
		if (goals.isEmpty())
			return onAnswer.test(theta);
		trace.accept(goals, theta);
		List<AtomicSentence> rest = goals.subList(1, goals.size());
		return bcOr(kb, goals.get(0), theta, trace, theta1 -> bcAnd(kb, rest, theta1, trace, onAnswer));
	}

	/** The OR step of the backward chaining of bcAnd: each clause whose head unifies with the goal, in turn. */
	private static boolean bcOr(FOLKnowledgeBase kb, AtomicSentence goal, Map<Variable, Term> theta,
			java.util.function.BiConsumer<List<AtomicSentence>, Map<Variable, Term>> trace,
			java.util.function.Predicate<Map<Variable, Term>> onAnswer) {
		for (aima.core.logic.fol.kb.data.Clause clause : kb.getAllDefiniteClauses()) {
			aima.core.logic.fol.kb.data.Clause c = kb.standardizeApart(clause);
			List<AtomicSentence> body = new ArrayList<>();
			for (Literal l : c.getNegativeLiterals())
				body.add(l.getAtomicSentence());
			Map<Variable, Term> unified = new Unifier().unify(c.getPositiveLiterals().get(0).getAtomicSentence(), goal,
					new HashMap<>(theta));
			if (bcAnd(kb, body, unified, trace, onAnswer))
				return true;
		}
		return false;
	}

	/** The values of the variable in the answers of the query, in the order backward chaining finds them. */
	private static List<String> orderedAnswers(FOLKnowledgeBase kb, String query, String var) {
		List<String> result = new ArrayList<>();
		bcOr(kb, atom(kb, query), new HashMap<>(), (goals, theta) -> {
		}, theta -> {
			result.add(resolve(theta, new Variable(var)).toString());
			return false;
		});
		return result;
	}

	// 9-Inference-In-First-Order-Logic/ex_24
	@Test
	public void testCh09Ex24() {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(domain(new String[] { "C" }, new String[] {},
				new String[] { "S", "Unrelated" }), new FOLTFMResolution(10000));
		Sentence barber = kb.tell("EXISTS p FORALL q (S(p,q) <=> NOT(S(q,q)))");
		CNF cnf = kb.convertToCNF(barber);
		Assert.assertEquals(2, cnf.getConjunctionOfClauses().size());
		// as in the community answer: S(P, q) | S(q, q) and ~S(P, q) | ~S(q, q), with P the Skolem constant
		Assert.assertEquals(Arrays.asList("[S(v,v), S(Sk,v)]", "[~S(v,v), ~S(Sk,v)]"), clauseStrings(cnf.getConjunctionOfClauses()));
		// the clauses are inconsistent, so they entail even an unrelated fact
		Assert.assertTrue(kb.ask("Unrelated(C)").isTrue());
	}

	private static void headOf(String kind) {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(domain(new String[] {}, new String[] {},
				new String[] { kind, "Animal", "HeadOf" }), new FOLTFMResolution(10000));
		kb.tell("FORALL x (" + kind + "(x) => Animal(x))");
		InferenceResult r = kb.ask("FORALL h (EXISTS y (" + kind + "(y) AND HeadOf(h,y)) => EXISTS z (Animal(z) AND HeadOf(h,z)))");
		Assert.assertTrue(r.isTrue());
		// as in the community answer: one clause for the premise, three for the negated conclusion
		List<aima.core.logic.fol.kb.data.Clause> clauses = new ArrayList<>(
				kb.convertToClauses(new FOLParser(kb.domain).parse("FORALL x (" + kind + "(x) => Animal(x))")));
		clauses.addAll(kb.convertToClauses(new FOLParser(kb.domain).parse("NOT(FORALL h (EXISTS x (" + kind
				+ "(x) AND HeadOf(h,x)) => EXISTS y (Animal(y) AND HeadOf(h,y))))")));
		List<String> expected = new ArrayList<>(Arrays.asList("[" + kind + "(Sk)]", "[HeadOf(Sk,Sk)]",
				"[~" + kind + "(v), Animal(v)]", "[~Animal(v), ~HeadOf(Sk,v)]"));
		java.util.Collections.sort(expected);
		Assert.assertEquals(expected, clauseStrings(clauses));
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

	// ---- parity with the other ports ----

	/** Applies the substitution until nothing changes, following chains of bindings. */
	private static AtomicSentence substAll(Map<Variable, Term> theta, AtomicSentence s) {
		SubstVisitor subst = new SubstVisitor();
		for (int i = 0; i < 200; i++) {
			AtomicSentence next = (AtomicSentence) subst.subst(theta, s);
			if (next.equals(s))
				return s;
			s = next;
		}
		return s;
	}

	/**
	 * Depth-bounded backward chaining on the definite clauses of the KB: each goal carries the depth left to it, a
	 * goal with no depth left is not expanded and onCutoff is called instead; onAnswer gets each answer and returns
	 * true to stop.
	 */
	private static boolean boundedBc(FOLKnowledgeBase kb, List<AtomicSentence> goals, List<Integer> depths,
			Map<Variable, Term> theta, java.util.function.Predicate<Map<Variable, Term>> onAnswer, Runnable onCutoff) {
		if (theta == null)
			return false;
		if (goals.isEmpty())
			return onAnswer.test(theta);
		AtomicSentence goal = goals.get(0);
		int depth = depths.get(0);
		if (depth <= 0) {
			onCutoff.run();
			return false;
		}
		for (aima.core.logic.fol.kb.data.Clause clause : kb.getAllDefiniteClauses()) {
			if (!clause.getPositiveLiterals().get(0).getAtomicSentence().getSymbolicName().equals(goal.getSymbolicName()))
				continue;
			aima.core.logic.fol.kb.data.Clause c = kb.standardizeApart(clause);
			List<AtomicSentence> next = new ArrayList<>();
			List<Integer> nextDepths = new ArrayList<>();
			for (Literal l : c.getNegativeLiterals()) {
				next.add(l.getAtomicSentence());
				nextDepths.add(depth - 1);
			}
			next.addAll(goals.subList(1, goals.size()));
			nextDepths.addAll(depths.subList(1, depths.size()));
			Map<Variable, Term> unified = new Unifier().unify(goal, c.getPositiveLiterals().get(0).getAtomicSentence(),
					new HashMap<>(theta));
			if (boundedBc(kb, next, nextDepths, unified, onAnswer, onCutoff))
				return true;
		}
		return false;
	}

	/** The first proof of the query within the depth, as the query with the bindings applied, or null. */
	private static AtomicSentence boundedProve(FOLKnowledgeBase kb, AtomicSentence query, int depth) {
		AtomicSentence[] found = { null };
		boundedBc(kb, new ArrayList<>(Arrays.asList(query)), new ArrayList<>(Arrays.asList(depth)), new HashMap<>(),
				theta -> {
					found[0] = substAll(theta, query);
					return true;
				}, () -> {
				});
		return found[0];
	}

	private static FOLKnowledgeBase kb(String[] constants, String[] functions, String[] predicates, String... sentences) {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(domain(constants, functions, predicates));
		for (String s : sentences)
			kb.tell(s);
		return kb;
	}

	private static AtomicSentence atom(FOLKnowledgeBase kb, String s) {
		return (AtomicSentence) new FOLParser(kb.domain).parse(s);
	}

	/** The eight axioms of the <= exercises, with the facts 0 <= a and b <= 9. */
	private static FOLKnowledgeBase leq(String a, String b) {
		return kb(new String[] { "N0", "N3", "N4", "N5", "N7", "N9" }, new String[] { "Plus" }, new String[] { "Leq" },
				"Leq(N0," + a + ")", "Leq(" + b + ",N9)", "Leq(x,x)", "Leq(x,Plus(x,N0))", "Leq(Plus(x,N0),x)",
				"Leq(Plus(x,y),Plus(y,x))", "((Leq(w,y) AND Leq(x,z)) => Leq(Plus(w,x),Plus(y,z)))",
				"((Leq(x,y) AND Leq(y,z)) => Leq(x,z))");
	}

	/** Iterative deepening on bounded backward chaining: the depth of the first proof, or -1. */
	private static int iterativeDeepeningProof(FOLKnowledgeBase kb, String query, int maxDepth) {
		for (int d = 1; d <= maxDepth; d++)
			if (boundedProve(kb, atom(kb, query), d) != null)
				return d;
		return -1;
	}

	// 9-Inference-In-First-Order-Logic/ex_11
	@Test
	public void testCh09Ex11() {
		Assert.assertTrue(iterativeDeepeningProof(leq("N3", "N7"), "Leq(N7,Plus(N3,N9))", 5) > 0);
	}

	// 9-Inference-In-First-Order-Logic/ex_12
	@Test
	public void testCh09Ex12() {
		FOLKnowledgeBase kb = leq("N4", "N5");
		Assert.assertTrue(iterativeDeepeningProof(kb, "Leq(N5,Plus(N4,N9))", 5) > 0);
		// as in the community answer: the three forward-chaining steps, each a rule with its premises and conclusion
		String[][] steps = { { "Leq(w,y)", "Leq(x,z)", "Leq(Plus(w,x),Plus(y,z))", "Leq(N0,N4)", "Leq(N5,N9)",
				"Leq(Plus(N0,N5),Plus(N4,N9))" },
				{ "Leq(x,y)", "Leq(y,z)", "Leq(x,z)", "Leq(N5,Plus(N5,N0))", "Leq(Plus(N5,N0),Plus(N0,N5))",
						"Leq(N5,Plus(N0,N5))" },
				{ "Leq(x,y)", "Leq(y,z)", "Leq(x,z)", "Leq(N5,Plus(N0,N5))", "Leq(Plus(N0,N5),Plus(N4,N9))",
						"Leq(N5,Plus(N4,N9))" } };
		for (String[] step : steps) {
			Map<Variable, Term> theta = new Unifier().unify(Arrays.asList(atom(kb, step[0]), atom(kb, step[1])),
					Arrays.asList(atom(kb, step[3]), atom(kb, step[4])), new HashMap<>());
			Assert.assertNotNull(theta);
			Assert.assertEquals(atom(kb, step[5]), substAll(theta, atom(kb, step[2])));
		}
		// the premises of the second step are instances of axioms 4 and 6
		Assert.assertNotNull(new Unifier().unify(atom(kb, "Leq(x,Plus(x,N0))"), atom(kb, "Leq(N5,Plus(N5,N0))")));
		Assert.assertNotNull(new Unifier().unify(atom(kb, "Leq(Plus(x,y),Plus(y,x))"),
				atom(kb, "Leq(Plus(N5,N0),Plus(N0,N5))")));
	}

	// 9-Inference-In-First-Order-Logic/ex_13
	@Test
	public void testCh09Ex13() {
		// "brothers and sisters have I none, but that man's father is my father's son": the man's father is me
		FOLDomain d = domain(new String[] { "HisFather", "Man", "MyFather", "Me" }, new String[] {},
				new String[] { "Father", "Son", "Child" });
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d, new FOLOTTERLikeTheoremProver(10000, true));
		kb.tell("Father(HisFather,Man)");
		kb.tell("Father(MyFather,Me)");
		kb.tell("Son(HisFather,MyFather)");
		kb.tell("(Son(x,y) => Child(x,y))");
		// no siblings: every child of my father is me
		kb.tell("((Father(p,Me) AND Child(x,p)) => x = Me)");
		Assert.assertTrue(kb.ask("Father(Me,Man)").isTrue());
	}

	private static final String[] HORSES = { "(Horse(x) => Mammal(x))", "(Cow(x) => Mammal(x))", "(Pig(x) => Mammal(x))",
			"((Offspring(x,y) AND Horse(y)) => Horse(x))", "Horse(Bluebeard)", "Parent(Bluebeard,Charlie)",
			"(Offspring(x,y) => Parent(y,x))", "(Parent(x,y) => Offspring(y,x))", "(Mammal(x) => Parent(G(x),x))" };

	private static FOLKnowledgeBase horses() {
		return kb(new String[] { "Bluebeard", "Charlie" }, new String[] { "G" },
				new String[] { "Horse", "Mammal", "Cow", "Pig", "Offspring", "Parent" }, HORSES);
	}

	// 9-Inference-In-First-Order-Logic/ex_7
	@Test
	public void testCh09Ex07() {
		FOLKnowledgeBase kb = horses();
		kb.setInferenceProcedure(new FOLFCAsk());
		Assert.assertTrue(kb.ask("Mammal(Bluebeard)").isTrue());
		Assert.assertTrue(kb.ask("Horse(Charlie)").isTrue());
		Assert.assertTrue(kb.ask("Mammal(Charlie)").isTrue());
		Assert.assertFalse(kb.ask("Cow(Charlie)").isTrue());
	}

	// 9-Inference-In-First-Order-Logic/ex_16
	@Test
	public void testCh09Ex16() {
		FOLKnowledgeBase kb = horses();
		AtomicSentence query = atom(kb, "Horse(h)");
		Set<Term> answers = new java.util.LinkedHashSet<>();
		boolean[] cutoff = { false };
		boundedBc(kb, new ArrayList<>(Arrays.asList(query)), new ArrayList<>(Arrays.asList(4)), new HashMap<>(),
				theta -> {
					answers.add(substAll(theta, query).getArgs().get(0));
					return false;
				}, () -> cutoff[0] = true);
		Assert.assertTrue(answers.containsAll(constants("Bluebeard", "Charlie")));
		// the infinite branch through the Skolem function is cut off
		Assert.assertTrue(cutoff[0]);
		FOLKnowledgeBase fc = horses();
		fc.setInferenceProcedure(new FOLFCAsk());
		for (Term h : answers)
			Assert.assertTrue(h.toString(), fc.ask("Horse(" + h + ")").isTrue());
		// as in the community answer: forward chaining finds exactly these two, once a query it cannot prove has
		// saturated the KB
		Assert.assertFalse(fc.ask("Cow(Charlie)").isTrue());
		Set<Term> forward = new HashSet<>();
		for (Map<Variable, Term> theta : fc.fetch(new Literal(atom(fc, "Horse(h)"))))
			forward.add(resolve(theta, new Variable("h")));
		Assert.assertEquals(constants("Bluebeard", "Charlie"), forward);
	}

	private static String list(String... items) {
		String s = "Nil";
		for (int i = items.length - 1; i >= 0; i--)
			s = "Cons(" + items[i] + "," + s + ")";
		return s;
	}

	private static List<String> unlist(Term t) {
		List<String> out = new ArrayList<>();
		while (t instanceof Function) {
			out.add(((Function) t).getArgs().get(0).toString());
			t = ((Function) t).getArgs().get(1);
		}
		return out;
	}

	// 9-Inference-In-First-Order-Logic/ex_20
	@Test
	public void testCh09Ex20() {
		List<String> sentences = new ArrayList<>(Arrays.asList("Select(x,Cons(x,t),t)",
				"(Select(x,t,r) => Select(x,Cons(h,t),Cons(h,r)))", "Perm(Nil,Nil)",
				"((Select(h,l,r) AND Perm(r,t)) => Perm(l,Cons(h,t)))", "Sorted(Nil)", "Sorted(Cons(x,Nil))",
				"((Leq(x,y) AND Sorted(Cons(y,t))) => Sorted(Cons(x,Cons(y,t))))",
				"((Perm(l,s) AND Sorted(s)) => Sort(l,s))"));
		String[] numbers = { "N1", "N2", "N3", "N4", "N5" };
		for (int i = 0; i < 5; i++)
			for (int j = i; j < 5; j++)
				sentences.add("Leq(" + numbers[i] + "," + numbers[j] + ")");
		FOLKnowledgeBase kb = kb(new String[] { "N1", "N2", "N3", "N4", "N5", "Nil" }, new String[] { "Cons" },
				new String[] { "Select", "Perm", "Sorted", "Leq", "Sort" }, sentences.toArray(new String[0]));
		int[][] lists = { { 3, 1, 2 }, { 5, 4, 3, 2 }, { 1, 2, 3 }, { 2, 5, 1, 4 }, { 4 } };
		for (int[] l : lists) {
			String[] items = Arrays.stream(l).mapToObj(i -> "N" + i).toArray(String[]::new);
			AtomicSentence proved = boundedProve(kb, atom(kb, "Sort(" + list(items) + ",s)"), 40);
			Assert.assertNotNull(proved);
			int[] sorted = l.clone();
			Arrays.sort(sorted);
			Assert.assertEquals(Arrays.stream(sorted).mapToObj(i -> "N" + i).collect(java.util.stream.Collectors.toList()),
					unlist(proved.getArgs().get(1)));
		}
	}

	// 9-Inference-In-First-Order-Logic/ex_22
	@Test
	public void testCh09Ex22() {
		String[][] successors = { { "A", "B" }, { "A", "C" }, { "B", "D" }, { "C", "E" }, { "D", "F" } };
		List<String> sentences = new ArrayList<>();
		for (String[] s : successors)
			sentences.add("Successor(" + s[0] + "," + s[1] + ")");
		sentences.add("Goal(E)");
		sentences.add("(Goal(x) => Solve(x,Cons(x,Nil)))");
		sentences.add("((Successor(x,y) AND Solve(y,p)) => Solve(x,Cons(x,p)))");
		FOLKnowledgeBase kb = kb(new String[] { "A", "B", "C", "D", "E", "F", "Nil" }, new String[] { "Cons" },
				new String[] { "Successor", "Goal", "Solve" }, sentences.toArray(new String[0]));
		AtomicSentence proved = boundedProve(kb, atom(kb, "Solve(A,p)"), 20);
		Assert.assertNotNull(proved);
		List<String> path = unlist(proved.getArgs().get(1));
		Assert.assertEquals("A", path.get(0));
		Assert.assertEquals("E", path.get(path.size() - 1));
		for (int i = 0; i + 1 < path.size(); i++) {
			String from = path.get(i), to = path.get(i + 1);
			Assert.assertTrue(Arrays.stream(successors).anyMatch(s -> s[0].equals(from) && s[1].equals(to)));
		}
		// as in the community answer: the graph S -> A, B; A -> C, D; B -> C; C -> G gives S, A, C, G
		String[][] edges = { { "S", "A" }, { "S", "B" }, { "A", "C" }, { "B", "C" }, { "C", "G" }, { "A", "D" } };
		List<String> facts = new ArrayList<>();
		for (String[] e : edges)
			facts.add("Successor(" + e[0] + "," + e[1] + ")");
		facts.addAll(Arrays.asList("Goal(G)", "(Goal(x) => Solve(x,Cons(x,Nil)))",
				"((Successor(x,y) AND Solve(y,p)) => Solve(x,Cons(x,p)))"));
		FOLKnowledgeBase graph = kb(new String[] { "S", "A", "B", "C", "D", "G", "Nil" }, new String[] { "Cons" },
				new String[] { "Successor", "Goal", "Solve" }, facts.toArray(new String[0]));
		Assert.assertEquals(Arrays.asList("S", "A", "C", "G"),
				unlist(boundedProve(graph, atom(graph, "Solve(S,p)"), 20).getArgs().get(1)));
	}

	/** The single definite clause of the community answer for a 3-SAT problem over X1..Xn. */
	private static String satClause(int[][] clauses, int n) {
		List<String> body = new ArrayList<>();
		for (int i = 1; i <= n; i++)
			body.add("Not(x" + i + ",n" + i + ")");
		for (int[] c : clauses) {
			List<String> literals = new ArrayList<>();
			for (int l : c)
				literals.add((l > 0 ? "x" : "n") + Math.abs(l));
			body.add("Or(" + String.join(",", literals) + ")");
		}
		String s = body.get(0);
		for (int i = 1; i < body.size(); i++)
			s = "(" + s + " AND " + body.get(i) + ")";
		return "(" + s + " => Satisfiable(Problem))";
	}

	private static boolean satisfiable(int[][] clauses) {
		List<String> facts = new ArrayList<>(Arrays.asList("Not(T,F)", "Not(F,T)"));
		for (String a : new String[] { "T", "F" })
			for (String b : new String[] { "T", "F" })
				for (String c : new String[] { "T", "F" })
					if (!(a + b + c).equals("FFF"))
						facts.add("Or(" + a + "," + b + "," + c + ")");
		Assert.assertEquals(9, facts.size());
		facts.add(satClause(clauses, 3));
		FOLKnowledgeBase kb = kb(new String[] { "T", "F", "Problem" }, new String[] {},
				new String[] { "Not", "Or", "Satisfiable" }, facts.toArray(new String[0]));
		return kb.ask("Satisfiable(Problem)").isTrue();
	}

	// 9-Inference-In-First-Order-Logic/ex_10
	@Test
	public void testCh09Ex10() {
		// as in the community answer: one definite clause and 9 ground facts encode any 3-SAT problem (the
		// proposition Satisfiable is written as a predicate on a constant, since the parser wants arguments)
		Assert.assertTrue(satisfiable(new int[][] { { 1, 2, -3 }, { -1, 2, 3 }, { -2, -3, 1 }, { -1, -2, -3 } }));
		int[][] allSigns = new int[8][];
		for (int m = 0; m < 8; m++)
			allSigns[m] = new int[] { (m & 4) == 0 ? 1 : -1, (m & 2) == 0 ? 2 : -2, (m & 1) == 0 ? 3 : -3 };
		Assert.assertFalse(satisfiable(allSigns));
	}

	/**
	 * Forward chaining in iterations over facts that may contain variables: the bindings of the first fact that
	 * unifies with the query, or null after maxIterations iterations.
	 */
	private static Map<Variable, Term> boundedFc(FOLKnowledgeBase kb, List<AtomicSentence> facts, AtomicSentence query,
			int maxIterations) {
		List<AtomicSentence> known = new ArrayList<>(facts);
		for (int it = 0; it < maxIterations; it++) {
			for (AtomicSentence f : known) {
				Map<Variable, Term> theta = new Unifier().unify(query,
						kb.standardizeApart(new aima.core.logic.fol.kb.data.Clause(Arrays.asList(new Literal(f))))
								.getPositiveLiterals().get(0).getAtomicSentence());
				if (theta != null)
					return theta;
			}
			List<AtomicSentence> added = new ArrayList<>();
			for (aima.core.logic.fol.kb.data.Clause rule : kb.getAllDefiniteClauseImplications()) {
				aima.core.logic.fol.kb.data.Clause r = kb.standardizeApart(rule);
				List<Map<Variable, Term>> thetas = new ArrayList<>(Arrays.asList(new HashMap<>()));
				for (Literal premise : r.getNegativeLiterals()) {
					List<Map<Variable, Term>> next = new ArrayList<>();
					for (Map<Variable, Term> theta : thetas)
						for (AtomicSentence f : known) {
							AtomicSentence fresh = kb.standardizeApart(
									new aima.core.logic.fol.kb.data.Clause(Arrays.asList(new Literal(f))))
									.getPositiveLiterals().get(0).getAtomicSentence();
							Map<Variable, Term> u = new Unifier().unify(premise.getAtomicSentence(), fresh,
									new HashMap<>(theta));
							if (u != null)
								next.add(u);
						}
					thetas = next;
				}
				for (Map<Variable, Term> theta : thetas) {
					AtomicSentence q = substAll(theta, r.getPositiveLiterals().get(0).getAtomicSentence());
					boolean seen = false;
					for (AtomicSentence f : known)
						seen |= renaming(q, f);
					for (AtomicSentence f : added)
						seen |= renaming(q, f);
					if (!seen)
						added.add(q);
				}
			}
			known.addAll(added);
		}
		return null;
	}

	/** Whether the two sentences are equal up to the names of their variables. */
	private static boolean renaming(AtomicSentence a, AtomicSentence b) {
		Map<Variable, Term> ab = new Unifier().unify(a, b), ba = new Unifier().unify(b, a);
		if (ab == null || ba == null)
			return false;
		for (Term t : ab.values())
			if (!(t instanceof Variable))
				return false;
		for (Term t : ba.values())
			if (!(t instanceof Variable))
				return false;
		return true;
	}

	// 9-Inference-In-First-Order-Logic/ex_23
	@Test
	public void testCh09Ex23() {
		FOLKnowledgeBase kb = kb(new String[] { "John" }, new String[] { "Mother" }, new String[] { "Ancestor" },
				"((Ancestor(x,y) AND Ancestor(y,z)) => Ancestor(x,z))");
		List<AtomicSentence> facts = Arrays.asList(atom(kb, "Ancestor(Mother(x),x)"));
		Map<Variable, Term> theta = boundedFc(kb, facts, atom(kb, "Ancestor(Mother(y),John)"), 5);
		Assert.assertNotNull(theta);
		Assert.assertEquals(new Constant("John"), substAll(theta, atom(kb, "Ancestor(y,y)")).getArgs().get(0));
		theta = boundedFc(kb, facts, atom(kb, "Ancestor(Mother(Mother(y)),John)"), 5);
		Assert.assertNotNull(theta);
		Assert.assertEquals(new Constant("John"), substAll(theta, atom(kb, "Ancestor(y,y)")).getArgs().get(0));
		// a query that cannot be derived runs into the bound
		Assert.assertNull(boundedFc(kb, facts, atom(kb, "Ancestor(Mother(John),Mother(Mother(John)))"), 5));
		// as in the community answer: (1) at once, (2) and (3) after one iteration, (3) with y unbound; with a
		// bound of n the search checks the query before n expansions, so one iteration is a bound of 2
		Assert.assertNotNull(boundedFc(kb, facts, atom(kb, "Ancestor(Mother(y),John)"), 1));
		AtomicSentence second = atom(kb, "Ancestor(Mother(Mother(y)),John)");
		Assert.assertNull(boundedFc(kb, facts, second, 1));
		Assert.assertEquals(new Constant("John"),
				substAll(boundedFc(kb, facts, second, 2), atom(kb, "Ancestor(y,y)")).getArgs().get(0));
		AtomicSentence third = atom(kb, "Ancestor(Mother(Mother(Mother(y))),Mother(y))");
		Assert.assertNull(boundedFc(kb, facts, third, 1));
		Assert.assertTrue(substAll(boundedFc(kb, facts, third, 2), atom(kb, "Ancestor(y,y)")).getArgs().get(0) instanceof Variable);
	}

	// 9-Inference-In-First-Order-Logic/ex_8
	@Test
	public void testCh09Ex08() {
		FOLDomain d = domain(new String[] { "Sk0" }, new String[] { "F" }, new String[] { "P" });
		FOLParser parser = new FOLParser(d);
		Assert.assertNull(new Unifier().unify(parser.parse("P(x,F(x))"), parser.parse("P(q,q)")));
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d, new FOLOTTERLikeTheoremProver(2000, false));
		Sentence premise = kb.tell("FORALL x EXISTS y P(x,y)");
		// the existential becomes a Skolem function of x
		aima.core.logic.fol.kb.data.Clause clause = kb.convertToCNF(premise).getConjunctionOfClauses().get(0);
		Term second = clause.getPositiveLiterals().get(0).getAtomicSentence().getArgs().get(1);
		Assert.assertTrue(second instanceof Function);
		Assert.assertTrue(((Function) second).getArgs().get(0) instanceof Variable);
		Assert.assertFalse(kb.ask("EXISTS q P(q,q)").isTrue());
		// with a Skolem constant instead of the function, P(q, q) would follow
		FOLKnowledgeBase wrong = new FOLKnowledgeBase(d, new FOLOTTERLikeTheoremProver(2000, false));
		wrong.tell("FORALL x P(x,Sk0)");
		Assert.assertTrue(wrong.ask("EXISTS q P(q,q)").isTrue());
	}

	// 9-Inference-In-First-Order-Logic/ex_21
	@Test
	public void testCh09Ex21() {
		FOLDomain d = domain(new String[] { "A", "B", "Zero" }, new String[] { "Plus", "Times" }, new String[] { "Q" });
		FOLParser parser = new FOLParser(d);
		TermEquality rule = (TermEquality) parser.parse("Plus(x,Zero) = x");
		Demodulation demodulation = new Demodulation();
		Assert.assertEquals("Q(A)", demodulation.apply(rule, (AtomicSentence) parser.parse("Q(Plus(A,Zero))")).toString());
		Assert.assertEquals("Q(Times(B,A))",
				demodulation.apply(rule, (AtomicSentence) parser.parse("Q(Times(Plus(B,Zero),A))")).toString());
		// nothing to rewrite: the library returns null
		Assert.assertNull(demodulation.apply(rule, (AtomicSentence) parser.parse("Q(Plus(A,B))")));
		// one rewrite per call, until no x + 0 is left
		AtomicSentence s = (AtomicSentence) parser.parse("Q(Plus(Plus(A,Zero),Zero))");
		for (AtomicSentence next; (next = demodulation.apply(rule, s)) != null;)
			s = next;
		Assert.assertEquals("Q(A)", s.toString());
		// as in the community answer
		Expr x = Expr.symbol("x"), two = Expr.num(2);
		Assert.assertEquals(two.times(x).minus(1), SymbolicDifferentiation.d(x.times(x).minus(x), x));
		Assert.assertEquals(Expr.num(3).times(x.pow(2)).plus(2), SymbolicDifferentiation.d(x.pow(3).plus(two.times(x)), x));
		Assert.assertEquals(x.times(x.pow(x.minus(1))).plus(x.pow(x).times(Expr.log(x))), SymbolicDifferentiation.d(x.pow(x), x));
		Assert.assertEquals(two.times(x).div(x.pow(2)), SymbolicDifferentiation.d(Expr.log(x.times(x)), x));
		// each derivative agrees with the central difference of its function
		Expr[] functions = { x.times(x).minus(x), x.pow(3).plus(two.times(x)), x.plus(1).div(x.times(x)),
				Expr.log(x.times(x)), x.pow(x), x.minus(x.negate()), x.times(2).div(x.times(2).negate()), x.pow(2).div(x) };
		for (Expr f : functions) {
			Expr derivative = SymbolicDifferentiation.d(f, x);
			for (double point : new double[] { 0.7, 1.3, 2.5 }) {
				double h = 1e-6, numeric = (evaluate(f, point + h) - evaluate(f, point - h)) / (2 * h);
				Assert.assertEquals(f.toString(), numeric, evaluate(derivative, point),
						Math.max(1e-6, 1e-4 * Math.abs(numeric)));
			}
		}
	}

	/** The value of the expression, numbers and the operators of SymbolicDifferentiation, at x = the given point. */
	private static double evaluate(Expr e, double x) {
		if (e.isNumber())
			return e.getNumber();
		if (e.getArgs().isEmpty())
			return x;
		double a = evaluate(e.getArgs().get(0), x);
		if (e.getOp().equals("log"))
			return Math.log(a);
		if (e.getArgs().size() == 1)
			return -a;
		double b = evaluate(e.getArgs().get(1), x);
		switch (e.getOp()) {
		case "+":
			return a + b;
		case "-":
			return a - b;
		case "*":
			return a * b;
		case "/":
			return a / b;
		default:
			return Math.pow(a, b);
		}
	}

	// 9-Inference-In-First-Order-Logic/ex_26
	@Test
	public void testCh09Ex26() {
		FOLDomain d = domain(new String[] { "A", "B" }, new String[] { }, new String[] { "P", "Q" });
		FOLKnowledgeBase kb = new FOLKnowledgeBase(d);
		aima.core.logic.fol.kb.data.Clause c1 = kb.convertToClauses(kb.tell("(P(x) OR Q(x))")).iterator().next();
		aima.core.logic.fol.kb.data.Clause c2 = kb.convertToClauses(new FOLParser(d).parse("(NOT(P(A)) OR NOT(Q(B)))"))
				.iterator().next();
		Set<String> resolvents = new java.util.TreeSet<>();
		for (aima.core.logic.fol.kb.data.Clause r : c1.binaryResolvents(c2))
			resolvents.add(r.toString());
		// Q(A) | ~Q(B) and P(B) | ~P(A), which are not variants of each other
		Assert.assertEquals(2, resolvents.size());
		Assert.assertTrue(resolvents.toString(), resolvents.stream().anyMatch(r -> r.contains("Q(A)") && r.contains("~Q(B)")));
		Assert.assertTrue(resolvents.toString(), resolvents.stream().anyMatch(r -> r.contains("P(B)") && r.contains("~P(A)")));
		// as in the community answer
		aima.core.logic.fol.kb.data.Clause c3 = kb.convertToClauses(new FOLParser(d).parse("(NOT(P(A)) OR NOT(P(B)))"))
				.iterator().next();
		Assert.assertEquals(Arrays.asList("[~P(A), Q(B)]", "[~P(B), Q(A)]"), clauseStrings(c1.binaryResolvents(c3)));
	}

	/** The clauses as sorted strings, with every variable renamed v and every Skolem constant Sk. */
	private static List<String> clauseStrings(java.util.Collection<aima.core.logic.fol.kb.data.Clause> clauses) {
		List<String> out = new ArrayList<>();
		for (aima.core.logic.fol.kb.data.Clause c : clauses) {
			String text = c.toString();
			for (Variable v : new aima.core.logic.fol.VariableCollector().collectAllVariables(c))
				text = text.replaceAll("\\b" + v.getValue() + "\\b", "v");
			out.add(text.replaceAll("\\bSC\\d+\\b", "Sk"));
		}
		java.util.Collections.sort(out);
		return out;
	}

	// 9-Inference-In-First-Order-Logic/ex_29
	@Test
	public void testCh09Ex29() {
		FOLDomain d = domain(new String[] {}, new String[] {}, new String[] { "Geq" });
		String a = "FORALL x EXISTS y Geq(x,y)", b = "EXISTS y FORALL x Geq(x,y)";
		FOLKnowledgeBase fromB = new FOLKnowledgeBase(d, new FOLOTTERLikeTheoremProver(2000, false));
		fromB.tell(b);
		Assert.assertTrue(fromB.ask(a).isTrue());
		FOLKnowledgeBase fromA = new FOLKnowledgeBase(d, new FOLOTTERLikeTheoremProver(2000, false));
		fromA.tell(a);
		Assert.assertFalse(fromA.ask(b).isTrue());
		// as in the community answer: one step with {x/X, y/Y} in (f), the occurs check in (g)
		Assert.assertEquals(bindings("x", "X", "y", "Y"), mgu("Geq(x,Y)", "Geq(X,y)", "John"));
		Assert.assertNull(mgu("Geq(x,F(x))", "Geq(G(y),y)", "John"));
	}

	/** Every term obtained from the term by replacing some subterms with new variables. */
	private static List<Term> generalizations(Term t, int[] fresh) {
		List<Term> options = new ArrayList<>();
		options.add(new Variable("v" + fresh[0]++));
		if (t instanceof Function) {
			List<List<Term>> args = new ArrayList<>();
			for (Term a : ((Function) t).getArgs())
				args.add(generalizations(a, fresh));
			for (List<Term> combination : product(args))
				options.add(new Function(((Function) t).getFunctionName(), combination));
		} else
			options.add(t);
		return options;
	}

	private static List<List<Term>> product(List<List<Term>> lists) {
		List<List<Term>> out = new ArrayList<>(Arrays.asList(new ArrayList<>()));
		for (List<Term> options : lists) {
			List<List<Term>> next = new ArrayList<>();
			for (List<Term> prefix : out)
				for (Term o : options) {
					List<Term> l = new ArrayList<>(prefix);
					l.add(o);
					next.add(l);
				}
			out = next;
		}
		return out;
	}

	/** a subsumes b: some substitution of the variables of a turns it into b. */
	private static boolean subsumes(AtomicSentence a, AtomicSentence b) {
		Map<Variable, Term> theta = new Unifier().unify(a, b);
		return theta != null && substAll(theta, b).equals(b) && substAll(theta, a).equals(b);
	}

	// 9-Inference-In-First-Order-Logic/ex_6
	@Test
	public void testCh09Ex06() {
		FOLDomain d = domain(new String[] { "John", "Richard" }, new String[] { "Mother", "Father" },
				new String[] { "Employs" });
		AtomicSentence base = (AtomicSentence) new FOLParser(d).parse("Employs(Mother(John),Father(Richard))");
		int[] fresh = { 0 };
		List<List<Term>> args = new ArrayList<>();
		for (Term t : base.getArgs())
			args.add(generalizations(t, fresh));
		List<AtomicSentence> lattice = new ArrayList<>();
		for (List<Term> combination : product(args))
			lattice.add(new Predicate("Employs", combination));
		Assert.assertEquals(9, lattice.size());
		for (AtomicSentence node : lattice) {
			Assert.assertNotNull(new Unifier().unify(node, base));
			Assert.assertTrue(subsumes(node, base));
		}
		for (AtomicSentence parent : lattice)
			for (AtomicSentence child : lattice)
				if (parent != child && subsumes(parent, child) && !subsumes(child, parent))
					Assert.assertNotNull(new Unifier().unify(parent, child));
		List<AtomicSentence> top = new ArrayList<>();
		for (AtomicSentence n : lattice)
			if (lattice.stream().allMatch(m -> subsumes(n, m)))
				top.add(n);
		Assert.assertEquals(1, top.size());
		Assert.assertTrue(top.get(0).getArgs().stream().allMatch(t -> t instanceof Variable));
		// as in the community answer: the lattice of Employs(IBM, y) has four nodes, and the query
		// Employs(x, Father(x)) unifies only with the second sentence
		for (String node : new String[] { "Employs(x,y)", "Employs(IBM,y)", "Employs(x,x)", "Employs(IBM,IBM)" })
			Assert.assertNotNull(node, mgu(node, "Employs(IBM,y)", "John"));
		Assert.assertNull(mgu("Employs(x,Father(x))", "Employs(Mother(John),Father(Richard))", "John"));
		Assert.assertEquals(bindings("x", "IBM", "y", "Father(IBM)"), mgu("Employs(x,Father(x))", "Employs(IBM,y)", "John"));
	}
}

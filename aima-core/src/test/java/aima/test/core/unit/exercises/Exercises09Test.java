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
		Assert.assertTrue(iterativeDeepeningProof(leq("N4", "N5"), "Leq(N5,Plus(N4,N9))", 5) > 0);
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
	}
}

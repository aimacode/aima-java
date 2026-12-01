package aima.test.core.unit.exercises;

import aima.core.logic.propositional.inference.DPLL;
import aima.core.logic.propositional.inference.PLFCEntails;
import aima.core.logic.propositional.inference.PLResolution;
import aima.core.logic.propositional.inference.TTEntails;
import aima.core.logic.propositional.kb.KnowledgeBase;
import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.PLParser;
import aima.core.logic.propositional.parsing.ast.ComplexSentence;
import aima.core.logic.propositional.parsing.ast.Connective;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.transformations.ConvertToCNF;
import aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses;
import aima.core.logic.propositional.transformations.ConvertToDNF;
import aima.core.logic.propositional.transformations.SymbolCollector;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import aima.core.environment.wumpusworld.OneCNFWumpusAgent;
import aima.core.environment.wumpusworld.Room;
import aima.core.environment.wumpusworld.WumpusCave;
import aima.core.environment.wumpusworld.WumpusEnvironment;

/**
 * Tests for the exercises of chapter 7 (Logical Agents).
 */
public class Exercises07Test {

	private static final PLParser PARSER = new PLParser();

	private static Sentence parse(String s) {
		return PARSER.parse(s);
	}

	private static KnowledgeBase kb(String... sentences) {
		KnowledgeBase kb = new KnowledgeBase();
		for (String s : sentences)
			kb.tell(s);
		return kb;
	}

	private static boolean ttEntails(KnowledgeBase kb, String alpha) {
		return new TTEntails().isEntailed(kb, parse(alpha));
	}

	private static boolean resolutionEntails(KnowledgeBase kb, String alpha) {
		return new PLResolution().isEntailed(kb, parse(alpha));
	}

	/** Validity by truth-table enumeration. */
	private static boolean ttTrue(Sentence s) {
		return countModels(s, new ArrayList<>(SymbolCollector.getSymbolsFrom(s))) == 1L << symbolsOf(s).size();
	}

	private static Set<PropositionSymbol> symbolsOf(Sentence s) {
		Set<PropositionSymbol> result = new LinkedHashSet<>();
		for (PropositionSymbol p : SymbolCollector.getSymbolsFrom(s))
			if (!p.isAlwaysTrue() && !p.isAlwaysFalse())
				result.add(p);
		return result;
	}

	/** Number of models of s over the given symbols, by enumeration. */
	private static long countModels(Sentence s, List<PropositionSymbol> symbols) {
		List<PropositionSymbol> syms = new ArrayList<>();
		for (PropositionSymbol p : symbols)
			if (!p.isAlwaysTrue() && !p.isAlwaysFalse())
				syms.add(p);
		long n = 0;
		for (int mask = 0; mask < 1 << syms.size(); mask++) {
			Model m = new Model();
			for (int i = 0; i < syms.size(); i++)
				m = m.union(syms.get(i), (mask >> i & 1) == 1);
			if (m.isTrue(s))
				n++;
		}
		return n;
	}

	/**
	 * Number of models over the given symbols counted with DPLL: each (possibly
	 * partial) model found is blocked by a clause, and stands for 2^free models.
	 */
	private static long countModelsWithDpll(Sentence s, List<PropositionSymbol> vocabulary) {
		Set<Clause> clauses = new LinkedHashSet<>(ConvertToConjunctionOfClauses.apply(s).getClauses());
		long n = 0;
		while (true) {
			Model m = new DPLL().solve(clauses);
			if (m == null)
				return n;
			List<Literal> block = new ArrayList<>();
			int free = 0;
			for (PropositionSymbol p : vocabulary) {
				Boolean v = m.getValue(p);
				if (v == null)
					free++;
				else
					block.add(new Literal(p, !v));
			}
			n += 1L << free;
			if (block.isEmpty())
				return n;
			clauses.add(new Clause(block));
		}
	}

	private static boolean satisfiable(String s) {
		return new DPLL().isSatisfiable(parse(s));
	}

	private static List<PropositionSymbol> symbols(String... names) {
		List<PropositionSymbol> result = new ArrayList<>();
		for (String n : names)
			result.add(new PropositionSymbol(n));
		return result;
	}

	// 7-Logical-Agents/ex_1
	@Test
	public void testCh07Ex01() {
		// percepts: none in [1,1], breeze in [2,1], stench in [1,2]; at most one wumpus
		String atMostOne = "~(W13 & W22) & ~(W13 & W31) & ~(W22 & W31)";
		Sentence worlds = parse(atMostOne);
		Assert.assertEquals(32, countModels(worlds, symbols("P13", "P22", "P31", "W13", "W22", "W31")));
		KnowledgeBase kb = kb(atMostOne, "P22 | P31", "W13 | W22", "~P22 & ~P13", "~W22 & ~W31");
		for (String alpha : new String[] { "~P22", "W13" }) {
			Assert.assertTrue(ttEntails(kb, alpha));
			Assert.assertTrue(resolutionEntails(kb, alpha));
		}
		Assert.assertFalse(ttEntails(kb, "~P31"));
	}

	// 7-Logical-Agents/ex_2
	@Test
	public void testCh07Ex02() {
		KnowledgeBase kb = kb("Mythical => Immortal", "~Mythical => ~Immortal & Mammal",
				"Immortal | Mammal => Horned", "Horned => Magical");
		for (String alpha : new String[] { "Mythical", "Magical", "Horned" })
			Assert.assertEquals(alpha, ttEntails(kb, alpha), resolutionEntails(kb, alpha));
		Assert.assertTrue(ttEntails(kb, "Horned"));
		Assert.assertTrue(ttEntails(kb, "Magical"));
		Assert.assertFalse(ttEntails(kb, "Mythical"));
	}

	// 7-Logical-Agents/ex_3
	@Test
	public void testCh07Ex03() {
		Random r = new Random(3);
		List<PropositionSymbol> syms = symbols("P", "Q", "R");
		for (int i = 0; i < 300; i++) {
			Sentence s = randomSentence(r, syms, 3);
			// a partial model: R is left unknown
			Model partial = new Model().union(syms.get(0), r.nextBoolean()).union(syms.get(1), r.nextBoolean());
			Boolean value = s.accept(partial, null);
			Model t = partial.union(syms.get(2), true), f = partial.union(syms.get(2), false);
			if (value != null) {
				Assert.assertEquals(value, t.isTrue(s));
				Assert.assertEquals(value, f.isTrue(s));
			}
		}
		// P | ~P is true in every completion, but the recursive evaluation cannot tell
		Sentence tautology = parse("P | ~P");
		Assert.assertNull(tautology.accept(new Model(), null));
		Assert.assertTrue(ttTrue(tautology));
		// P | Q is decided by P = true alone
		Assert.assertEquals(Boolean.TRUE, parse("P | Q").accept(new Model().union(syms.get(0), true), null));
	}

	private static Sentence randomSentence(Random r, List<PropositionSymbol> syms, int depth) {
		if (depth == 0 || r.nextInt(4) == 0)
			return syms.get(r.nextInt(syms.size()));
		int k = r.nextInt(5);
		if (k == 0)
			return new ComplexSentence(Connective.NOT, randomSentence(r, syms, depth - 1));
		Connective c = new Connective[] { Connective.AND, Connective.OR, Connective.IMPLICATION,
				Connective.BICONDITIONAL }[k - 1];
		return new ComplexSentence(randomSentence(r, syms, depth - 1), c, randomSentence(r, syms, depth - 1));
	}

	/** Checks one entailment claim with truth tables and resolution, returning the verdict. */
	private static boolean entailmentClaim(String premise, String conclusion) {
		boolean tt = ttEntails(kb(premise), conclusion);
		Assert.assertEquals(premise + " |= " + conclusion, tt, resolutionEntails(kb(premise), conclusion));
		return tt;
	}

	/** Checks a satisfiability claim with DPLL and with truth tables. */
	private static boolean satisfiabilityClaim(String s) {
		boolean sat = satisfiable(s);
		Assert.assertEquals(sat, countModels(parse(s), new ArrayList<>(symbolsOf(parse(s)))) > 0);
		Assert.assertEquals(sat, !ttEntails(kb(s), "False"));
		return sat;
	}

	private static void claims(String[][] entailments) {
		for (String[] e : entailments)
			entailmentClaim(e[0], e[1]);
		// equivalence: entailment both ways
		String l = "C | (~A & ~B)", r = "(A => C) & (B => C)";
		Assert.assertEquals(ttTrue(parse("(" + l + ") <=> (" + r + ")")), entailmentClaim(l, r) && entailmentClaim(r, l));
		satisfiabilityClaim("(A | B) & ~(A => B)");
		satisfiabilityClaim("(A <=> B) & (~A | B)");
		// model counting over A, B, C
		List<PropositionSymbol> abc = symbols("A", "B", "C");
		Sentence s1 = parse("(A <=> B) <=> C"), s2 = parse("A <=> B");
		Assert.assertEquals(countModels(s1, abc), countModelsWithDpll(s1, abc));
		Assert.assertEquals(countModels(s2, abc), countModelsWithDpll(s2, abc));
	}

	// 7-Logical-Agents/ex_4
	@Test
	public void testCh07Ex04() {
		claims(new String[][] { { "False", "True" }, { "True", "False" }, { "A & B", "A <=> B" },
				{ "A <=> B", "A | B" }, { "A <=> B", "~A | B" }, { "(A & B) => C", "(A => C) | (B => C)" },
				{ "(A | B) & (~C | ~D | E)", "A | B" }, { "(A | B) & (~C | ~D | E)", "(A | B) & (~D | E)" } });
	}

	// 7-Logical-Agents/ex_5
	@Test
	public void testCh07Ex05() {
		claims(new String[][] { { "False", "True" }, { "True", "False" }, { "A & B", "A <=> B" },
				{ "A <=> B", "A | B" }, { "A <=> B", "~A | B" },
				{ "(A | B) & (~C | ~D | E)", "(A | B | C) & (B & C & D => E)" },
				{ "(A | B) & (~C | ~D | E)", "(A | B) & (~D | E)" }, { "(A & B) => C", "(A => C) | (B => C)" } });
	}

	// 7-Logical-Agents/ex_9
	@Test
	public void testCh07Ex09() {
		List<PropositionSymbol> abcd = symbols("A", "B", "C", "D");
		for (String s : new String[] { "B | C", "~A | ~B | ~C | ~D", "(A => B) & A & ~B & C & D" }) {
			Sentence sentence = parse(s);
			Assert.assertEquals(s, countModels(sentence, abcd), countModelsWithDpll(sentence, abcd));
		}
	}

	// 7-Logical-Agents/ex_11
	@Test
	public void testCh07Ex11() {
		String[][] table = { { "A & B", "B & A" }, { "A | B", "B | A" }, { "(A & B) & C", "A & (B & C)" },
				{ "(A | B) | C", "A | (B | C)" }, { "~~A", "A" }, { "A => B", "~B => ~A" }, { "A => B", "~A | B" },
				{ "A <=> B", "(A => B) & (B => A)" }, { "~(A & B)", "~A | ~B" }, { "~(A | B)", "~A & ~B" },
				{ "A & (B | C)", "(A & B) | (A & C)" }, { "A | (B & C)", "(A | B) & (A | C)" } };
		for (String[] eq : table)
			Assert.assertTrue(eq[0] + " == " + eq[1], ttTrue(parse("(" + eq[0] + ") <=> (" + eq[1] + ")")));
		Assert.assertFalse(ttTrue(parse("(A => B) <=> (B => A)")));
	}

	private static void classify(String[] sentences) {
		for (String s : sentences) {
			Sentence sentence = parse(s);
			boolean valid = ttTrue(sentence);
			boolean sat = satisfiable(s);
			boolean unsat = !sat;
			// a valid sentence is satisfiable, and its negation is unsatisfiable
			if (valid)
				Assert.assertTrue(sat);
			Assert.assertEquals(valid, !satisfiable("~(" + s + ")"));
			Assert.assertEquals(unsat, ttTrue(parse("~(" + s + ")")));
		}
	}

	// 7-Logical-Agents/ex_12
	@Test
	public void testCh07Ex12() {
		classify(new String[] { "Smoke => Smoke", "Smoke => Fire", "(Smoke => Fire) => (~Smoke => ~Fire)",
				"Smoke | Fire | ~Fire", "((Smoke & Heat) => Fire) <=> ((Smoke => Fire) | (Heat => Fire))",
				"(Smoke => Fire) => ((Smoke & Heat) => Fire)", "Big | Dumb | (Big => Dumb)" });
	}

	// 7-Logical-Agents/ex_13
	@Test
	public void testCh07Ex13() {
		classify(new String[] { "Smoke => Smoke", "Smoke => Fire", "(Smoke => Fire) => (~Smoke => ~Fire)",
				"Smoke | Fire | ~Fire", "((Smoke & Heat) => Fire) <=> ((Smoke => Fire) | (Heat => Fire))",
				"Big | Dumb | (Big => Dumb)", "(Big & Dumb) | ~Dumb" });
	}

	private static final String[] S1_S6 = { "A <=> (B | E)", "E => D", "C & F => ~B", "E => B", "B => F",
			"B => C" };

	// 7-Logical-Agents/ex_15
	@Test
	public void testCh07Ex15() {
		KnowledgeBase kb = kb(S1_S6);
		Assert.assertTrue(resolutionEntails(kb, "~A & ~B"));
		Assert.assertTrue(ttEntails(kb, "~A & ~B"));
	}

	// 7-Logical-Agents/ex_20
	@Test
	public void testCh07Ex20() {
		// all clauses over three symbols that mention each symbol once
		List<String> clauses = new ArrayList<>();
		for (int signs = 0; signs < 8; signs++)
			clauses.add("(" + lit("A", signs & 1) + " | " + lit("B", signs & 2) + " | " + lit("C", signs & 4) + ")");
		Assert.assertFalse(satisfiable(String.join(" & ", clauses)));
		// any five of them (indeed any seven) leave a model
		for (int mask = 0; mask < 256; mask++)
			if (Integer.bitCount(mask) >= 5 && Integer.bitCount(mask) < 8) {
				List<String> chosen = new ArrayList<>();
				for (int i = 0; i < 8; i++)
					if ((mask >> i & 1) == 1)
						chosen.add(clauses.get(i));
				Assert.assertTrue(satisfiable(String.join(" & ", chosen)));
			}
		// random sets of five 3-literal clauses over five symbols
		Random r = new Random(20);
		String[] names = { "A", "B", "C", "D", "E" };
		for (int k = 0; k < 300; k++) {
			List<String> chosen = new ArrayList<>();
			for (int c = 0; c < 5; c++) {
				List<String> vars = new ArrayList<>(Arrays.asList(names));
				java.util.Collections.shuffle(vars, r);
				chosen.add("(" + lit(vars.get(0), r.nextInt(2)) + " | " + lit(vars.get(1), r.nextInt(2)) + " | "
						+ lit(vars.get(2), r.nextInt(2)) + ")");
			}
			Assert.assertTrue(satisfiable(String.join(" & ", chosen)));
		}
	}

	private static String lit(String s, int negated) {
		return negated != 0 ? "~" + s : s;
	}

	// 7-Logical-Agents/ex_21
	@Test
	public void testCh07Ex21() {
		KnowledgeBase kb = kb("A | B", "~A | C", "~B | D", "~C | G", "~D | G");
		Assert.assertTrue(resolutionEntails(kb, "G"));
		Assert.assertTrue(ttEntails(kb, "G"));
	}

	// 7-Logical-Agents/ex_23
	@Test
	public void testCh07Ex23() {
		String lhs = "(Food => Party) | (Drinks => Party)", rhs = "(Food & Drinks) => Party";
		String s = "(" + lhs + ") => (" + rhs + ")";
		boolean valid = ttTrue(parse(s));
		Assert.assertTrue(valid);
		Assert.assertTrue(satisfiable(s));
		Assert.assertFalse(satisfiable("~(" + s + ")"));
		for (String side : new String[] { lhs, rhs }) {
			Sentence cnf = ConvertToCNF.apply(parse(side));
			Assert.assertTrue(ttTrue(new ComplexSentence(parse(side), Connective.BICONDITIONAL, cnf)));
		}
		Assert.assertEquals(valid, resolutionEntails(kb("True"), s));
	}

	private static void clausalForm(String[] sentences) {
		List<Sentence> parsed = new ArrayList<>();
		for (String s : sentences)
			parsed.add(parse(s));
		Sentence conjunction = Sentence.newConjunction(parsed);
		Sentence cnf = ConvertToCNF.apply(conjunction);
		Assert.assertTrue(ttTrue(new ComplexSentence(conjunction, Connective.BICONDITIONAL, cnf)));
		Model m = new DPLL().solve(ConvertToConjunctionOfClauses.apply(conjunction).getClauses());
		Assert.assertNotNull(m);
		// complete the possibly partial model
		for (PropositionSymbol p : symbolsOf(conjunction))
			if (m.getValue(p) == null)
				m = m.union(p, false);
		for (Sentence s : parsed)
			Assert.assertTrue(s.toString(), m.isTrue(s));
	}

	// 7-Logical-Agents/ex_25
	@Test
	public void testCh07Ex25() {
		clausalForm(S1_S6);
	}

	// 7-Logical-Agents/ex_26
	@Test
	public void testCh07Ex26() {
		clausalForm(new String[] { "A <=> (C | E)", "E => D", "B & F => ~C", "E => C", "C => F", "C => B" });
	}

	// 7-Logical-Agents/ex_30
	@Test
	public void testCh07Ex30() {
		String[] horn = { "P => Q", "L & M => P", "B & L => M", "A & P => L", "A & B => L", "A", "B" };
		Assert.assertTrue(new PLFCEntails().isEntailed(kb(horn), new PropositionSymbol("Q")));
		List<String> withNotQ = new ArrayList<>(Arrays.asList(horn));
		withNotQ.add("~Q");
		List<String> wrapped = new ArrayList<>();
		for (String s : withNotQ)
			wrapped.add("(" + s + ")");
		Assert.assertFalse(satisfiable(String.join(" & ", wrapped)));
	}

	// 7-Logical-Agents/ex_33
	@Test
	public void testCh07Ex33() {
		KnowledgeBase kb = kb("S1 <=> (S0 & a0) | (~S0 & b0)", "a0 | b0", "~(a0 & b0)", "~S0", "a0");
		Assert.assertTrue(resolutionEntails(kb, "~S1"));
		Assert.assertTrue(ttEntails(kb, "~S1"));
	}

	// ---- partial exercises ----

	// 7-Logical-Agents/ex_6
	@Test
	public void testCh07Ex06() {
		Random r = new Random(6);
		List<PropositionSymbol> syms = symbols("P", "Q", "R");
		for (int i = 0; i < 150; i++) {
			Sentence a = randomSentence(r, syms, 2), b = randomSentence(r, syms, 2);
			KnowledgeBase kb = new KnowledgeBase();
			kb.tell(a);
			boolean entails = new TTEntails().isEntailed(kb, b);
			Assert.assertEquals(entails, ttTrue(new ComplexSentence(a, Connective.IMPLICATION, b)));
			Assert.assertEquals(entails, !new DPLL().isSatisfiable(
					new ComplexSentence(a, Connective.AND, new ComplexSentence(Connective.NOT, b))));
		}
	}

	// 7-Logical-Agents/ex_16
	@Test
	public void testCh07Ex16() {
		Assert.assertTrue(ttTrue(parse("(~P1 | ~P2 | ~P3 | Q) <=> (P1 & P2 & P3 => Q)")));
		Assert.assertTrue(ttTrue(parse("(~P1 | ~P2 | Q1 | Q2) <=> (P1 & P2 => Q1 | Q2)")));
	}

	/** (~X1 | X2) & ... & (~X(n-1) | Xn). */
	private static void implicationChain(int n) {
		List<String> clauses = new ArrayList<>();
		List<PropositionSymbol> vocabulary = new ArrayList<>();
		for (int i = 1; i <= n; i++) {
			vocabulary.add(new PropositionSymbol("X" + i));
			if (i < n)
				clauses.add("(~X" + i + " | X" + (i + 1) + ")");
		}
		Sentence s = parse(String.join(" & ", clauses));
		Assert.assertEquals(n + 1, countModels(s, vocabulary));
		Assert.assertEquals(n + 1, countModelsWithDpll(s, vocabulary));
	}

	// 7-Logical-Agents/ex_18
	@Test
	public void testCh07Ex18() {
		implicationChain(5);
	}

	// 7-Logical-Agents/ex_19
	@Test
	public void testCh07Ex19() {
		implicationChain(4);
	}

	// 7-Logical-Agents/ex_24
	@Test
	public void testCh07Ex24() {
		Sentence s = parse("(A => B) & (B => C) & (C => ~A)");
		Sentence dnf = ConvertToDNF.apply(s);
		Assert.assertTrue(ttTrue(new ComplexSentence(s, Connective.BICONDITIONAL, dnf)));
		// a DNF is satisfiable when some disjunct has no complementary literals
		boolean dnfSat = false;
		for (Sentence conj : disjuncts(dnf)) {
			Set<String> pos = new HashSet<>(), neg = new HashSet<>();
			for (Sentence l : conjuncts(conj))
				if (l.isNotSentence())
					neg.add(l.getSimplerSentence(0).toString());
				else
					pos.add(l.toString());
			pos.retainAll(neg);
			dnfSat |= pos.isEmpty();
		}
		Assert.assertEquals(new DPLL().isSatisfiable(s), dnfSat);
	}

	private static List<Sentence> disjuncts(Sentence s) {
		List<Sentence> out = new ArrayList<>();
		if (s.isOrSentence()) {
			out.addAll(disjuncts(s.getSimplerSentence(0)));
			out.addAll(disjuncts(s.getSimplerSentence(1)));
		} else
			out.add(s);
		return out;
	}

	private static List<Sentence> conjuncts(Sentence s) {
		List<Sentence> out = new ArrayList<>();
		if (s.isAndSentence()) {
			out.addAll(conjuncts(s.getSimplerSentence(0)));
			out.addAll(conjuncts(s.getSimplerSentence(1)));
		} else
			out.add(s);
		return out;
	}

	// 7-Logical-Agents/ex_27
	@Test
	public void testCh07Ex27() {
		Random r = new Random(27);
		int n = 8, m = 40, trials = 40;
		int sat3 = 0, sat4 = 0;
		for (int t = 0; t < trials; t++) {
			if (new DPLL().solve(randomCnf(r, n, m, 3)) != null)
				sat3++;
			if (new DPLL().solve(randomCnf(r, n, m, 4)) != null)
				sat4++;
		}
		Assert.assertTrue(sat4 >= sat3);
	}

	private static Set<Clause> randomCnf(Random r, int n, int m, int k) {
		Set<Clause> clauses = new LinkedHashSet<>();
		for (int c = 0; c < m; c++) {
			List<Integer> vars = new ArrayList<>();
			for (int i = 0; i < n; i++)
				vars.add(i);
			java.util.Collections.shuffle(vars, r);
			List<Literal> lits = new ArrayList<>();
			for (int i = 0; i < k; i++)
				lits.add(new Literal(new PropositionSymbol("X" + vars.get(i)), r.nextBoolean()));
			clauses.add(new Clause(lits));
		}
		return clauses;
	}

	// ---- parity with the other ports ----

	private static boolean entails(Sentence premise, Sentence conclusion) {
		KnowledgeBase kb = new KnowledgeBase();
		kb.tell(premise);
		return new TTEntails().isEntailed(kb, conclusion);
	}

	private static Sentence and(Sentence x, Sentence y) {
		return new ComplexSentence(x, Connective.AND, y);
	}

	// 7-Logical-Agents/ex_7
	@Test
	public void testCh07Ex07() {
		Random r = new Random(77);
		List<PropositionSymbol> syms = symbols("P", "Q", "R");
		for (int i = 0; i < 80; i++) {
			Sentence x = randomSentence(r, syms, 2), y = randomSentence(r, syms, 2), g = randomSentence(r, syms, 2);
			// entailment by one conjunct carries to the conjunction
			if (entails(x, g) || entails(y, g))
				Assert.assertTrue(entails(and(x, y), g));
		}
		// the other two claims have counterexamples
		Assert.assertTrue(entails(parse("A & B"), parse("A & B")));
		Assert.assertFalse(entails(parse("A"), parse("A & B")) || entails(parse("B"), parse("A & B")));
		Assert.assertTrue(entails(parse("A | B"), parse("A | B")));
		Assert.assertFalse(entails(parse("A | B"), parse("A")) || entails(parse("A | B"), parse("B")));
	}

	// 7-Logical-Agents/ex_8
	@Test
	public void testCh07Ex08() {
		Random r = new Random(78);
		List<PropositionSymbol> syms = symbols("P", "Q", "R");
		for (int i = 0; i < 80; i++) {
			Sentence x = randomSentence(r, syms, 2), y = randomSentence(r, syms, 2), g = randomSentence(r, syms, 2);
			if (entails(x, g) || entails(y, g))
				Assert.assertTrue(entails(and(x, y), g));
			if (entails(x, and(y, g)))
				Assert.assertTrue(entails(x, y) && entails(x, g));
		}
		// the third claim: (A | B) entails A | B but neither disjunct
		Assert.assertFalse(entails(parse("A | B"), parse("A")) || entails(parse("A | B"), parse("B")));
	}

	// 7-Logical-Agents/ex_17
	@Test
	public void testCh07Ex17() {
		String reference = "R => (E <=> C)";
		String[] candidates = { "(R & E) <=> C", "R => (E <=> C)", "R => ((C => E) | ~E)" };
		boolean[] same = new boolean[3];
		for (int i = 0; i < 3; i++)
			same[i] = ttTrue(parse("(" + candidates[i] + ") <=> (" + reference + ")"));
		Assert.assertEquals("[false, true, false]", Arrays.toString(same));
		// the third candidate is valid, so it says nothing
		Assert.assertTrue(ttTrue(parse(candidates[2])));
	}

	/** Exactly k of the symbols are true: no k + 1 are all true, and no n - k + 1 are all false. */
	private static Set<Clause> exactlyK(int k, List<PropositionSymbol> xs) {
		Set<Clause> clauses = new LinkedHashSet<>();
		for (List<PropositionSymbol> subset : subsets(xs, k + 1)) {
			List<Literal> c = new ArrayList<>();
			for (PropositionSymbol x : subset)
				c.add(new Literal(x, false));
			clauses.add(new Clause(c));
		}
		for (List<PropositionSymbol> subset : subsets(xs, xs.size() - k + 1)) {
			List<Literal> c = new ArrayList<>();
			for (PropositionSymbol x : subset)
				c.add(new Literal(x, true));
			clauses.add(new Clause(c));
		}
		return clauses;
	}

	private static List<List<PropositionSymbol>> subsets(List<PropositionSymbol> xs, int size) {
		List<List<PropositionSymbol>> out = new ArrayList<>();
		if (size > xs.size() || size <= 0)
			return out;
		for (int mask = 0; mask < 1 << xs.size(); mask++)
			if (Integer.bitCount(mask) == size) {
				List<PropositionSymbol> s = new ArrayList<>();
				for (int i = 0; i < xs.size(); i++)
					if ((mask >> i & 1) == 1)
						s.add(xs.get(i));
				out.add(s);
			}
		return out;
	}

	// 7-Logical-Agents/ex_28
	@Test
	public void testCh07Ex28() {
		int[][] kn = { { 1, 3 }, { 2, 4 }, { 2, 5 }, { 3, 5 } };
		for (int[] c : kn) {
			int k = c[0], n = c[1];
			List<PropositionSymbol> xs = new ArrayList<>();
			for (int i = 0; i < n; i++)
				xs.add(new PropositionSymbol("X" + i));
			long binomial = 1;
			for (int i = 1; i <= k; i++)
				binomial = binomial * (n - k + i) / i;
			Set<Clause> clauses = exactlyK(k, xs);
			long count = 0;
			for (int mask = 0; mask < 1 << n; mask++) {
				Model m = new Model();
				for (int i = 0; i < n; i++)
					m = m.union(xs.get(i), (mask >> i & 1) == 1);
				if (m.satisfies(clauses))
					count++;
			}
			Assert.assertEquals(binomial, count);
		}
		// a 2 x 3 board where [1,1] and [1,2] were probed safe and each shows 1
		List<PropositionSymbol> x = symbols("X11", "X12", "X13", "X21", "X22", "X23");
		Set<Clause> kb = new LinkedHashSet<>();
		kb.add(new Clause(new Literal(x.get(0), false)));
		kb.add(new Clause(new Literal(x.get(1), false)));
		kb.addAll(exactlyK(1, Arrays.asList(x.get(3), x.get(4))));
		kb.addAll(exactlyK(1, Arrays.asList(x.get(2), x.get(3), x.get(4), x.get(5))));
		for (int i : new int[] { 2, 5 }) {
			Set<Clause> withMine = new LinkedHashSet<>(kb);
			withMine.add(new Clause(new Literal(x.get(i))));
			Assert.assertNull(new DPLL().solve(withMine));
		}
		for (boolean positive : new boolean[] { true, false }) {
			Set<Clause> both = new LinkedHashSet<>(kb);
			both.add(new Clause(new Literal(x.get(3), positive)));
			Assert.assertNotNull(new DPLL().solve(both));
		}
	}

	/** What the whole history of percepts entails: the literals of every perceived room. */
	private static OneCNFWumpusAgent.Literals fullKb(OneCNFWumpusAgent agent) {
		OneCNFWumpusAgent.Literals l = new OneCNFWumpusAgent.Literals();
		for (java.util.Map.Entry<Room, boolean[]> o : agent.getObservations().entrySet()) {
			l.breezes.put(o.getKey(), o.getValue()[0]);
			l.stenches.put(o.getKey(), o.getValue()[1]);
			l.pits.put(o.getKey(), false);
			l.wumpus.put(o.getKey(), false);
		}
		return OneCNFWumpusAgent.entailedLiterals(4, l);
	}

	// 7-Logical-Agents/ex_35
	@Test
	public void testCh07Ex35() {
		// the world of Figure 7.2: [2,1] is breezy, [1,2] is not, so only the full KB knows P[3,1]
		Room p31 = new Room(3, 1), w13 = new Room(1, 3);
		java.util.Map<Boolean, OneCNFWumpusAgent.Literals> beliefs = new java.util.HashMap<>();
		for (boolean extra : new boolean[] { false, true }) {
			WumpusCave cave = new WumpusCave(4, 4);
			for (Room pit : Arrays.asList(p31, new Room(3, 3), new Room(4, 4)))
				cave.setPit(pit, true);
			cave.setWumpus(w13);
			cave.setGold(new Room(2, 3));
			WumpusEnvironment env = new WumpusEnvironment(cave);
			OneCNFWumpusAgent agent = new OneCNFWumpusAgent(4, extra);
			env.addAgent(agent);
			Set<Room> firstThree = new HashSet<>(Arrays.asList(new Room(1, 1), new Room(2, 1), new Room(1, 2)));
			for (int step = 0; step < 50 && !agent.getObservations().keySet().equals(firstThree); step++)
				env.step();
			Assert.assertEquals(firstThree, agent.getObservations().keySet());
			beliefs.put(extra, agent.getBelief());
			Assert.assertEquals(Boolean.TRUE, fullKb(agent).pits.get(p31));
			Assert.assertEquals(Boolean.TRUE, fullKb(agent).wumpus.get(w13));
		}
		Assert.assertNull(beliefs.get(false).pits.get(p31));
		Assert.assertEquals(Boolean.TRUE, beliefs.get(false).wumpus.get(w13));
		Assert.assertEquals(Boolean.TRUE, beliefs.get(true).pits.get(p31));
		// on random caves the 1-CNF belief state is sound, and with B and S it is complete
		int[] unsafeEntries = new int[2];
		for (int seed = 0; seed < 40; seed++)
			for (boolean extra : new boolean[] { false, true }) {
				WumpusEnvironment env = new WumpusEnvironment(WumpusCave.createRandom(4, 4, 0.2, new Random(seed)));
				OneCNFWumpusAgent agent = new OneCNFWumpusAgent(4, extra);
				env.addAgent(agent);
				for (int step = 0; step < 200 && !env.isDone(); step++) {
					OneCNFWumpusAgent.Literals known = fullKb(agent);
					Room before = env.getAgentPosition(agent).getRoom();
					env.step();
					Room room = env.getAgentPosition(agent).getRoom();
					if (!room.equals(before) && (Boolean.TRUE.equals(known.pits.get(room))
							|| Boolean.TRUE.equals(known.wumpus.get(room))))
						unsafeEntries[extra ? 1 : 0]++;
					if (!agent.isAlive())
						continue;
					OneCNFWumpusAgent.Literals full = fullKb(agent), belief = agent.getBelief();
					for (java.util.Map.Entry<Room, Boolean> e : belief.pits.entrySet())
						Assert.assertEquals(e.getValue(), full.pits.get(e.getKey()));
					for (java.util.Map.Entry<Room, Boolean> e : belief.wumpus.entrySet())
						Assert.assertEquals(e.getValue(), full.wumpus.get(e.getKey()));
					if (extra) {
						Assert.assertEquals(full.pits, belief.pits);
						Assert.assertEquals(full.wumpus, belief.wumpus);
					}
				}
			}
		// only the agent without the extra symbols walks into rooms the full KB proves unsafe
		Assert.assertEquals(0, unsafeEntries[1]);
		Assert.assertTrue(unsafeEntries[0] > 0);
	}
	/** True if the sentence holds in every model. */
	private static boolean valid(String sentence) {
		return new TTEntails().isEntailed(new KnowledgeBase(), new PLParser().parse(sentence));
	}

	// 7-Logical-Agents/ex_10
	@Test
	public void testCh07Ex10() {
		// the 16 truth tables of two inputs, as in the community answer; 6 of them do not
		// depend on both inputs (the constants, A, ~A, B, ~B), so 10 are binary connectives
		int degenerate = 0;
		for (int table = 0; table < 16; table++) {
			boolean onA = false, onB = false;
			for (int row = 0; row < 4; row++) {
				onA |= (table >> row & 1) != (table >> (row ^ 2) & 1);
				onB |= (table >> row & 1) != (table >> (row ^ 1) & 1);
			}
			if (!(onA && onB))
				degenerate++;
		}
		Assert.assertEquals(6, degenerate); // as in the community answer
		Assert.assertEquals(10, 16 - degenerate); // as in the community answer
		// A <== B, A and not B, and the exclusive or, written with the connectives of
		// this library, as in the community answer
		Assert.assertTrue(valid("(B => A) <=> (A | ~B)"));
		Assert.assertTrue(valid("(A & ~B) <=> ~(A => B)"));
		Assert.assertTrue(valid("((A | B) & ~(A & B)) <=> ~(A <=> B)"));
	}

	// 7-Logical-Agents/ex_22
	@Test
	public void testCh07Ex22() {
		PLResolution resolution = new PLResolution(false);
		PropositionSymbol p = new PropositionSymbol("P"), q = new PropositionSymbol("Q"),
				r = new PropositionSymbol("R"), s = new PropositionSymbol("S");
		// two complementary pairs: every resolvent is a tautology, as in the community answer
		Set<Clause> resolvents = resolution.plResolve(new Clause(new Literal(p), new Literal(q), new Literal(r)),
				new Clause(new Literal(p, false), new Literal(q, false), new Literal(s)));
		Assert.assertEquals(2, resolvents.size());
		for (Clause c : resolvents)
			Assert.assertTrue(c.isTautology());
		// one complementary pair: a single resolvent
		Assert.assertEquals(1, resolution.plResolve(new Clause(new Literal(p), new Literal(r)),
				new Clause(new Literal(p, false), new Literal(s))).size());
		// a clause resolved with itself gives back the clause, a tautology, as in the community answer
		Clause tautology = new Clause(new Literal(p), new Literal(p, false), new Literal(q));
		for (Clause c : resolution.plResolve(tautology, tautology)) {
			Assert.assertEquals(tautology.getLiterals(), c.getLiterals());
			Assert.assertTrue(c.isTautology());
		}
		Clause noPair = new Clause(new Literal(p, false), new Literal(q, false));
		Assert.assertTrue(resolution.plResolve(noPair, noPair).isEmpty());
	}
}

package aima.test.core.unit.exercises;

import aima.core.logic.propositional.inference.DPLL;
import aima.core.probability.RandomVariable;
import aima.core.probability.bayes.FiniteNode;
import aima.core.probability.bayes.exact.EnumerationAsk;
import aima.core.probability.bayes.impl.BayesNet;
import aima.core.probability.bayes.impl.FullCPTNode;
import aima.core.probability.domain.BooleanDomain;
import aima.core.probability.proposition.AssignmentProposition;
import aima.core.probability.util.RandVar;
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
import java.util.Collections;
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

	/** The clauses of the conjunctive normal form of a sentence, each as the set of its literals. */
	private static Set<Set<String>> clauses(String sentence) {
		Set<Set<String>> result = new HashSet<>();
		for (Clause c : ConvertToConjunctionOfClauses.apply(parse(sentence)).getClauses())
			result.add(literals(c));
		return result;
	}

	private static Set<String> literals(Clause c) {
		Set<String> result = new HashSet<>();
		for (Literal l : c.getLiterals())
			result.add(l.toString());
		return result;
	}

	private static Set<String> literals(String... names) {
		return new HashSet<>(Arrays.asList(names));
	}

	/** The literals of the single resolvent of two clauses (none for the empty clause). */
	private static Set<String> resolvent(String a, String b) {
		Set<Clause> resolvents = new PLResolution(false).plResolve(
				ConvertToConjunctionOfClauses.apply(parse(a)).getClauses().iterator().next(),
				ConvertToConjunctionOfClauses.apply(parse(b)).getClauses().iterator().next());
		Assert.assertEquals(1, resolvents.size());
		return literals(resolvents.iterator().next());
	}

	/** The conjunction of the sentences, each in parentheses. */
	private static String conjunction(String... sentences) {
		List<String> wrapped = new ArrayList<>();
		for (String s : sentences)
			wrapped.add("(" + s + ")");
		return String.join(" & ", wrapped);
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
		// as in the community answer: alpha_2 holds in 16 worlds, alpha_3 in 8, the KB in one (a pit in
		// [3,1] only, the wumpus in [1,3])
		List<PropositionSymbol> six = symbols("P13", "P22", "P31", "W13", "W22", "W31");
		Assert.assertEquals(16, countModels(parse(atMostOne + " & ~P22"), six));
		Assert.assertEquals(8, countModels(parse(atMostOne + " & W13"), six));
		String world = atMostOne + " & (P22 | P31) & (W13 | W22) & ~P22 & ~P13 & ~W22 & ~W31";
		Assert.assertEquals(1, countModels(parse(world), six));
		Assert.assertTrue(ttEntails(kb(world), "P31 & W13"));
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
		// the examples of the community answer, with P false and Q unassigned, and the three sentences
		// whose value the three-valued evaluation misses
		Model pFalse = new Model().union(syms.get(0), false);
		Assert.assertEquals(Boolean.FALSE, parse("P & Q").accept(pFalse, null));
		Assert.assertEquals(Boolean.TRUE, parse("P => Q").accept(pFalse, null));
		for (String sentence : new String[] { "P | ~P", "P & ~P", "P <=> P" })
			Assert.assertNull(sentence, parse(sentence).accept(new Model(), null));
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
		String[] sentences = { "B | C", "~A | ~B | ~C | ~D", "(A => B) & A & ~B & C & D" };
		long[] expected = { 12, 15, 0 };
		for (int i = 0; i < sentences.length; i++) {
			Sentence sentence = parse(sentences[i]);
			Assert.assertEquals(sentences[i], expected[i], countModels(sentence, abcd));
			Assert.assertEquals(sentences[i], expected[i], countModelsWithDpll(sentence, abcd));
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
		// as in the community answer: the truth table of the distributivity of & over |, with the rows
		// from A = B = C = true down to all false
		Sentence left = parse("A & (B | C)"), right = parse("(A & B) | (A & C)");
		List<PropositionSymbol> abc = symbols("A", "B", "C");
		List<Boolean> leftColumn = new ArrayList<>(), rightColumn = new ArrayList<>();
		for (int row = 7; row >= 0; row--) {
			Model m = new Model();
			for (int i = 0; i < 3; i++)
				m = m.union(abc.get(i), (row >> (2 - i) & 1) == 1);
			leftColumn.add(m.isTrue(left));
			rightColumn.add(m.isTrue(right));
		}
		Assert.assertEquals(Arrays.asList(true, true, true, false, false, false, false, false), leftColumn);
		Assert.assertEquals(leftColumn, rightColumn);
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
		String[] sentences = { "Smoke => Smoke", "Smoke => Fire", "(Smoke => Fire) => (~Smoke => ~Fire)",
				"Smoke | Fire | ~Fire", "((Smoke & Heat) => Fire) <=> ((Smoke => Fire) | (Heat => Fire))",
				"Big | Dumb | (Big => Dumb)", "(Big & Dumb) | ~Dumb" };
		classify(sentences);
		// as in the community answer: the number of rows in which each sentence is true, and the number
		// of rows
		List<List<Long>> rows = new ArrayList<>();
		for (String s : sentences) {
			List<PropositionSymbol> own = new ArrayList<>(symbolsOf(parse(s)));
			rows.add(Arrays.asList(countModels(parse(s), own), 1L << own.size()));
		}
		Assert.assertEquals(Arrays.asList(Arrays.asList(2L, 2L), Arrays.asList(3L, 4L), Arrays.asList(3L, 4L),
				Arrays.asList(4L, 4L), Arrays.asList(8L, 8L), Arrays.asList(4L, 4L), Arrays.asList(3L, 4L)), rows);
	}

	/** One clause C_m, true everywhere but in m, for each world m where the sentence is false. */
	private static List<Clause> clausesOfFalseWorlds(Sentence s) {
		List<PropositionSymbol> own = new ArrayList<>(symbolsOf(s));
		List<Clause> result = new ArrayList<>();
		for (int mask = 0; mask < 1 << own.size(); mask++) {
			Model m = new Model();
			List<Literal> clause = new ArrayList<>();
			for (int i = 0; i < own.size(); i++) {
				boolean value = (mask >> i & 1) == 1;
				m = m.union(own.get(i), value);
				clause.add(new Literal(own.get(i), !value));
			}
			if (!m.isTrue(s))
				result.add(new Clause(clause));
		}
		return result;
	}

	// 7-Logical-Agents/ex_14
	@Test
	public void testCh07Ex14() {
		// (A <=> ~B) <=> ~C is the exclusive or (A ^ B) ^ C of aima-python, whose parser has ^
		List<PropositionSymbol> abc = symbols("A", "B", "C");
		for (String text : new String[] { "(A <=> B) | C", "A => (B & ~C)", "(A <=> ~B) <=> ~C",
				"(A & B) | (C & ~A)" }) {
			Sentence s = parse(text);
			Set<Clause> cnf = new HashSet<>(clausesOfFalseWorlds(s));
			Assert.assertEquals(8 - countModels(s, abc), cnf.size());
			// the conjunction of the clauses is equivalent to the sentence, as in the community answer
			for (int mask = 0; mask < 8; mask++) {
				Model m = new Model();
				for (int i = 0; i < 3; i++)
					m = m.union(abc.get(i), (mask >> i & 1) == 1);
				Assert.assertEquals(text, m.isTrue(s), m.satisfies(cnf));
			}
		}
		// all 2^n clauses, as in the community answer
		Assert.assertEquals(2, clausesOfFalseWorlds(parse("A & ~A")).size());
		// the empty conjunction, as in the community answer
		Assert.assertTrue(clausesOfFalseWorlds(parse("A | ~A")).isEmpty());
	}

	private static final String[] S1_S6 = { "A <=> (B | E)", "E => D", "C & F => ~B", "E => B", "B => F",
			"B => C" };

	// 7-Logical-Agents/ex_15
	@Test
	public void testCh07Ex15() {
		KnowledgeBase kb = kb(S1_S6);
		Assert.assertTrue(resolutionEntails(kb, "~A & ~B"));
		Assert.assertTrue(ttEntails(kb, "~A & ~B"));
		// as in the community answer: the clauses of the KB and the resolution steps
		Assert.assertEquals(new HashSet<>(Arrays.asList(literals("~A", "B", "E"), literals("~B", "A"),
				literals("~E", "A"), literals("~E", "D"), literals("~C", "~F", "~B"), literals("~E", "B"),
				literals("~B", "F"), literals("~B", "C"))), clauses(conjunction(S1_S6)));
		Assert.assertEquals(literals("~B", "~C"), resolvent("~B | F", "~C | ~F | ~B"));
		Assert.assertEquals(literals("~B"), resolvent("~B | ~C", "~B | C"));
		Assert.assertEquals(literals("~E"), resolvent("~B", "~E | B"));
		Assert.assertEquals(literals("~A", "E"), resolvent("~A | B | E", "~B"));
		Assert.assertEquals(literals("~A"), resolvent("~A | E", "~E"));
		Assert.assertEquals(literals("B"), resolvent("A | B", "~A"));
		Assert.assertEquals(literals(), resolvent("B", "~B"));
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
				// as in the community answer: seven of them leave exactly one model
				if (Integer.bitCount(mask) == 7)
					Assert.assertEquals(1, countModels(parse(String.join(" & ", chosen)), symbols("A", "B", "C")));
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
		// as in the community answer: the resolution chain
		Assert.assertEquals(literals("B", "C"), resolvent("A | B", "~A | C"));
		Assert.assertEquals(literals("C", "D"), resolvent("B | C", "~B | D"));
		Assert.assertEquals(literals("D", "G"), resolvent("C | D", "~C | G"));
		Assert.assertEquals(literals("G"), resolvent("D | G", "~D | G"));
		Assert.assertEquals(literals(), resolvent("G", "~G"));
		// and 2n^2 + 1 semantically distinct clauses of two literals on n symbols
		for (int n = 1; n <= 3; n++) {
			List<String> lits = new ArrayList<>();
			List<PropositionSymbol> xs = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				lits.add("X" + i);
				lits.add("~X" + i);
				xs.add(new PropositionSymbol("X" + i));
			}
			Set<List<Boolean>> tables = new HashSet<>();
			for (String a : lits)
				for (String b : lits) {
					Sentence c = parse(a + " | " + b);
					List<Boolean> table = new ArrayList<>();
					for (int mask = 0; mask < 1 << n; mask++) {
						Model m = new Model();
						for (int i = 0; i < n; i++)
							m = m.union(xs.get(i), (mask >> i & 1) == 1);
						table.add(m.isTrue(c));
					}
					tables.add(table);
				}
			Assert.assertEquals(2 * n * n + 1, tables.size());
		}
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
		// as in the community answer: 8 clauses, every model has A, B, E false, and DPLL finds
		// A = B = E = false, D = true
		Set<Clause> cnf = ConvertToConjunctionOfClauses.apply(parse(conjunction(S1_S6))).getClauses();
		Assert.assertEquals(8, cnf.size());
		Assert.assertTrue(ttEntails(kb(S1_S6), "~A & ~B & ~E"));
		Model model = new DPLL().solve(cnf);
		for (String p : new String[] { "A", "B", "E" })
			Assert.assertEquals(Boolean.FALSE, model.getValue(new PropositionSymbol(p)));
		Assert.assertEquals(Boolean.TRUE, model.getValue(new PropositionSymbol("D")));
	}

	// 7-Logical-Agents/ex_26
	@Test
	public void testCh07Ex26() {
		String[] sentences = { "A <=> (C | E)", "E => D", "B & F => ~C", "E => C", "C => F", "C => B" };
		clausalForm(sentences);
		// as in the community answer: the calls of DPLL, branching on the symbols in alphabetical order,
		// each written as the model it receives; the last one receives the model found, with A, C and E
		// false and D true
		List<String> calls = new ArrayList<>();
		DPLL recorded = new DPLL() {
			@Override
			public boolean dpll(Set<Clause> clauses, List<PropositionSymbol> symbols, Model model) {
				List<PropositionSymbol> assigned = new ArrayList<>(model.getAssignedSymbols());
				assigned.sort(java.util.Comparator.comparing(PropositionSymbol::toString));
				StringBuilder call = new StringBuilder();
				for (PropositionSymbol p : assigned)
					call.append(model.isTrue(p) ? "" : "~").append(p);
				calls.add(call.toString());
				return super.dpll(clauses, symbols, model);
			}
		};
		Assert.assertTrue(recorded.dpll(ConvertToConjunctionOfClauses.apply(parse(conjunction(sentences))).getClauses(),
				symbols("A", "B", "C", "D", "E", "F"), new Model()));
		Assert.assertEquals(Arrays.asList("", "D", "AD", "ABD", "ABCD", "ABCD~F", "AB~CD", "AB~CDE", "A~BD",
				"A~BDF", "A~B~CDF", "A~B~CDEF", "~AD", "~AD~E", "~A~CD~E"), calls);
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
		// as in the community answer: the five clauses of the axiom (plus a valid one), and the refutation
		Assert.assertEquals(new HashSet<>(Arrays.asList(literals("~S0", "~a0", "S1"), literals("S0", "~b0", "S1"),
				literals("~S1", "S0", "b0"), literals("~S1", "~S0", "a0"), literals("~S1", "a0", "b0"),
				literals("~S1", "S0", "~S0"))), clauses("S1 <=> (S0 & a0) | (~S0 & b0)"));
		Assert.assertEquals(literals("S0", "b0"), resolvent("S1", "~S1 | S0 | b0"));
		Assert.assertEquals(literals("b0"), resolvent("S0 | b0", "~S0"));
		Assert.assertEquals(literals("~a0"), resolvent("b0", "~a0 | ~b0"));
		Assert.assertEquals(literals(), resolvent("~a0", "a0"));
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
		// (n + 1)(n + 2) / 2 consistent nodes in the search tree, the prefixes of the n + 1 solutions,
		// as in the community answer
		Set<String> consistent = new HashSet<>();
		for (int mask = 0; mask < 1 << n; mask++) {
			Model m = new Model();
			StringBuilder values = new StringBuilder();
			for (int i = 0; i < n; i++) {
				m = m.union(vocabulary.get(i), (mask >> i & 1) == 1);
				values.append(mask >> i & 1);
			}
			if (m.isTrue(s))
				for (int k = 0; k <= n; k++)
					consistent.add(values.substring(0, k));
		}
		Assert.assertEquals((n + 1) * (n + 2) / 2, consistent.size());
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
		// as in the community answer: 8 terms, 4 of them consistent, among them B & C & ~A, the model
		// the answer returns first (the order of the terms differs from that of aima-python, whose first
		// consistent term is that one, while here it is ~A & ~B & ~C)
		List<Sentence> terms = disjuncts(dnf);
		Assert.assertEquals(8, terms.size());
		Set<Set<String>> consistent = new HashSet<>();
		for (Sentence term : terms) {
			Set<String> lits = new HashSet<>();
			for (Sentence l : conjuncts(term))
				lits.add(l.toString());
			if (lits.stream().noneMatch(l -> lits.contains("~" + l)))
				consistent.add(lits);
		}
		Assert.assertEquals(4, consistent.size());
		Assert.assertTrue(consistent.contains(literals("~A", "B", "C")));
		// the sentence has 3 models, all with A false
		List<PropositionSymbol> abc = symbols("A", "B", "C");
		Assert.assertEquals(3, countModels(s, abc));
		Assert.assertEquals(3, countModels(new ComplexSentence(s, Connective.AND, parse("~A")), abc));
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
		// as in the community answer: of the 20 random CNFs of 30 clauses on 5 symbols that aima-python
		// draws with seed 27, 9 are satisfiable with 3 literals per clause and all 20 with 4
		int[] satisfiable = new int[2];
		for (int k = 0; k < 2; k++)
			for (String cnf : k == 0 ? CNFS_27_3 : CNFS_27_4)
				if (new DPLL().solve(letterCnf(cnf)) != null)
					satisfiable[k]++;
		Assert.assertArrayEquals(new int[] { 9, 20 }, satisfiable);
	}

	/**
	 * The CNFs of the community answer of exercise 7.27, one clause per word, one literal per letter: a to
	 * e stand for the symbols X0 to X4, and the capitals for their negations.
	 */
	private static final String[] CNFS_27_3 = {
			"dcB Ceb BDA EDB aDB BEA aeD aBc edA cab eaC eab ACb DEB BDc "
					+ "EaB aEC bcd cDa acE abC bCd CbE eAD abd aCE ABD dAe eDb bEA",
			"dEB ABE DaC DCE eAB DbC EbA bdE adC caD Edc BaE EcD bac aeb "
					+ "ebA Acd Dcb bdc DEC DeA dbC dce aDE AbD CDa DEb CAe DbC eDc",
			"Bec dEb Bdc deA bAE aeD dbE CDB EaC Ade EDc DEB Eab dBc cAE "
					+ "edB cba bAc bAe cDE aDE eDA BCa aDb eba eba AED cAb eba aCd",
			"dCB BDC DCa ADC acd CaE DBc DbC EBc Bae Cde eca Ebd cbe BdA "
					+ "BDE DAe EBd Bea AcB Ecd ADb eBC bac ABD dEB EDa bEa dbA ECd",
			"eaD Dae bAe deb EDA aeD CAD ADe dbE CDe eAc ECa BCa Aed bCe "
					+ "BaD DAe cBA AdE eaC aCb BDE Cab dbc dBE DcB dAB AeB CbE DAb",
			"eAD dcB cab aDC DeC dBc BdE Ade dcB deA eba aDC EcD bDc aEd "
					+ "dEC dBE bdE ADC CDE ceB cdA eca bed Eba DCa cAD aBC DaB ECD",
			"Dcb ACB deB dcb Bcd edb dca cDE Ace CBE AbD aeb CDE DBC ecd "
					+ "CDe EdA CaB bce cea bce dec bCD abC eAd ADC ACb DcA dCa daB",
			"BCd dec ADb AcD dBA dBe BCa DEB AED dCE ABE Ead DEb CdE eDA "
					+ "EbC Aeb ecd Cde Dac dAb EAb dCB cBE aDc bdA EdC EAB cba DAE",
			"EAB AcE aDE CbA caB bAD CBa aCe aDc DCb dba cAB BeC ECD aeB "
					+ "CAE eCD ADC bcd DCe cBe DEa eBA eDB deA EBC ECb ebc dAe eAD",
			"Abe aeb ecA Eda BaC Dac ADc BCD cae bad cEB eAb bde aeb eCA "
					+ "deb CDa dAE abD BEC Cae DCa acB cde Dea cBa AbE EcB dCa beD",
			"BDe dBA ade EdA cea Bdc AbC DEB aCe edA AEc bEC EBA Dbc cAb "
					+ "cdA cBE EdB eac DaC CBD BDa ebC cAD CDE EDB bCE BDC Acd eAD",
			"eba acE DEa adb cEB BAc BEC EcA Ecb cde eDa caE CAD cab cDE "
					+ "BED CEA adE bAc Cae Dce Ecb AdB CAb ceD bAC acE EcB ACD CBA",
			"bCd Acd eaD edA edA EdC AEC bdA CBa edb bDa ceb ABc BDC EbA "
					+ "Cab aDe ecB abd DAE eCb cdA adE Cae adB bcA Adc edc CAB dBE",
			"ceB dEB DEc ecA ead aED BCD Adc eDa aed ABE DaB DaC CbE eCD "
					+ "CAb edc EBD BAE beA AbC CBd ECD DCB Eca ceB bDC eaC Cbe aCe",
			"BaC AEb edB Aec cbE DCB Bea DCe AEc edb aDC dcB Bca DcA ABC "
					+ "eAB DBE CBd EBa edB cde acB AdE cbD bEc ADC DAe beA DEa deb",
			"EBc aeb CeD BDa dce edb abe bdA deA BCE Cde Cbe cDe abD Ebd "
					+ "ade DEb DCa ABe DBc BAE DaC BCd adc CED dbe Cae EcB edC Aec",
			"dac ABE bec daB EDc DEC dAc cea Dca baD dBE cEB ecD aed cAB "
					+ "EAD edA ABe ecb BAc cdA AEd EdA bcE cEA ADb cBE aec daB dCa",
			"BDE eDB ADE bcE caD cda ADe Abc Acd BEa cda BaE eaB CEb EcB "
					+ "dEA Acb ECA bAD BdC DaE eBa dBA Cab cBa cab cAD eaD dba cab",
			"eaC beC eac cEA EDC Deb Cdb EBA bAc AED DEC dce CBA Cde EdC "
					+ "cbd bcD ebc DcB Ebc Eca aEB BCd cAE baE dEB EDC CaD CdE EDc",
			"Ade BED bcD CDE BDa Bda dbE bcE DBE bCD Bce CAb dbC CeA eCd "
					+ "Dca dEa cDa ADB bcD aBC DBa EbC BED ACd adE DaC ACE AdC Deb",
	};

	private static final String[] CNFS_27_4 = {
			"adCb EBDc BDaE debA cBaD dbcE deCb cEdB CdEB bDCA ECbA BAcd cdBe ebAD BADE "
					+ "aCbE edbC DeaB dEaC Cebd EBca dECa abdE AebD EcdB DEaB eCAb aEcd DEbA dECb",
			"AceD BAeD beDC BeaC ACeb abcE CDAE baec Cdba CdAE eACd CedB bEcD EBAC DaBC "
					+ "ebCA eBdc caDb cdEA BACe beDc ceAB bACe dbAc cEbA aedb DcbE ADeb bdec eaCB",
			"AeCB aedC cAEd ADCb ACdb adcB dACe AdBE ABcE CDEb bCeD abCe dEAC aDEb cabe "
					+ "bAdE aCBe CEda DaEc aecB DBCa BEaC baec bdea Cbde cadE DEAb EADC bCeD EbAd",
			"acbE BcAE eDCb eDbc BAeD BCED beCd dceB ABEC DCaB EbAd AdEC BCeD bdca bEDC "
					+ "AeDB dcae AeCB cBEd EcdA ecAb adbC CBae Adbc EAcB EAcB AcEb ECBd BCEd EBda",
			"ECdA BEAd bdeC EABc ACEb ceAd eCBA abeD bCDE cbAe eAdc aDCb aceB daCE ceDB "
					+ "Dacb EAcB Aced bdAe bCEA EBDa ADbE cabd aced eAbC DBAe ebAD EdCA DBAc ACBd",
			"beCA CeBd CdbE cEDB eAdb bDaC BceA CEAd BDce daEb ABDe DcBE CbDa caeB bdAE "
					+ "DcaB caED abEc beCa CBAD AbCe EbAc CdBa adcE EBAc aEBd bdea aBcd ACEd BDcA",
			"ADEC CbAE eCbA AeBC aDBc dabE CaeB edBa eDca AbeC deaB ecBA bdAC AbdC ACeb "
					+ "bEdc dabC ABDe cDbe beDc eBaC BdCA Bdac DeCb DacB ebdc cBea DBEA cAeD CDab",
			"bDeC DBcE adcB deCa ABdC adBE ecAb AdEC aDBc EACB DCea BCDE Dbec cDEB bdCA "
					+ "ECAB bdCA eBcD Cbad DAcE bDEC aDBc dbeC cADb aEDB dEaC deBC cEBa ecAd CaBe",
			"EaDb ecda bCDE DAec DceA BdCe CBea beca bceD caeB ABcd bdcE DAcB CEab ecdA "
					+ "EabD bEdC bDac AcBD dabc abeD eCdB EcBd bdcE cbeA BAcE adEc CAbE aCED ecAB",
			"ecba bDcA deBA Cade dCAE debc dAEc BcAE DAec ABed aDcB aECB bceD ECbA dEAC "
					+ "bAEd eBcd EBCD dAbe AbDc bCde acdb BeCD Ceba BAce CadB abEd EdBA AcDB CDBe",
			"cedA dCbe CdAB Ebda AecB dbeC adEb CAbd CDEA cABD dBEC CaBe ADcE DAbC DAce "
					+ "eadb BECd EaBc cbdE DAeC eDAc Ecad DeAC AeBc CEbd BdCe eAbd ebcd aEdB bADe",
			"eBcd Cdab EBCA AcBd daCb dbec DAce eCDA EcBD bCeD baED DCba BaEd Bead CebA "
					+ "BadE DaEC edaB eDCb ebDA CEDa EcBa ADbc aedC BaDe dcAE baDE BDAe ECdb dbac",
			"CBaE CEDa beAc ebCD Cade deCB BAce dEAb cADe AEBD ebaD DcAB EcDA AeCb DBac "
					+ "BeDC bCed EcBA CbAd aeDc CBAD eCDa aedc ADcB acbD abEc AEcb cBEd EAdB CeaB",
			"aBdE edbC aEBD bAcE bDAe cEAB cead CDab CAed dECA edAc BcAd aCDB BeAC DbcA "
					+ "BAce ABDC cEBa EdAB cabE CabE bdcE aceB baCd CEbD AEDC ACeb CDEA DcAe DbAC",
			"eCBd adcB DCbE DacB cEad BCAd DaBc DCaE dCeB cDaE abec DecB bADC BDea DEcB "
					+ "ADBc DBEA aEDc ceBA Adbc ECaB ABeD aBCD dAEc CEAB AeCd ecDa EDac EdBC BdEc",
			"EdCB DbCE DeaB ADEb AbCd ceBD AcDB DeAB cdbE BCDA DCEb cdAE EDac BEcD ACDe "
					+ "eBaC BdcE bEdc dcAb baCd CADB DcAB dcEb EdCa deCA eCBd CbAD CdaB abcE daeb",
			"EADB bACe adCb DbEC cdAB DbEa EDcb dABc CBDA ABDE Cedb Edab dBae eCAb AbEC "
					+ "bCae DaBe CEAB Dcae ECbD bdce beDC EDAb AdBc DcBA ADCB eCbD EbaD Caed ABcd",
			"AECd CdeB Ecad bDCA AeDC debc AEcb EdaB EDBa adCb acEB cdeA dCeb ADbE edCB "
					+ "deCa dCAE eABD dEbc aEbD eCaD dcBA cAdB dBEc BaCD adCe dBea bcDe cDBE bdAe",
			"CAbE CaEd DeCa DBea dcBe aeBC EDCB BEDC eacB eABD bCdA DaEC CEaD cbdA DcBa "
					+ "dCeb BeaC BeAc Cead eBDa DAec BcAE cEaB dceB DACe DBaC aEDC cAdE cadB CEaB",
			"baed eBCa CDaB CDab dbCe CEBd baeC DcAb ebAD BDEc AdBe DcaB DCBe EcBA AcBD "
					+ "EDab DCEa aBEc dcEA acdB bCdE ecad DacE Bcde CbdA bDce dBAE ceDA daEc AEbc",
	};

	private static Set<Clause> letterCnf(String cnf) {
		Set<Clause> clauses = new LinkedHashSet<>();
		for (String word : cnf.split(" ")) {
			List<Literal> literals = new ArrayList<>();
			for (char c : word.toCharArray())
				literals.add(new Literal(new PropositionSymbol("X" + (Character.toLowerCase(c) - 'a')),
						Character.isLowerCase(c)));
			clauses.add(new Clause(literals));
		}
		return clauses;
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
		// C(n, k + 1) + C(n, k - 1) clauses: 4 for a corner showing 2, at most 112 for 8 neighbours, as
		// in the community answer
		Assert.assertEquals(4, exactlyK(2, symbols("X0", "X1", "X2")).size());
		List<PropositionSymbol> eight = symbols("X0", "X1", "X2", "X3", "X4", "X5", "X6", "X7");
		int most = 0;
		for (int k = 0; k <= 8; k++)
			most = Math.max(most, exactlyK(k, eight).size());
		Assert.assertEquals(112, most);
		Assert.assertEquals(112, exactlyK(4, eight).size());
	}

	// 7-Logical-Agents/ex_31
	@Test
	public void testCh07Ex31() {
		// as in the community answer: Locked^1 <=> Lock^0 | (Locked^0 & ~Unlock^0)
		String axiom = "Locked1 <=> Lock0 | (Locked0 & ~Unlock0)";
		Assert.assertTrue(ttEntails(kb(axiom, "Lock0 & ~Unlock0"), "Locked1"));
		Assert.assertTrue(ttEntails(kb(axiom, "Unlock0 & ~Lock0"), "~Locked1"));
		Assert.assertTrue(ttEntails(kb(axiom, "Locked0 & ~Lock0 & ~Unlock0"), "Locked1"));
		Assert.assertTrue(ttEntails(kb(axiom, "~Locked0 & ~Lock0 & ~Unlock0"), "~Locked1"));
	}

	// 7-Logical-Agents/ex_32
	@Test
	public void testCh07Ex32() {
		// as in the community answer: after a breeze in [1,1], P(pit in [2,1]) = 0.2 / (1 - 0.8^2) = 5/9,
		// and moving there is worth at most 4/9 * 1000 - 5/9 * 1000, against -1 for climbing out
		RandVar p12 = new RandVar("P12", new BooleanDomain()), p21 = new RandVar("P21", new BooleanDomain());
		RandVar b11 = new RandVar("B11", new BooleanDomain());
		FiniteNode pit12 = new FullCPTNode(p12, new double[] { 0.2, 0.8 });
		FiniteNode pit21 = new FullCPTNode(p21, new double[] { 0.2, 0.8 });
		new FullCPTNode(b11, new double[] { 1, 0, 1, 0, 1, 0, 0, 1 }, pit12, pit21);
		double p = new EnumerationAsk().ask(new RandomVariable[] { p21 },
				new AssignmentProposition[] { new AssignmentProposition(b11, Boolean.TRUE) },
				new BayesNet(pit12, pit21)).getValues()[0];
		Assert.assertEquals(5.0 / 9, p, 1e-12);
		Assert.assertTrue((1 - p) * 1000 - p * 1000 < -1);
	}

	// 7-Logical-Agents/ex_34
	@Test
	public void testCh07Ex34() {
		// as in the community answer: the orientation axioms keep exactly one orientation true
		String[] dirs = { "East", "North", "West", "South" }; // counterclockwise
		List<String> axioms = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			// turning right from North gives East
			String d = dirs[i], rightOf = dirs[(i + 1) % 4], leftOf = dirs[(i + 3) % 4];
			axioms.add("Facing" + d + "1 <=> (Facing" + d + "0 & ~TurnLeft0 & ~TurnRight0) | (Facing" + rightOf
					+ "0 & TurnRight0) | (Facing" + leftOf + "0 & TurnLeft0)");
		}
		axioms.add(exactlyOneFacing(0));
		axioms.add("~(TurnLeft0 & TurnRight0)");
		String[] kb = axioms.toArray(new String[0]);
		Assert.assertTrue(ttEntails(kb(kb), exactlyOneFacing(1)));
		Assert.assertTrue(ttEntails(kb(conjunction(kb), "FacingNorth0 & TurnLeft0"), "FacingWest1"));
		Assert.assertTrue(ttEntails(kb(conjunction(kb), "FacingNorth0 & TurnRight0"), "FacingEast1"));
		Assert.assertTrue(ttEntails(kb(conjunction(kb), "FacingSouth0 & ~TurnLeft0 & ~TurnRight0"), "FacingSouth1"));
	}

	/** Exactly one of the four orientations holds at time t. */
	private static String exactlyOneFacing(int t) {
		String[] facing = { "FacingEast" + t, "FacingNorth" + t, "FacingWest" + t, "FacingSouth" + t };
		List<String> parts = new ArrayList<>(Collections.singletonList(String.join(" | ", facing)));
		for (int a = 0; a < 4; a++)
			for (int b = a + 1; b < 4; b++)
				parts.add("~(" + facing[a] + " & " + facing[b] + ")");
		return conjunction(parts.toArray(new String[0]));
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

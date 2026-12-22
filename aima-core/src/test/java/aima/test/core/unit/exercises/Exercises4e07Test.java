package aima.test.core.unit.exercises;

import aima.core.logic.propositional.inference.DPLL;
import aima.core.logic.propositional.inference.TTEntails;
import aima.core.logic.propositional.kb.KnowledgeBase;
import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Literal;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.PLParser;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.transformations.ConvertToCNF;
import aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses;
import aima.core.logic.propositional.transformations.SymbolCollector;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tests for the exercises new in the 4th edition, chapter 7 (Logical Agents).
 */
public class Exercises4e07Test {

	private static final PLParser PARSER = new PLParser();

	private static Sentence parse(String s) {
		return PARSER.parse(s);
	}

	/** Truth of s in the model that gives the symbols the values. */
	private static boolean plTrue(Sentence s, Map<String, Boolean> values) {
		Map<PropositionSymbol, Boolean> m = new HashMap<>();
		values.forEach((k, v) -> m.put(new PropositionSymbol(k), v));
		return new Model(m).isTrue(s);
	}

	/** The models over the symbols, in the order of itertools.product([False, True]). */
	private static List<Map<String, Boolean>> models(String... symbols) {
		List<Map<String, Boolean>> result = new ArrayList<>();
		for (int mask = 0; mask < 1 << symbols.length; mask++) {
			Map<String, Boolean> m = new LinkedHashMap<>();
			for (int i = 0; i < symbols.length; i++)
				m.put(symbols[i], (mask >> (symbols.length - 1 - i) & 1) == 1);
			result.add(m);
		}
		return result;
	}

	/** Validity, by the truth table. */
	private static boolean ttTrue(String s) {
		Sentence sentence = parse(s);
		List<String> symbols = new ArrayList<>();
		for (PropositionSymbol p : SymbolCollector.getSymbolsFrom(sentence))
			if (!p.isAlwaysTrue() && !p.isAlwaysFalse())
				symbols.add(p.getSymbol());
		for (Map<String, Boolean> m : models(symbols.toArray(new String[0])))
			if (!plTrue(sentence, m))
				return false;
		return true;
	}

	private static boolean equivalent(String a, String b) {
		return ttTrue("(" + a + ") <=> (" + b + ")");
	}

	private static boolean sat(String s) {
		return new DPLL().isSatisfiable(parse(s));
	}

	private static boolean ttEntails(String kb, String alpha) {
		KnowledgeBase k = new KnowledgeBase();
		k.tell(kb);
		return new TTEntails().isEntailed(k, parse(alpha));
	}

	// 4e7-Logical-Agents/ex_2
	@Test
	public void testCh4e07Ex02() {
		// 4e/7/PENG
		List<String> logic = Arrays.asList("(C | B) & (~C | ~B)", "C & ~D", "~A | ~(B & D)", "D");
		// A = alive, B = at (0, 1), C = at (0, 0), D = Wumpus at (0, 1), as in the authors' answer
		Map<String, String> english = new LinkedHashMap<>();
		english.put("Wumpus at (0, 1)", "D");
		english.put("at (0, 1) and Wumpus at (0, 1) implies not alive", "(B & D) => ~A");
		english.put("at (0, 0) and no Wumpus at (0, 1)", "C & ~D");
		english.put("at (0, 0) or at (0, 1), not both", "(C | B) & ~(C & B)");
		List<String> matched = new ArrayList<>();
		for (String s : english.values()) {
			List<String> m = new ArrayList<>();
			for (String f : logic)
				if (equivalent(s, f))
					m.add(f);
			Assert.assertEquals(1, m.size());
			matched.add(m.get(0));
		}
		Collections.sort(matched);
		List<String> sorted = new ArrayList<>(logic);
		Collections.sort(sorted);
		Assert.assertEquals(sorted, matched);
	}

	// 4e7-Logical-Agents/ex_3
	@Test
	public void testCh4e07Ex03() {
		// 4e/7/CNFZ
		Map<String, String> steps = new LinkedHashMap<>();
		steps.put("1a", "(P <=> Q) <=> ((P => Q) & (Q => P))");
		steps.put("1b", "(P <=> Q) <=> ((P => Q) | (Q => P))");
		steps.put("1c", "(P <=> Q) <=> (P & Q)");
		steps.put("2a", "(P => Q) <=> (P | ~Q)");
		steps.put("2b", "(P => Q) <=> (~P | Q)");
		steps.put("2c", "(P => Q) <=> (~P & Q)");
		steps.put("3a", "~(P | Q) <=> (~P & ~Q)");
		steps.put("3b", "~(P | Q) <=> (~P | ~Q)");
		steps.put("3c", "~(P & Q) <=> (~P | ~Q)");
		steps.put("4a", "(P | (Q & R)) <=> (P | Q | R)");
		steps.put("4b", "(P | (Q & R)) <=> ((P | Q) & (P | R))");
		steps.put("4c", "(P | (Q & R)) <=> ((P & Q) | (P & R))");
		List<String> valid = new ArrayList<>();
		steps.forEach((k, s) -> {
			if (ttTrue(s))
				valid.add(k);
		});
		// as in the authors' answer
		Assert.assertEquals(Arrays.asList("1a", "2b", "3a", "3c", "4b"), valid);
		// (b) the stages of Convert-to-CNF-ish, each equivalent to the previous one but the last
		List<String> stages = Arrays.asList("A <=> (C | D)", "(A => (C | D)) & ((C | D) => A)",
				"(A | ~(C | D)) & ((C | D) | ~A)", "(A | (~C & ~D)) & ((C | D) | ~A)",
				"(A | ~C | ~D) & (C | D | ~A)");
		List<Boolean> same = new ArrayList<>();
		for (int i = 0; i + 1 < stages.size(); i++)
			same.add(equivalent(stages.get(i), stages.get(i + 1)));
		Assert.assertEquals(Arrays.asList(true, true, true, false), same);
		// (c) the worlds where input and output differ, as in the authors' answer
		List<Map<String, Boolean>> differ = new ArrayList<>();
		for (Map<String, Boolean> m : models("A", "C", "D"))
			if (plTrue(parse(stages.get(0)), m) != plTrue(parse(stages.get(stages.size() - 1)), m))
				differ.add(m);
		Assert.assertEquals(2, differ.size());
		Assert.assertEquals(Arrays.asList(false, false, true), new ArrayList<>(differ.get(0).values()));
		Assert.assertEquals(Arrays.asList(false, true, false), new ArrayList<>(differ.get(1).values()));
		// the library's ConvertToCNF, unlike the -ish procedure, is equivalent to the input
		Assert.assertTrue(equivalent(stages.get(0), ConvertToCNF.apply(parse(stages.get(0))).toString()));
	}

	// 4e7-Logical-Agents/ex_4
	@Test
	public void testCh4e07Ex04() {
		// 4e/7/UNCL
		List<String> clauses = new ArrayList<>();
		for (String a : new String[] { "A", "~A" })
			for (String b : new String[] { "B", "~B" })
				for (String c : new String[] { "C", "~C" })
					clauses.add(a + " | " + b + " | " + c);
		String kb = "(" + String.join(") & (", clauses) + ")";
		Assert.assertFalse(sat(kb));
		Assert.assertTrue(ttEntails(kb, "A & ~A"));
		// without any one of the clauses the set is satisfiable
		for (String c : clauses) {
			List<String> rest = new ArrayList<>(clauses);
			rest.remove(c);
			Assert.assertTrue(sat("(" + String.join(") & (", rest) + ")"));
		}
	}

	/** DPLL with its FIND-PURE-SYMBOL made visible to the test. */
	private static class PureSymbolDPLL extends DPLL {
		Pair<PropositionSymbol, Boolean> pure(List<PropositionSymbol> symbols, Set<Clause> clauses) {
			return findPureSymbol(symbols, clauses, new Model());
		}
	}

	// 4e7-Logical-Agents/ex_5
	@Test
	public void testCh4e07Ex05() {
		// 4e/7/DCSP
		Set<Clause> clauses = ConvertToConjunctionOfClauses.apply(parse("(C | D) & (C | ~A) & (~D | A) & (~B | A)"))
				.getClauses();
		List<PropositionSymbol> symbols = new ArrayList<>();
		for (String s : new String[] { "A", "B", "C", "D" })
			symbols.add(new PropositionSymbol(s));
		Set<String> positive = new HashSet<>(), negative = new HashSet<>();
		for (Clause c : clauses)
			for (Literal l : c.getLiterals())
				(l.isPositiveLiteral() ? positive : negative).add(l.getAtomicSentence().getSymbol());
		Map<String, Boolean> pure = new HashMap<>();
		for (PropositionSymbol s : symbols)
			if (positive.contains(s.getSymbol()) != negative.contains(s.getSymbol()))
				pure.put(s.getSymbol(), positive.contains(s.getSymbol()));
		Map<String, Boolean> expected = new HashMap<>();
		expected.put("B", false);
		expected.put("C", true);
		Assert.assertEquals(expected, pure); // as in the authors' answer
		Pair<PropositionSymbol, Boolean> found = new PureSymbolDPLL().pure(symbols, clauses);
		Assert.assertEquals(pure.get(found.getFirst().getSymbol()), found.getSecond());
	}

	// 4e7-Logical-Agents/ex_6
	@Test
	public void testCh4e07Ex06() {
		// 4e/7/LOGS
		String H0 = "Y <=> (X1 | X2)";
		List<String> E = Arrays.asList("(X1 & X2) => Y", "(X1 & ~X2) => Y", "(~X1 & ~X2) => ~Y");
		List<Map<String, Boolean>> models = models("X1", "X2", "Y");
		// (i) every labeled example is false in exactly one model
		for (String e : E) {
			int falseIn = 0;
			for (Map<String, Boolean> m : models)
				if (!plTrue(parse(e), m))
					falseIn++;
			Assert.assertEquals(1, falseIn);
		}
		// (j) the truth table of the authors' answer, and H0 entails the examples
		List<List<Boolean>> table = new ArrayList<>();
		for (Map<String, Boolean> m : models) {
			List<Boolean> row = new ArrayList<>();
			for (String s : Arrays.asList(E.get(0), E.get(1), E.get(2), H0))
				row.add(plTrue(parse(s), m));
			table.add(row);
		}
		boolean T = true, F = false;
		Assert.assertEquals(Arrays.asList(Arrays.asList(T, T, T, T), Arrays.asList(T, T, F, F),
				Arrays.asList(T, T, T, F), Arrays.asList(T, T, T, T), Arrays.asList(T, F, T, F),
				Arrays.asList(T, T, T, T), Arrays.asList(F, T, T, F), Arrays.asList(T, T, T, T)), table);
		String examples = "((" + E.get(0) + ") & (" + E.get(1) + ") & (" + E.get(2) + "))";
		Assert.assertTrue(ttEntails(H0, examples));
		// (k) only (iii) implements G, as in the authors' answer: it is true exactly
		// when H entails the examples, here for H0 and for a hypothesis that misses E2
		Set<Integer> right = new HashSet<>(Arrays.asList(0, 1, 2, 3));
		for (String H : Arrays.asList(H0, "Y <=> X2", "Y <=> ~X1")) {
			boolean G = ttEntails(H, examples);
			String h = "(" + H + ")";
			boolean[] options = { sat(h + " & " + examples), sat(h + " & ~" + examples),
					!sat(h + " & ~" + examples), !sat(h + " & " + examples) };
			for (int i = 0; i < 4; i++)
				if (options[i] != G)
					right.remove(i);
		}
		Assert.assertEquals(Collections.singleton(2), right);
		// (l) the authors' answer says only (iv); (i) gives the label as well, since H and the
		// inputs of U fix Y: checked on U4 (label true under H0) and on a negative example
		String h0 = "(" + H0 + ")";
		for (Object[] u : new Object[][] { { "~X1 & X2", true }, { "~X1 & ~X2", false } }) {
			String U = "(" + u[0] + ")";
			boolean label = (Boolean) u[1];
			String UY = "(" + U + " => Y)";
			Assert.assertTrue(ttEntails(h0 + " & " + U, label ? "Y" : "~Y"));
			Assert.assertEquals(Arrays.asList(label, false, false, label),
					Arrays.asList(sat(h0 + " & " + U + " & Y"), !sat(h0 + " | " + UY), !sat(h0 + " & " + UY),
							!sat(h0 + " & ~" + UY)));
		}
	}
}

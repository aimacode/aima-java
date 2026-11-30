package aima.test.core.unit.nlp.parse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import aima.core.nlp.data.grammars.GrammarExamples;
import aima.core.nlp.parsing.CYK;
import aima.core.nlp.parsing.Grammar;
import aima.core.nlp.parsing.ProbGrammar;
import aima.core.nlp.parsing.grammars.ProbCNFGrammar;
import aima.core.util.datastructure.Pair;

/**
 * Tests of {@link Grammar} and {@link ProbGrammar}, from aima-python.
 *
 * @author Donato Meoli
 */
public class ContextFreeGrammarTest {

	@Test
	public void testRulesAndLexicon() {
		Map<String, List<List<String>>> rules = Grammar.rules("A", "B C | D E", "B", "E | a | b c");
		assertEquals(Arrays.asList(Arrays.asList("B", "C"), Arrays.asList("D", "E")), rules.get("A"));
		assertEquals(Arrays.asList(Arrays.asList("E"), Arrays.asList("a"), Arrays.asList("b", "c")), rules.get("B"));
		Map<String, List<String>> lexicon = Grammar.lexicon("Article", "the | a | an", "Pronoun", "i | you | he");
		assertEquals(Arrays.asList("the", "a", "an"), lexicon.get("Article"));
		assertEquals(Arrays.asList("i", "you", "he"), lexicon.get("Pronoun"));
	}

	@Test
	public void testGrammar() {
		Grammar grammar = new Grammar("Simplegram", Grammar.rules("A", "B C | D E", "B", "E | a | b c"),
				Grammar.lexicon("Article", "the | a | an", "Pronoun", "i | you | he"));
		assertEquals(Arrays.asList(Arrays.asList("B", "C"), Arrays.asList("D", "E")), grammar.rewritesFor("A"));
		assertTrue(grammar.isa("the", "Article"));
		assertFalse(grammar.isa("the", "Pronoun"));
		for (List<String> rule : GrammarExamples.E_Chomsky().cnfRules()) {
			assertEquals(3, rule.size());
		}
		assertEquals(5, GrammarExamples.E_Chomsky().cnfRules().size());
	}

	@Test(expected = IllegalStateException.class)
	public void testCnfRulesOfANonCnfGrammar() {
		GrammarExamples.E0().cnfRules();
	}

	@Test
	public void testGeneration() {
		Grammar grammar = new Grammar("Simplegram",
				Grammar.rules("S", "Article | More | Pronoun", "More", "Article Pronoun | Pronoun Pronoun"),
				Grammar.lexicon("Article", "the | a | an", "Pronoun", "i | you | he"));
		Random random = new Random(0);
		for (int i = 0; i < 20; i++) {
			for (String token : grammar.generateRandom("S", random).split(" ")) {
				assertTrue(grammar.isa(token, "Article") || grammar.isa(token, "Pronoun"));
			}
		}
	}

	@Test
	public void testProbRulesAndLexicon() {
		Map<String, List<Pair<List<String>, Double>>> rules = ProbGrammar.probRules("A", "B C [0.3] | D E [0.7]",
				"B", "E [0.1] | a [0.2] | b c [0.7]");
		assertEquals(Arrays.asList(new Pair<>(Arrays.asList("B", "C"), 0.3), new Pair<>(Arrays.asList("D", "E"), 0.7)),
				rules.get("A"));
		assertEquals(Arrays.asList(new Pair<>(Arrays.asList("E"), 0.1), new Pair<>(Arrays.asList("a"), 0.2),
				new Pair<>(Arrays.asList("b", "c"), 0.7)), rules.get("B"));
		Map<String, List<Pair<String, Double>>> lexicon = ProbGrammar.probLexicon("Article",
				"the [0.5] | a [0.25] | an [0.25]", "Pronoun", "i [0.4] | you [0.3] | he [0.3]");
		assertEquals(Arrays.asList(new Pair<>("the", 0.5), new Pair<>("a", 0.25), new Pair<>("an", 0.25)),
				lexicon.get("Article"));
		assertEquals(Arrays.asList(new Pair<>("i", 0.4), new Pair<>("you", 0.3), new Pair<>("he", 0.3)),
				lexicon.get("Pronoun"));
	}

	@Test
	public void testProbGrammar() {
		ProbGrammar grammar = new ProbGrammar("Simplegram",
				ProbGrammar.probRules("A", "B C [0.3] | D E [0.7]", "B", "E [0.1] | a [0.2] | b c [0.7]"),
				ProbGrammar.probLexicon("Article", "the [0.5] | a [0.25] | an [0.25]", "Pronoun",
						"i [0.4] | you [0.3] | he [0.3]"));
		assertEquals(Arrays.asList(new Pair<>(Arrays.asList("B", "C"), 0.3), new Pair<>(Arrays.asList("D", "E"), 0.7)),
				grammar.rewritesFor("A"));
		assertTrue(grammar.isa("the", "Article"));
		assertFalse(grammar.isa("the", "Pronoun"));
		List<Pair<List<String>, Double>> cnf = GrammarExamples.E_Prob_Chomsky().cnfRules();
		assertEquals(5, cnf.size());
		assertEquals(new Pair<>(Arrays.asList("S", "NP", "VP"), 1.0), cnf.get(0));
		assertEquals(6, GrammarExamples.E_Prob_Chomsky_().cnfRules().size());
	}

	@Test
	public void testProbGeneration() {
		ProbGrammar grammar = new ProbGrammar("Simplegram",
				ProbGrammar.probRules("S", "Verb [0.5] | More [0.3] | Pronoun [0.1] | nobody is here [0.1]", "More",
						"Pronoun Verb [0.7] | Pronoun Pronoun [0.3]"),
				ProbGrammar.probLexicon("Verb", "am [0.5] | are [0.25] | is [0.25]", "Pronoun",
						"i [0.4] | you [0.3] | he [0.3]"));
		Random random = new Random(0);
		for (int i = 0; i < 20; i++) {
			Pair<String, Double> sentence = grammar.generateRandom("S", random);
			assertFalse(sentence.getFirst().isEmpty());
			assertTrue(sentence.getSecond() > 0 && sentence.getSecond() <= 1);
		}
		// the only sentence of probability 0.1
		Pair<String, Double> s;
		do {
			s = grammar.generateRandom("S", random);
		} while (!s.getFirst().equals("nobody is here"));
		assertEquals(0.1, s.getSecond(), 1e-12);
		// E_Prob generates sentences with their probabilities
		for (int i = 0; i < 20; i++) {
			Pair<String, Double> sentence = GrammarExamples.E_Prob().generateRandom(random);
			assertTrue(sentence.getSecond() > 0 && sentence.getSecond() <= 1);
		}
	}

	@Test
	public void testToProbCNFGrammarParsedByCYK() {
		ProbCNFGrammar g = GrammarExamples.E_Prob_Chomsky().toProbCNFGrammar();
		float[][][] P = new CYK().parse(Arrays.asList("the", "robot", "is", "good"), g);
		int S = g.vars.indexOf("S");
		int NP = g.vars.indexOf("NP");
		int VP = g.vars.indexOf("VP");
		// P[X][start][length - 1], 0-based
		assertEquals(0.5 * 0.4 * 0.6, P[NP][0][1], 1e-6);
		assertEquals(0.5 * 0.5 * 0.5, P[VP][2][1], 1e-6);
		assertEquals(0.12 * 0.125, P[S][0][3], 1e-6);
	}
}

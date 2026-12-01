package aima.test.core.unit.nlp.parse;

import aima.core.nlp.data.grammars.GrammarExamples;
import aima.core.nlp.parsing.CYK;
import aima.core.nlp.parsing.Chart;
import aima.core.nlp.parsing.Grammar;
import aima.core.nlp.parsing.GrammarCNF;
import aima.core.nlp.parsing.ProbGrammar;
import aima.core.nlp.parsing.grammars.ProbCNFGrammar;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * @author Donato Meoli
 */
public class GrammarCNFTest {

	@Test
	public void testProbabilisticGrammar() {
		ProbGrammar cnf = GrammarCNF.toCNF(GrammarExamples.E_Prob());
		for (Map.Entry<String, List<Pair<List<String>, Double>>> e : cnf.getRules().entrySet()) {
			double total = 0;
			for (Pair<List<String>, Double> r : e.getValue()) {
				Assert.assertEquals(2, r.getFirst().size());
				Assert.assertFalse(r.getFirst().contains("S"));
				total += r.getSecond();
			}
			// the probabilities of the rules and words of each symbol still sum to 1
			for (Pair<String, Double> w : cnf.getLexicon().getOrDefault(e.getKey(), Collections.emptyList()))
				total += w.getSecond();
			Assert.assertEquals(1, total, 1e-9);
		}
		// NP -> Pronoun [0.2], Pronoun -> you [0.4]: NP -> you [0.08]
		double you = 0;
		for (Pair<String, Double> w : cnf.getLexicon().get("NP"))
			if (w.getFirst().equals("you"))
				you = w.getSecond();
		Assert.assertEquals(0.08, you, 1e-12);
		// a sentence keeps its probability: S -> NP VP [0.6], NP -> you, VP -> is [0.3 * 0.5]
		ProbCNFGrammar g = cnf.toProbCNFGrammar();
		float[][][] p = new CYK().parse(Arrays.asList("you", "is"), g);
		Assert.assertEquals(0.6 * 0.08 * 0.15, p[g.vars.indexOf("S")][0][1], 1e-6);
	}

	@Test
	public void testWordInsideARule() {
		// a word inside a longer right-hand side gets a symbol of its own
		Grammar g = GrammarCNF.toCNF(new Grammar("G", Grammar.rules("S", "NP likes NP"), Grammar.lexicon("NP", "John | Mary")));
		Assert.assertEquals(Collections.singletonList("likes"), g.getLexicon().get("W_likes"));
		Assert.assertEquals(Collections.singletonList(Arrays.asList("NP", "W_likes_NP")), g.getRules().get("S"));
		Assert.assertEquals(Collections.singletonList(Arrays.asList("W_likes", "NP")), g.getRules().get("W_likes_NP"));
		Assert.assertFalse(new Chart(g).parses("John likes Mary").isEmpty());
		Assert.assertTrue(new Chart(g).parses("John Mary").isEmpty());
	}

	@Test(expected = IllegalArgumentException.class)
	public void testCycleOfUnitRules() {
		GrammarCNF.toCNF(new ProbGrammar("loop", ProbGrammar.probRules("S", "A [1]", "A", "B [0.5] | x [0.5]", "B", "A [1]"),
				ProbGrammar.probLexicon("A", "x [1]")));
	}
}

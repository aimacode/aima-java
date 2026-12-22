package aima.test.core.unit.nlp.parse;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import aima.core.nlp.data.grammars.GrammarExamples;
import aima.core.nlp.data.grammars.ProbCNFGrammarExamples;
import aima.core.nlp.parsing.CYK;
import aima.core.nlp.parsing.grammars.ProbCNFGrammar;

/**
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 */
public class CYKParseTest {

	CYK parser;
	ArrayList<String> words1; ArrayList<String> words2;
	ProbCNFGrammar trivGrammar = ProbCNFGrammarExamples.buildTrivialGrammar();
	// Get Example Grammar 2
	
	@Before
	public void setUp() {
		parser = new CYK();
		words1 = new ArrayList<String>( Arrays.asList("the","man","liked","a","woman"));
		
	} // end setUp()
	
	@Test
	public void testParseReturn() {
		float[][][] probTable = null;
	    probTable = parser.parse( words1, trivGrammar );
		assertNotNull( probTable );
	}
	
	@Test
	public void testParse() {
		float[][][] probTable;
		probTable = parser.parse(words1, trivGrammar);
		assertTrue( probTable[5][0][4] > 0); // probTable[5,0,4] = [S][Start=0][Length=5] 
	}

	// edge cases

	@Test
	public void testSentenceTheGrammarCannotParse() {
		float[][][] table = parser.parse(new ArrayList<String>(Arrays.asList("the", "the")), trivGrammar);
		for (float[][] byStart : table)
			for (float p : byStart[0])
				assertTrue(p >= 0);
		// no category spans both words with a positive probability
		int s = trivGrammar.vars.indexOf("S");
		assertEquals(0.0f, table[s][0][1], 0.0f);
	}
	@Test
	public void testNoWords() {
		// no words, no spans: every category has an empty table
		float[][][] table = parser.parse(new ArrayList<String>(), trivGrammar);
		assertEquals(trivGrammar.vars.size(), table.length);
		for (float[][] byStart : table)
			assertEquals(0, byStart.length);
	}

	@Test
	public void testASingleWord() {
		// a word of two categories gets the probability of each lexical rule,
		// and no other category spans it
		float[][][] table = parser.parse(new ArrayList<String>(Arrays.asList("saw")), trivGrammar);
		assertEquals(0.2f, table[trivGrammar.vars.indexOf("NOUN")][0][0], 1e-6f);
		assertEquals(0.3f, table[trivGrammar.vars.indexOf("VERB")][0][0], 1e-6f);
		assertEquals(0.0f, table[trivGrammar.vars.indexOf("S")][0][0], 0.0f);
		assertEquals(0.0f, table[trivGrammar.vars.indexOf("ARTICLE")][0][0], 0.0f);
	}

	@Test
	public void testAnUnknownWord() {
		// no lexical rule derives "dog": its column is all 0, and so is every
		// span that contains it, while the rest of the sentence is parsed
		List<String> words = new ArrayList<String>(Arrays.asList("the", "dog", "liked", "a", "woman"));
		float[][][] table = parser.parse(words, trivGrammar);
		for (float[][] category : table)
			assertEquals(0.0f, category[1][0], 0.0f);
		assertEquals(0.0f, table[trivGrammar.vars.indexOf("S")][0][4], 0.0f);
		assertTrue(table[trivGrammar.vars.indexOf("VP")][2][2] > 0);
	}

	@Test
	public void testInsideProbability() {
		// a sentence with one parse tree: the inside probability is that of
		// the CYK parse
		List<String> words = Arrays.asList("the", "robot", "is", "good");
		ProbCNFGrammar chomsky = GrammarExamples.E_Prob_Chomsky().toProbCNFGrammar();
		double inside = parser.insideProbability(words, GrammarExamples.E_Prob_Chomsky());
		assertEquals(parser.parse(words, chomsky)[chomsky.vars.indexOf("S")][0][3], inside, 1e-7);
		assertEquals(1 * (0.6 * 0.5 * 0.4) * (0.5 * 0.5 * 0.5), inside, 1e-12);
		// a grammar that is not in CNF is converted first: "he is" has the
		// only parse S -> NP VP, NP -> Pronoun, VP -> Verb
		assertEquals(0.6 * (0.2 * 0.3) * (0.3 * 0.5),
				parser.insideProbability(Arrays.asList("he", "is"), GrammarExamples.E_Prob()), 1e-12);
		// the PP attaches to the VP or to the NP: the probability is the sum
		// of the two trees
		double he = 0.2 * 0.3, is = 0.3 * 0.5, theRobot = 0.15 * 0.5 * 0.4;
		double pp = 1 * 0.3 * (0.15 * 0.5 * 0.2);
		double vpAttachment = 0.15 * (0.2 * is * theRobot) * pp;
		double npAttachment = 0.2 * is * (0.15 * theRobot * pp);
		assertEquals(0.6 * he * (vpAttachment + npAttachment), parser.insideProbability(
				Arrays.asList("he", "is", "the", "robot", "in", "the", "fence"), GrammarExamples.E_Prob()), 1e-15);
		// a sentence the grammar does not generate
		assertEquals(0, parser.insideProbability(Arrays.asList("is", "he"), GrammarExamples.E_Prob()), 0);
	}
}

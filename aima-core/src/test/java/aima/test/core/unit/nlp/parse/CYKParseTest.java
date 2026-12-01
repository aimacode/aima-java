package aima.test.core.unit.nlp.parse;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;

import org.junit.Before;
import org.junit.Test;

import aima.core.nlp.data.grammars.ProbCNFGrammarExamples;
import aima.core.nlp.parsing.CYK;
import aima.core.nlp.parsing.grammars.ProbCNFGrammar;

/**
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
}

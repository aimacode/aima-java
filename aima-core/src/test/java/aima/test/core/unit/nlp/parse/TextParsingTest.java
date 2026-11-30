package aima.test.core.unit.nlp.parse;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import aima.core.nlp.data.grammars.GrammarExamples;
import aima.core.nlp.parsing.TextParsing;

/**
 * Tests of parsing as search, {@link TextParsing}, from aima-python.
 *
 * @author Donato Meoli
 */
public class TextParsingTest {

	@Test
	public void testTextParsing() {
		// as in aima-python, E0 has the adjective "smelly"
		TextParsing parsing = new TextParsing(GrammarExamples.E0());
		List<String> words = Arrays.asList("the", "wumpus", "is", "smelly");
		assertTrue(parsing.astarSearchParsing(words));
		assertTrue(parsing.beamSearchParsing(words));
		words = Arrays.asList("the", "is", "wupus", "smelly");
		assertFalse(parsing.astarSearchParsing(words));
		assertFalse(parsing.beamSearchParsing(words));
	}

	@Test
	public void testActions() {
		TextParsing parsing = new TextParsing(GrammarExamples.E_());
		// the words first become categories
		assertTrue(parsing.actions(Arrays.asList("the", "man")).contains(Arrays.asList("Art", "man")));
		// then the categories are combined
		assertTrue(parsing.actions(Arrays.asList("Art", "N")).contains(Arrays.asList("NP")));
	}
}

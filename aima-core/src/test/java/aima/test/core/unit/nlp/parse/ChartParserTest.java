package aima.test.core.unit.nlp.parse;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import aima.core.nlp.data.grammars.GrammarExamples;
import aima.core.nlp.parsing.Chart;
import aima.core.nlp.parsing.Subspans;
import aima.core.util.datastructure.Pair;

/**
 * Tests of the chart parser {@link Chart} and of {@link Subspans}, from
 * aima-python.
 *
 * @author Donato Meoli
 */
public class ChartParserTest {

	@Test
	public void testChartParsing() {
		Chart chart = new Chart(GrammarExamples.E0());
		List<Chart.Edge> parses = chart.parses("the stench is in 2 2");
		assertEquals(1, parses.size());
		Chart.Edge parse = parses.get(0);
		assertEquals(0, parse.getStart());
		assertEquals(6, parse.getEnd());
		assertEquals("S", parse.getLhs());
		assertTrue(parse.isComplete());
		// S -> NP VP, with NP -> Article Noun over "the stench"
		Chart.Edge np = (Chart.Edge) parse.getFound().get(0);
		assertEquals("NP", np.getLhs());
		assertEquals(Arrays.asList(new Pair<>("Article", "the"), new Pair<>("Noun", "stench")), np.getFound());

		assertTrue(chart.parses("the stench is is in").isEmpty());
		assertEquals(1, new Chart(GrammarExamples.E_()).parses("the man saw a woman").size());
		assertEquals(1, new Chart(GrammarExamples.E_NP_()).parses("happy hairy man", "NP").size());
	}

	@Test
	public void testSubspan() {
		List<int[]> spans = Subspans.subspan(3);
		assertEquals(4, spans.size());
		assertEquals(Arrays.asList(1, 1, 2), Arrays.asList(spans.get(0)[0], spans.get(0)[1], spans.get(0)[2]));
		assertEquals(Arrays.asList(2, 2, 3), Arrays.asList(spans.get(1)[0], spans.get(1)[1], spans.get(1)[2]));
		assertEquals(Arrays.asList(1, 1, 3), Arrays.asList(spans.get(2)[0], spans.get(2)[1], spans.get(2)[2]));
		assertEquals(Arrays.asList(1, 2, 3), Arrays.asList(spans.get(3)[0], spans.get(3)[1], spans.get(3)[2]));
	}

	// edge cases

	@Test
	public void testOneWordAndNoWords() {
		Chart chart = new Chart(GrammarExamples.E0());
		// a single noun is a noun phrase, not a sentence
		assertTrue(chart.parses("stench").isEmpty());
		assertEquals(1, chart.parses("stench", "NP").size());
		assertTrue(chart.parses("").isEmpty());
	}

	@Test
	public void testUnknownWord() {
		assertTrue(new Chart(GrammarExamples.E0()).parses("the xyzzy is in 2 2").isEmpty());
	}
}

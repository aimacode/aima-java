package aima.test.core.unit.nlp.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

import aima.core.nlp.text.PermutationDecoder;
import aima.core.nlp.text.ShiftDecoder;
import aima.core.nlp.text.TextUtils;

/**
 * Tests of {@link ShiftDecoder} and {@link PermutationDecoder}, from
 * aima-python (with the first part of flatland.txt embedded).
 *
 * @author Donato Meoli
 */
public class CiphersTest {
	// the first characters of flatland.txt of aima-data
	private static final String FLATLAND = "Flatland by Edwin A. Abbott\n1884\n\n\n\nTo\n"
			+ "The Inhabitance of SPACE IN GENERAL\nAnd H.C. IN PARTICULAR\nThis Work is Dedicated\n"
			+ "By a Humble Native of Flatland\nIn the Hope that\nEven as he was Initiated into the Mysteries\n"
			+ "Of THREE DIMENSIONS\nHaving been previously conversant\nWith ONLY TWO\n"
			+ "So the Citizens of that Celestial Region\nMay aspire yet higher and higher\n"
			+ "To the Secrets of FOUR FIVE or EVEN SIX Dimensions\nThereby contributing\n"
			+ "To the Enlargment of THE IMAGINATION\nAnd the possible Development\n"
			+ "Of that most and excellent Gift of MODESTY\nAmong the Superior Races\nOf SOLID HUMANITY\n\n***\n\n\n\n"
			+ "FLATLAND\n\n\n\nPART 1\n\nTHIS WORLD\n\n\n\nSECTION 1  Of the Nature of Flatland\n\n\n"
			+ "I call our world Flatland, not because we call it so,\n"
			+ "but to make its nature clearer to you, my happy readers,\nwho are privileged to live in";

	@Test
	public void testShiftEncoding() {
		assertEquals("bcd a", ShiftDecoder.shiftEncode("abc z", 1));
		assertEquals("Kyzj zj r jvtivk dvjjrxv.", ShiftDecoder.shiftEncode("This is a secret message.", 17));
		assertEquals("Uryyb, jbeyq!", ShiftDecoder.rot13("Hello, world!"));
		assertEquals("Hello, world!", ShiftDecoder.rot13(ShiftDecoder.rot13("Hello, world!")));
	}

	@Test
	public void testShiftDecoding() {
		ShiftDecoder ring = new ShiftDecoder(FLATLAND);
		assertEquals("This is a secret message.", ring.decode("Kyzj zj r jvtivk dvjjrxv."));
		assertEquals("Hello, world!", ring.decode(ShiftDecoder.rot13("Hello, world!")));
	}

	@Test
	public void testPermutationDecoder() {
		PermutationDecoder pd = new PermutationDecoder(TextUtils.canonicalize(FLATLAND));
		String decoded = pd.decode("aba");
		// a permutation maps the two a's to the same letter, and b to another
		assertEquals(3, decoded.length());
		assertEquals(decoded.charAt(0), decoded.charAt(2));
		assertTrue(decoded.charAt(0) != decoded.charAt(1));
		// one of the decodings aima-python accepts for flatland.txt
		assertTrue(Arrays.asList("ded", "did", "ece", "ele", "eme", "ere", "eve", "eye", "iti", "mom", "ses",
				"tat", "tit").contains(decoded));
		assertEquals("ere", decoded);
	}

	@Test
	public void testPermutationDecoderScoreOfLongText() {
		String text = TextUtils.canonicalize(FLATLAND);
		PermutationDecoder pd = new PermutationDecoder(text);
		// the likelihood of a long text underflows, its logarithm does not:
		// the text scores better (lower) than the text with e and t swapped
		String swapped = TextUtils.translate(text, c -> String.valueOf(c == 'e' ? 't' : c == 't' ? 'e' : c));
		double identity = pd.score(text);
		assertTrue(identity != 0 && !Double.isInfinite(identity));
		assertTrue(identity < pd.score(swapped));
	}

	// edge cases

	@Test
	public void testShiftByZeroAndByTheAlphabet() {
		assertEquals("hello", ShiftDecoder.shiftEncode("hello", 0));
		assertEquals("hello", ShiftDecoder.shiftEncode("hello", 26));
		assertEquals("hello", ShiftDecoder.rot13(ShiftDecoder.rot13("hello")));
		assertEquals("", ShiftDecoder.shiftEncode("", 3));
	}
	@Test
	public void testPermutationDecoderOnNoLettersOrOne() {
		PermutationDecoder pd = new PermutationDecoder(TextUtils.canonicalize(FLATLAND));
		// no letters to map: the empty code is already a solution
		assertEquals("", pd.decode(""));
		assertEquals("", pd.decode("!?"));
		// a single letter is decoded as the most likely one-letter text, the
		// article a
		assertEquals("a", pd.decode("q"));
	}
}

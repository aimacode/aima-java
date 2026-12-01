package aima.test.core.unit.nlp.rank;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;

import aima.core.nlp.ranking.ConvergentHITS;
import aima.core.nlp.ranking.HrefLinkFinder;
import aima.core.nlp.ranking.Page;

/**
 * Tests of {@link ConvergentHITS} and {@link HrefLinkFinder}, from
 * aima-python.
 *
 * @author Donato Meoli
 */
public class ConvergentHITSTest {
	private static final String TEST_HTML = "Keyword String 1: A man is a male human.\n"
			+ "Keyword String 2: Like most other male mammals, a man inherits an\n"
			+ "X from his mom and a Y from his dad.\nLinks:\nhref=\"https://google.com.au\"\n"
			+ "< href=\"/wiki/TestThing\" > href=\"/wiki/TestBoy\"\n"
			+ "href=\"/wiki/TestLiving\" href=\"/wiki/TestMan\" >";
	private static final String TEST_HTML2 = "a mom and a dad";

	private Map<String, Page> pages;
	private ConvergentHITS hits;

	private Page page(String location, List<String> inlinks, List<String> outlinks, double hub, double authority,
			String content) {
		Page p = new Page(location);
		p.getInlinks().addAll(inlinks);
		p.getOutlinks().addAll(outlinks);
		p.hub = hub;
		p.authority = authority;
		p.setContent(content);
		pages.put(location, p);
		return p;
	}

	@Before
	public void setUp() {
		pages = new LinkedHashMap<>();
		page("A", Arrays.asList("B", "C", "E"), Arrays.asList("D"), 1, 6, TEST_HTML);
		page("B", Arrays.asList("E"), Arrays.asList("A", "C", "D"), 2, 5, TEST_HTML2);
		page("C", Arrays.asList("B", "E"), Arrays.asList("A", "D"), 3, 4, TEST_HTML);
		page("D", Arrays.asList("A", "B", "C", "E"), Arrays.<String>asList(), 4, 3, TEST_HTML2);
		page("E", Arrays.<String>asList(), Arrays.asList("A", "B", "C", "D", "F"), 5, 2, TEST_HTML);
		page("F", Arrays.asList("E"), Arrays.<String>asList(), 6, 1, TEST_HTML2);
		hits = new ConvergentHITS(pages);
	}

	private static List<String> locations(List<Page> ps) {
		List<String> result = new ArrayList<>();
		for (Page p : ps) {
			result.add(p.getLocation());
		}
		result.sort(null);
		return result;
	}

	@Test
	public void testDetermineInlinks() {
		HrefLinkFinder finder = new HrefLinkFinder();
		assertEquals(Arrays.asList("B", "C", "E"), finder.getInlinks(pages.get("A"), pages));
		assertTrue(finder.getInlinks(pages.get("E"), pages).isEmpty());
		assertEquals(Arrays.asList("E"), finder.getInlinks(pages.get("F"), pages));
	}

	@Test
	public void testFindOutlinksWiki() {
		List<String> outlinks = new HrefLinkFinder(HrefLinkFinder::onlyWikipediaUrls).getOutlinks(pages.get("A"));
		assertTrue(outlinks.contains("https://en.wikipedia.org/wiki/TestThing"));
		assertTrue(outlinks.contains("https://en.wikipedia.org/wiki/TestMan"));
		assertFalse(outlinks.contains("https://google.com.au"));
		assertTrue(new HrefLinkFinder().getOutlinks(pages.get("A")).contains("https://google.com.au"));
	}

	@Test
	public void testExpandPages() {
		assertEquals(Arrays.asList("E", "F"), locations(hits.expandPages(Arrays.asList(pages.get("F")))));
		assertEquals(Arrays.asList("A", "B", "C", "D", "E", "F"),
				locations(hits.expandPages(Arrays.asList(pages.get("A"), pages.get("E")))));
	}

	@Test
	public void testRelevantPages() {
		assertEquals(Arrays.asList("A", "C", "E"), locations(hits.relevantPages("his dad")));
		assertEquals(6, hits.relevantPages("mom and dad").size());
		assertTrue(hits.relevantPages("philosophy").isEmpty());
		assertEquals(3, hits.relevantPages("HIS Dad").size());
	}

	@Test
	public void testNormalize() {
		List<Page> ps = new ArrayList<>(pages.values());
		hits.normalize(ps);
		for (int i = 0; i < 6; i++) {
			assertEquals((i + 1) / Math.sqrt(91), ps.get(i).hub, 1e-12);
			assertEquals((6 - i) / Math.sqrt(91), ps.get(i).authority, 1e-12);
		}
	}

	@Test
	public void testDetectConvergence() {
		ConvergentHITS.ConvergenceDetector convergence = new ConvergentHITS.ConvergenceDetector(pages);
		// the first call initializes the history
		assertFalse(convergence.detect());
		assertTrue(convergence.detect());
		for (Page p : pages.values()) {
			p.hub += 0.0003;
			p.authority += 0.0004;
		}
		assertTrue(convergence.detect());
		for (Page p : pages.values()) {
			p.hub += 3000000;
			p.authority += 3000000;
		}
		assertFalse(convergence.detect());
	}

	@Test
	public void testGetLinks() {
		assertEquals(pages.get("A").getInlinks(), hits.getInLinks(pages.get("A")));
		assertEquals(pages.get("A").getOutlinks(), hits.getOutLinks(pages.get("A")));
		// E has no inlinks: they are looked for, and none is found
		assertTrue(hits.getInLinks(pages.get("E")).isEmpty());
	}

	@Test
	public void testHITS() {
		List<Page> result = hits.hits("inherit");
		assertEquals(6, result.size());
		Page bestAuthority = result.get(0);
		Page bestHub = result.get(0);
		for (Page p : result) {
			if (p.authority > bestAuthority.authority) {
				bestAuthority = p;
			}
			if (p.hub > bestHub.hub) {
				bestHub = p;
			}
		}
		assertEquals("D", bestAuthority.getLocation());
		assertEquals("E", bestHub.getLocation());
		// the scores are normalized
		double hubs = 0;
		double authorities = 0;
		for (Page p : result) {
			hubs += p.hub * p.hub;
			authorities += p.authority * p.authority;
		}
		assertEquals(1, hubs, 1e-9);
		assertEquals(1, authorities, 1e-9);
	}

	// edge cases

	@Test(timeout = 10000)
	public void testHITSWithoutRelevantPagesReturnsNoPages() {
		// the loop over the empty set of pages converges at once
		assertTrue(hits.hits("philosophy").isEmpty());
	}

	@Test
	public void testHITSOnASinglePageWithoutLinks() {
		// a lone page has no inlinks and no outlinks, so both its scores drop
		// to 0, and NORMALIZE leaves the zeros as they are
		page("Z", Arrays.<String>asList(), Arrays.<String>asList(), 0, 0, "zebra");
		List<Page> result = hits.hits("zebra");
		assertEquals(Arrays.asList("Z"), locations(result));
		assertEquals(0, result.get(0).authority, 1e-12);
		assertEquals(0, result.get(0).hub, 1e-12);
	}

	@Test
	public void testHITSConvergesOnTheQueryPages() {
		List<Page> result = hits.hits("inherit");
		double[] expected = new double[2 * result.size()];
		for (int i = 0; i < result.size(); i++) {
			expected[2 * i] = result.get(i).authority;
			expected[2 * i + 1] = result.get(i).hub;
		}
		// many other indexed pages, whose scores never change, must not stop
		// the iterations early
		for (int i = 0; i < 1000; i++) {
			page("X" + i, Arrays.<String>asList(), Arrays.<String>asList(), 0, 0, "");
		}
		result = hits.hits("inherit");
		assertEquals(expected.length / 2, result.size());
		for (int i = 0; i < result.size(); i++) {
			assertEquals(expected[2 * i], result.get(i).authority, 1e-12);
			assertEquals(expected[2 * i + 1], result.get(i).hub, 1e-12);
		}
	}
}

package aima.test.core.unit.nlp.rank;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Before;
import org.junit.Test;
import org.junit.Ignore;

import aima.core.nlp.ranking.HITS;
import aima.core.nlp.ranking.Page;
import aima.core.nlp.ranking.PagesDataset;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 */
public class HITSTest {
	
	HITS hits;
	
	@Before
	public void setUp() {
		Map<String,Page> pageTable = PagesDataset.loadTestPages();
		hits = new HITS(pageTable);
	}

	@Test
	public void testMatches() {
		String query = "purple horse";
		String queryTwo = "puurple horse";
		String queryThree = "green";
		String text  = "This text contains the words 'purple horse' and the word 'green'";
		assertTrue( hits.matches(query, text) );
		assertFalse( hits.matches(queryTwo, text) );
		assertTrue( hits.matches(queryThree, text) );
	}
	
	@Test
	public void testNormalize() {
		ArrayList<Page> pages = new ArrayList<Page>();
		Page p1 = new Page(""); Page p2 = new Page("");
		Page p3 = new Page(""); Page p4 = new Page("");
		p1.hub = 3; p1.authority = 2;
		p2.hub = 2; p2.authority = 3;
		p3.hub = 1; p1.authority = 4;
		p4.hub = 0; p4.authority = 10;
		pages.add(p1); pages.add(p2); pages.add(p3); pages.add(p4);
		// hub total will be 9 + 4 + 1 + 0 = 14
		// authority total will 4 + 9 + 16 + 100 = 129
		double p1HubNorm = 0.214285; double p2HubNorm = 0.142857;
		hits.normalize(pages);
		assertEquals( "Out of tolerance", p1HubNorm, pages.get(0).hub, 0.02); 
		assertEquals( "Out of tolerance", pages.get(1).hub, p2HubNorm, 0.02 );
	}
	
	@Ignore("TODO")
	@Test
	public void testSumInlinkHubScore() {
		
	}
	
	@Ignore("TODO")
	@Test
	public void testSumOutlinkAuthorityScore() {
		
	}
	
	@Test
	public void testConvergence() throws Exception {
		// the hub values are compared too: when only the hubs change a lot,
		// the scores have not converged
		java.lang.reflect.Method convergence = HITS.class.getDeclaredMethod("convergence", List.class);
		convergence.setAccessible(true);
		List<Page> pages = new ArrayList<>();
		Page p1 = new Page("1");
		Page p2 = new Page("2");
		p1.hub = 1; p1.authority = 1;
		p2.hub = 1; p2.authority = 1;
		pages.add(p1); pages.add(p2);
		assertFalse((Boolean) convergence.invoke(hits, pages));
		p1.hub = 10; p2.hub = 20;
		assertFalse((Boolean) convergence.invoke(hits, pages));
	}
	
	@Test
	public void testHITSOfSuccessiveQueries() {
		Map<String, Page> pageTable = new LinkedHashMap<>();
		Page a = new Page("A");
		a.setContent("alpha");
		Page b = new Page("B");
		b.setContent("beta");
		b.getOutlinks().add("C");
		Page c = new Page("C");
		c.setContent("beta");
		c.getInlinks().add("B");
		pageTable.put("A", a);
		pageTable.put("B", b);
		pageTable.put("C", c);
		HITS h = new HITS(pageTable);
		assertEquals(1, h.hits("alpha").size());
		// the convergence of the first query does not leak into the second
		List<Page> result = h.hits("beta");
		assertEquals(2, result.size());
		assertEquals(b, h.getMaxHub(result));
		assertEquals(c, h.getMaxAuthority(result));
	}

	@Test(timeout = 10000)
	public void testHITSWithoutRelevantPagesReturnsNoPages() {
		// the loop over the empty set of pages converges at once
		Map<String, Page> pageTable = new LinkedHashMap<String, Page>();
		Page a = new Page("A");
		a.setContent("alpha");
		pageTable.put("A", a);
		assertTrue(new HITS(pageTable).hits("omega").isEmpty());
		assertEquals(0, hits.getAveDelta(new double[0], new double[0]), 0);
	}

	@Test
	public void testGetAveDelta() {
		double[] one = {0,1,2,3,4,5}; 
		double[] two = {0.5,1.5,2.5,3.5,4.5,5.5};
		
		double aveDelta = hits.getAveDelta(one, two);
		assertEquals( aveDelta, 0.5, 0 );
	}
	@Test(timeout = 10000)
	public void testHITSOfASinglePageWithoutLinks() {
		// no page links to it and it links to no page: after the first
		// iteration its authority and its hub are 0
		Map<String, Page> pageTable = new LinkedHashMap<String, Page>();
		Page a = new Page("A");
		a.setContent("alpha");
		pageTable.put("A", a);
		List<Page> result = new HITS(pageTable).hits("alpha");
		assertEquals(Collections.singletonList(a), result);
		assertEquals(0, a.authority, 0);
		assertEquals(0, a.hub, 0);
		assertEquals(a, hits.getMaxHub(result));
		assertEquals(a, hits.getMaxAuthority(result));
	}
}

package aima.core.nlp.ranking;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 22.1, page
 * 872.<br>
 * <br>
 * HITS as in aima-python, over the same page table as {@link HITS}, of which
 * it changes four points: (i) the relevant pages are those whose content
 * contains every word of the query, ignoring case; (ii) the new authority and
 * hub scores of an iteration are computed from the scores of the previous
 * one; (iii) NORMALIZE divides the scores by the square root of the sum of
 * their squares, so that the vectors of the scores have norm 1 and the
 * iteration converges; (iv) convergence is reached when the average change of
 * both the hub and the authority scores of the pages of the query falls below
 * 0.01 ({@link ConvergenceDetector}). The links a page does not have yet are
 * found by a {@link LinkFinder}, by default the {@link HrefLinkFinder}.
 *
 * @author Donato Meoli
 */
public class ConvergentHITS extends HITS {
	private final LinkFinder linkFinder;

	/**
	 * @param pTable
	 *            the pages by location, in the order of the index (e.g., a
	 *            LinkedHashMap).
	 */
	public ConvergentHITS(Map<String, Page> pTable) {
		this(pTable, new HrefLinkFinder());
	}

	public ConvergentHITS(Map<String, Page> pTable, LinkFinder linkFinder) {
		super(pTable);
		this.linkFinder = linkFinder;
	}

	@Override
	public List<Page> hits(String query) {
		List<Page> pages = expandPages(relevantPages(query));
		for (Page p : pages) {
			p.authority = 1;
			p.hub = 1;
		}
		ConvergenceDetector convergence = new ConvergenceDetector(pages);
		while (!convergence.detect()) {
			Map<String, Double> authority = new HashMap<>();
			Map<String, Double> hub = new HashMap<>();
			for (Page p : pages) {
				authority.put(p.getLocation(), p.authority);
				hub.put(p.getLocation(), p.hub);
			}
			for (Page p : pages) {
				// p.AUTHORITY <- &Sigma;<sub>i</sub> INLINK<sub>i</sub>(p).HUB
				double a = 0;
				for (String x : getInLinks(p)) {
					a += hub.getOrDefault(x, 0.0);
				}
				// p.HUB <- &Sigma;<sub>i</sub> OUTLINK<sub>i</sub>(p).AUTHORITY
				double h = 0;
				for (String x : getOutLinks(p)) {
					h += authority.getOrDefault(x, 0.0);
				}
				p.authority = a;
				p.hub = h;
			}
			normalize(pages);
		}
		return pages;
	}

	/**
	 * @return the pages whose content contains all the words of the query,
	 *         ignoring case, in the order of the table.
	 */
	@Override
	public List<Page> relevantPages(String query) {
		List<Page> relevant = new ArrayList<>();
		for (Page p : pTable.values()) {
			if (matches(query, p.getContent())) {
				relevant.add(p);
			}
		}
		return relevant;
	}

	/**
	 * @return true if the text contains every word of the query, ignoring
	 *         case.
	 */
	@Override
	public boolean matches(String query, String text) {
		if (text == null) {
			return false;
		}
		String lower = text.toLowerCase();
		for (String word : query.trim().split("\\s+")) {
			if (!lower.contains(word.toLowerCase())) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Divides the hub and the authority scores by the square root of the sum
	 * of their squares (a zero vector is left as it is).
	 */
	@Override
	public List<Page> normalize(List<Page> pages) {
		double hubs = 0;
		double authorities = 0;
		for (Page p : pages) {
			hubs += p.hub * p.hub;
			authorities += p.authority * p.authority;
		}
		hubs = Math.sqrt(hubs);
		authorities = Math.sqrt(authorities);
		for (Page p : pages) {
			if (hubs > 0) {
				p.hub /= hubs;
			}
			if (authorities > 0) {
				p.authority /= authorities;
			}
		}
		return pages;
	}

	/**
	 * @return the locations of the pages of the table that link to the page,
	 *         in the order of the table; the inlinks of the page are found by
	 *         the link finder if it has none.
	 */
	public List<String> getInLinks(Page page) {
		if (page.getInlinks().isEmpty()) {
			page.getInlinks().addAll(linkFinder.getInlinks(page, pTable));
		}
		List<String> links = new ArrayList<>();
		for (String addr : pTable.keySet()) {
			if (page.getInlinks().contains(addr)) {
				links.add(addr);
			}
		}
		return links;
	}

	/**
	 * @return the locations of the pages of the table the page links to, in
	 *         the order of the table; the outlinks of the page are found by
	 *         the link finder if it has none.
	 */
	public List<String> getOutLinks(Page page) {
		if (page.getOutlinks().isEmpty()) {
			page.getOutlinks().addAll(linkFinder.getOutlinks(page));
		}
		List<String> links = new ArrayList<>();
		for (String addr : pTable.keySet()) {
			if (page.getOutlinks().contains(addr)) {
				links.add(addr);
			}
		}
		return links;
	}

	/**
	 * Detects when the hub and authority scores of some pages (those of a
	 * table, or those of a query) no longer change: the average change of
	 * both, since the last call that did not detect convergence, is below
	 * 0.01.
	 */
	public static class ConvergenceDetector {
		private final Collection<Page> pages;
		private double[] hubHistory;
		private double[] authHistory;

		public ConvergenceDetector(Map<String, Page> pTable) {
			this(pTable.values());
		}

		public ConvergenceDetector(Collection<Page> pages) {
			this.pages = pages;
		}

		public boolean detect() {
			double[] hubs = new double[pages.size()];
			double[] auths = new double[pages.size()];
			int i = 0;
			for (Page p : pages) {
				hubs[i] = p.hub;
				auths[i] = p.authority;
				i++;
			}
			if (hubHistory != null && averageDelta(hubs, hubHistory) < 0.01
					&& averageDelta(auths, authHistory) < 0.01) {
				return true;
			}
			hubHistory = hubs;
			authHistory = auths;
			return false;
		}

		private static double averageDelta(double[] curr, double[] prev) {
			// no pages, no change (rather than 0 / 0, which never converges)
			if (curr.length == 0) {
				return 0;
			}
			double sum = 0;
			for (int j = 0; j < curr.length; j++) {
				sum += Math.abs(curr[j] - prev[j]);
			}
			return sum / curr.length;
		}
	}
}

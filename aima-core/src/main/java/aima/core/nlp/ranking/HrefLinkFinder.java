package aima.core.nlp.ranking;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Section 22.3.<br>
 * <br>
 * The link finder of aima-python: the outlinks of a page are the targets of
 * the href attributes of its content, quoted or not, optionally transformed
 * by a handler (e.g., {@link #onlyWikipediaUrls(List)}); the inlinks of a page
 * are the other pages of the table whose outlinks contain its location, as
 * written.
 *
 * @author Donato Meoli
 */
public class HrefLinkFinder implements LinkFinder {
	private static final Pattern HREF = Pattern.compile("href=['\"]?([^'\" >]+)");

	private final UnaryOperator<List<String>> handleUrls;

	public HrefLinkFinder() {
		this(urls -> urls);
	}

	/**
	 * @param handleUrls
	 *            the transformation of the links found in the content.
	 */
	public HrefLinkFinder(UnaryOperator<List<String>> handleUrls) {
		this.handleUrls = handleUrls;
	}

	@Override
	public List<String> getOutlinks(Page page) {
		List<String> urls = new ArrayList<>();
		if (page.getContent() != null) {
			Matcher m = HREF.matcher(page.getContent());
			while (m.find()) {
				urls.add(m.group(1));
			}
		}
		return handleUrls.apply(urls);
	}

	@Override
	public List<String> getInlinks(Page page, Map<String, Page> pageTable) {
		List<String> inlinks = new ArrayList<>();
		for (Map.Entry<String, Page> e : pageTable.entrySet()) {
			Page p = e.getValue();
			if (!p.getLocation().equals(page.getLocation()) && p.getOutlinks().contains(page.getLocation())) {
				inlinks.add(e.getKey());
			}
		}
		return inlinks;
	}

	/**
	 * @return the relative links of Wikipedia (/wiki/...), as full addresses.
	 */
	public static List<String> onlyWikipediaUrls(List<String> urls) {
		List<String> wikiUrls = new ArrayList<>();
		for (String url : urls) {
			if (url.startsWith("/wiki/")) {
				wikiUrls.add("https://en.wikipedia.org" + url);
			}
		}
		return wikiUrls;
	}
}

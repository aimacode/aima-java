package aima.core.nlp.text;

import java.util.Objects;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 23.6
 * (3rd Edition: Section 22.3).<br>
 * <br>
 * The metadata of a document indexed by an {@link IRSystem}: its title, its
 * url and its number of words.
 *
 * @author Donato Meoli
 */
public class Document {
	private final String title;
	private final String url;
	private final int nwords;

	public Document(String title, String url, int nwords) {
		this.title = title;
		this.url = url;
		this.nwords = nwords;
	}

	public String getTitle() {
		return title;
	}

	public String getUrl() {
		return url;
	}

	public int getNumberOfWords() {
		return nwords;
	}

	@Override
	public boolean equals(Object o) {
		if (!(o instanceof Document)) {
			return false;
		}
		Document other = (Document) o;
		return title.equals(other.title) && url.equals(other.url) && nwords == other.nwords;
	}

	@Override
	public int hashCode() {
		return Objects.hash(title, url, nwords);
	}

	@Override
	public String toString() {
		return "Document(" + title + ", " + url + ", " + nwords + ")";
	}
}

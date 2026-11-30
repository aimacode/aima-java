package aima.core.probability.programming;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figure 15.5.<br>
 * <br>
 *
 * <pre>
 * type Researcher, Paper, Citation
 * random String Name(Researcher)
 * random String Title(Paper)
 * random Paper PubCited(Citation)
 * random String Text(Citation)
 * random Boolean Professor(Researcher)
 * origin Researcher Author(Paper)
 *
 * #Researcher ~ OM(3, 1)
 * Name(r) ~ NamePrior()
 * Professor(r) ~ Boolean(0.2)
 * #Paper(Author = r) ~ if Professor(r) then OM(1.5, 0.5) else OM(1, 0.5)
 * Title(p) ~ PaperTitlePrior()
 * CitedPaper(c) ~ UniformChoice({Paper p})
 * Text(c) ~ HMMGrammar(Name(Author(CitedPaper(c))), Title(CitedPaper(c)))
 * </pre>
 *
 * Figure 15.5 An OUPM for citation information extraction. For simplicity the
 * model assumes one author per paper and omits details of the grammar and
 * error models.<br>
 * <br>
 * <b>Note:</b> generate() samples one possible world of the model. The text
 * of a citation stands in for the HMM grammar of the figure: the name of the
 * author and the title, with a typo now and then.
 *
 * @author Donato Meoli
 */
public class CitationWorld {

	private static final String LETTERS = "abcdefghijklmnopqrstuvwxyz";

	public static class Researcher {
		public final String name;
		public final boolean professor;

		public Researcher(String name, boolean professor) {
			this.name = name;
			this.professor = professor;
		}

		@Override
		public String toString() {
			return name + (professor ? " (professor)" : "");
		}
	}

	public static class Paper {
		public final Researcher author;
		public final String title;

		public Paper(Researcher author, String title) {
			this.author = author;
			this.title = title;
		}

		@Override
		public String toString() {
			return author.name + ". " + title + ".";
		}
	}

	public static class Citation {
		public final Paper citedPaper;
		public final String text;

		public Citation(Paper citedPaper, String text) {
			this.citedPaper = citedPaper;
			this.text = text;
		}

		@Override
		public String toString() {
			return text;
		}
	}

	public final List<Researcher> researchers = new ArrayList<>();
	public final List<Paper> papers = new ArrayList<>();
	public final List<Citation> citations = new ArrayList<>();

	/**
	 * Sample a world of the citation model: #Researcher ~ OM(3, 1)
	 * researchers, each a professor with probability 0.2 and with #Paper ~
	 * OM(1.5, 0.5) papers if a professor and OM(1, 0.5) otherwise, and
	 * nCitations citations that each pick a paper uniformly (none if there is
	 * no paper).
	 */
	public static CitationWorld generate(int nCitations, Random rng) {
		CitationWorld world = new CitationWorld();
		int nResearchers = Math.max(1, Distributions.om(3, 1, rng));
		for (int i = 0; i < nResearchers; i++) {
			world.researchers.add(new Researcher(randomName(rng), Distributions.bool(0.2, rng)));
		}
		for (Researcher r : world.researchers) {
			int nPapers = Math.max(0, r.professor ? Distributions.om(1.5, 0.5, rng) : Distributions.om(1, 0.5, rng));
			for (int j = 0; j < nPapers; j++) {
				world.papers.add(new Paper(r, randomTitle(rng)));
			}
		}
		if (!world.papers.isEmpty()) {
			for (int c = 0; c < nCitations; c++) {
				Paper p = Distributions.uniformChoice(world.papers, rng);
				world.citations.add(new Citation(p, noisyText(p.toString(), rng, 0.02)));
			}
		}
		return world;
	}

	/**
	 * NamePrior(): a capitalized surname of 4 to 9 letters.
	 */
	public static String randomName(Random rng) {
		return capitalize(randomWord(4 + rng.nextInt(6), rng));
	}

	/**
	 * PaperTitlePrior(): 2 to 6 words of 3 to 8 letters, the first
	 * capitalized.
	 */
	public static String randomTitle(Random rng) {
		int nWords = 2 + rng.nextInt(5);
		List<String> words = new ArrayList<>();
		for (int i = 0; i < nWords; i++) {
			words.add(randomWord(3 + rng.nextInt(6), rng));
		}
		return capitalize(String.join(" ", words));
	}

	/**
	 * @return the text with each letter replaced by a random one with
	 *         probability pTypo.
	 */
	public static String noisyText(String text, Random rng, double pTypo) {
		StringBuilder sb = new StringBuilder();
		for (char c : text.toCharArray()) {
			if (Character.isLetter(c) && rng.nextDouble() < pTypo) {
				sb.append(LETTERS.charAt(rng.nextInt(LETTERS.length())));
			} else {
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private static String randomWord(int length, Random rng) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < length; i++) {
			sb.append(LETTERS.charAt(rng.nextInt(LETTERS.length())));
		}
		return sb.toString();
	}

	private static String capitalize(String s) {
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}
}

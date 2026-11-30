package aima.core.nlp.data.grammars;

import static aima.core.nlp.parsing.Grammar.lexicon;
import static aima.core.nlp.parsing.Grammar.rules;
import static aima.core.nlp.parsing.ProbGrammar.probLexicon;
import static aima.core.nlp.parsing.ProbGrammar.probRules;

import aima.core.nlp.parsing.Grammar;
import aima.core.nlp.parsing.ProbGrammar;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Figures 23.2 and
 * 23.3 (3rd Edition: Figures 23.1 and 23.2).<br>
 * <br>
 * The example grammars of aima-python: E<sub>0</sub> of the wumpus world, two
 * trivial grammars for testing, a grammar in Chomsky normal form, and the
 * probabilistic E_Prob, E_Prob_Chomsky and E_Prob_Chomsky_.<br>
 * <br>
 * Note: as in aima-python, E<sub>0</sub> has the adjective "smelly", where
 * the lexicon of the 4th edition has "dead".
 *
 * @author Donato Meoli
 */
public class GrammarExamples {

	private GrammarExamples() {
	}

	public static Grammar E0() {
		return new Grammar("E0",
				rules("S", "NP VP | S Conjunction S",
						"NP", "Pronoun | Name | Noun | Article Noun | Digit Digit | NP PP | NP RelClause",
						"VP", "Verb | VP NP | VP Adjective | VP PP | VP Adverb",
						"PP", "Preposition NP",
						"RelClause", "That VP"),
				lexicon("Noun", "stench | breeze | glitter | nothing | wumpus | pit | pits | gold | east",
						"Verb", "is | see | smell | shoot | fell | stinks | go | grab | carry | kill | turn | feel",
						"Adjective", "right | left | east | south | back | smelly",
						"Adverb", "here | there | nearby | ahead | right | left | east | south | back",
						"Pronoun", "me | you | I | it",
						"Name", "John | Mary | Boston | Aristotle",
						"Article", "the | a | an",
						"Preposition", "to | in | on | near",
						"Conjunction", "and | or | but",
						"Digit", "0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9",
						"That", "that"));
	}

	/**
	 * @return a trivial grammar for testing.
	 */
	public static Grammar E_() {
		return new Grammar("E_",
				rules("S", "NP VP",
						"NP", "Art N | Pronoun",
						"VP", "V NP"),
				lexicon("Art", "the | a",
						"N", "man | woman | table | shoelace | saw",
						"Pronoun", "I | you | it",
						"V", "saw | liked | feel"));
	}

	/**
	 * @return another trivial grammar for testing, of noun phrases.
	 */
	public static Grammar E_NP_() {
		return new Grammar("E_NP_",
				rules("NP", "Adj NP | N"),
				lexicon("Adj", "happy | handsome | hairy",
						"N", "man"));
	}

	/**
	 * @return a grammar in Chomsky normal form.
	 */
	public static Grammar E_Chomsky() {
		return new Grammar("E_Chomsky",
				rules("S", "NP VP",
						"NP", "Article Noun | Adjective Noun",
						"VP", "Verb NP | Verb Adjective"),
				lexicon("Article", "the | a | an",
						"Noun", "robot | sheep | fence",
						"Adjective", "good | new | sad",
						"Verb", "is | say | are"));
	}

	public static ProbGrammar E_Prob() {
		return new ProbGrammar("E_Prob",
				probRules("S", "NP VP [0.6] | S Conjunction S [0.4]",
						"NP", "Pronoun [0.2] | Name [0.05] | Noun [0.2] | Article Noun [0.15]"
								+ " | Article Adjs Noun [0.1] | Digit [0.05] | NP PP [0.15] | NP RelClause [0.1]",
						"VP", "Verb [0.3] | VP NP [0.2] | VP Adjective [0.25] | VP PP [0.15] | VP Adverb [0.1]",
						"Adjs", "Adjective [0.5] | Adjective Adjs [0.5]",
						"PP", "Preposition NP [1]",
						"RelClause", "RelPro VP [1]"),
				probLexicon("Verb", "is [0.5] | say [0.3] | are [0.2]",
						"Noun", "robot [0.4] | sheep [0.4] | fence [0.2]",
						"Adjective", "good [0.5] | new [0.2] | sad [0.3]",
						"Adverb", "here [0.6] | lightly [0.1] | now [0.3]",
						"Pronoun", "me [0.3] | you [0.4] | he [0.3]",
						"RelPro", "that [0.5] | who [0.3] | which [0.2]",
						"Name", "john [0.4] | mary [0.4] | peter [0.2]",
						"Article", "the [0.5] | a [0.25] | an [0.25]",
						"Preposition", "to [0.4] | in [0.3] | at [0.3]",
						"Conjunction", "and [0.5] | or [0.2] | but [0.3]",
						"Digit", "0 [0.35] | 1 [0.35] | 2 [0.3]"));
	}

	/**
	 * @return a probabilistic grammar in Chomsky normal form.
	 */
	public static ProbGrammar E_Prob_Chomsky() {
		return new ProbGrammar("E_Prob_Chomsky",
				probRules("S", "NP VP [1]",
						"NP", "Article Noun [0.6] | Adjective Noun [0.4]",
						"VP", "Verb NP [0.5] | Verb Adjective [0.5]"),
				probLexicon("Article", "the [0.5] | a [0.25] | an [0.25]",
						"Noun", "robot [0.4] | sheep [0.4] | fence [0.2]",
						"Adjective", "good [0.5] | new [0.2] | sad [0.3]",
						"Verb", "is [0.5] | say [0.3] | are [0.2]"));
	}

	/**
	 * @return a probabilistic grammar in Chomsky normal form for "astronomers
	 *         saw stars with telescopes".
	 */
	public static ProbGrammar E_Prob_Chomsky_() {
		return new ProbGrammar("E_Prob_Chomsky_",
				probRules("S", "NP VP [1]",
						"NP", "NP PP [0.4] | Noun Verb [0.6]",
						"PP", "Preposition NP [1]",
						"VP", "Verb NP [0.7] | VP PP [0.3]"),
				probLexicon("Noun", "astronomers [0.18] | eyes [0.32] | stars [0.32] | telescopes [0.18]",
						"Verb", "saw [0.5] | '' [0.5]",
						"Preposition", "with [1]"));
	}
}

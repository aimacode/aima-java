package aima.test.core.unit.logic.propositional.agent;

import aima.core.logic.propositional.agent.KBAgent;
import aima.core.logic.propositional.kb.KnowledgeBase;
import aima.core.logic.propositional.parsing.PLParser;
import aima.core.logic.propositional.parsing.ast.Sentence;
import aima.core.logic.propositional.inference.TTEntails;
import org.junit.Assert;
import org.junit.Test;

import java.util.Optional;

/**
 * Tests KB-AGENT (Figure 7.1) with a vacuum agent whose knowledge base says
 * that at each time t it sucks exactly when its square is dirty.
 *
 * @author Donato Meoli
 */
public class KBAgentTest {

	private static final PLParser PARSER = new PLParser();

	private static class VacuumKBAgent extends KBAgent<Boolean, String> {
		VacuumKBAgent() {
			super(new KnowledgeBase());
		}

		@Override
		public Sentence makePerceptSentence(Boolean dirty, int t) {
			// the percept, with the rule for time t
			return PARSER.parse("(" + (dirty ? "" : "~") + "Dirty" + t + ") & (Dirty" + t + " <=> Suck" + t + ")");
		}

		@Override
		public Sentence makeActionQuery(int t) {
			return PARSER.parse("Suck" + t);
		}

		@Override
		public Sentence makeActionSentence(String action, int t) {
			return PARSER.parse("Did" + action + t);
		}

		@Override
		public String ask(KnowledgeBase kb, Sentence actionQuery) {
			return new TTEntails().isEntailed(kb, actionQuery) ? "Suck" : "Right";
		}

		KnowledgeBase getKB() {
			return kb;
		}
	}

	@Test
	public void testTellsAskAndTellsAgain() {
		VacuumKBAgent agent = new VacuumKBAgent();
		Assert.assertEquals(Optional.of("Suck"), agent.act(true));
		Assert.assertEquals(Optional.of("Right"), agent.act(false));
		Assert.assertEquals(Optional.of("Suck"), agent.act(true));
		KnowledgeBase kb = agent.getKB();
		// one percept sentence and one action sentence for each step
		Assert.assertEquals(6, kb.size());
		Assert.assertTrue(kb.askWithTTEntails("DidSuck0 & DidRight1 & DidSuck2"));
		Assert.assertTrue(kb.askWithTTEntails("~Suck1"));
	}
}

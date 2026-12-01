package aima.test.core.unit.logic.propositional.inference;

import aima.core.logic.propositional.inference.WalkSAT;
import aima.core.logic.propositional.kb.KnowledgeBase;
import aima.core.logic.propositional.kb.data.Clause;
import aima.core.logic.propositional.kb.data.Model;
import aima.core.logic.propositional.parsing.PLParser;
import aima.core.logic.propositional.parsing.ast.PropositionSymbol;
import aima.core.logic.propositional.transformations.ConvertToConjunctionOfClauses;
import org.junit.Assert;
import org.junit.Test;

import java.util.Random;
import java.util.Set;

/**
 * Tests WALKSAT (Figure 7.18).
 *
 * @author Donato Meoli
 */
public class WalkSATTest {

	private final PLParser parser = new PLParser();

	private Set<Clause> clauses(String sentence) {
		return ConvertToConjunctionOfClauses.apply(parser.parse(sentence)).getClauses();
	}

	@Test
	public void testFindsAModel() {
		WalkSAT walkSAT = new WalkSAT(new Random(0));
		Model m = walkSAT.walkSAT(clauses("A & ~B"), 0.5, 1000);
		Assert.assertNotNull(m);
		Assert.assertTrue(m.isTrue(new PropositionSymbol("A")));
		Assert.assertTrue(m.isFalse(new PropositionSymbol("B")));

		Set<Clause> cs = clauses("(A | B) & (~A | C) & (~B | ~C) & (~C | D) & (B | ~D)");
		m = walkSAT.walkSAT(cs, 0.5, 1000);
		Assert.assertNotNull(m);
		Assert.assertTrue(m.satisfies(cs));
	}

	@Test
	public void testHornKnowledgeBaseOfFigure7_16() {
		KnowledgeBase kb = new KnowledgeBase();
		kb.tell("P => Q");
		kb.tell("L & M => P");
		kb.tell("B & L => M");
		kb.tell("A & P => L");
		kb.tell("A & B => L");
		kb.tell("A");
		kb.tell("B");
		Set<Clause> cs = ConvertToConjunctionOfClauses.apply(kb.asSentence()).getClauses();
		Model m = new WalkSAT(new Random(1)).walkSAT(cs, 0.5, 1000);
		Assert.assertNotNull(m);
		Assert.assertTrue(m.satisfies(cs));
		// Q is entailed, so it holds in every model
		Assert.assertTrue(m.isTrue(new PropositionSymbol("Q")));
	}

	@Test
	public void testFailsOnAnUnsatisfiableSentence() {
		Assert.assertNull(new WalkSAT(new Random(0)).walkSAT(clauses("(A | B) & ~A & ~B"), 0.5, 200));
	}

	// edge cases

	@Test
	public void testUnsatisfiableGivesFailure() {
		Assert.assertNull(new WalkSAT(new Random(2)).walkSAT(clauses("A & ~A"), 0.5, 100));
	}

	@Test
	public void testNoFlipsAllowed() {
		// with max_flips = 0 the random model is never checked against the clauses
		Assert.assertNull(new WalkSAT(new Random(3)).walkSAT(clauses("A & B & C & D & E"), 0.5, 0));
	}

	@Test
	public void testProbabilityOneIsARandomWalk() {
		Set<Clause> cs = clauses("A & ~B");
		Model m = new WalkSAT(new Random(4)).walkSAT(cs, 1.0, 1000);
		Assert.assertNotNull(m);
		Assert.assertTrue(m.satisfies(cs));
	}

	@Test
	public void testNoClausesGiveTheEmptyModel() {
		// the empty model satisfies no clauses, and it is checked at the first flip
		Model m = new WalkSAT(new Random(5)).walkSAT(new java.util.LinkedHashSet<Clause>(), 0.5, 1);
		Assert.assertNotNull(m);
		Assert.assertTrue(m.getAssignedSymbols().isEmpty());
	}

	@Test
	public void testSingleVariable() {
		// the only model of ~A sets A to false, whatever the random start
		for (int seed = 0; seed < 5; seed++) {
			Model m = new WalkSAT(new Random(seed)).walkSAT(clauses("~A"), 0.5, 2);
			Assert.assertNotNull(m);
			Assert.assertTrue(m.isFalse(new PropositionSymbol("A")));
		}
	}
}

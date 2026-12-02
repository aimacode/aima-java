package aima.test.core.unit.logic.fol.inference;

import org.junit.Assert;
import org.junit.Test;

import aima.core.logic.fol.inference.FOLFCAsk;
import aima.test.core.unit.logic.fol.CommonFOLInferenceProcedureTests;
import aima.core.logic.fol.kb.FOLKnowledgeBase;
import aima.core.logic.fol.kb.FOLKnowledgeBaseFactory;
import aima.core.logic.fol.domain.DomainFactory;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * 
 */
public class FOLFCAskTest extends CommonFOLInferenceProcedureTests {

	@Test
	public void testDefiniteClauseKBKingsQueryCriminalXFalse() {
		testDefiniteClauseKBKingsQueryCriminalXFalse(new FOLFCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryRichardEvilFalse() {
		testDefiniteClauseKBKingsQueryRichardEvilFalse(new FOLFCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryJohnEvilSucceeds() {
		testDefiniteClauseKBKingsQueryJohnEvilSucceeds(new FOLFCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryEvilXReturnsJohnSucceeds() {
		testDefiniteClauseKBKingsQueryEvilXReturnsJohnSucceeds(new FOLFCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryKingXReturnsJohnAndRichardSucceeds() {
		testDefiniteClauseKBKingsQueryKingXReturnsJohnAndRichardSucceeds(new FOLFCAsk());
	}

	@Test
	public void testDefiniteClauseKBWeaponsQueryCriminalXReturnsWestSucceeds() {
		testDefiniteClauseKBWeaponsQueryCriminalXReturnsWestSucceeds(new FOLFCAsk());
	}

	// edge cases

	@Test
	public void testQueryThatIsAFact() {
		FOLKnowledgeBase kb = FOLKnowledgeBaseFactory.createKingsKnowledgeBase(new FOLFCAsk());
		Assert.assertTrue(kb.ask("King(John)").isTrue());
	}

	@Test
	public void testEmptyKnowledgeBaseProvesNothing() {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(DomainFactory.kingsDomain(), new FOLFCAsk());
		Assert.assertFalse(kb.ask("King(John)").isTrue());
	}
}

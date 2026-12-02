package aima.test.core.unit.logic.fol.inference;

import org.junit.Assert;
import org.junit.Test;

import aima.core.logic.fol.inference.FOLBCAsk;
import aima.test.core.unit.logic.fol.CommonFOLInferenceProcedureTests;
import aima.core.logic.fol.kb.FOLKnowledgeBase;
import aima.core.logic.fol.kb.FOLKnowledgeBaseFactory;
import aima.core.logic.fol.domain.DomainFactory;

/**
 * @author Ruediger Lunde
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 * 
 */
public class FOLBCAskTest extends CommonFOLInferenceProcedureTests {

	@Test
	public void testDefiniteClauseKBKingsQueryCriminalXFalse() {
		testDefiniteClauseKBKingsQueryCriminalXFalse(new FOLBCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryRichardEvilFalse() {
		testDefiniteClauseKBKingsQueryRichardEvilFalse(new FOLBCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryJohnEvilSucceeds() {
		testDefiniteClauseKBKingsQueryJohnEvilSucceeds(new FOLBCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryEvilXReturnsJohnSucceeds() {
		testDefiniteClauseKBKingsQueryEvilXReturnsJohnSucceeds(new FOLBCAsk());
	}

	@Test
	public void testDefiniteClauseKBKingsQueryKingXReturnsJohnAndRichardSucceeds() {
		testDefiniteClauseKBKingsQueryKingXReturnsJohnAndRichardSucceeds(new FOLBCAsk());
	}

	@Test
	public void testDefiniteClauseKBWeaponsQueryCriminalXReturnsWestSucceeds() {
		testDefiniteClauseKBWeaponsQueryCriminalXReturnsWestSucceeds(new FOLBCAsk());
	}

	// edge cases

	@Test
	public void testQueryThatIsAFact() {
		FOLKnowledgeBase kb = FOLKnowledgeBaseFactory.createKingsKnowledgeBase(new FOLBCAsk());
		Assert.assertTrue(kb.ask("King(John)").isTrue());
	}

	@Test
	public void testEmptyKnowledgeBaseProvesNothing() {
		FOLKnowledgeBase kb = new FOLKnowledgeBase(DomainFactory.kingsDomain(), new FOLBCAsk());
		Assert.assertFalse(kb.ask("King(John)").isTrue());
	}
}

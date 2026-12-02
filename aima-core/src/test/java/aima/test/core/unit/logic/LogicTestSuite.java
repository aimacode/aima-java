package aima.test.core.unit.logic;

import aima.test.core.unit.logic.planning.PlanningTestSuite;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;

import aima.test.core.unit.logic.fol.FOLTestSuite;
import aima.test.core.unit.logic.propositional.PropositionalTestSuite;
import aima.test.core.unit.logic.symbolic.SymbolicDifferentiationTest;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({PlanningTestSuite.class, FOLTestSuite.class, PropositionalTestSuite.class,
		SymbolicDifferentiationTest.class })
public class LogicTestSuite {

}

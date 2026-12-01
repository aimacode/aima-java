package aima.test.core.unit.logic.planning;

import aima.test.core.unit.logic.planning.hierarchicalsearch.AngelicSearchTest;
import aima.test.core.unit.logic.planning.hierarchicalsearch.HierarchicalSearchTest;
import aima.test.core.unit.logic.planning.scheduling.JobShopSchedulingProblemTest;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;

@RunWith(Suite.class)
@Suite.SuiteClasses({ActionSchemaTest.class, GraphPlanAlgorithmTest.class, GraphTest.class, LevelTest.class,
PlanningProblemTest.class, StateTest.class, UtilsTest.class, HierarchicalSearchTest.class,
StateSpacePlanningTest.class, PartialOrderPlannerTest.class, CSPlanTest.class, AngelicSearchTest.class,
JobShopSchedulingProblemTest.class, SATPlannerTest.class})

/**
 * @author Ruediger Lunde
 * @author Donato Meoli
 */
public class PlanningTestSuite {

}

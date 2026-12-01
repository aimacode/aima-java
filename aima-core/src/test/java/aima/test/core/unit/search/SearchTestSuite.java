package aima.test.core.unit.search;

import aima.test.core.unit.search.adversarial.AlphaBetaSearchTest;
import aima.test.core.unit.search.adversarial.MinimaxSearchTest;
import aima.test.core.unit.search.adversarial.MonteCarloTreeSearchTest;
import aima.test.core.unit.search.csp.AssignmentTest;
import aima.test.core.unit.search.csp.CSPTest;
import aima.test.core.unit.search.csp.MapCSPTest;
import aima.test.core.unit.search.csp.TreeCspSolverTest;
import aima.test.core.unit.search.framework.MetricsTest;
import aima.test.core.unit.search.framework.NodeTest;
import aima.test.core.unit.search.framework.SolutionTesterTest;
import aima.test.core.unit.search.informed.AStarSearchTest;
import aima.test.core.unit.search.informed.GreedyBestFirstSearchTest;
import aima.test.core.unit.search.informed.RecursiveBestFirstSearchTest;
import aima.test.core.unit.search.nondeterministic.AndOrSearchTest;
import aima.test.core.unit.search.online.LRTAStarAgentTest;
import aima.test.core.unit.search.online.OnlineDFSAgentTest;
import aima.test.core.unit.search.uninformed.*;
import aima.test.core.unit.search.adversarial.AlphaBetaCutoffSearchTest;
import aima.test.core.unit.search.adversarial.ExpectiminimaxSearchTest;
import aima.test.core.unit.search.csp.CspExtrasTest;
import aima.test.core.unit.search.csp.NaryCSPTest;
import aima.test.core.unit.search.informed.IterativeDeepeningAStarSearchTest;
import aima.test.core.unit.search.informed.SMAStarSearchTest;
import aima.test.core.unit.search.local.LocalSearchVariantsTest;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;

@RunWith(Suite.class)
@Suite.SuiteClasses({AlphaBetaSearchTest.class, MinimaxSearchTest.class, MonteCarloTreeSearchTest.class, AssignmentTest.class, CSPTest.class, MapCSPTest.class,
		MetricsTest.class, TreeCspSolverTest.class, AStarSearchTest.class, GreedyBestFirstSearchTest.class, RecursiveBestFirstSearchTest.class,
		AndOrSearchTest.class, LRTAStarAgentTest.class, OnlineDFSAgentTest.class,
		BidirectionalSearchTest.class, BreadthFirstSearchTest.class, DepthFirstSearchTest.class,
		DepthLimitedSearchTest.class, IterativeDeepeningSearchTest.class, UniformCostSearchTest.class, NodeTest.class,
		SolutionTesterTest.class, AlphaBetaCutoffSearchTest.class, ExpectiminimaxSearchTest.class,
		CspExtrasTest.class, NaryCSPTest.class, IterativeDeepeningAStarSearchTest.class, SMAStarSearchTest.class,
		LocalSearchVariantsTest.class, BidirectionalBestFirstSearchTest.class })
/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 */
public class SearchTestSuite {
}

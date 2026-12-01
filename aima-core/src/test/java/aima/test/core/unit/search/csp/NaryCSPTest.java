package aima.test.core.unit.search.csp;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryCSP;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;
import aima.core.search.csp.examples.CrosswordCSP;
import aima.core.search.csp.examples.KakuroCSP;
import aima.core.search.csp.examples.NaryCSPExamples;
import aima.core.search.csp.solver.ACSearchSolver;
import aima.core.search.csp.solver.ACSolver;
import aima.core.search.csp.solver.GacHeuristic;
import aima.core.util.datastructure.Pair;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Tests of the n-ary CSPs, of generalized arc consistency with domain splitting
 * (ACSolver, ACSearchSolver) and of the crossword, cryptarithmetic and Kakuro
 * puzzles, ported from aima-python's tests/test_csp.py.
 *
 * @author Donato Meoli
 */
public class NaryCSPTest {

    private static final Map<String, String> CROSSWORD_SOLUTION1 = map("one_across", "has", "one_down", "hold",
            "two_down", "syntax", "three_across", "land", "four_across", "ant");
    private static final Map<String, String> CROSSWORD_SOLUTION2 = map("one_across", "bus", "one_down", "buys",
            "two_down", "search", "three_across", "year", "four_across", "car");

    private static Map<String, String> map(String... entries) {
        Map<String, String> result = new HashMap<>();
        for (int i = 0; i < entries.length; i += 2)
            result.put(entries[i], entries[i + 1]);
        return result;
    }

    private static <VAL> Map<String, VAL> values(Assignment<Variable, VAL> assignment) {
        Map<String, VAL> result = new HashMap<>();
        for (Variable var : assignment.getVariables())
            result.put(var.getName(), assignment.getValue(var));
        return result;
    }

    private static <VAL> List<Function<CSP<Variable, VAL>, Optional<Assignment<Variable, VAL>>>> solvers() {
        List<Function<CSP<Variable, VAL>, Optional<Assignment<Variable, VAL>>>> result = new ArrayList<>();
        result.add(csp -> new ACSolver<Variable, VAL>().solve(csp));
        result.add(csp -> new ACSolver<Variable, VAL>(GacHeuristic.noHeuristic()).solve(csp));
        result.add(ACSearchSolver::acSearchSolver);
        result.add(csp -> ACSearchSolver.acSearchSolver(csp, GacHeuristic.noHeuristic()));
        return result;
    }

    /** The solvers with the sat_up heuristic; without it, GAC is too slow on SEND + MORE = MONEY. */
    private static <VAL> List<Function<CSP<Variable, VAL>, Optional<Assignment<Variable, VAL>>>> satUpSolvers() {
        List<Function<CSP<Variable, VAL>, Optional<Assignment<Variable, VAL>>>> result = new ArrayList<>();
        result.add(csp -> new ACSolver<Variable, VAL>().solve(csp));
        result.add(ACSearchSolver::acSearchSolver);
        return result;
    }

    @Test
    public void testNaryCSPLinksTheVariablesToTheConstraints() {
        NaryCSP<Integer> csp = new NaryCSP<>();
        csp.addVariable("a", 1, 2, 3);
        csp.addVariable("b", 1, 2, 3);
        Variable a = new Variable("a");
        Variable b = new Variable("b");
        csp.addConstraint(new NaryConstraint<>(Arrays.asList(a, b), NaryConstraint.allDiff(), "allDiff"));
        Assert.assertEquals(Arrays.asList(a, b), csp.getVariables());
        Assignment<Variable, Integer> assignment = new Assignment<>();
        assignment.add(a, 1);
        Assert.assertTrue(csp.consistent(assignment));
        assignment.add(b, 2);
        Assert.assertTrue(csp.consistent(assignment));
        assignment.add(b, 1);
        Assert.assertFalse(csp.consistent(assignment));
        // each variable is linked back to the constraint over its scope
        Assert.assertEquals(1, csp.getConstraints(a).size());
        Assert.assertEquals(1, csp.getConstraints(b).size());
        Assert.assertEquals("allDiff(a, b)", csp.getConstraints().get(0).toString());
    }

    @Test
    public void testNaryConstraintHoldsOnlyForCompleteScopes() {
        Variable a = new Variable("a");
        Variable b = new Variable("b");
        NaryConstraint<Variable, Integer> constraint = new NaryConstraint<>(Arrays.asList(a, b), NaryConstraint.sum(5));
        Assignment<Variable, Integer> assignment = new Assignment<>();
        assignment.add(a, 4);
        Assert.assertTrue(constraint.isSatisfiedWith(assignment));
        try {
            constraint.holds(assignment);
            Assert.fail("holds should reject an incomplete scope");
        } catch (IllegalArgumentException e) {
            // expected
        }
        assignment.add(b, 1);
        Assert.assertTrue(constraint.holds(assignment));
        assignment.add(b, 2);
        Assert.assertFalse(constraint.isSatisfiedWith(assignment));
    }

    @Test
    public void testConstraintConditions() {
        Assert.assertTrue(NaryConstraint.allDiff().test(Arrays.asList(1, 2, 3)));
        Assert.assertFalse(NaryConstraint.allDiff().test(Arrays.asList(1, 2, 1)));
        Assert.assertTrue(NaryConstraint.isWord(Collections.singleton("ant")).test(Arrays.asList("a", "n", "t")));
        Assert.assertFalse(NaryConstraint.isWord(Collections.singleton("ant")).test(Arrays.asList("a", "n")));
        Assert.assertTrue(NaryConstraint.meetAt(2, 0).test(Arrays.asList("has", "syntax")));
        Assert.assertFalse(NaryConstraint.meetAt(0, 0).test(Arrays.asList("has", "syntax")));
        Assert.assertTrue(NaryConstraint.adjacent().test(Arrays.asList(3, 2)));
        Assert.assertFalse(NaryConstraint.adjacent().test(Arrays.asList(3, 5)));
        Assert.assertTrue(NaryConstraint.sum(6).test(Arrays.asList(1, 2, 3)));
        Assert.assertTrue(NaryConstraint.equalTo(3).test(Collections.singletonList(3)));
        Assert.assertFalse(NaryConstraint.notEqualTo(3).test(Collections.singletonList(3)));
    }

    @Test
    public void testGacReducesTheDomainsWithoutChangingTheCSP() {
        NaryCSP<Integer> csp = NaryCSPExamples.sendMoreMoney();
        ACSolver<Variable, Integer> solver = new ACSolver<>();
        Map<Variable, Domain<Integer>> domains = solver.gac(csp, null, null);
        Assert.assertNotNull(domains);
        Assert.assertTrue(solver.getChecks() > 0);
        // M = C4, a carry
        Assert.assertEquals(new Domain<>(1), domains.get(new Variable("M")));
        Assert.assertEquals(9, csp.getDomain(new Variable("M")).size());
    }

    @Test
    public void testPartitionDomain() {
        Pair<Domain<Integer>, Domain<Integer>> halves = ACSolver.partitionDomain(new Domain<>(1, 2, 3, 4, 5));
        Assert.assertEquals(new Domain<>(1, 2), halves.getFirst());
        Assert.assertEquals(new Domain<>(3, 4, 5), halves.getSecond());
    }

    @Test
    public void testArcConsistencySolvesTheCrosswordOfWords() {
        for (Function<CSP<Variable, String>, Optional<Assignment<Variable, String>>> solver :
                NaryCSPTest.<String>solvers()) {
            NaryCSP<String> csp = NaryCSPExamples.crossword();
            Optional<Assignment<Variable, String>> result = solver.apply(csp);
            Assert.assertTrue(result.isPresent());
            Assert.assertTrue(result.get().isSolution(csp));
            Map<String, String> words = values(result.get());
            Assert.assertTrue(words.equals(CROSSWORD_SOLUTION1) || words.equals(CROSSWORD_SOLUTION2));
        }
    }

    @Test
    public void testArcConsistencySolvesCryptarithmetic() {
        Map<String, Integer> sendMoreMoney = new HashMap<>();
        String[] names = {"S", "M", "E", "N", "D", "O", "R", "Y", "C1", "C2", "C3", "C4"};
        int[] digits = {9, 1, 5, 6, 7, 0, 8, 2, 1, 1, 0, 1};
        for (int i = 0; i < names.length; i++)
            sendMoreMoney.put(names[i], digits[i]);
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver :
                NaryCSPTest.<Integer>solvers()) {
            NaryCSP<Integer> twoTwoFour = NaryCSPExamples.twoTwoFour();
            Optional<Assignment<Variable, Integer>> result = solver.apply(twoTwoFour);
            Assert.assertTrue(result.isPresent());
            Assert.assertTrue(result.get().isSolution(twoTwoFour));
            Assert.assertEquals(Integer.valueOf(1), result.get().getValue(new Variable("F")));
        }
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver :
                NaryCSPTest.<Integer>satUpSolvers()) {
            Optional<Assignment<Variable, Integer>> result = solver.apply(NaryCSPExamples.sendMoreMoney());
            Assert.assertTrue(result.isPresent());
            Assert.assertEquals(sendMoreMoney, values(result.get()));
        }
    }

    @Test
    public void testArcConsistencyDetectsAnInconsistentCSP() {
        NaryCSP<Integer> csp = new NaryCSP<>();
        csp.addVariable("a", 1, 2);
        csp.addVariable("b", 1, 2);
        csp.addVariable("c", 1, 2);
        List<Variable> scope = Arrays.asList(new Variable("a"), new Variable("b"), new Variable("c"));
        csp.addConstraint(new NaryConstraint<>(scope, NaryConstraint.allDiff(), "allDiff"));
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver :
                NaryCSPTest.<Integer>solvers())
            Assert.assertFalse(solver.apply(csp).isPresent());
        try {
            new ACSearchSolver<>(csp);
            Assert.fail("the problem of an inconsistent CSP should be rejected");
        } catch (IllegalArgumentException e) {
            // expected
        }
    }

    @Test
    public void testACSearchSolverSplitsTheDomains() {
        NaryCSP<String> csp = NaryCSPExamples.crossword();
        ACSearchSolver<Variable, String> problem = new ACSearchSolver<>(csp);
        Map<Variable, Domain<String>> domains = problem.getInitialState();
        Assert.assertFalse(problem.testGoal(domains));
        List<Map<Variable, Domain<String>>> successors = problem.successors(domains);
        Assert.assertFalse(successors.isEmpty());
        for (Map<Variable, Domain<String>> successor : successors)
            Assert.assertTrue(size(successor) < size(domains));
    }

    private static int size(Map<Variable, Domain<String>> domains) {
        return domains.values().stream().mapToInt(Domain::size).sum();
    }

    @Test
    public void testArcConsistencySolvesACrossword() {
        CrosswordCSP crossword = new CrosswordCSP(CrosswordCSP.CROSSWORD1, CrosswordCSP.WORDS1);
        Assert.assertEquals(15, crossword.getVariables().size());
        Assert.assertEquals(5, crossword.getConstraints().size());
        Optional<Assignment<Variable, String>> result = new ACSolver<Variable, String>().solve(crossword);
        Assert.assertTrue(result.isPresent());
        Assert.assertTrue(result.get().isSolution(crossword));
        Assert.assertFalse(crossword.display(result.get()).contains("_"));
    }

    @Test
    public void testCrosswordCellNamesStayDistinctOnLargeGrids() {
        String row = "____________";
        CrosswordCSP crossword = new CrosswordCSP(Collections.nCopies(12, row), Collections.singletonList("aaaaaaaaaaaa"));
        Assert.assertEquals(144, crossword.getVariables().size());
        Assert.assertEquals(24, crossword.getConstraints().size());
        Assert.assertNotEquals(CrosswordCSP.cell(1, 11), CrosswordCSP.cell(11, 1));
    }

    @Test
    public void testArcConsistencySolvesKakuros() {
        for (String[][] puzzle : Arrays.asList(KakuroCSP.KAKURO1, KakuroCSP.KAKURO2)) {
            KakuroCSP kakuro = new KakuroCSP(puzzle);
            Optional<Assignment<Variable, Integer>> result = new ACSolver<Variable, Integer>().solve(kakuro);
            Assert.assertTrue(result.isPresent());
            Assert.assertTrue(result.get().isSolution(kakuro));
            Assert.assertFalse(kakuro.display(result.get()).contains("[_]"));
        }
        Assert.assertEquals(8, new KakuroCSP(KakuroCSP.KAKURO2).getVariables().size());
        Assert.assertEquals(new Variable("X0102"), KakuroCSP.cell(1, 2));
    }

    // edge cases

    @Test
    public void testSingleVariableNaryCSP() {
        NaryCSP<Integer> csp = new NaryCSP<>();
        csp.addVariable("X", 1, 2, 3);
        csp.addConstraint(new NaryConstraint<>(csp.getVariables(), v -> v.get(0) == 2));
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver : NaryCSPTest.<Integer>solvers()) {
            Optional<Assignment<Variable, Integer>> result = solver.apply(csp);
            Assert.assertTrue(result.isPresent());
            Assert.assertEquals(Integer.valueOf(2), result.get().getValue(new Variable("X")));
        }
    }

    @Test
    public void testUnsatisfiableUnaryConstraint() {
        NaryCSP<Integer> csp = new NaryCSP<>();
        csp.addVariable("X", 1, 2, 3);
        csp.addConstraint(new NaryConstraint<>(csp.getVariables(), v -> v.get(0) > 3));
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver : NaryCSPTest.<Integer>solvers())
            Assert.assertFalse(solver.apply(csp).isPresent());
    }
    @Test
    public void testNoVariables() {
        // the empty assignment is a solution of the CSP without variables
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver : NaryCSPTest.<Integer>solvers()) {
            Optional<Assignment<Variable, Integer>> result = solver.apply(new NaryCSP<>());
            Assert.assertTrue(result.isPresent());
            Assert.assertTrue(result.get().getVariables().isEmpty());
        }
    }

    @Test
    public void testAnEmptyDomain() {
        NaryCSP<Integer> csp = new NaryCSP<>();
        csp.addVariable("X");
        csp.addVariable("Y", 1, 2);
        csp.addConstraint(new NaryConstraint<>(csp.getVariables(), v -> true));
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver : NaryCSPTest.<Integer>solvers())
            Assert.assertFalse(solver.apply(csp).isPresent());
    }

    @Test
    public void testPartitionDomainOfOneAndOfNoValues() {
        Pair<Domain<Integer>, Domain<Integer>> one = ACSolver.partitionDomain(new Domain<>(7));
        Assert.assertTrue(one.getFirst().isEmpty());
        Assert.assertEquals(new Domain<>(7), one.getSecond());
        Pair<Domain<Integer>, Domain<Integer>> none = ACSolver.partitionDomain(new Domain<Integer>(new ArrayList<>()));
        Assert.assertTrue(none.getFirst().isEmpty());
        Assert.assertTrue(none.getSecond().isEmpty());
    }

    @Test
    public void testSatUpTiesOnScopesOfTheSameSize() {
        // the two binary constraints of the crossword get the same priority
        NaryCSP<String> csp = NaryCSPExamples.crossword();
        List<Constraint<Variable, String>> binary = new ArrayList<>();
        for (Constraint<Variable, String> c : csp.getConstraints())
            if (c.getScope().size() == 2)
                binary.add(c);
        Assert.assertTrue(binary.size() >= 2);
        GacHeuristic<Variable, String> satUp = GacHeuristic.satUp();
        Assert.assertEquals(satUp.priority(binary.get(0).getScope().get(0), binary.get(0)),
                satUp.priority(binary.get(1).getScope().get(0), binary.get(1)));
    }

    @Test
    public void testCrosswordsWithoutSolutionAndOfASingleWord() {
        // no word of three letters for the run of three cells
        Assert.assertFalse(new ACSolver<Variable, String>()
                .solve(new CrosswordCSP(Collections.singletonList("___"), Arrays.asList("at", "be"))).isPresent());
        // a single run of two cells and a single word
        CrosswordCSP single = new CrosswordCSP(Collections.singletonList("__"), Collections.singletonList("at"));
        Optional<Assignment<Variable, String>> result = new ACSolver<Variable, String>().solve(single);
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals("a", result.get().getValue(CrosswordCSP.cell(0, 0)));
        Assert.assertEquals("t", result.get().getValue(CrosswordCSP.cell(0, 1)));
    }

    @Test
    public void testKakurosWithoutSolutionAndOfASingleCell() {
        // two different digits cannot add up to 1
        Assert.assertFalse(new ACSolver<Variable, Integer>()
                .solve(new KakuroCSP(new String[][] { { "\\1", "_", "_" } })).isPresent());
        // a single cell whose run adds up to 3
        KakuroCSP single = new KakuroCSP(new String[][] { { "\\3", "_" } });
        Optional<Assignment<Variable, Integer>> result = new ACSolver<Variable, Integer>().solve(single);
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(Integer.valueOf(3), result.get().getValue(KakuroCSP.cell(0, 1)));
    }

    @Test
    public void testCryptarithmeticWithoutSolution() {
        // A + B = 19 with two digits: at most 9 + 9 = 18
        NaryCSP<Integer> csp = new NaryCSP<>();
        csp.addVariable("A", 0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
        csp.addVariable("B", 0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
        csp.addConstraint(new NaryConstraint<>(csp.getVariables(), v -> v.get(0) + v.get(1) == 19));
        for (Function<CSP<Variable, Integer>, Optional<Assignment<Variable, Integer>>> solver : NaryCSPTest.<Integer>solvers())
            Assert.assertFalse(solver.apply(csp).isPresent());
    }
}

package aima.test.core.unit.search.csp;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.CSP;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;
import aima.core.search.csp.examples.MapColoringCSP;
import aima.core.search.csp.examples.SudokuCSP;
import aima.core.search.csp.examples.ZebraCSP;
import aima.core.search.csp.solver.CspHeuristics;
import aima.core.search.csp.solver.FlexibleBacktrackingSolver;
import aima.core.search.csp.solver.MinConflictsSolver;
import aima.core.search.csp.solver.TreeCspSolver;
import aima.core.search.csp.solver.inference.AC3Strategy;
import aima.core.search.csp.solver.inference.AC3bStrategy;
import aima.core.search.csp.solver.inference.AC4Strategy;
import aima.core.search.csp.solver.inference.ArcHeuristic;
import aima.core.search.csp.solver.inference.ForwardCheckingStrategy;
import aima.core.search.csp.solver.inference.InferenceLog;
import aima.core.search.csp.solver.inference.InferenceStrategy;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;

/**
 * Tests of arc consistency (AC-3, AC-3b, AC-4, arc heuristics, MAC) and of the
 * map coloring, Sudoku and Zebra CSPs, ported from aima-python's
 * tests/test_csp.py.
 *
 * @author Donato Meoli
 */
public class CspExtrasTest {

    private static final Variable A = new Variable("A");
    private static final Variable B = new Variable("B");
    private static final List<Integer> ZERO_TO_FOUR = Arrays.asList(0, 1, 2, 3, 4);
    private static final List<String> RGB = Arrays.asList("R", "G", "B");
    private static final List<String> RGBY = Arrays.asList("R", "G", "B", "Y");

    /** A CSP over A and B with the given domains and one binary constraint. */
    private static CSP<Variable, Integer> twoVariables(List<Integer> domainA, List<Integer> domainB,
                                                       BiPredicate<Integer, Integer> condition) {
        CSP<Variable, Integer> csp = new CSP<>(Arrays.asList(A, B));
        csp.setDomain(A, new Domain<>(domainA));
        csp.setDomain(B, new Domain<>(domainB));
        csp.addConstraint(new NaryConstraint<>(Arrays.asList(A, B), v -> condition.test(v.get(0), v.get(1))));
        return csp;
    }

    private static List<InferenceStrategy<Variable, Integer>> arcConsistencyStrategies() {
        return Arrays.asList(
                new AC3Strategy<>(),
                new AC3Strategy<>(ArcHeuristic.domJUp()),
                new AC3bStrategy<>(),
                new AC3bStrategy<>(ArcHeuristic.noArcHeuristic()),
                new AC4Strategy<>(),
                new AC4Strategy<>(ArcHeuristic.noArcHeuristic()));
    }

    @Test
    public void testArcConsistencyFindsAnInconsistency() {
        for (InferenceStrategy<Variable, Integer> strategy : arcConsistencyStrategies()) {
            // A even, B odd and A + B = 4
            CSP<Variable, Integer> csp = twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR,
                    (a, b) -> a % 2 == 0 && a + b == 4 && b % 2 != 0);
            Assert.assertTrue(strategy.apply(csp).inconsistencyFound());
        }
    }

    @Test
    public void testArcConsistencyReducesTheDomains() {
        for (InferenceStrategy<Variable, Integer> strategy : arcConsistencyStrategies()) {
            CSP<Variable, Integer> csp = twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR,
                    (a, b) -> a % 2 == 0 && b % 2 == 0 && a + b == 4);
            InferenceLog<Variable, Integer> log = strategy.apply(csp);
            Assert.assertFalse(log.inconsistencyFound());
            Assert.assertEquals(new Domain<>(0, 2, 4), csp.getDomain(A));
            Assert.assertEquals(new Domain<>(0, 2, 4), csp.getDomain(B));
            log.undo(csp);
            Assert.assertEquals(new Domain<>(ZERO_TO_FOUR), csp.getDomain(A));

            csp = twoVariables(Arrays.asList(2, 4), Arrays.asList(3, 5), (a, b) -> b > a);
            Assert.assertFalse(strategy.apply(csp).inconsistencyFound());
            Assert.assertEquals(new Domain<>(2, 4), csp.getDomain(A));
            Assert.assertEquals(new Domain<>(3, 5), csp.getDomain(B));
        }
    }

    @Test
    public void testReviseReducesOnlyTheFirstDomain() {
        // A < B: revising A drops its values with no larger B, and B is untouched
        CSP<Variable, Integer> csp = twoVariables(ZERO_TO_FOUR, Arrays.asList(1, 2), (a, b) -> a < b);
        AC3Strategy<Variable, Integer> ac3 = new AC3Strategy<>();
        Assert.assertTrue(ac3.revise(csp, A, B));
        Assert.assertEquals(new Domain<>(0, 1), csp.getDomain(A));
        Assert.assertEquals(new Domain<>(1, 2), csp.getDomain(B));
        Assert.assertFalse(ac3.revise(csp, A, B));
    }

    @Test
    public void testMinConflictsCountsTheViolatedConstraints() {
        // A = B and A != 2, with B = 2: A = 2 violates one constraint, A = 0 the other
        CSP<Variable, Integer> csp = twoVariables(Arrays.asList(0, 2), Arrays.asList(2), (a, b) -> a.equals(b));
        csp.addConstraint(new NaryConstraint<>(Collections.singletonList(A), v -> v.get(0) != 2));
        csp.addConstraint(new NaryConstraint<>(Collections.singletonList(A), v -> v.get(0) != 0));
        Assignment<Variable, Integer> current = new Assignment<>();
        current.add(B, 2);
        MinConflictsSolver<Variable, Integer> solver = new MinConflictsSolver<>(10);
        Assert.assertEquals(1, solver.countConflicts(A, 2, current, csp));
        Assert.assertEquals(2, solver.countConflicts(A, 0, current, csp));
        Assert.assertEquals(Integer.valueOf(2), solver.getMinConflictValueFor(A, current, csp));
        // the assignment itself is not changed
        Assert.assertFalse(current.contains(A));
    }

    @Test
    public void testArcConsistencyCountsTheChecks() {
        AC3Strategy<Variable, Integer> ac3 = new AC3Strategy<>();
        AC3bStrategy<Variable, Integer> ac3b = new AC3bStrategy<>();
        AC4Strategy<Variable, Integer> ac4 = new AC4Strategy<>();
        ac3.apply(twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR, (a, b) -> a + b == 4));
        ac3b.apply(twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR, (a, b) -> a + b == 4));
        ac4.apply(twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR, (a, b) -> a + b == 4));
        Assert.assertTrue(ac3.getChecks() > 0);
        Assert.assertTrue(ac3b.getChecks() > 0);
        // AC-4 checks every pair of values of each arc once
        Assert.assertEquals(50, ac4.getChecks());
    }

    @Test
    public void testDomJUpPopsTheArcWithTheSmallestDomainFirst() {
        CSP<Variable, Integer> csp = twoVariables(ZERO_TO_FOUR, Collections.singletonList(1), (a, b) -> true);
        List<Variable> queue = Arrays.asList(A, B, A);
        Assert.assertEquals(1, ArcHeuristic.<Variable, Integer>domJUp().select(csp, queue));
        Assert.assertEquals(0, ArcHeuristic.<Variable, Integer>noArcHeuristic().select(csp, queue));
    }

    /** mac in aima-python's tests. */
    @Test
    public void testMaintainingArcConsistency() {
        List<InferenceStrategy<Variable, Integer>> strategies =
                Arrays.asList(new AC3Strategy<>(), new AC3bStrategy<>(), new AC4Strategy<>());
        for (InferenceStrategy<Variable, Integer> strategy : strategies) {
            Assignment<Variable, Integer> assignment = new Assignment<>();
            CSP<Variable, Integer> csp = twoVariables(Collections.singletonList(0), Collections.singletonList(0),
                    (a, b) -> a % 2 == 0 && b % 2 == 0);
            assignment.add(A, 0);
            assignment.add(B, 0);
            Assert.assertFalse(strategy.apply(csp, assignment, B).inconsistencyFound());

            csp = twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR, (a, b) -> a % 2 == 0 && a + b == 4 && b % 2 != 0);
            assignment = new Assignment<>();
            assignment.add(B, 3);
            Assert.assertTrue(strategy.apply(csp, assignment, B).inconsistencyFound());

            csp = twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR, (a, b) -> a % 2 != 0 && a + b == 6 && b % 2 != 0);
            InferenceLog<Variable, Integer> log = strategy.apply(csp, assignment, B);
            Assert.assertFalse(log.inconsistencyFound());
            Assert.assertEquals(new Domain<>(3), csp.getDomain(A));
            log.undo(csp);
            Assert.assertEquals(new Domain<>(ZERO_TO_FOUR), csp.getDomain(B));
        }
    }

    @Test
    public void testParseNeighborsMakesTheMapSymmetric() {
        Map<String, List<String>> neighbors = MapColoringCSP.parseNeighbors("X: Y Z; Y: Z");
        Assert.assertEquals(3, neighbors.size());
        Assert.assertEquals(Arrays.asList("Y", "Z"), neighbors.get("X"));
        Assert.assertEquals(Arrays.asList("X", "Z"), neighbors.get("Y"));
        Assert.assertEquals(Arrays.asList("X", "Y"), neighbors.get("Z"));
    }

    @Test
    public void testMapColoringCSPConnectsTheNeighbors() {
        MapColoringCSP csp = new MapColoringCSP(RGB, "A: B C; B: C; C: ");
        Assert.assertEquals(Arrays.asList(new Variable("A"), new Variable("B"), new Variable("C")),
                csp.getVariables());
        Assert.assertEquals(3, csp.getConstraints().size());
        Assert.assertEquals(new Domain<>("R", "G", "B"), csp.getDomain(new Variable("C")));
        MapColoringCSP australia = new MapColoringCSP(RGB, MapColoringCSP.AUSTRALIA);
        Assert.assertEquals(7, australia.getVariables().size());
        Assert.assertTrue(australia.getConstraints(new Variable("T")).isEmpty());
    }

    @Test
    public void testBacktrackingSearchWithMac() {
        MapColoringCSP australia = new MapColoringCSP(RGB, MapColoringCSP.AUSTRALIA);
        MapColoringCSP usa = new MapColoringCSP(RGBY, MapColoringCSP.USA);
        MapColoringCSP france = new MapColoringCSP(RGBY, MapColoringCSP.FRANCE);
        for (MapColoringCSP csp : Arrays.asList(australia, usa, france)) {
            List<InferenceStrategy<Variable, String>> strategies =
                    Arrays.asList(new AC3Strategy<>(), new AC3bStrategy<>(), new AC4Strategy<>());
            for (InferenceStrategy<Variable, String> inference : strategies) {
                Optional<Assignment<Variable, String>> result = new FlexibleBacktrackingSolver<Variable, String>()
                        .set(CspHeuristics.mrv()).set(CspHeuristics.lcv()).set(inference).solve(csp);
                Assert.assertTrue(result.isPresent());
                Assert.assertTrue(result.get().isSolution(csp));
            }
        }
    }

    @Test
    public void testMinConflictsGivesUpOnAnImpossibleMap() {
        MapColoringCSP impossible = new MapColoringCSP(Arrays.asList("R", "G"), MapColoringCSP.AUSTRALIA);
        Assert.assertFalse(new MinConflictsSolver<Variable, String>(1000).solve(impossible).isPresent());
    }

    @Test
    public void testArcConsistencySolvesAnEasySudoku() {
        String expected = "4 8 3 | 9 2 1 | 6 5 7\n"
                + "9 6 7 | 3 4 5 | 8 2 1\n"
                + "2 5 1 | 8 7 6 | 4 9 3\n"
                + "------+-------+------\n"
                + "5 4 8 | 1 3 2 | 9 7 6\n"
                + "7 2 9 | 5 6 4 | 1 3 8\n"
                + "1 3 6 | 7 9 8 | 2 4 5\n"
                + "------+-------+------\n"
                + "3 7 2 | 6 8 9 | 5 1 4\n"
                + "8 1 4 | 2 5 3 | 7 6 9\n"
                + "6 9 5 | 4 1 7 | 3 8 2\n";
        List<InferenceStrategy<Variable, Integer>> strategies =
                Arrays.asList(new AC3Strategy<>(), new AC3bStrategy<>(), new AC4Strategy<>());
        for (InferenceStrategy<Variable, Integer> strategy : strategies) {
            SudokuCSP sudoku = new SudokuCSP(SudokuCSP.EASY1);
            Assert.assertTrue(sudoku.display(sudoku.inferAssignment())
                    .startsWith(". . 3 | . 2 . | 6 . .\n9 . . | 3 . 5 | . . 1\n"));
            Assert.assertFalse(strategy.apply(sudoku).inconsistencyFound());
            Assert.assertEquals(expected, sudoku.display(sudoku.inferAssignment()));
        }
    }

    @Test
    public void testBacktrackingSearchSolvesSudokus() {
        for (String grid : Arrays.asList(SudokuCSP.EASY1, SudokuCSP.HARDER1)) {
            SudokuCSP sudoku = new SudokuCSP(grid);
            Assert.assertEquals(81, sudoku.getVariables().size());
            Assert.assertEquals(810, sudoku.getConstraints().size());
            Optional<Assignment<Variable, Integer>> result = new FlexibleBacktrackingSolver<Variable, Integer>()
                    .set(CspHeuristics.mrv()).set(new ForwardCheckingStrategy<>()).solve(sudoku);
            Assert.assertTrue(result.isPresent());
            Assert.assertTrue(result.get().isSolution(sudoku));
            Assert.assertEquals(Integer.valueOf(4), result.get().getValue(SudokuCSP.cell(0, 0)));
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void testSudokuRejectsAGridOfTheWrongSize() {
        new SudokuCSP("123");
    }

    @Test
    public void testBacktrackingSearchSolvesTheZebraPuzzle() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        String[] names = {"Red", "Yellow", "Blue", "Green", "Ivory", "Dog", "Fox", "Snails", "Horse", "Zebra",
                "OJ", "Tea", "Coffee", "Milk", "Water", "Englishman", "Spaniard", "Norwegian", "Ukrainian",
                "Japanese", "Kools", "Chesterfields", "Winston", "LuckyStrike", "Parliaments"};
        int[] houses = {3, 1, 2, 5, 4, 4, 1, 3, 2, 5, 4, 2, 5, 3, 1, 3, 4, 1, 2, 5, 1, 2, 3, 4, 5};
        for (int i = 0; i < names.length; i++)
            expected.put(names[i], houses[i]);
        ZebraCSP zebra = new ZebraCSP();
        Assert.assertEquals(25, zebra.getVariables().size());
        List<InferenceStrategy<Variable, Integer>> strategies = Arrays.asList(new ForwardCheckingStrategy<>(),
                new AC3Strategy<>(), new AC3bStrategy<>(), new AC4Strategy<>());
        for (InferenceStrategy<Variable, Integer> inference : strategies) {
            Optional<Assignment<Variable, Integer>> result = new FlexibleBacktrackingSolver<Variable, Integer>()
                    .set(CspHeuristics.mrv()).set(inference).solve(zebra);
            Assert.assertTrue(result.isPresent());
            Assert.assertTrue(result.get().isSolution(zebra));
            for (Map.Entry<String, Integer> entry : expected.entrySet())
                Assert.assertEquals(entry.getValue(), result.get().getValue(new Variable(entry.getKey())));
        }
    }

    @Test
    public void testInferAssignmentKeepsTheSingletonDomains() {
        CSP<Variable, Integer> csp = twoVariables(Collections.singletonList(2), ZERO_TO_FOUR, (a, b) -> true);
        Assignment<Variable, Integer> inferred = csp.inferAssignment();
        Assert.assertEquals(Collections.singletonList(A), inferred.getVariables());
        Assert.assertEquals(Integer.valueOf(2), inferred.getValue(A));
    }

    // edge cases

    @Test
    public void testEmptyDomainIsAnInconsistency() {
        for (InferenceStrategy<Variable, Integer> strategy : arcConsistencyStrategies()) {
            CSP<Variable, Integer> csp = twoVariables(Collections.emptyList(), ZERO_TO_FOUR, (a, b) -> true);
            // A has no value at all, whatever the constraint
            Assert.assertFalse(new FlexibleBacktrackingSolver<Variable, Integer>().set(strategy).solve(csp).isPresent());
        }
    }

    @Test
    public void testSingleVariableWithoutConstraints() {
        CSP<Variable, Integer> csp = new CSP<>(Collections.singletonList(A));
        csp.setDomain(A, new Domain<>(ZERO_TO_FOUR));
        for (InferenceStrategy<Variable, Integer> strategy : arcConsistencyStrategies()) {
            Assert.assertFalse(strategy.apply(csp).inconsistencyFound());
            Assert.assertEquals(5, csp.getDomain(A).size());
        }
        Optional<Assignment<Variable, Integer>> result = new MinConflictsSolver<Variable, Integer>(10).solve(csp);
        Assert.assertTrue(result.isPresent());
        Assert.assertTrue(result.get().isSolution(csp));
        Assert.assertEquals(Integer.valueOf(0),
                new FlexibleBacktrackingSolver<Variable, Integer>().setAll().solve(csp).get().getValue(A));
    }

    @Test
    public void testMinConflictsWithNoStepsFailsEvenOnASolutionAtTheStart() {
        // A = B over a single value: the only complete assignment, and so the
        // initial one, is a solution, but the loop 'for i = 1 to max_steps'
        // of Figure 6.9 never runs with max_steps = 0, so the result is failure
        CSP<Variable, Integer> csp = twoVariables(Collections.singletonList(1), Collections.singletonList(1),
                (a, b) -> a.equals(b));
        Assert.assertFalse(new MinConflictsSolver<Variable, Integer>(0).solve(csp).isPresent());
        // with one step the initial solution is checked and returned
        Optional<Assignment<Variable, Integer>> result = new MinConflictsSolver<Variable, Integer>(1).solve(csp);
        Assert.assertTrue(result.isPresent());
        Assert.assertTrue(result.get().isSolution(csp));
    }

    @Test
    public void testMinConflictsWithNoStepsFailsOnAnUnsatisfiableCsp() {
        // A != B over a single value cannot be satisfied
        CSP<Variable, Integer> csp = twoVariables(Collections.singletonList(1), Collections.singletonList(1),
                (a, b) -> !a.equals(b));
        Assert.assertFalse(new MinConflictsSolver<Variable, Integer>(0).solve(csp).isPresent());
        Assert.assertFalse(new MinConflictsSolver<Variable, Integer>(100).solve(csp).isPresent());
    }

    @Test
    public void testMinConflictsReturnsAnInitialSolutionUnchanged() {
        // the start is already a solution: no variable is conflicted, so it is
        // returned at the first step, without any change
        CSP<Variable, Integer> csp = twoVariables(Arrays.asList(1, 2), Arrays.asList(1, 2), (a, b) -> !a.equals(b));
        Variable a = csp.getVariables().get(0);
        Variable b = csp.getVariables().get(1);
        Assignment<Variable, Integer> start = new Assignment<>();
        start.add(a, 2);
        start.add(b, 1);
        Optional<Assignment<Variable, Integer>> result = new MinConflictsSolver<Variable, Integer>(10).solve(csp,
                start);
        Assert.assertTrue(result.isPresent());
        Assert.assertEquals(2, (int) result.get().getValue(a));
        Assert.assertEquals(1, (int) result.get().getValue(b));
    }
    @Test
    public void testTreeCspSolverFailsOnAnEmptyDomain() {
        CSP<Variable, Integer> csp = twoVariables(Collections.emptyList(), ZERO_TO_FOUR, (a, b) -> !a.equals(b));
        Assert.assertFalse(new TreeCspSolver<Variable, Integer>().solve(csp).isPresent());
    }

    private static final String SOLVED_EASY1 =
            "483921657967345821251876493548132976729564138136798245372689514814253769695417382";

    @Test
    public void testAnAlreadySolvedSudokuIsKept() {
        SudokuCSP sudoku = new SudokuCSP(SOLVED_EASY1);
        Assert.assertEquals(81, sudoku.inferAssignment().getVariables().size());
        Assert.assertTrue(sudoku.inferAssignment().isSolution(sudoku));
        Optional<Assignment<Variable, Integer>> result = new FlexibleBacktrackingSolver<Variable, Integer>()
                .set(CspHeuristics.mrv()).set(new ForwardCheckingStrategy<>()).solve(sudoku);
        Assert.assertTrue(result.isPresent());
        for (int i = 0; i < 81; i++)
            Assert.assertEquals(Integer.valueOf(SOLVED_EASY1.charAt(i) - '0'),
                    result.get().getValue(SudokuCSP.cell(i / 9, i % 9)));
    }

    @Test
    public void testASudokuWithoutSolution() {
        // a second 3 in the first row of EASY1
        String grid = "3" + SudokuCSP.EASY1.substring(1);
        Assert.assertTrue(new AC3Strategy<Variable, Integer>().apply(new SudokuCSP(grid)).inconsistencyFound());
        Assert.assertFalse(new FlexibleBacktrackingSolver<Variable, Integer>().set(CspHeuristics.mrv())
                .set(new ForwardCheckingStrategy<>()).solve(new SudokuCSP(grid)).isPresent());
    }

    @Test
    public void testMrvKeepsTheOrderOnTiesAndSelectsASingleVariable() {
        CSP<Variable, Integer> csp = twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR, (a, b) -> true);
        // both domains have 5 values: both are kept, in their order
        Assert.assertEquals(Arrays.asList(A, B), CspHeuristics.<Variable, Integer>mrv().apply(csp, Arrays.asList(A, B)));
        Assert.assertEquals(Arrays.asList(B, A), CspHeuristics.<Variable, Integer>mrv().apply(csp, Arrays.asList(B, A)));
        Assert.assertEquals(Collections.singletonList(B),
                CspHeuristics.<Variable, Integer>mrv().apply(csp, Collections.singletonList(B)));
        // the least constraining values keep their order when they rule out as
        // many values of the neighbors
        Assignment<Variable, Integer> none = new Assignment<>();
        Assert.assertEquals(ZERO_TO_FOUR, CspHeuristics.<Variable, Integer>lcv().apply(csp, none, A));
    }

    @Test
    public void testForwardCheckingEmptiesTheDomainOfANeighbor() {
        // A = 1 rules out the only value of B
        CSP<Variable, Integer> csp = twoVariables(ZERO_TO_FOUR, Collections.singletonList(1), (a, b) -> !a.equals(b));
        Assignment<Variable, Integer> assignment = new Assignment<>();
        assignment.add(A, 1);
        Assert.assertTrue(new ForwardCheckingStrategy<Variable, Integer>().apply(csp, assignment, A)
                .inconsistencyFound());
        // a single variable has no neighbor to check
        CSP<Variable, Integer> single = new CSP<>(Collections.singletonList(A));
        single.setDomain(A, new Domain<>(ZERO_TO_FOUR));
        Assignment<Variable, Integer> a = new Assignment<>();
        a.add(A, 3);
        InferenceLog<Variable, Integer> log = new ForwardCheckingStrategy<Variable, Integer>().apply(single, a, A);
        Assert.assertFalse(log.inconsistencyFound());
        Assert.assertEquals(5, single.getDomain(A).size());
    }

    @Test
    public void testDomJUpKeepsTheQueueOrderOnTies() {
        // A and B have domains of the same size: the first arc in the queue
        CSP<Variable, Integer> csp = twoVariables(ZERO_TO_FOUR, ZERO_TO_FOUR, (a, b) -> true);
        Assert.assertEquals(0, ArcHeuristic.<Variable, Integer>domJUp().select(csp, Arrays.asList(B, A)));
        Assert.assertEquals(0, ArcHeuristic.<Variable, Integer>domJUp().select(csp, Arrays.asList(A, B)));
    }
}

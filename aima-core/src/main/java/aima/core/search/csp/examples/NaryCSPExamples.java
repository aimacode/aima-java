package aima.core.search.csp.examples;

import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryCSP;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * The n-ary CSPs of aima-python's csp.py: a small crossword whose variables are
 * the words (csp_crossword), and the cryptarithmetic puzzles TWO + TWO = FOUR
 * of Artificial Intelligence A Modern Approach (4th Edition): Figure 6.2
 * (two_two_four) and SEND + MORE = MONEY (send_more_money), where C1, C2, ...
 * are the carry digits of the columns.
 *
 * @author Donato Meoli
 */
public class NaryCSPExamples {

    /** The crossword whose variables are the words of its runs, which must meet at the shared cells. */
    public static NaryCSP<String> crossword() {
        NaryCSP<String> csp = new NaryCSP<>();
        csp.addVariable("one_across", "ant", "big", "bus", "car", "has");
        csp.addVariable("one_down", "book", "buys", "hold", "lane", "year");
        csp.addVariable("two_down", "ginger", "search", "symbol", "syntax");
        csp.addVariable("three_across", "book", "buys", "hold", "land", "year");
        csp.addVariable("four_across", "ant", "big", "bus", "car", "has");
        csp.addConstraint(meetAt("one_across", "one_down", 0, 0));
        csp.addConstraint(meetAt("one_across", "two_down", 2, 0));
        csp.addConstraint(meetAt("three_across", "two_down", 2, 2));
        csp.addConstraint(meetAt("three_across", "one_down", 0, 2));
        csp.addConstraint(meetAt("four_across", "two_down", 0, 4));
        return csp;
    }

    /** TWO + TWO = FOUR (Figure 6.2). */
    public static NaryCSP<Integer> twoTwoFour() {
        NaryCSP<Integer> csp = new NaryCSP<>();
        digits(csp, 1, "T", "F");
        digits(csp, 0, "W", "O", "U", "R");
        carries(csp, "C1", "C2", "C3");
        csp.addConstraint(constraint(NaryConstraint.allDiff(), "allDiff", "T", "F", "W", "O", "U", "R"));
        csp.addConstraint(constraint(v -> v.get(0) + v.get(0) == v.get(1) + 10 * v.get(2), "O+O=R+10*C1",
                "O", "R", "C1"));
        csp.addConstraint(constraint(v -> v.get(2) + v.get(0) + v.get(0) == v.get(1) + 10 * v.get(3),
                "C1+W+W=U+10*C2", "W", "U", "C1", "C2"));
        csp.addConstraint(constraint(v -> v.get(2) + v.get(0) + v.get(0) == v.get(1) + 10 * v.get(3),
                "C2+T+T=O+10*C3", "T", "O", "C2", "C3"));
        csp.addConstraint(constraint(v -> v.get(0).equals(v.get(1)), "F=C3", "F", "C3"));
        return csp;
    }

    /** SEND + MORE = MONEY. */
    public static NaryCSP<Integer> sendMoreMoney() {
        NaryCSP<Integer> csp = new NaryCSP<>();
        digits(csp, 1, "S", "M");
        digits(csp, 0, "E", "N", "D", "O", "R", "Y");
        carries(csp, "C1", "C2", "C3", "C4");
        csp.addConstraint(constraint(NaryConstraint.allDiff(), "allDiff", "S", "E", "N", "D", "M", "O", "R", "Y"));
        csp.addConstraint(constraint(v -> v.get(0) + v.get(1) == v.get(2) + 10 * v.get(3), "D+E=Y+10*C1",
                "D", "E", "Y", "C1"));
        csp.addConstraint(constraint(v -> v.get(3) + v.get(0) + v.get(1) == v.get(2) + 10 * v.get(4),
                "C1+N+R=E+10*C2", "N", "R", "E", "C1", "C2"));
        csp.addConstraint(constraint(v -> v.get(3) + v.get(0) + v.get(1) == v.get(2) + 10 * v.get(4),
                "C2+E+O=N+10*C3", "E", "O", "N", "C2", "C3"));
        csp.addConstraint(constraint(v -> v.get(3) + v.get(0) + v.get(1) == v.get(2) + 10 * v.get(4),
                "C3+S+M=O+10*C4", "S", "M", "O", "C3", "C4"));
        csp.addConstraint(constraint(v -> v.get(0).equals(v.get(1)), "M=C4", "M", "C4"));
        return csp;
    }

    private static NaryConstraint<Variable, String> meetAt(String word1, String word2, int p1, int p2) {
        return new NaryConstraint<>(Arrays.asList(new Variable(word1), new Variable(word2)),
                NaryConstraint.meetAt(p1, p2), "meetAt(" + p1 + "," + p2 + ")");
    }

    private static NaryConstraint<Variable, Integer> constraint(Predicate<List<Integer>> condition, String name,
                                                                String... scope) {
        return new NaryConstraint<>(Arrays.stream(scope).map(Variable::new).collect(Collectors.toList()),
                condition, name);
    }

    private static void digits(NaryCSP<Integer> csp, int from, String... names) {
        List<Integer> values = new ArrayList<>();
        for (int d = from; d < 10; d++)
            values.add(d);
        for (String name : names)
            csp.addVariable(new Variable(name), new Domain<>(values));
    }

    private static void carries(NaryCSP<Integer> csp, String... names) {
        for (String name : names)
            csp.addVariable(name, 0, 1);
    }
}

package aima.core.search.csp.examples;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryCSP;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.1.3.<br>
 * <br>
 * An n-ary CSP for a Kakuro puzzle (Kakuro in aima-python). Each cell "_" of
 * the grid is a variable, named "X&lt;row&gt;&lt;column&gt;" with two digits for
 * each, whose domain holds the digits from 1 to 9; "*" is a blocked cell and a
 * clue cell "down\right" gives the sums of the run of cells below it and of
 * the run on its right (either sum may be missing, as in "10\" or "\3"). The
 * digits of each run are all different (Alldiff) and add up to the clue.
 * {@link #KAKURO1} and {@link #KAKURO2} are of difficulty 0, {@link #KAKURO3}
 * of difficulty 1 and {@link #KAKURO4} of difficulty 2.
 *
 * @author Donato Meoli
 */
public class KakuroCSP extends NaryCSP<Integer> {

    public static final String[][] KAKURO1 = {
            {"*", "*", "*", "6\\", "3\\"},
            {"*", "4\\", "3\\3", "_", "_"},
            {"\\10", "_", "_", "_", "_"},
            {"\\3", "_", "_", "*", "*"},
    };

    public static final String[][] KAKURO2 = {
            {"*", "10\\", "13\\", "*"},
            {"\\3", "_", "_", "13\\"},
            {"\\12", "_", "_", "_"},
            {"\\21", "_", "_", "_"},
    };

    public static final String[][] KAKURO3 = {
            {"*", "17\\", "28\\", "*", "42\\", "22\\"},
            {"\\9", "_", "_", "31\\14", "_", "_"},
            {"\\20", "_", "_", "_", "_", "_"},
            {"*", "\\30", "_", "_", "_", "_"},
            {"*", "22\\24", "_", "_", "_", "*"},
            {"\\25", "_", "_", "_", "_", "11\\"},
            {"\\20", "_", "_", "_", "_", "_"},
            {"\\14", "_", "_", "\\17", "_", "_"},
    };

    public static final String[][] KAKURO4 = {
            {"*", "*", "*", "*", "*", "4\\", "24\\", "11\\", "*", "*", "*", "11\\", "17\\", "*", "*"},
            {"*", "*", "*", "17\\", "11\\12", "_", "_", "_", "*", "*", "24\\10", "_", "_", "11\\", "*"},
            {"*", "4\\", "16\\26", "_", "_", "_", "_", "_", "*", "\\20", "_", "_", "_", "_", "16\\"},
            {"\\20", "_", "_", "_", "_", "24\\13", "_", "_", "16\\", "\\12", "_", "_", "23\\10", "_", "_"},
            {"\\10", "_", "_", "24\\12", "_", "_", "16\\5", "_", "_", "16\\30", "_", "_", "_", "_", "_"},
            {"*", "*", "3\\26", "_", "_", "_", "_", "\\12", "_", "_", "4\\", "16\\14", "_", "_", "*"},
            {"*", "\\8", "_", "_", "\\15", "_", "_", "34\\26", "_", "_", "_", "_", "_", "*", "*"},
            {"*", "\\11", "_", "_", "3\\", "17\\", "\\14", "_", "_", "\\8", "_", "_", "7\\", "17\\", "*"},
            {"*", "*", "*", "23\\10", "_", "_", "3\\9", "_", "_", "4\\", "23\\", "\\13", "_", "_", "*"},
            {"*", "*", "10\\26", "_", "_", "_", "_", "_", "\\7", "_", "_", "30\\9", "_", "_", "*"},
            {"*", "17\\11", "_", "_", "11\\", "24\\8", "_", "_", "11\\21", "_", "_", "_", "_", "16\\", "17\\"},
            {"\\29", "_", "_", "_", "_", "_", "\\7", "_", "_", "23\\14", "_", "_", "3\\17", "_", "_"},
            {"\\10", "_", "_", "3\\10", "_", "_", "*", "\\8", "_", "_", "4\\25", "_", "_", "_", "_"},
            {"*", "\\16", "_", "_", "_", "_", "*", "\\23", "_", "_", "_", "_", "_", "*", "*"},
            {"*", "*", "\\6", "_", "_", "*", "*", "\\15", "_", "_", "_", "*", "*", "*", "*"},
    };

    private final String[][] puzzle;

    public KakuroCSP(String[][] puzzle) {
        this.puzzle = new String[puzzle.length][];
        for (int i = 0; i < puzzle.length; i++)
            this.puzzle[i] = puzzle[i].clone();
        Domain<Integer> digits = new Domain<>(1, 2, 3, 4, 5, 6, 7, 8, 9);
        for (int i = 0; i < puzzle.length; i++)
            for (int j = 0; j < puzzle[i].length; j++)
                if (puzzle[i][j].equals("_"))
                    addVariable(cell(i, j), digits);
        for (int i = 0; i < puzzle.length; i++) {
            for (int j = 0; j < puzzle[i].length; j++) {
                String element = puzzle[i][j];
                if (element.equals("_") || element.equals("*"))
                    continue;
                String[] sums = element.split("\\\\", -1);
                // down - column
                if (!sums[0].isEmpty()) {
                    List<Variable> run = new ArrayList<>();
                    for (int k = i + 1; k < puzzle.length && j < puzzle[k].length && puzzle[k][j].equals("_"); k++)
                        run.add(cell(k, j));
                    addRun(run, Integer.parseInt(sums[0]));
                }
                // right - line
                if (!sums[1].isEmpty()) {
                    List<Variable> run = new ArrayList<>();
                    for (int k = j + 1; k < puzzle[i].length && puzzle[i][k].equals("_"); k++)
                        run.add(cell(i, k));
                    addRun(run, Integer.parseInt(sums[1]));
                }
            }
        }
    }

    /** Returns the variable of the cell in the given row and column. */
    public static Variable cell(int row, int col) {
        return new Variable(String.format("X%02d%02d", row, col));
    }

    /** Returns the grid with the digits of the assignment, the clues, and '_' for the cells without a digit. */
    public String display(Assignment<Variable, Integer> assignment) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < puzzle.length; i++) {
            List<String> cells = new ArrayList<>();
            for (int j = 0; j < puzzle[i].length; j++) {
                String element = puzzle[i][j];
                if (element.equals("*")) {
                    cells.add("[*]");
                } else if (element.equals("_")) {
                    Integer digit = assignment.getValue(cell(i, j));
                    cells.add("[" + (digit != null ? digit.toString() : "_") + "]");
                } else {
                    cells.add(element);
                }
            }
            lines.add(String.join("\t", cells));
        }
        return String.join("\n", lines);
    }

    private void addRun(List<Variable> run, int sum) {
        addConstraint(new NaryConstraint<>(run, NaryConstraint.sum(sum), sum + "==sum"));
        addConstraint(new NaryConstraint<>(run, NaryConstraint.allDiff(), "allDiff"));
    }
}

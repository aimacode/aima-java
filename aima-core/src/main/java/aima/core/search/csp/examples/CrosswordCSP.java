package aima.core.search.csp.examples;

import aima.core.search.csp.Assignment;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryCSP;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.1.3.<br>
 * <br>
 * An n-ary CSP for a crossword puzzle (Crossword in aima-python, after Poole and
 * Mackworth, Artificial Intelligence: Foundations of Computational Agents,
 * chapter 4). The puzzle is a grid of rows where '_' marks a writable cell and
 * '*' a blocked one; each writable cell is a variable, named
 * "p&lt;column&gt;_&lt;row&gt;", whose domain holds the 26 lowercase letters, and
 * each maximal run of two or more cells, across or down, must spell one of the
 * words.
 *
 * @author Donato Meoli
 */
public class CrosswordCSP extends NaryCSP<String> {

    public static final List<String> CROSSWORD1 = Arrays.asList("___**", "_*_**", "____*", "_*_**", "**___", "**_**");

    public static final List<String> WORDS1 = Arrays.asList("ant", "big", "bus", "car", "has", "book", "buys",
            "hold", "lane", "year", "ginger", "search", "symbol", "syntax");

    private final List<String> puzzle;

    public CrosswordCSP(List<String> puzzle, Collection<String> words) {
        this.puzzle = new ArrayList<>(puzzle);
        List<String> letters = new ArrayList<>();
        for (char c = 'a'; c <= 'z'; c++)
            letters.add(String.valueOf(c));
        Domain<String> domain = new Domain<>(letters);
        for (int i = 0; i < puzzle.size(); i++)
            for (int j = 0; j < puzzle.get(i).length(); j++)
                if (puzzle.get(i).charAt(j) == '_')
                    addVariable(cell(i, j), domain);
        // the runs across
        for (int i = 0; i < puzzle.size(); i++) {
            List<Variable> scope = new ArrayList<>();
            for (int j = 0; j < puzzle.get(i).length(); j++) {
                if (puzzle.get(i).charAt(j) == '_')
                    scope.add(cell(i, j));
                else
                    addWord(scope, words);
            }
            addWord(scope, words);
        }
        // the runs down
        int width = puzzle.stream().mapToInt(String::length).max().orElse(0);
        for (int j = 0; j < width; j++) {
            List<Variable> scope = new ArrayList<>();
            for (int i = 0; i < puzzle.size(); i++) {
                if (j < puzzle.get(i).length() && puzzle.get(i).charAt(j) == '_')
                    scope.add(cell(i, j));
                else
                    addWord(scope, words);
            }
            addWord(scope, words);
        }
    }

    /**
     * Returns the variable of the cell in the given row and column; the
     * separator keeps the names distinct once the grid has ten or more rows or
     * columns.
     */
    public static Variable cell(int row, int col) {
        return new Variable("p" + col + "_" + row);
    }

    /** Returns the grid with the letters of the assignment, uppercase, and '_' for the cells without one. */
    public String display(Assignment<Variable, String> assignment) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < puzzle.size(); i++) {
            List<String> cells = new ArrayList<>();
            for (int j = 0; j < puzzle.get(i).length(); j++) {
                if (puzzle.get(i).charAt(j) == '*') {
                    cells.add("[*]");
                } else {
                    String letter = assignment.getValue(cell(i, j));
                    cells.add("[" + (letter != null ? letter.toUpperCase() : "_") + "]");
                }
            }
            lines.add(String.join(" ", cells));
        }
        return String.join("\n", lines);
    }

    /** Adds the word constraint of a run of two or more cells, and clears it. */
    private void addWord(List<Variable> scope, Collection<String> words) {
        if (scope.size() > 1)
            addConstraint(new NaryConstraint<>(scope, NaryConstraint.isWord(words), "isWord"));
        scope.clear();
    }
}

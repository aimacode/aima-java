package aima.core.search.csp;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.1.3.<br>
 * <br>
 * A constraint given by its scope, a tuple of variables, and a condition, a
 * predicate on the list of their values. The scope can hold any number of
 * variables, so that the constraint can be unary, binary or global (e.g., the
 * Alldiff constraint); as the other constraints of this package, it is
 * satisfied by an assignment which leaves some variable of the scope
 * unassigned. This is the Constraint class of aima-python's csp.py, which
 * comes from the n-ary CSPs of Poole and Mackworth, Artificial Intelligence:
 * Foundations of Computational Agents, chapter 4. The static methods give the
 * conditions of the n-ary constraints of aima-python (all_diff_constraint,
 * is_word_constraint, meet_at_constraint, adjacent_constraint, sum_constraint,
 * is_constraint and ne_constraint).
 *
 * @param <VAR> Type which is used to represent variables
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public class NaryConstraint<VAR extends Variable, VAL> implements Constraint<VAR, VAL> {

    private final List<VAR> scope;
    private final Predicate<List<VAL>> condition;
    private final String name;

    public NaryConstraint(List<VAR> scope, Predicate<List<VAL>> condition, String name) {
        this.scope = new ArrayList<>(scope);
        this.condition = condition;
        this.name = name;
    }

    public NaryConstraint(List<VAR> scope, Predicate<List<VAL>> condition) {
        this(scope, condition, "condition");
    }

    @Override
    public List<VAR> getScope() {
        return scope;
    }

    /**
     * Returns the value of the condition for the values of the scope; all the
     * variables of the scope must be assigned.
     */
    public boolean holds(Assignment<VAR, VAL> assignment) {
        List<VAL> values = new ArrayList<>(scope.size());
        for (VAR var : scope) {
            VAL value = assignment.getValue(var);
            if (value == null)
                throw new IllegalArgumentException("Variable " + var + " is not assigned.");
            values.add(value);
        }
        return condition.test(values);
    }

    @Override
    public boolean isSatisfiedWith(Assignment<VAR, VAL> assignment) {
        List<VAL> values = new ArrayList<>(scope.size());
        for (VAR var : scope) {
            VAL value = assignment.getValue(var);
            if (value == null)
                return true;
            values.add(value);
        }
        return condition.test(values);
    }

    @Override
    public String toString() {
        return name + "(" + scope.stream().map(Object::toString).collect(Collectors.joining(", ")) + ")";
    }

    /** True if all the values are different (the Alldiff constraint of Section 6.1.3). */
    public static <VAL> Predicate<List<VAL>> allDiff() {
        return values -> new HashSet<>(values).size() == values.size();
    }

    /** True if the letters, concatenated, form one of the words. */
    public static Predicate<List<String>> isWord(Collection<String> words) {
        HashSet<String> wordSet = new HashSet<>(words);
        return letters -> wordSet.contains(String.join("", letters));
    }

    /** True if the two words meet at the positions p1 and p2, i.e., they have the same letter there. */
    public static Predicate<List<String>> meetAt(int p1, int p2) {
        return w -> w.get(0).charAt(p1) == w.get(1).charAt(p2);
    }

    /** True if the two values are adjacent numbers. */
    public static Predicate<List<Integer>> adjacent() {
        return values -> Math.abs(values.get(0) - values.get(1)) == 1;
    }

    /** True if the sum of the values is n. */
    public static Predicate<List<Integer>> sum(int n) {
        return values -> values.stream().mapToInt(Integer::intValue).sum() == n;
    }

    /** True if the (single) value is equal to val; is_constraint in aima-python. */
    public static <VAL> Predicate<List<VAL>> equalTo(VAL val) {
        return values -> Objects.equals(values.get(0), val);
    }

    /** True if the (single) value is not equal to val; ne_constraint in aima-python. */
    public static <VAL> Predicate<List<VAL>> notEqualTo(VAL val) {
        return values -> !Objects.equals(values.get(0), val);
    }
}

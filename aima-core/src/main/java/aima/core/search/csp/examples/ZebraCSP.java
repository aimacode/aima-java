package aima.core.search.csp.examples;

import aima.core.search.csp.CSP;
import aima.core.search.csp.Domain;
import aima.core.search.csp.NaryConstraint;
import aima.core.search.csp.Variable;

import java.util.Arrays;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): the Zebra puzzle of
 * the exercises of chapter 6.<br>
 * <br>
 * The Zebra puzzle (Zebra in aima-python): five houses in a row, numbered from
 * 1 to 5, have each a different color and are inhabited by people of different
 * nationalities, with different pets, drinks and cigarettes. Each attribute
 * value is a variable whose value is its house; the values of the same
 * attribute are in different houses, and the clues of the puzzle are binary
 * constraints (the Norwegian lives in the first house and milk is drunk in the
 * middle one, which restricts their domains). Who owns the zebra, and who
 * drinks water?
 *
 * @author Donato Meoli
 */
public class ZebraCSP extends CSP<Variable, Integer> {

    public static final List<String> COLORS = Arrays.asList("Red", "Yellow", "Blue", "Green", "Ivory");
    public static final List<String> PETS = Arrays.asList("Dog", "Fox", "Snails", "Horse", "Zebra");
    public static final List<String> DRINKS = Arrays.asList("OJ", "Tea", "Coffee", "Milk", "Water");
    public static final List<String> COUNTRIES =
            Arrays.asList("Englishman", "Spaniard", "Norwegian", "Ukrainian", "Japanese");
    public static final List<String> SMOKES =
            Arrays.asList("Kools", "Chesterfields", "Winston", "LuckyStrike", "Parliaments");

    public ZebraCSP() {
        Domain<Integer> houses = new Domain<>(1, 2, 3, 4, 5);
        for (List<String> type : Arrays.asList(COLORS, PETS, DRINKS, COUNTRIES, SMOKES)) {
            for (String name : type) {
                addVariable(new Variable(name));
                setDomain(new Variable(name), houses);
            }
            for (int i = 0; i < type.size(); i++)
                for (int j = i + 1; j < type.size(); j++)
                    addConstraint(new NotEqualConstraint<>(new Variable(type.get(i)), new Variable(type.get(j))));
        }
        setDomain(new Variable("Norwegian"), new Domain<>(1));
        setDomain(new Variable("Milk"), new Domain<>(3));
        same("Englishman", "Red");
        same("Spaniard", "Dog");
        nextTo("Chesterfields", "Fox");
        nextTo("Norwegian", "Blue");
        same("Kools", "Yellow");
        same("Winston", "Snails");
        same("LuckyStrike", "OJ");
        same("Ukrainian", "Tea");
        same("Japanese", "Parliaments");
        nextTo("Kools", "Horse");
        same("Coffee", "Green");
        addConstraint(new NaryConstraint<>(scope("Green", "Ivory"), v -> v.get(0) - 1 == v.get(1), "rightOf"));
    }

    private void same(String a, String b) {
        addConstraint(new NaryConstraint<>(scope(a, b), v -> v.get(0).equals(v.get(1)), "same"));
    }

    private void nextTo(String a, String b) {
        addConstraint(new NaryConstraint<>(scope(a, b), NaryConstraint.adjacent(), "nextTo"));
    }

    private static List<Variable> scope(String a, String b) {
        return Arrays.asList(new Variable(a), new Variable(b));
    }
}

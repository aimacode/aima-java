package aima.core.search.csp;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 6.1.3.<br>
 * <br>
 * An n-ary CSP, i.e., a CSP whose constraints, typically
 * {@link NaryConstraint}s, can have any number of variables in their scope.
 * Since {@link CSP} already holds constraints of any arity, this class only
 * adds a public way to declare the variables with their domains, and the
 * consistency test of aima-python's NaryCSP (after Poole and Mackworth,
 * Artificial Intelligence: Foundations of Computational Agents, chapter 4).
 *
 * @param <VAL> Type which is used to represent the values in the domains
 *
 * @author Donato Meoli
 */
public class NaryCSP<VAL> extends CSP<Variable, VAL> {

    /** Adds a variable with its domain. */
    public void addVariable(Variable var, Domain<VAL> domain) {
        addVariable(var);
        setDomain(var, domain);
    }

    /** Adds a variable with its domain. */
    @SafeVarargs
    public final void addVariable(String name, VAL... domain) {
        addVariable(new Variable(name), new Domain<>(domain));
    }

    /**
     * Returns true if all the constraints whose scope is assigned hold for the
     * assignment.
     */
    public boolean consistent(Assignment<Variable, VAL> assignment) {
        return assignment.isConsistent(getConstraints());
    }
}

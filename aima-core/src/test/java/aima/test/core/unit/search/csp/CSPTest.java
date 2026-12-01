package aima.test.core.unit.search.csp;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import aima.core.search.csp.CSP;
import aima.core.search.csp.Constraint;
import aima.core.search.csp.Domain;
import aima.core.search.csp.Variable;
import aima.core.search.csp.examples.NotEqualConstraint;

/**
 * @author Ruediger Lunde
 */
public class CSPTest {
	private static final Variable X = new Variable("x");
	private static final Variable Y = new Variable("y");
	private static final Variable Z = new Variable("z");

	private static final Constraint<Variable, String> C1 = new NotEqualConstraint<>(X, Y);
	private static final Constraint<Variable, String> C2 = new NotEqualConstraint<>(X, Y);

	private Domain<String> colors;
	private Domain<String> animals;

	private List<Variable> variables;

	@Before
	public void setUp() {
		variables = new ArrayList<>();
		variables.add(X);
		variables.add(Y);
		variables.add(Z);
		colors = new Domain<>("red", "green", "blue");
		animals = new Domain<>("cat", "dog");
	}

	@Test
	public void testConstraintNetwork() {
		CSP<Variable, String> csp = new CSP<>(variables);
		csp.addConstraint(C1);
		csp.addConstraint(C2);
		Assert.assertNotNull(csp.getConstraints());
		Assert.assertEquals(2, csp.getConstraints().size());
		Assert.assertNotNull(csp.getConstraints(X));
		Assert.assertEquals(2, csp.getConstraints(X).size());
		Assert.assertNotNull(csp.getConstraints(Y));
		Assert.assertEquals(2, csp.getConstraints(Y).size());
		Assert.assertNotNull(csp.getConstraints(Z));
		Assert.assertEquals(0, csp.getConstraints(Z).size());
	}

	@Test
	public void testDomainChanges() {
		Domain<String> colors2 = new Domain<>(colors.asList());
		Assert.assertEquals(colors, colors2);

		CSP<Variable, String> csp = new CSP<>(variables);
		csp.addConstraint(C1);
		Assert.assertNotNull(csp.getDomain(X));
		Assert.assertEquals(0, csp.getDomain(X).size());
		Assert.assertNotNull(csp.getConstraints(X));

		csp.setDomain(X, colors);
		Assert.assertEquals(colors, csp.getDomain(X));
		Assert.assertEquals(3, csp.getDomain(X).size());
		Assert.assertEquals("red", csp.getDomain(X).get(0));

		CSP<Variable, String> cspCopy = csp.copyDomains();
		Assert.assertNotNull(cspCopy.getDomain(X));
		Assert.assertEquals(3, cspCopy.getDomain(X).size());
		Assert.assertEquals("red", cspCopy.getDomain(X).get(0));
		Assert.assertNotNull(cspCopy.getDomain(Y));
		Assert.assertEquals(0, cspCopy.getDomain(Y).size());
		Assert.assertNotNull(cspCopy.getConstraints(X));
		Assert.assertEquals(C1, cspCopy.getConstraints(X).get(0));

		cspCopy.removeValueFromDomain(X, "red");
		Assert.assertEquals(2, cspCopy.getDomain(X).size());
		Assert.assertEquals("green", cspCopy.getDomain(X).get(0));
		Assert.assertEquals(3, csp.getDomain(X).size());
		Assert.assertEquals("red", csp.getDomain(X).get(0));

		cspCopy.setDomain(X, animals);
		Assert.assertEquals(2, cspCopy.getDomain(X).size());
		Assert.assertEquals("cat", cspCopy.getDomain(X).get(0));
		Assert.assertEquals(3, csp.getDomain(X).size());
		Assert.assertEquals("red", csp.getDomain(X).get(0));
	}

	// edge cases

	@Test
	public void testVariableWithoutConstraints() {
		CSP<Variable, String> csp = new CSP<>(variables);
		Assert.assertTrue(csp.getConstraints(Z).isEmpty());
		Assert.assertTrue(csp.getConstraints().isEmpty());
	}

	@Test
	public void testCopyDomainsIsIndependent() {
		CSP<Variable, String> csp = new CSP<>(variables);
		csp.setDomain(X, colors);
		CSP<Variable, String> copy = csp.copyDomains();
		copy.removeValueFromDomain(X, "red");
		Assert.assertEquals(3, csp.getDomain(X).size());
		Assert.assertEquals(2, copy.getDomain(X).size());
	}

	@Test
	public void testSingletonDomainsGiveTheInferredAssignment() {
		CSP<Variable, String> csp = new CSP<>(variables);
		csp.setDomain(X, new Domain<>("red"));
		csp.setDomain(Y, animals);
		csp.setDomain(Z, new Domain<>("blue"));
		Assert.assertEquals(2, csp.inferAssignment().getVariables().size());
	}
}

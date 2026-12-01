package aima.core.learning.neural;

/**
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 * 
 */
public interface ActivationFunction {
	double activation(double parameter);

	double deriv(double parameter);
}

package aima.core.learning.neural;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1 (3rd
 * Edition: Section 18.7).<br>
 * <br>
 * The rectified linear unit g(x) = max(0, x), with g'(x) = 1 for x &gt; 0 and
 * 0 otherwise.
 *
 * @author Donato Meoli
 */
public class ReLUActivationFunction implements ActivationFunction {

	@Override
	public double activation(double parameter) {
		return Math.max(0, parameter);
	}

	@Override
	public double deriv(double parameter) {
		return parameter > 0 ? 1 : 0;
	}
}

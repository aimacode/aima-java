package aima.core.learning.neural;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1 (3rd
 * Edition: Section 18.7).<br>
 * <br>
 * The hyperbolic tangent g(x) = tanh(x), with g'(x) = 1 - g(x)<sup>2</sup>.
 *
 * @author Donato Meoli
 */
public class TanhActivationFunction implements ActivationFunction {

	@Override
	public double activation(double parameter) {
		return Math.tanh(parameter);
	}

	@Override
	public double deriv(double parameter) {
		double g = Math.tanh(parameter);
		return 1 - g * g;
	}
}

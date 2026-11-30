package aima.core.learning.neural;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1 (3rd
 * Edition: Section 18.7).<br>
 * <br>
 * The softplus g(x) = log(1 + e<sup>x</sup>), a smooth version of the ReLU,
 * whose derivative is the logistic function 1 / (1 + e<sup>-x</sup>).
 *
 * @author Donato Meoli
 */
public class SoftPlusActivationFunction implements ActivationFunction {

	@Override
	public double activation(double parameter) {
		return Math.log1p(Math.exp(parameter));
	}

	@Override
	public double deriv(double parameter) {
		return 1 / (1 + Math.exp(-parameter));
	}
}

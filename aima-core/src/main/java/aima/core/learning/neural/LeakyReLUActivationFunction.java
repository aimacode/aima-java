package aima.core.learning.neural;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1 (3rd
 * Edition: Section 18.7).<br>
 * <br>
 * The leaky ReLU g(x) = x if x &gt; 0, alpha x otherwise.
 *
 * @author Donato Meoli
 */
public class LeakyReLUActivationFunction implements ActivationFunction {

	private final double alpha;

	public LeakyReLUActivationFunction() {
		this(0.01);
	}

	public LeakyReLUActivationFunction(double alpha) {
		this.alpha = alpha;
	}

	public double getAlpha() {
		return alpha;
	}

	@Override
	public double activation(double parameter) {
		return parameter > 0 ? parameter : alpha * parameter;
	}

	@Override
	public double deriv(double parameter) {
		return parameter > 0 ? 1 : alpha;
	}

	@Override
	public boolean equals(Object o) {
		return o != null && getClass() == o.getClass() && alpha == ((LeakyReLUActivationFunction) o).alpha;
	}

	@Override
	public int hashCode() {
		return Double.hashCode(alpha);
	}

	@Override
	public String toString() {
		return "LeakyReLUActivationFunction(" + alpha + ")";
	}
}

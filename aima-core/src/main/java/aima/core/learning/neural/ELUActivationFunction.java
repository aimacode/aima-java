package aima.core.learning.neural;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.1 (3rd
 * Edition: Section 18.7).<br>
 * <br>
 * The exponential linear unit g(x) = x if x &gt; 0, alpha (e<sup>x</sup> - 1)
 * otherwise, with g'(x) = alpha e<sup>x</sup> for x &le; 0.
 *
 * @author Donato Meoli
 */
public class ELUActivationFunction implements ActivationFunction {

	private final double alpha;

	public ELUActivationFunction() {
		this(0.01);
	}

	public ELUActivationFunction(double alpha) {
		this.alpha = alpha;
	}

	public double getAlpha() {
		return alpha;
	}

	@Override
	public double activation(double parameter) {
		return parameter > 0 ? parameter : alpha * (Math.exp(parameter) - 1);
	}

	@Override
	public double deriv(double parameter) {
		return parameter > 0 ? 1 : alpha * Math.exp(parameter);
	}

	@Override
	public boolean equals(Object o) {
		return o != null && getClass() == o.getClass() && alpha == ((ELUActivationFunction) o).alpha;
	}

	@Override
	public int hashCode() {
		return Double.hashCode(alpha);
	}

	@Override
	public String toString() {
		return "ELUActivationFunction(" + alpha + ")";
	}
}

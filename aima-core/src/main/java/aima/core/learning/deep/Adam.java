package aima.core.learning.deep;

import java.util.Random;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 21.4.<br>
 * <br>
 * The Adam optimizer: it keeps the decaying averages s of the gradients and r
 * of their squares, corrects their bias, s' = s / (1 -
 * &rho;<sub>1</sub><sup>t</sup>) and r' = r / (1 -
 * &rho;<sub>2</sub><sup>t</sup>), and moves each weight by -&alpha; s' /
 * (&radic;r' + &delta;).
 *
 * @author Donato Meoli
 */
public class Adam extends Optimizer {

	private final double rho1;
	private final double rho2;
	private final double delta;
	private double[][][] s;
	private double[][][] r;
	private int t;

	public Adam() {
		this(0.001, 1000, 1, new Random(0));
	}

	public Adam(double learningRate, int epochs, int batchSize, Random random) {
		this(learningRate, epochs, batchSize, 0.9, 0.999, 1e-8, random);
	}

	public Adam(double learningRate, int epochs, int batchSize, double rho1, double rho2, double delta,
			Random random) {
		super(learningRate, epochs, batchSize, random);
		this.rho1 = rho1;
		this.rho2 = rho2;
		this.delta = delta;
	}

	@Override
	protected void reset(DenseNetwork net) {
		s = net.zeros();
		r = net.zeros();
		t = 0;
	}

	@Override
	protected void step(DenseNetwork net, double[][][] gradients) {
		t++;
		for (int l = 0; l < gradients.length; l++) {
			double[][] w = net.getLayers().get(l).getWeights();
			for (int j = 0; j < w.length; j++) {
				for (int i = 0; i < w[j].length; i++) {
					double g = gradients[l][j][i];
					s[l][j][i] = rho1 * s[l][j][i] + (1 - rho1) * g;
					r[l][j][i] = rho2 * r[l][j][i] + (1 - rho2) * g * g;
					double sHat = s[l][j][i] / (1 - Math.pow(rho1, t));
					double rHat = r[l][j][i] / (1 - Math.pow(rho2, t));
					w[j][i] -= learningRate * sHat / (Math.sqrt(rHat) + delta);
				}
			}
		}
	}
}

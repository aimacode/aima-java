package aima.core.learning.learners;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.learning.framework.WeightedLearner;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.8.3 (3rd
 * Edition: page 749, footnote 14).<br>
 * <br>
 * Turns a learner of unweighted examples into a weighted learner, as ADABOOST
 * needs: the training set is replicated, each example in proportion to its
 * weight, the fractions being filled by a weighted random sample
 * (WeightedLearner and WEIGHTED-REPLICATE of aima-python).
 *
 * @author Donato Meoli
 */
public class ReplicatedWeightedLearner implements WeightedLearner {

	private final Learner learner;
	private final Random random;

	public ReplicatedWeightedLearner(Learner learner) {
		this(learner, new Random(0));
	}

	public ReplicatedWeightedLearner(Learner learner, Random random) {
		this.learner = learner;
		this.random = random;
	}

	@Override
	public void train(DataSet ds) {
		learner.train(ds);
	}

	@Override
	public void train(DataSet ds, double[] w) {
		List<Double> weights = new ArrayList<>();
		for (double v : w) {
			weights.add(v);
		}
		DataSet replicated = ds.emptyDataSet();
		for (Example e : weightedReplicate(ds.examples, weights, ds.size(), random)) {
			replicated.add(e);
		}
		learner.train(replicated);
	}

	@Override
	public String predict(Example e) {
		return learner.predict(e);
	}

	@Override
	public int[] test(DataSet ds) {
		return learner.test(ds);
	}

	/**
	 * @return n elements of the sequence, each repeated in proportion to its
	 *         weight, the fractions filled by a sample with replacement
	 *         weighted by them.
	 */
	public static <T> List<T> weightedReplicate(List<T> seq, List<Double> weights, int n, Random random) {
		double total = 0;
		for (double w : weights) {
			total += w;
		}
		List<T> result = new ArrayList<>();
		double[] fractions = new double[seq.size()];
		double fractionTotal = 0;
		for (int i = 0; i < seq.size(); i++) {
			double share = weights.get(i) / total * n;
			// a share within rounding of an integer is that integer
			int whole = (int) Math.floor(share + 1e-9);
			fractions[i] = Math.max(0, share - whole);
			fractionTotal += fractions[i];
			for (int k = 0; k < whole; k++) {
				result.add(seq.get(i));
			}
		}
		int missing = n - result.size();
		for (int k = 0; k < missing; k++) {
			double r = random.nextDouble() * fractionTotal;
			int i = 0;
			while (i < seq.size() - 1 && r >= fractions[i]) {
				r -= fractions[i];
				i++;
			}
			result.add(seq.get(i));
		}
		return result;
	}

	@Override
	public String toString() {
		return "ReplicatedWeightedLearner(" + learner + ")";
	}
}

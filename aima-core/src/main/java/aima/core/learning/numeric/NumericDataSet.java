package aima.core.learning.numeric;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.Example;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Chapter 19 (3rd
 * Edition: Chapter 18).<br>
 * <br>
 * A data set of examples with numeric attributes, the input vectors
 * x<sub>j</sub>, and a target y<sub>j</sub>, a class name for classification
 * or a number written as a string for regression. It is the view, for the
 * learners that compute with the values of the attributes (nearest neighbors,
 * linear models, support vector machines, neural networks), of a
 * {@link DataSet} of the learning framework whose input attributes are
 * numeric: {@link #fromDataSet(DataSet)} builds it from one.
 *
 * @author Donato Meoli
 */
public class NumericDataSet {

	private final List<double[]> inputs = new ArrayList<>();
	private final List<String> targets = new ArrayList<>();

	public NumericDataSet() {
	}

	public NumericDataSet(List<double[]> inputs, List<String> targets) {
		if (inputs.size() != targets.size()) {
			throw new IllegalArgumentException("There must be one target for each input.");
		}
		this.inputs.addAll(inputs);
		this.targets.addAll(targets);
	}

	/**
	 * @return the examples of the data set, the input vector made of the
	 *         numeric values of the non-target attributes, in the order of the
	 *         specification, and the target its value as a string.
	 */
	public static NumericDataSet fromDataSet(DataSet ds) {
		List<String> attributes = ds.getNonTargetAttributes();
		NumericDataSet nds = new NumericDataSet();
		for (Example e : ds.examples) {
			nds.add(toInput(e, attributes), e.targetValue());
		}
		return nds;
	}

	/**
	 * @return the vector of the numeric values of the attributes of the
	 *         example.
	 */
	public static double[] toInput(Example e, List<String> attributes) {
		double[] x = new double[attributes.size()];
		for (int i = 0; i < x.length; i++) {
			x[i] = e.getAttributeValueAsDouble(attributes.get(i));
		}
		return x;
	}

	/**
	 * Parses lines of comma separated values, the last one being the target;
	 * blank lines are skipped.
	 */
	public static NumericDataSet parseCsv(List<String> lines) {
		NumericDataSet ds = new NumericDataSet();
		for (String line : lines) {
			if (line.trim().isEmpty()) {
				continue;
			}
			String[] fields = line.split(",");
			double[] x = new double[fields.length - 1];
			for (int i = 0; i < x.length; i++) {
				x[i] = Double.parseDouble(fields[i].trim());
			}
			ds.add(x, fields[fields.length - 1].trim());
		}
		return ds;
	}

	/**
	 * The iris data of Fisher, read by {@link DataSetFactory#getIrisDataSet()}:
	 * the length and width of the sepal and of the petal of 150 flowers, and
	 * their species, setosa, versicolor or virginica.
	 */
	public static NumericDataSet getIrisDataSet() {
		try {
			return fromDataSet(DataSetFactory.getIrisDataSet());
		} catch (Exception e) {
			throw new IllegalStateException("Unable to read the iris data set.", e);
		}
	}

	public void add(double[] input, String target) {
		inputs.add(input);
		targets.add(target);
	}

	public int size() {
		return inputs.size();
	}

	public int inputSize() {
		return inputs.isEmpty() ? 0 : inputs.get(0).length;
	}

	public double[] getInput(int i) {
		return inputs.get(i);
	}

	public String getTarget(int i) {
		return targets.get(i);
	}

	/**
	 * @return the target of the example as a number, for regression.
	 */
	public double getTargetValue(int i) {
		return Double.parseDouble(targets.get(i));
	}

	/**
	 * @return the distinct targets, in the order of their first occurrence.
	 */
	public List<String> getClasses() {
		return new ArrayList<>(new LinkedHashSet<>(targets));
	}

	/**
	 * @return the examples of the indexes, in their order.
	 */
	public NumericDataSet subset(int... indexes) {
		NumericDataSet ds = new NumericDataSet();
		for (int i : indexes) {
			ds.add(inputs.get(i), targets.get(i));
		}
		return ds;
	}

	/**
	 * @return the fraction of the examples whose target is not the one
	 *         predicted by the learner (ERR-RATIO of aima-python).
	 */
	public double errorRatio(NumericLearner learner) {
		if (size() == 0) {
			return 0;
		}
		int wrong = 0;
		for (int i = 0; i < size(); i++) {
			if (!learner.predict(inputs.get(i)).equals(targets.get(i))) {
				wrong++;
			}
		}
		return (double) wrong / size();
	}

	/**
	 * @return the fraction of the predictions equal to the true values.
	 */
	public static double accuracyScore(List<String> predicted, List<String> truth) {
		if (predicted.size() != truth.size()) {
			throw new IllegalArgumentException("The two lists must have the same size.");
		}
		int right = 0;
		for (int i = 0; i < truth.size(); i++) {
			if (predicted.get(i).equals(truth.get(i))) {
				right++;
			}
		}
		return (double) right / truth.size();
	}

	/**
	 * @return the coefficient of determination R<sup>2</sup> = 1 -
	 *         &Sigma; (y - &#375;)<sup>2</sup> / &Sigma; (y -
	 *         &#563;)<sup>2</sup> of the predictions.
	 */
	public static double r2Score(double[] predicted, double[] truth) {
		if (predicted.length != truth.length) {
			throw new IllegalArgumentException("The two arrays must have the same size.");
		}
		double mean = Arrays.stream(truth).average().orElse(0);
		double residual = 0;
		double total = 0;
		for (int i = 0; i < truth.length; i++) {
			residual += (truth[i] - predicted[i]) * (truth[i] - predicted[i]);
			total += (truth[i] - mean) * (truth[i] - mean);
		}
		return 1 - residual / total;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		NumericDataSet other = (NumericDataSet) o;
		if (size() != other.size()) {
			return false;
		}
		for (int i = 0; i < size(); i++) {
			if (!targets.get(i).equals(other.targets.get(i)) || !Arrays.equals(inputs.get(i), other.inputs.get(i))) {
				return false;
			}
		}
		return true;
	}

	@Override
	public int hashCode() {
		int hashCode = 17;
		for (int i = 0; i < size(); i++) {
			hashCode = 37 * hashCode + Objects.hash(targets.get(i), Arrays.hashCode(inputs.get(i)));
		}
		return hashCode;
	}

	@Override
	public String toString() {
		return "NumericDataSet(" + size() + " examples, " + inputSize() + " inputs)";
	}
}

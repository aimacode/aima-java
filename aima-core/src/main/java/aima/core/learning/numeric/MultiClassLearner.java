package aima.core.learning.numeric;

import java.util.ArrayList;
import java.util.List;

/**
 * Artificial Intelligence A Modern Approach (4th Edition): Section 19.7.5 (3rd
 * Edition: Section 18.9).<br>
 * <br>
 * Turns the binary support vector classifier into a classifier of many
 * classes, one-vs-rest (a classifier for each class against the others, the
 * class of largest score winning) or one-vs-one (a classifier for each pair of
 * classes, the class with most votes winning).
 *
 * @author Donato Meoli
 */
public class MultiClassLearner implements NumericLearner {

	private final SVC prototype;
	private final boolean oneVsRest;
	private List<String> classes;
	private final List<SVC> classifiers = new ArrayList<>();

	public MultiClassLearner(SVC prototype) {
		this(prototype, true);
	}

	public MultiClassLearner(SVC prototype, boolean oneVsRest) {
		this.prototype = prototype;
		this.oneVsRest = oneVsRest;
	}

	@Override
	public void train(NumericDataSet ds) {
		classes = ds.getClasses();
		classifiers.clear();
		if (oneVsRest) {
			List<double[]> X = new ArrayList<>();
			for (int j = 0; j < ds.size(); j++) {
				X.add(ds.getInput(j));
			}
			for (String c : classes) {
				List<Double> y = new ArrayList<>();
				for (int j = 0; j < ds.size(); j++) {
					y.add(ds.getTarget(j).equals(c) ? 1.0 : -1.0);
				}
				classifiers.add(prototype.copy().fit(X, y));
			}
		} else {
			for (int i = 0; i < classes.size(); i++) {
				for (int k = i + 1; k < classes.size(); k++) {
					List<double[]> X = new ArrayList<>();
					List<Double> y = new ArrayList<>();
					for (int j = 0; j < ds.size(); j++) {
						String t = ds.getTarget(j);
						if (t.equals(classes.get(i)) || t.equals(classes.get(k))) {
							X.add(ds.getInput(j));
							y.add(t.equals(classes.get(k)) ? 1.0 : -1.0);
						}
					}
					classifiers.add(prototype.copy().fit(X, y));
				}
			}
		}
	}

	@Override
	public String predict(double[] x) {
		double[] score = new double[classes.size()];
		if (oneVsRest) {
			for (int c = 0; c < classes.size(); c++) {
				score[c] = classifiers.get(c).predictScore(x);
			}
		} else {
			int id = 0;
			for (int i = 0; i < classes.size(); i++) {
				for (int k = i + 1; k < classes.size(); k++) {
					double r = classifiers.get(id++).predictScore(x);
					if (r < 0) {
						score[i]++;
					} else if (r > 0) {
						score[k]++;
					}
				}
			}
		}
		int best = 0;
		for (int c = 1; c < classes.size(); c++) {
			if (score[c] > score[best]) {
				best = c;
			}
		}
		return classes.get(best);
	}

	@Override
	public String toString() {
		return "MultiClassLearner(" + (oneVsRest ? "ovr" : "ovo") + ")";
	}
}

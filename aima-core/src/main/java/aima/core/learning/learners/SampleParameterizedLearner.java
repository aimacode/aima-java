package aima.core.learning.learners;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;

/**
 * This class is created just for the testing of cross validation wrapper.
 * It does not implement any kind of listener: its test results alternate
 * between the training set (10 examples, max(0, 6 - size) of them wrong, so
 * that the training error vanishes at size 6) and the validation set (10
 * examples, |size - 3| + 1 of them wrong, so that size 3 is the best).
 *
 * @author Samagra Sharma
 */
public class SampleParameterizedLearner implements Learner {
    int parameterSize;
    boolean alpha = true;

    @Override
    public void train(DataSet ds) {

    }

    public int getParameterSize() {
        return parameterSize;
    }

    public void train(int size, DataSet dataSet) {
        parameterSize = size;
        train(dataSet);
    }

    @Override
    public String predict(Example e) {
        return null;
    }

    @Override
    public int[] test(DataSet ds) {
        int wrong = alpha ? Math.max(0, 6 - parameterSize) : Math.abs(parameterSize - 3) + 1;
        alpha = !alpha;
        return new int[] { 10 - wrong, wrong };
    }
}

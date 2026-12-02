package aima.core.learning.inductive;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.Example;
import aima.core.learning.framework.Learner;
import aima.core.learning.learners.SampleParameterizedLearner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Artificial Intelligence A Modern Approach (3rd Edition): Figure 10.9 page
 * </br>
 *
 * <pre>
 *     function CROSS-VALIDATION-WRAPPER(Learner, k, examples) returns a hypothesis
 *  local variables: errT, an array, indexed by size, storing training-set error rates
 *         errV, an array, indexed by size, storing validation-set error rates
 *  for size = 1 to ∞ do
 *    errT[size], errV[size] ← CROSS-VALIDATION(Learner, size, k, examples)
 *    if errT has converged then do
 *      best_size ← the value of size with minimum errV[size]
 *      return Learner(best_size, examples)
 *
 * function CROSS-VALIDATION(Learner, size, k, examples) returns two values:
 *  fold_errT ← 0; fold_errV ← 0
 *  for fold = 1 to k do
 *    training_set, validation_set ← PARTITION(examples, fold, k)
 *    h ← Learner(size, training_set)
 *    fold_errT ← fold_errT + ERROR-RATE(h, training_set)
 *    fold_errV ← fold_errV + ERROR-RATE(h, validation_set)
 *  return fold_errT ⁄ k, fold_errV ⁄ k
 *     </pre>
 * <p>
 * An algorithm to select the model that has the lowest error rate on validation
 * data by building models of increasing complexity, and choosing the one with
 * best empirical error rate on validation data. Here errT means error rate
 * on the training data, and errV means error rate on the validation data.
 * Learner(size, exmaples) returns a hypothesis whose complexity is set by
 * the parameter size, and which is trained on the examples.
 * PARTITION(examples, fold, k) splits examples into two subsets:
 * a validation set of size N ⁄ k and a training set with all the other examples. The split is different for each value of fold.
 * </p>
 *
 * @author Samagra Sharma
 * @author Donato Meoli
 */
public class CrossValidation {
    double minErrT;
    private final Random random;

    public CrossValidation(double minErrT) {
        this(minErrT, new Random());
    }

    public CrossValidation(double minErrT, Random random) {
        this.minErrT = minErrT;
        this.random = random;
    }

    /**
     * function CROSS-VALIDATION-WRAPPER(Learner, k, examples) returns a hypothesis
     *
     * @param learner
     * @param k
     * @param examples
     * @return
     */
    public SampleParameterizedLearner crossValidationWrapper(SampleParameterizedLearner learner, int k, DataSet examples) {
        //local variables: errT, an array, indexed by size, storing training-set error rates
        //   errV, an array, indexed by size, storing validation-set error rates
        List<Double> errT = new ArrayList<>();
        List<Double> errV = new ArrayList<>();
        double[] crossValResult;
        //for size = 1 to ∞ do
        for (int size = 1; ; size++) {
            //errT[size], errV[size] ← CROSS-VALIDATION(Learner, size, k, examples)
            crossValResult = crossValidation(learner, size, k, examples);
            errT.add(crossValResult[0]);
            errV.add(crossValResult[1]);
            // if errT has converged then do
            if (hasConverged(errT.get(size - 1))) {
                // best_size ← the value of size with minimum errV[size]
                int best_size = errV.indexOf(Collections.min(errV)) + 1;
                //return Learner(best_size, examples)
                learner.train(best_size, examples);
                return learner;
            }
        }
    }

    /**
     * This method checks if the training has converged.
     * Training is assumed to converge if the error comes below a certain minimum error.
     *
     * @param errT The error of the current training.
     * @return boolean representing the status of convergence
     */
    private boolean hasConverged(double errT) {
        return errT < minErrT;
    }

    /**
     * function CROSS-VALIDATION(Learner, size, k, examples) returns two values:
     *
     * @param learner
     * @param size
     * @param k
     * @param examples
     * @return
     */
    public double[] crossValidation(SampleParameterizedLearner learner, int size, int k, DataSet examples) {
        // fold_errT ← 0; fold_errV ← 0
        double[] foldErr = new double[2];
        foldErr[0] = 0; // represents fold_errT
        foldErr[1] = 0; // represents fold_errV
        //temp vars
        DataSet trainingSet, validationSet;
        DataSet[] temp;
        // the folds are the k slices of one random permutation of the examples
        List<Example> shuffled = new ArrayList<>(examples.examples);
        Collections.shuffle(shuffled, random);
        DataSet permuted = new DataSet(examples.specification);
        permuted.examples = shuffled;
        // for fold = 1 to k do
        for (int fold = 0; fold < k; fold++) {
            // training_set, validation_set ← PARTITION(examples, fold, k)
            temp = partition(permuted, fold, k);
            trainingSet = temp[0];
            validationSet = temp[1];
            // h ← Learner(size, training_set)
            learner.train(size, trainingSet);
            //fold_errT ← fold_errT + ERROR-RATE(h, training_set)
            foldErr[0] = foldErr[0] + errorRate(learner.test(trainingSet));
            // fold_errV ← fold_errV + ERROR-RATE(h, validation_set)
            foldErr[1] = foldErr[1] + errorRate(learner.test(validationSet));
        }
        //  return fold_errT ⁄ k, fold_errV ⁄ k
        foldErr[0] = foldErr[0] / k;
        foldErr[1] = foldErr[1] / k;
        return foldErr;
    }

    /**
     * Calculates error rate for a particular dataset
     *
     * @param test
     * @return
     */
    private double errorRate(int[] test) {
        // test[0] examples classified correctly, test[1] wrongly
        return (double) test[1] / (test[0] + test[1]);
    }

    /**
     * PARTITION(examples, fold, k) splits examples into two subsets:
     * a validation set of size N ⁄ k and a training set with all the other examples.
     * The split is different for each value of fold.
     *
     * @param examples
     * @param fold
     * @param k
     * @return
     */
    private DataSet[] partition(DataSet examples, int fold, int k) {
        List<Example> exampleList = examples.examples;
        int n = exampleList.size();
        // the validation set is the fold-th of k slices of N / k examples
        int from = fold * n / k, to = (fold + 1) * n / k;
        List<Example> trainingExamples = new ArrayList<>();
        List<Example> validationExamples = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (i >= from && i < to)
                validationExamples.add(exampleList.get(i));
            else
                trainingExamples.add(exampleList.get(i));
        }
        DataSet trainingSet = new DataSet(examples.specification);
        DataSet validationSet = new DataSet(examples.specification);
        trainingSet.examples = trainingExamples;
        validationSet.examples = validationExamples;
        return new DataSet[] { trainingSet, validationSet };
    }

    /**
     * Artificial Intelligence A Modern Approach (4th Edition): Section 19.3.3,
     * Figure 19.7.<br>
     * <br>
     * The learning curve of a learner: for each size of the training set, the
     * mean proportion of the other examples (the test set) classified
     * correctly by a hypothesis trained on a random training set of that
     * size, over the given number of trials.
     *
     * @param learner  creates a new learner for each trial.
     * @param examples the examples.
     * @param sizes    the sizes of the training set, each less than the number
     *                 of examples.
     * @param trials   the number of random splits for each size.
     * @param random   the source of the random splits.
     * @return for each size, the mean proportion correct on the test set.
     */
    public static double[] learningCurve(Supplier<? extends Learner> learner, DataSet examples, int[] sizes,
                                         int trials, Random random) {
        double[] result = new double[sizes.length];
        for (int s = 0; s < sizes.length; s++) {
            double sum = 0;
            for (int trial = 0; trial < trials; trial++) {
                List<Example> shuffled = new ArrayList<>(examples.examples);
                Collections.shuffle(shuffled, random);
                DataSet trainingSet = new DataSet(examples.specification);
                DataSet testSet = new DataSet(examples.specification);
                trainingSet.examples = new ArrayList<>(shuffled.subList(0, sizes[s]));
                testSet.examples = new ArrayList<>(shuffled.subList(sizes[s], shuffled.size()));
                Learner h = learner.get();
                h.train(trainingSet);
                int[] test = h.test(testSet);
                sum += (double) test[0] / (test[0] + test[1]);
            }
            result[s] = sum / trials;
        }
        return result;
    }
}

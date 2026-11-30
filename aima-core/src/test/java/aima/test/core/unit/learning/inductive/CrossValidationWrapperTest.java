package aima.test.core.unit.learning.inductive;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.inductive.CrossValidation;
import aima.core.learning.learners.DecisionTreeLearner;
import aima.core.learning.learners.MajorityLearner;
import aima.core.learning.learners.SampleParameterizedLearner;
import aima.core.learning.numeric.SyntheticDataSets;
import org.junit.Assert;
import org.junit.Test;

import java.util.Random;

/**
 * @author samagra
 * @author Donato Meoli
 */
public class CrossValidationWrapperTest {
    @Test
    public void crossValidationWrapperTest() throws Exception {
        CrossValidation validation = new CrossValidation(0.05, new Random(0));
        // the training error vanishes at size 6, the validation error is least
        // at size 3
        SampleParameterizedLearner result = validation.crossValidationWrapper(new SampleParameterizedLearner(), 5,
                DataSetFactory.getRestaurantDataSet());
        Assert.assertEquals(3, result.getParameterSize());
    }

    @Test
    public void crossValidationErrorRates() throws Exception {
        CrossValidation validation = new CrossValidation(0.05, new Random(0));
        SampleParameterizedLearner learner = new SampleParameterizedLearner();
        double[] err = validation.crossValidation(learner, 2, 4, DataSetFactory.getRestaurantDataSet());
        Assert.assertEquals(0.4, err[0], 1e-9);
        Assert.assertEquals(0.2, err[1], 1e-9);
    }

    @Test
    public void learningCurveOfDecisionTrees() {
        // as in Figure 19.7: 100 random restaurant examples labeled by the
        // tree of Figure 19.3, 20 trials for each size of the training set
        DataSet ds = SyntheticDataSets.syntheticRestaurant(100, new Random(0));
        int[] sizes = { 1, 10, 30, 90 };
        double[] curve = CrossValidation.learningCurve(DecisionTreeLearner::new, ds, sizes, 20, new Random(0));
        Assert.assertEquals(sizes.length, curve.length);
        for (int i = 1; i < curve.length; i++)
            Assert.assertTrue(curve[i] > curve[i - 1]);
        Assert.assertTrue(curve[3] > 0.9);
        // a learner that ignores the attributes does not improve
        double[] flat = CrossValidation.learningCurve(MajorityLearner::new, ds, new int[] { 30, 90 }, 20,
                new Random(0));
        Assert.assertTrue(flat[1] < 0.8);
    }
}

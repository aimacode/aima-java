package aima.test.core.unit.learning.knowledge;

import aima.core.learning.knowledge.KnowledgeLearningProblemFactory;
import aima.core.learning.knowledge.LogicalExample;
import aima.core.learning.knowledge.VersionSpace;
import aima.core.learning.knowledge.VersionSpaceLearning;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * @author Donato Meoli
 * @author Samagra Sharma
 */

public class VersionSpaceLearningTest {
    @Test
    public void versionSpaceLearningTest() {
        VersionSpaceLearning algo = new VersionSpaceLearning();
        VersionSpace result = algo.versionSpaceLearning(KnowledgeLearningProblemFactory.getRestaurantLogicalExample());
        List<LogicalExample> examples = KnowledgeLearningProblemFactory.getRestaurantLogicalExample();
        int correct = 0;
        int wrong = 0;
        for (LogicalExample example : examples) {
            Assert.assertEquals(example.getGoal(), result.predict(example));
            if (example.getGoal() == result.predict(example))
                correct++;
            else
                wrong++;
        }
        Assert.assertEquals(12, correct);
        Assert.assertEquals(0, wrong);
    }
    // edge cases

    @Test
    public void noExamplesLeaveAllTheHypotheses() {
        VersionSpace v = new VersionSpaceLearning().versionSpaceLearning(new ArrayList<>());
        Assert.assertNotNull(v);
        Assert.assertTrue(v.getMostGeneralSet().isEmpty());
        Assert.assertTrue(v.getMostSpecificSet().isEmpty());
    }

    @Test
    public void aSingleExampleIsPredicted() throws Exception {
        VersionSpace v = new VersionSpaceLearning().versionSpaceLearning(
                Collections.singletonList(example(true, "Yes", "Full")));
        Assert.assertEquals(1, v.getMostSpecificSet().size());
        Assert.assertTrue(v.predict(example(false, "Yes", "Full")));
        v = new VersionSpaceLearning().versionSpaceLearning(Collections.singletonList(example(false, "No", "None")));
        Assert.assertEquals(1, v.getMostGeneralSet().size());
        Assert.assertFalse(v.predict(example(true, "No", "None")));
    }

    @Test
    public void contradictoryExamplesCollapseTheVersionSpace() throws Exception {
        // the same attributes with both classes: no hypothesis is consistent,
        // and the version space is empty, in either order
        VersionSpaceLearning algo = new VersionSpaceLearning();
        Assert.assertNull(algo.versionSpaceLearning(Arrays.asList(example(true, "Yes", "Full"),
                example(false, "No", "Some"), example(false, "Yes", "Full"))));
        Assert.assertNull(algo.versionSpaceLearning(Arrays.asList(example(false, "Yes", "Full"),
                example(true, "Yes", "Full"))));
        // a repeated example is no contradiction
        Assert.assertNotNull(algo.versionSpaceLearning(Arrays.asList(example(true, "Yes", "Full"),
                example(true, "Yes", "Full"), example(false, "Yes", "Some"))));
    }

    private static LogicalExample example(boolean goal, String alt, String pat) throws Exception {
        return new LogicalExample(Arrays.asList("Alt", "Pat"), Arrays.asList(alt, pat), goal);
    }
}

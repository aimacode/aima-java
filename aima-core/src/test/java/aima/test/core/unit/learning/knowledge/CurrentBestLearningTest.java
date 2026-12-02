package aima.test.core.unit.learning.knowledge;

import aima.core.learning.knowledge.CurrentBestLearning;
import aima.core.learning.knowledge.Hypothesis;
import aima.core.learning.knowledge.KnowledgeLearningProblemFactory;
import aima.core.learning.knowledge.LogicalExample;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * @author Samagra Sharma
 * @author Donato Meoli
 */
public class CurrentBestLearningTest {
    @Test
    public void currentBestLearningTest() {
        CurrentBestLearning algo = new CurrentBestLearning();
        HashMap<String, String> initial = new HashMap<>();
        initial.put("Alt", "Yes");
        Hypothesis initialHypothesis = new Hypothesis("WillWait", new ArrayList<>(Collections.singletonList(initial)));
        Hypothesis result = algo.currentBestLearning(KnowledgeLearningProblemFactory.getRestaurantLogicalExample(), initialHypothesis, new ArrayList<>());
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
    public void noExamplesReturnTheHypothesis() {
        HashMap<String, String> initial = new HashMap<>();
        initial.put("Alt", "Yes");
        Hypothesis h = new Hypothesis("WillWait", new ArrayList<>(Collections.singletonList(initial)));
        Assert.assertSame(h, new CurrentBestLearning().currentBestLearning(new ArrayList<>(), h, new ArrayList<>()));
    }

    @Test
    public void aSingleExampleIsFitted() throws Exception {
        // a false negative for the empty disjunction is fixed by a
        // generalization that covers it
        Hypothesis none = new Hypothesis("WillWait", new ArrayList<>());
        LogicalExample positive = example(true, "Yes", "Full");
        Assert.assertFalse(none.predict(positive));
        Hypothesis h = new CurrentBestLearning().currentBestLearning(Collections.singletonList(positive), none,
                new ArrayList<>());
        Assert.assertNotNull(h);
        Assert.assertTrue(h.predict(positive));
        // an example consistent with the hypothesis leaves it as it is
        Assert.assertSame(none, new CurrentBestLearning().currentBestLearning(
                Collections.singletonList(example(false, "No", "None")), none, new ArrayList<>()));
    }

    @Test
    public void contradictoryExamplesGiveFailure() throws Exception {
        Hypothesis none = new Hypothesis("WillWait", new ArrayList<>());
        Assert.assertNull(new CurrentBestLearning().currentBestLearning(
                Arrays.asList(example(true, "Yes", "Full"), example(false, "Yes", "Full")), none, new ArrayList<>()));
    }

    private static LogicalExample example(boolean goal, String alt, String pat) throws Exception {
        return new LogicalExample(Arrays.asList("Alt", "Pat"), Arrays.asList(alt, pat), goal);
    }
}

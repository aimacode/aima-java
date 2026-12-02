package aima.test.core.unit.learning.knowledge;

import aima.core.learning.knowledge.KnowledgeLearningProblemFactory;
import aima.core.learning.knowledge.LogicalExample;
import aima.core.learning.knowledge.MinimalConsistentDet;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/**
 * @author Donato Meoli
 * @author Samagra Sharma
 */
public class MinimalConsistentDetTest {
    @Test
    public void minimalConsistentDetTest(){
        HashSet<String> setOfString = new HashSet<>(Arrays.asList("Mass","Temperature","Material","Size"));
        List<LogicalExample> examples = KnowledgeLearningProblemFactory.getConductanceMeasurementProblem();
        MinimalConsistentDet algo = new MinimalConsistentDet();
        Assert.assertTrue(algo.minimalConsistentDet(examples, setOfString).
                containsAll(Arrays.asList("Temperature","Material")));
        Assert.assertEquals(2,algo.minimalConsistentDet(examples,setOfString).size());

    }

    private static LogicalExample example(String a, String b, String goal) throws Exception {
        return new LogicalExample(Arrays.asList("A", "B", "Goal"), Arrays.asList(a, b, goal));
    }

    // edge cases

    @Test
    public void noExamplesAreDeterminedByTheEmptySet() {
        Assert.assertEquals(new HashSet<String>(), new MinimalConsistentDet()
                .minimalConsistentDet(new ArrayList<>(), new HashSet<>(Arrays.asList("A", "B"))));
    }

    @Test
    public void aConstantGoalIsDeterminedByTheEmptySet() throws Exception {
        List<LogicalExample> examples = Arrays.asList(example("0", "0", "yes"), example("1", "0", "yes"));
        Assert.assertEquals(new HashSet<String>(), new MinimalConsistentDet()
                .minimalConsistentDet(examples, new HashSet<>(Arrays.asList("A", "B"))));
    }

    @Test
    public void theWholeSetOfAttributesIsTriedLast() throws Exception {
        // the goal is A xor B, so neither attribute alone determines it
        List<LogicalExample> examples = Arrays.asList(example("0", "0", "no"), example("0", "1", "yes"),
                example("1", "0", "yes"), example("1", "1", "no"));
        Assert.assertEquals(new HashSet<>(Arrays.asList("A", "B")), new MinimalConsistentDet()
                .minimalConsistentDet(examples, new HashSet<>(Arrays.asList("A", "B"))));
    }

    @Test
    public void inconsistentExamplesGiveFailure() throws Exception {
        // two examples agree on every attribute and differ on the goal
        List<LogicalExample> examples = Arrays.asList(example("0", "1", "yes"), example("0", "1", "no"));
        Assert.assertNull(new MinimalConsistentDet()
                .minimalConsistentDet(examples, new HashSet<>(Arrays.asList("A", "B"))));
    }
}

package aima.test.core.unit.learning.learners;

import java.util.ArrayList;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.inductive.DLTest;
import aima.core.learning.inductive.DLTestFactory;
import aima.core.learning.learners.CurrentBestLearner;
import aima.core.learning.learners.DecisionListLearner;
import aima.core.learning.learners.DecisionTreeLearner;
import aima.core.learning.learners.MajorityLearner;
import aima.test.core.unit.learning.framework.MockDataSetSpecification;
import aima.test.core.unit.learning.inductive.MockDLTestFactory;
import aima.core.learning.framework.DataSetSpecification;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 * 
 */
public class LearnerTest {

	@Test
	public void testMajorityLearner() throws Exception {
		MajorityLearner learner = new MajorityLearner();
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		learner.train(ds);
		int[] result = learner.test(ds);
		Assert.assertEquals(6, result[0]);
		Assert.assertEquals(6, result[1]);
	}

	@Test
	public void testDefaultUsedWhenTrainingDataSetHasNoExamples()
			throws Exception {
		// tests RecursionBaseCase#1
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		DecisionTreeLearner learner = new DecisionTreeLearner();

		DataSet ds2 = ds.emptyDataSet();
		Assert.assertEquals(0, ds2.size());

		learner.train(ds2);
		Assert.assertEquals("Unable To Classify",
				learner.predict(ds.getExample(0)));
	}

	@Test
	public void testClassificationReturnedWhenAllExamplesHaveTheSameClassification()
			throws Exception {
		// tests RecursionBaseCase#2
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		DecisionTreeLearner learner = new DecisionTreeLearner();

		DataSet ds2 = ds.emptyDataSet();

		// all 3 examples have the same classification (willWait = yes)
		ds2.add(ds.getExample(0));
		ds2.add(ds.getExample(2));
		ds2.add(ds.getExample(3));

		learner.train(ds2);
		Assert.assertEquals("Yes", learner.predict(ds.getExample(0)));
	}

	@Test
	public void testMajorityReturnedWhenAttributesToExamineIsEmpty()
			throws Exception {
		// tests RecursionBaseCase#2
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		DecisionTreeLearner learner = new DecisionTreeLearner();

		DataSet ds2 = ds.emptyDataSet();

		// 3 examples have classification = "yes" and one ,"no"
		ds2.add(ds.getExample(0));
		ds2.add(ds.getExample(1));// "no"
		ds2.add(ds.getExample(2));
		ds2.add(ds.getExample(3));
		ds2.setSpecification(new MockDataSetSpecification("will_wait"));

		learner.train(ds2);
		Assert.assertEquals("Yes", learner.predict(ds.getExample(1)));
	}

	@Test
	public void testInducedTreeClassifiesDataSetCorrectly() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		int[] result = learner.test(ds);
		Assert.assertEquals(12, result[0]);
		Assert.assertEquals(0, result[1]);
	}

	@Test
	public void testDecisionListLearnerReturnsNegativeDLWhenDataSetEmpty()
			throws Exception {
		// tests first base case of DL Learner
		DecisionListLearner learner = new DecisionListLearner("Yes", "No",
				new MockDLTestFactory(null));
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		DataSet empty = ds.emptyDataSet();
		learner.train(empty);
		Assert.assertEquals("No", learner.predict(ds.getExample(0)));
		Assert.assertEquals("No", learner.predict(ds.getExample(1)));
		Assert.assertEquals("No", learner.predict(ds.getExample(2)));
	}

	@Test
	public void testDecisionListLearnerReturnsFailureWhenTestsEmpty()
			throws Exception {
		// tests second base case of DL Learner
		DecisionListLearner learner = new DecisionListLearner("Yes", "No",
				new MockDLTestFactory(new ArrayList<DLTest>()));
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		learner.train(ds);
		Assert.assertEquals(DecisionListLearner.FAILURE,
				learner.predict(ds.getExample(0)));
	}

	@Test
	public void testDecisionListTestRunOnRestaurantDataSet() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		DecisionListLearner learner = new DecisionListLearner("Yes", "No",
				new DLTestFactory());
		learner.train(ds);

		int[] result = learner.test(ds);
		Assert.assertEquals(12, result[0]);
		Assert.assertEquals(0, result[1]);
	}

	/*@Test
	public void testCurrentBestLearnerOnRestaurantDataSet() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		CurrentBestLearner learner = new CurrentBestLearner("Yes");
		learner.train(ds);

		int[] result = learner.test(ds);
		Assert.assertEquals(12, result[0]);
		Assert.assertEquals(0, result[1]);
	}*/

	// edge cases

	/** A data set of two binary attributes and the target, one row per string "a,b,y". */
	private static DataSet twoAttributes(String... rows) {
		DataSetSpecification spec = new DataSetSpecification();
		spec.defineStringAttribute("a", new String[] { "0", "1" });
		spec.defineStringAttribute("b", new String[] { "0", "1" });
		spec.defineStringAttribute("y", new String[] { "Yes", "No" });
		spec.setTarget("y");
		DataSet ds = new DataSet(spec);
		for (String row : rows)
			ds.add(DataSetFactory.exampleFromString(row, spec, ","));
		return ds;
	}

	@Test
	public void testDecisionListLearnerUsesTestsOnTwoAttributes() {
		// XOR: no single attribute value isolates examples of one class
		DataSet ds = twoAttributes("0,0,No", "0,1,Yes", "1,0,Yes", "1,1,No");
		DecisionListLearner learner = new DecisionListLearner("Yes", "No", new DLTestFactory());
		learner.train(ds);
		int[] result = learner.test(ds);
		Assert.assertEquals(4, result[0]);
		Assert.assertEquals(0, result[1]);
	}

	@Test
	public void testDecisionListLearnerFailsOnContradictoryExamples() {
		DataSet ds = twoAttributes("0,0,Yes", "1,1,Yes", "1,1,No");
		DecisionListLearner learner = new DecisionListLearner("Yes", "No", new DLTestFactory());
		learner.train(ds);
		Assert.assertEquals(DecisionListLearner.FAILURE, learner.predict(ds.getExample(0)));
	}

	@Test
	public void testDecisionListLearnerOnASingleExample() {
		DataSet ds = twoAttributes("1,0,Yes");
		DecisionListLearner learner = new DecisionListLearner("Yes", "No", new DLTestFactory());
		learner.train(ds);
		Assert.assertEquals("Yes", learner.predict(ds.getExample(0)));
	}

	@Test
	public void testDLTestFactoryCountsTheTestsOnTwoAttributes() {
		DataSet ds = twoAttributes("0,0,No");
		Assert.assertEquals(4, new DLTestFactory().createDLTestsWithAttributeCount(ds, 1).size());
		Assert.assertEquals(4, new DLTestFactory().createDLTestsWithAttributeCount(ds, 2).size());
		Assert.assertTrue(new DLTestFactory().createDLTestsWithAttributeCount(ds, 3).isEmpty());
	}

	@Test
	public void testMajorityLearnerOnASingleExample() {
		DataSet ds = twoAttributes("1,0,No");
		MajorityLearner learner = new MajorityLearner();
		learner.train(ds);
		Assert.assertEquals("No", learner.predict(ds.getExample(0)));
	}
}

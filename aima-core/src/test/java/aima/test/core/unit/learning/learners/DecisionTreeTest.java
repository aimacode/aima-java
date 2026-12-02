package aima.test.core.unit.learning.learners;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import aima.core.learning.framework.DataSet;
import aima.core.learning.framework.DataSetFactory;
import aima.core.learning.framework.DataSetSpecification;
import aima.core.learning.inductive.DecisionTree;
import aima.core.learning.inductive.SplitPointDecisionTree;
import aima.core.learning.learners.DecisionTreeLearner;
import aima.core.util.Util;

/**
 * @author Ciaran O'Reilly
 * @author Donato Meoli
 * @author Ravi Mohan
 * 
 */
public class DecisionTreeTest {
	private static final String YES = "Yes";

	private static final String NO = "No";

	@Test
	public void testActualDecisionTreeClassifiesRestaurantDataSetCorrectly()
			throws Exception {
		DecisionTreeLearner learner = new DecisionTreeLearner(
				createActualRestaurantDecisionTree(), "Unable to clasify");
		int[] results = learner.test(DataSetFactory.getRestaurantDataSet());
		Assert.assertEquals(12, results[0]);
		Assert.assertEquals(0, results[1]);
	}

	@Test
	public void testInducedDecisionTreeClassifiesRestaurantDataSetCorrectly()
			throws Exception {
		DecisionTreeLearner learner = new DecisionTreeLearner(
				createInducedRestaurantDecisionTree(), "Unable to clasify");
		int[] results = learner.test(DataSetFactory.getRestaurantDataSet());
		Assert.assertEquals(12, results[0]);
		Assert.assertEquals(0, results[1]);
	}

	@Test
	public void testStumpCreationForSpecifiedAttributeValuePair()
			throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		List<String> unmatchedValues = new ArrayList<String>();
		unmatchedValues.add(NO);
		DecisionTree dt = DecisionTree.getStumpFor(ds, "alternate", YES, YES,
				unmatchedValues, NO);
		Assert.assertNotNull(dt);
	}

	@Test
	public void testStumpCreationForDataSet() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();
		List<DecisionTree> dt = DecisionTree.getStumpsFor(ds, YES,
				"Unable to classify");
		Assert.assertEquals(26, dt.size());
	}

	@Test
	public void testStumpPredictionForDataSet() throws Exception {
		DataSet ds = DataSetFactory.getRestaurantDataSet();

		List<String> unmatchedValues = new ArrayList<String>();
		unmatchedValues.add(NO);
		DecisionTree tree = DecisionTree.getStumpFor(ds, "hungry", YES, YES,
				unmatchedValues, "Unable to Classify");
		DecisionTreeLearner learner = new DecisionTreeLearner(tree,
				"Unable to Classify");
		int[] result = learner.test(ds);
		Assert.assertEquals(5, result[0]);
		Assert.assertEquals(7, result[1]);
	}

	//
	// PRIVATE METHODS
	//
	private static DecisionTree createInducedRestaurantDecisionTree() {
		// from AIMA 2nd ED
		// Fig 18.6
		// friday saturday node
		DecisionTree frisat = new DecisionTree("fri/sat");
		frisat.addLeaf(Util.YES, Util.YES);
		frisat.addLeaf(Util.NO, Util.NO);

		// type node
		DecisionTree type = new DecisionTree("type");
		type.addLeaf("French", Util.YES);
		type.addLeaf("Italian", Util.NO);
		type.addNode("Thai", frisat);
		type.addLeaf("Burger", Util.YES);

		// hungry node
		DecisionTree hungry = new DecisionTree("hungry");
		hungry.addLeaf(Util.NO, Util.NO);
		hungry.addNode(Util.YES, type);

		// patrons node
		DecisionTree patrons = new DecisionTree("patrons");
		patrons.addLeaf("None", Util.NO);
		patrons.addLeaf("Some", Util.YES);
		patrons.addNode("Full", hungry);

		return patrons;
	}

	private static DecisionTree createActualRestaurantDecisionTree() {
		// from AIMA 2nd ED
		// Fig 18.2

		// raining node
		DecisionTree raining = new DecisionTree("raining");
		raining.addLeaf(Util.YES, Util.YES);
		raining.addLeaf(Util.NO, Util.NO);

		// bar node
		DecisionTree bar = new DecisionTree("bar");
		bar.addLeaf(Util.YES, Util.YES);
		bar.addLeaf(Util.NO, Util.NO);

		// friday saturday node
		DecisionTree frisat = new DecisionTree("fri/sat");
		frisat.addLeaf(Util.YES, Util.YES);
		frisat.addLeaf(Util.NO, Util.NO);

		// second alternate node to the right of the diagram below hungry
		DecisionTree alternate2 = new DecisionTree("alternate");
		alternate2.addNode(Util.YES, raining);
		alternate2.addLeaf(Util.NO, Util.YES);

		// reservation node
		DecisionTree reservation = new DecisionTree("reservation");
		frisat.addNode(Util.NO, bar);
		frisat.addLeaf(Util.YES, Util.YES);

		// first alternate node to the left of the diagram below waitestimate
		DecisionTree alternate1 = new DecisionTree("alternate");
		alternate1.addNode(Util.NO, reservation);
		alternate1.addNode(Util.YES, frisat);

		// hungry node
		DecisionTree hungry = new DecisionTree("hungry");
		hungry.addLeaf(Util.NO, Util.YES);
		hungry.addNode(Util.YES, alternate2);

		// wait estimate node
		DecisionTree waitEstimate = new DecisionTree("wait_estimate");
		waitEstimate.addLeaf(">60", Util.NO);
		waitEstimate.addNode("30-60", alternate1);
		waitEstimate.addNode("10-30", hungry);
		waitEstimate.addLeaf("0-10", Util.YES);

		// patrons node
		DecisionTree patrons = new DecisionTree("patrons");
		patrons.addLeaf("None", Util.NO);
		patrons.addLeaf("Some", Util.YES);
		patrons.addNode("Full", waitEstimate);

		return patrons;
	}

	@Test
	public void testLearnsSplitPointsOnNumericAttributes() throws Exception {
		DataSet iris = DataSetFactory.getIrisDataSet();
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(iris);
		// the petal length alone separates setosa (at most 1.9) from the rest
		// (at least 3.0), and the tree tests it first
		DecisionTree root = learner.getDecisionTree();
		Assert.assertTrue(root instanceof SplitPointDecisionTree);
		Assert.assertEquals("petal_length", root.getAttributeName());
		Assert.assertEquals(2.45, ((SplitPointDecisionTree) root).getSplitPoint(), 1e-9);
		// no two flowers have the same measures and different species
		Assert.assertEquals(0, learner.test(iris)[1]);
	}

	@Test
	public void testMixesNumericAndStringAttributes() {
		DataSetSpecification spec = new DataSetSpecification();
		spec.defineNumericAttribute("temperature");
		spec.defineStringAttribute("wind", new String[] { "weak", "strong" });
		spec.defineStringAttribute("play", new String[] { YES, NO });
		DataSet ds = new DataSet(spec);
		for (String row : new String[] { "10,weak,No", "15,strong,No", "20,weak,Yes", "25,weak,Yes",
				"25,strong,No", "30,weak,Yes" })
			ds.add(DataSetFactory.exampleFromString(row, spec, ","));
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		Assert.assertEquals(0, learner.test(ds)[1]);
		Assert.assertEquals(NO, learner.predict(DataSetFactory.exampleFromString("12,weak,Yes", spec, ",")));
		Assert.assertEquals(YES, learner.predict(DataSetFactory.exampleFromString("28,weak,No", spec, ",")));
		Assert.assertEquals(NO, learner.predict(DataSetFactory.exampleFromString("28,strong,Yes", spec, ",")));
	}

	// edge cases

	private static DataSet windData(String... rows) {
		DataSetSpecification spec = new DataSetSpecification();
		spec.defineStringAttribute("wind", new String[] { "weak", "strong" });
		spec.defineStringAttribute("play", new String[] { YES, NO });
		DataSet ds = new DataSet(spec);
		for (String row : rows)
			ds.add(DataSetFactory.exampleFromString(row, spec, ","));
		return ds;
	}

	@Test
	public void testSingleExample() {
		DataSet ds = windData("weak,Yes");
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		Assert.assertEquals(YES, learner.predict(ds.getExample(0)));
		// an attribute value never seen gets the plurality class too
		Assert.assertEquals(YES, learner.predict(windData("strong,No").getExample(0)));
	}

	@Test
	public void testAllExamplesOfOneClass() {
		DataSet ds = windData("weak,No", "strong,No");
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		Assert.assertEquals(0, learner.test(ds)[1]);
	}

	@Test
	public void testContradictoryExamplesGiveThePlurality() {
		DataSet ds = windData("weak,No", "weak,No", "weak,Yes");
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		Assert.assertEquals(NO, learner.predict(ds.getExample(2)));
	}
	@Test
	public void testTiesOfImportanceGoToTheFirstAttribute() {
		// wind and sky both split the examples perfectly, with the same gain:
		// the first attribute in the order of the data set is tested
		for (boolean windFirst : new boolean[] { true, false }) {
			DataSetSpecification spec = new DataSetSpecification();
			if (windFirst)
				spec.defineStringAttribute("wind", new String[] { "weak", "strong" });
			spec.defineStringAttribute("sky", new String[] { "clear", "cloudy" });
			if (!windFirst)
				spec.defineStringAttribute("wind", new String[] { "weak", "strong" });
			spec.defineStringAttribute("play", new String[] { YES, NO });
			DataSet ds = new DataSet(spec);
			for (String row : windFirst ? new String[] { "weak,clear,Yes", "strong,cloudy,No" }
					: new String[] { "clear,weak,Yes", "cloudy,strong,No" })
				ds.add(DataSetFactory.exampleFromString(row, spec, ","));
			DecisionTreeLearner learner = new DecisionTreeLearner();
			learner.train(ds);
			Assert.assertEquals(windFirst ? "wind" : "sky", learner.getDecisionTree().getAttributeName());
			Assert.assertEquals(0, learner.test(ds)[1]);
		}
	}

	@Test
	public void testTiesOfThePluralityGiveOneOfTheTiedClasses() {
		// PLURALITY-VALUE breaks the ties randomly: the class of contradictory
		// examples split evenly is one of the two
		DataSet ds = windData("weak,No", "weak,Yes");
		DecisionTreeLearner learner = new DecisionTreeLearner();
		learner.train(ds);
		String c = learner.predict(ds.getExample(0));
		Assert.assertTrue(c.equals(YES) || c.equals(NO));
		Assert.assertEquals(1, learner.test(ds)[1]);
	}
}

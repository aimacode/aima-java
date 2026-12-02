package aima.core.learning.inductive;

import java.util.ArrayList;
import java.util.List;

import aima.core.learning.framework.DataSet;

/**
 * @author Donato Meoli
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 * 
 */
public class DLTestFactory {

	/**
	 * Returns every test on i distinct attributes, i.e., every conjunction of
	 * i attribute-value pairs over different non-target attributes (none when
	 * i exceeds their number).
	 */
	public List<DLTest> createDLTestsWithAttributeCount(DataSet ds, int i) {
		if (i < 1) {
			throw new IllegalArgumentException("A DLTest needs at least 1 attribute, not " + i);
		}
		List<DLTest> tests = new ArrayList<DLTest>();
		addTests(ds, ds.getNonTargetAttributes(), 0, i, new ArrayList<String[]>(), tests);
		return tests;
	}

	private void addTests(DataSet ds, List<String> attributes, int from, int count, List<String[]> chosen,
			List<DLTest> tests) {
		if (count == 0) {
			DLTest test = new DLTest();
			for (String[] pair : chosen) {
				test.add(pair[0], pair[1]);
			}
			tests.add(test);
			return;
		}
		for (int a = from; a <= attributes.size() - count; a++) {
			String attribute = attributes.get(a);
			for (String value : ds.getPossibleAttributeValues(attribute)) {
				chosen.add(new String[] { attribute, value });
				addTests(ds, attributes, a + 1, count - 1, chosen, tests);
				chosen.remove(chosen.size() - 1);
			}
		}
	}
}

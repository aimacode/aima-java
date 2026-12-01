package aima.test.core.unit.nlp.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import aima.core.nlp.text.IRSystem;
import aima.core.util.datastructure.Pair;

/**
 * Tests of {@link IRSystem}, from aima-python (with three small embedded
 * manual pages instead of those of aima-data).
 *
 * @author Donato Meoli
 */
public class IRSystemTest {

	@Test
	public void testIRSystem() {
		IRSystem ir = new IRSystem("how do i the a of");
		ir.indexDocument("rm - remove files or directories\nrm removes each specified file. "
				+ "By default, it does not remove directories.\nUse rm -r to remove a directory and its contents.",
				"rm.txt");
		ir.indexDocument("cp - copy files and directories\n"
				+ "Copy a file to a destination file, or copy files to a directory.", "cp.txt");
		ir.indexDocument("ls - list directory contents\n"
				+ "List information about the files of a directory, the current directory by default.", "ls.txt");
		assertEquals(27, ir.getDocuments().get(0).getNumberOfWords());
		assertEquals(18, ir.getDocuments().get(1).getNumberOfWords());
		assertEquals(17, ir.getDocuments().get(2).getNumberOfWords());
		assertEquals("cp - copy files and directories", ir.getDocuments().get(1).getTitle());

		List<Pair<Double, Integer>> results = ir.query("how do I remove a file");
		assertEquals(1, results.size());
		assertEquals(0, (int) results.get(0).getSecond());
		assertEquals(0.6240437930295284, results.get(0).getFirst(), 1e-12);

		results = ir.query("copy file");
		assertEquals(1, results.size());
		assertEquals(1, (int) results.get(0).getSecond());
		assertEquals(0.8439321267549135, results.get(0).getFirst(), 1e-12);

		results = ir.query("directory");
		assertEquals(Arrays.asList(2, 1, 0),
				Arrays.asList(results.get(0).getSecond(), results.get(1).getSecond(), results.get(2).getSecond()));
		assertEquals(0.4796249331362629, results.get(0).getFirst(), 1e-12);
		assertEquals(0.23540891336663824, results.get(1).getFirst(), 1e-12);
		assertEquals(0.20801459767650946, results.get(2).getFirst(), 1e-12);

		assertTrue(ir.query("zebra").isEmpty());
		assertTrue(ir.query("the a of").isEmpty());
		assertEquals(2, ir.query("directory", 2).size());
	}

	// edge cases

	@Test
	public void testEmptyIndexAndUnknownWords() {
		IRSystem ir = new IRSystem("the a");
		assertTrue(ir.query("anything").isEmpty());
		ir.indexDocument("one line\nabout cats", "cats.txt");
		assertTrue(ir.query("dogs").isEmpty());
		// a query made only of stopwords matches nothing
		assertTrue(ir.query("the a").isEmpty());
	}
	@Test
	public void testNoResultsAskedFor() {
		IRSystem ir = new IRSystem("");
		ir.indexDocument("Learning\nlearning from examples", "a");
		ir.indexDocument("Search\nsearch for a goal", "b");
		assertEquals(1, ir.query("learning", 10).size());
		assertTrue(ir.query("learning", 0).isEmpty());
	}
}

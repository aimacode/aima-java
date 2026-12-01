package aima.test.core.unit.robotics;

import aima.core.robotics.SlidingManipulators;
import aima.core.robotics.SlidingManipulators.Configuration;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

/**
 * @author Donato Meoli
 */
public class SlidingManipulatorsTest {

	@Test
	public void testConfigurationSpace() {
		SlidingManipulators m = new SlidingManipulators(new Configuration(-0.5, -7));
		Assert.assertTrue(SlidingManipulators.isFree(new Configuration(0, 2)));
		Assert.assertFalse(SlidingManipulators.isFree(new Configuration(1.5, -1.5)));
		Assert.assertEquals(5, SlidingManipulators.blocksDistance(new Configuration(-0.5, 7)), 0);
		Assert.assertEquals(5, SlidingManipulators.blocksDistance(new Configuration(5, 6)), 0);
		Assert.assertEquals(Double.POSITIVE_INFINITY, m.defaultPotential(new Configuration(0, 2)), 0);
		Assert.assertEquals(-1.0 / 25, m.value(new Configuration(-0.5, -7)), 0);
		// B cannot go down
		Assert.assertEquals(Arrays.asList(new Configuration(0.5, 0), new Configuration(-0.5, 0), new Configuration(0, 0.5)),
				m.actions(new Configuration(-0.5, 2)));
		Assert.assertEquals(Arrays.asList(new Configuration(-0.5, 0), new Configuration(0, -0.5)),
				m.actions(new Configuration(10, 10)));
	}
}

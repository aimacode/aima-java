package aima.test.core.unit.util.datastructure;

import org.junit.Assert;
import org.junit.Test;

import aima.core.util.datastructure.XYLocation;

/**
 * @author Ciaran O'Reilly
 * @author Ravi Mohan
 * 
 */
public class XYLocationTest {

	@Test
	public void testXYLocationAtributeSettingOnConstruction() {
		XYLocation loc = new XYLocation(3, 4);
		Assert.assertEquals(3, loc.getX());
		Assert.assertEquals(4, loc.getY());
	}

	@Test
	public void testEquality() {
		XYLocation loc1 = new XYLocation(3, 4);
		XYLocation loc2 = new XYLocation(3, 4);
		Assert.assertEquals(loc1, loc2);
	}
}

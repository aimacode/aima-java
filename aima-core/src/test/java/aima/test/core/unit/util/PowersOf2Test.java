package aima.test.core.unit.util;

import aima.core.util.PowersOf2;
import org.junit.Assert;
import org.junit.Test;

import java.math.BigInteger;
import java.util.Iterator;

/**
 * @author Donato Meoli
 * @author Frederik Andersen
 *
 */
public class PowersOf2Test {

    @Test
    public void testIteration() {
        PowersOf2 iter = new PowersOf2();
        Iterator<BigInteger> generator = iter.iterator();
        Assert.assertTrue(generator.hasNext());

        Assert.assertEquals(BigInteger.valueOf(1), generator.next());
        Assert.assertEquals(BigInteger.valueOf(2), generator.next());
        Assert.assertEquals(BigInteger.valueOf(4), generator.next());
        Assert.assertEquals(BigInteger.valueOf(8), generator.next());
    }

    // edge cases

    @Test
    public void testEachIteratorStartsAtOne() {
        PowersOf2 powers = new PowersOf2();
        Iterator<BigInteger> first = powers.iterator();
        first.next();
        first.next();
        Assert.assertEquals(BigInteger.ONE, powers.iterator().next());
    }

    @Test
    public void testNoOverflowBeyondSixtyFourBits() {
        // the 101st value is 2^100, past both int (2^31) and long (2^63)
        Iterator<BigInteger> generator = new PowersOf2().iterator();
        BigInteger p = null;
        for (int k = 0; k <= 100; k++)
            p = generator.next();
        Assert.assertEquals(BigInteger.ONE.shiftLeft(100), p);
        Assert.assertEquals("1267650600228229401496703205376", p.toString());
    }
}

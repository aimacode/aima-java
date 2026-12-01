package aima.core.util;

import java.math.BigInteger;
import java.util.Iterator;

/**
 * Java has standard interface for implementing iterators. The "foreach"
 * construction makes it easy to loop over objects that provide the
 * java.lang.Iterable interface. However Java does not have generators built
 * into the language. This means that even a simple iterator has a lot of
 * boilerplate code. The powers are BigIntegers, so that the generator yields
 * 2^k for every k, as Powers-Of-2 does, instead of overflowing after 2^30.
 *
 * @author Frederik Andersen
 */
public class PowersOf2 implements Iterable<BigInteger> {

    @Override
    public Iterator<BigInteger> iterator() {
        return new Iterator<BigInteger>() {
            BigInteger i = BigInteger.ONE;

            @Override
            public boolean hasNext() {
                return true;
            }

            @Override
            public BigInteger next() {
                BigInteger old = i;
                i = i.shiftLeft(1);
                return old;
            }

            @Override
            public void remove() {
                throw new UnsupportedOperationException();
            }
        };
    }

    public static void main(String[] args) {
        // Example of using the "foreach" construction. This never stops.
        for (BigInteger p : new PowersOf2()) {
            System.out.println(p);
        }
    }
}

package love.crysh.long2.integrals;

import static java.math.BigInteger.ONE;
import static love.crysh.long2.integrals.IntSupportTestSupport.unsigned;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigInteger;

import org.junit.jupiter.api.Test;

class IntModularTest {
    @Test
    void convertsWholeTwosComplementAndCorrectsOnlyNonzeroNegativeResidues() {
        BigInteger magnitude = ONE.shiftLeft(192).add(ONE.shiftLeft(64));
        Int256 value = Int256.parseInt(magnitude.negate().toString());
        Int256 modulus = Int256.MAX_VALUE;
        BigInteger m = new BigInteger(modulus.toBytes());
        long[] residue = IntModular.mod(value, modulus);
        assertEquals(magnitude.negate().mod(m), unsigned(residue));
        assertEquals(magnitude.negate().mod(m), new BigInteger(Int256.of(IntModular.toBigEndian(residue, 4)).toBytes()));
        assertArrayEquals(new long[0], IntModular.mod(value, Int256.parseInt(magnitude.toString())));
        assertEquals(ONE.shiftLeft(255).negate().mod(m), unsigned(IntModular.mod(Int256.MIN_VALUE, modulus)));
        long low = 0xfedc_ba98_7654_3210L, high = 0x1234_5678_9abc_def0L;
        assertArrayEquals(new long[] {0, 0, high, low}, IntModular.toBigEndian(new long[] {low, high}, 4));
    }

    @Test
    void keepsAllThirtyTwoProductWordsForShortAndWideModuli() {
        BigInteger minimum = ONE.shiftLeft(1023).negate();
        BigInteger product = minimum.multiply(minimum);
        for (Int1024 modulus : new Int1024[] {Int1024.of(3), Int1024.MAX_VALUE.subtract(Int1024.ONE)}) {
            BigInteger m = new BigInteger(modulus.toBytes());
            assertEquals(product.mod(m), unsigned(IntModular.multiplyMod(Int1024.MIN_VALUE, Int1024.MIN_VALUE, modulus)));
        }
    }
}

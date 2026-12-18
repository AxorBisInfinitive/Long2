package love.crysh.long2.util.interfaces;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import love.crysh.long2.binaries.binary1280.Binary1280;
import love.crysh.long2.binaries.binary1280.MutableBinary1280;

class ImmutableBinaryTest {
    @Test
    void markerReferencesPreservePureAndAssignResultCategories() {
        ImmutableBinary<?> immutable = Binary1280.of(3L);
        MutableBinary<?> mutable = MutableBinary1280.of(4L);

        ImmutableBinary<?> immutableProduct = immutable.multiply(mutable);
        MutableBinary<?> mutableProduct = mutable.multiply(immutable);
        MutableBinary<?> assigned = mutable.addAssign(immutable);

        assertInstanceOf(Binary1280.class, immutableProduct);
        assertInstanceOf(MutableBinary1280.class, mutableProduct);
        assertSame(mutable, assigned);
        assertEquals(Binary1280.of(12L), immutableProduct);
        assertEquals(Binary.Comparison.EQUAL, immutableProduct.compareNumerically(mutableProduct));
        assertEquals(Binary1280.of(7L), mutable.toImmutable());
    }

    @Test
    void mutableSnapshotIsTypedImmutableAndIndependent() {
        MutableBinary1280 source = MutableBinary1280.of(5L);
        ImmutableBinary<?> snapshot = source.toImmutable();

        source.set(-9L);

        assertInstanceOf(Binary1280.class, snapshot);
        assertEquals(Binary1280.of(5L), snapshot);
        assertEquals(Binary1280.of(-9L), source.toImmutable());
    }
}

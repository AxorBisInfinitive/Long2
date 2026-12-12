package love.crysh.long2.binaries.internal;

import org.junit.jupiter.api.Test;

import static love.crysh.long2.binaries.internal.UnsignedWords.DivisionPath.TEN;
import static love.crysh.long2.binaries.internal.UnsignedWords.DivisionPath.WIDE;
import static org.junit.jupiter.api.Assertions.assertEquals;

class UnsignedWordsDivisionPathTest {
    @Test
    void selectsFixedTenWordsForBothBaselineDistances() {
        for (boolean fullQuotient : new boolean[] {true, false}) {
            assertEquals(TEN, UnsignedWords.divisionPath(616, 615, fullQuotient));
            assertEquals(TEN, UnsignedWords.divisionPath(616, 616, fullQuotient));
            assertEquals(WIDE, UnsignedWords.divisionPath(616, 614, fullQuotient));
            assertEquals(WIDE, UnsignedWords.divisionPath(616, 617, fullQuotient));
        }
    }
}

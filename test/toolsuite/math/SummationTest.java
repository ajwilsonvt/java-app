package toolsuite.math;

import static toolsuite.testing.Assert.assertEquals;
import static toolsuite.testing.Assert.assertThrows;
import static toolsuite.testing.Assert.assertTrue;

import toolsuite.testing.Test;

public class SummationTest {

    @Test
    public void sumsSmallValues() {
        assertEquals(0L, Summation.sumTo(0));
        assertEquals(1L, Summation.sumTo(1));
        assertEquals(55L, Summation.sumTo(10));
    }

    @Test
    public void matchesTheOriginalIntCeiling() {
        assertEquals(2_147_450_880L, Summation.sumTo(65_535));
    }

    @Test
    public void reachesTheLongCeilingExactly() {
        assertEquals(9_223_372_034_707_292_160L, Summation.sumTo(Summation.MAX_N));
        assertTrue(Summation.sumTo(Summation.MAX_N) > 0, "no overflow at the maximum");
    }

    @Test
    public void rejectsOutOfDomainValues() {
        assertThrows(IllegalArgumentException.class, () -> Summation.sumTo(-1));
        assertThrows(IllegalArgumentException.class, () -> Summation.sumTo(Summation.MAX_N + 1));
        assertThrows(IllegalArgumentException.class, () -> Summation.sumTo(Long.MAX_VALUE));
    }

    @Test
    public void parsesPlainWholeNumbers() {
        assertEquals(42L, Summation.parseN("  42 "));
        assertEquals(Summation.MAX_N, Summation.parseN("4294967295"));
    }

    @Test
    public void explainsWhyInputIsRejected() {
        String[][] cases = {
                {"", "Enter a whole number"},
                {"abc", "not a whole number"},
                {"1,000", "without separators"},
                {"3.5", "not a whole number"},
                {"-4", "Negative"},
                {"4294967296", "overflow"},
                {"99999999999999999999999", "overflow"},
        };
        for (String[] c : cases) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Summation.parseN(c[0]));
            assertTrue(e.getMessage().contains(c[1]), "message for '" + c[0] + "' was: " + e.getMessage());
        }
    }
}

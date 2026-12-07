package toolsuite.math;

import java.math.BigInteger;

/**
 * Computes 1 + 2 + ... + n exactly in a long.
 *
 * The closed form n(n+1)/2 overflows if the product is formed before the
 * division, so the even factor is halved first. With that ordering the largest
 * n whose sum fits in a signed 64-bit long is 2^32 - 1.
 */
public final class Summation {

    /** Largest n for which n(n+1)/2 fits in a long: 2^32 - 1. */
    public static final long MAX_N = 4_294_967_295L;

    private static final BigInteger MAX_N_BIG = BigInteger.valueOf(MAX_N);

    private Summation() {
    }

    /**
     * Returns the sum of the integers from 1 to n.
     *
     * @throws IllegalArgumentException if n is outside [0, MAX_N]
     */
    public static long sumTo(long n) {
        if (n < 0 || n > MAX_N) {
            throw new IllegalArgumentException(outOfRangeMessage());
        }
        long a = n;
        long b = n + 1;
        if (a % 2 == 0) {
            a /= 2;
        } else {
            b /= 2;
        }
        return Math.multiplyExact(a, b);
    }

    /**
     * Parses user input as a whole number within the supported domain.
     *
     * @throws IllegalArgumentException with a user-facing message when the input
     *         is not a plain whole number or is out of range
     */
    public static long parseN(String input) {
        String text = input == null ? "" : input.trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Enter a whole number.");
        }
        if (!text.matches("[0-9]+")) {
            if (text.matches("-[0-9]+")) {
                throw new IllegalArgumentException("Negative numbers are not supported. " + outOfRangeMessage());
            }
            throw new IllegalArgumentException("\"" + text + "\" is not a whole number. Use digits only, without separators.");
        }
        BigInteger value = new BigInteger(text);
        if (value.compareTo(MAX_N_BIG) > 0) {
            throw new IllegalArgumentException("The sum would overflow a 64-bit integer. " + outOfRangeMessage());
        }
        return value.longValue();
    }

    private static String outOfRangeMessage() {
        return String.format("Choose n between 0 and %,d.", MAX_N);
    }
}

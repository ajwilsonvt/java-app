package toolsuite.text;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Remembers which strings have been seen, storing a 32-byte SHA-256 digest per
 * distinct value instead of the value itself.
 *
 * Memory grows with the number of distinct values, never with their length or
 * with the size of the input. An optional cap turns runaway growth into a clear
 * error instead of an OutOfMemoryError. A SHA-256 collision between two
 * different lines is astronomically unlikely and is treated as impossible.
 */
public final class DistinctSet {

    /** Thrown when more distinct values arrive than the configured cap allows. */
    public static final class LimitExceededException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        LimitExceededException(long limit) {
            super(String.format("More than %,d distinct lines; raise the limit or split the file.", limit));
        }
    }

    private final Set<Digest> seen = new HashSet<>();
    private final long limit;
    private final MessageDigest sha256;

    public DistinctSet(long limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        this.limit = limit;
        try {
            this.sha256 = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required by every Java platform", e);
        }
    }

    /** Records the value; returns true the first time it is seen. */
    public boolean add(String value) {
        Digest digest = new Digest(sha256.digest(value.getBytes(StandardCharsets.UTF_8)));
        if (seen.contains(digest)) {
            return false;
        }
        if (seen.size() >= limit) {
            throw new LimitExceededException(limit);
        }
        seen.add(digest);
        return true;
    }

    public int size() {
        return seen.size();
    }

    private static final class Digest {
        private final byte[] bytes;
        private final int hash;

        Digest(byte[] bytes) {
            this.bytes = bytes;
            this.hash = Arrays.hashCode(bytes);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Digest && Arrays.equals(bytes, ((Digest) other).bytes);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }
}

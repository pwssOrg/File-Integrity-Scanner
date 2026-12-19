package org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum;

import java.util.Locale;
import java.util.Optional;

/**
 * The hash algorithms stored for every file in the checksum table.
 *
 * Each constant maps to one checksum column. A checksum can be given with an
 * algorithm prefix (for example {@code sha256:F1426DB2...}); the prefix is
 * resolved to a constant with {@link #fromPrefix(String)}.
 */
public enum HashAlgorithm {

    /** SHA-256, stored in {@code checksum.checksum_sha256}. */
    SHA256,

    /** SHA-3 (256), stored in {@code checksum.checksum_sha3}. */
    SHA3,

    /** BLAKE2b, stored in {@code checksum.checksum_blake_2b}. */
    BLAKE2B;

    /**
     * Resolves an algorithm prefix to a {@link HashAlgorithm}.
     *
     * The match ignores case, dashes, underscores, spaces and parentheses, so
     * {@code sha256}, {@code SHA-256}, {@code sha3}, {@code SHA-3 (256)},
     * {@code sha3-256}, {@code blake2b} and {@code BLAKE2b-512} are all accepted.
     *
     * @param prefix the prefix in front of the ':' of a checksum
     * @return the matching algorithm, or an empty {@link Optional} if the prefix
     *         is unknown
     */
    public static Optional<HashAlgorithm> fromPrefix(String prefix) {

        if (prefix == null)
            return Optional.empty();

        final String normalized = prefix.toLowerCase(Locale.ROOT).replaceAll("[\\s\\-_()]", "");

        if (normalized.equals("sha256"))
            return Optional.of(SHA256);

        if (normalized.equals("sha3") || normalized.equals("sha3256"))
            return Optional.of(SHA3);

        if (normalized.matches("blake2b\\d*"))
            return Optional.of(BLAKE2B);

        return Optional.empty();
    }
}

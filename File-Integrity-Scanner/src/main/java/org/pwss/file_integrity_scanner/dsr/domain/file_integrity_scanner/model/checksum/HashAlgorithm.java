package org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum;

import java.util.Locale;
import java.util.Optional;

/**
 * The hash algorithms stored for every file in the checksum table.
 *
 * Each constant maps to one checksum column. A checksum can be given with an
 * algorithm prefix (for example {@code sha256:F1426DB2...}); the prefix is
 * resolved to a constant with {@link #fromPrefix(String)}.
 *
 * The values in the checksum table are written exactly as the
 * {@code algorithm-hash-extraction} library returns them, which is a print
 * prefix followed by the lowercase hex hash, for example
 * {@code SHA-256: f1426db2...}. {@link #toStoredValue(String)} builds that
 * stored form from a bare hash so that searches match the database values.
 */
public enum HashAlgorithm {

    /** SHA-256, stored in {@code checksum.checksum_sha256}. */
    SHA256("SHA-256: "),

    /** SHA-3 (256), stored in {@code checksum.checksum_sha3}. */
    SHA3("SHA-3 (256): "),

    /** BLAKE2b, stored in {@code checksum.checksum_blake_2b}. */
    BLAKE2B("BLAKE2b: ");

    /**
     * The prefix the hash library puts in front of the hex hash. It must match
     * {@code SHA256_PRINT_PREFIX}, {@code SHA3_PRINT_PREFIX} and
     * {@code BLAKE_2B_PRINT_PREFIX} in {@code lib.pwss.hash.file_hash_handler.FileHashBase}.
     */
    private final String storedPrefix;

    HashAlgorithm(String storedPrefix) {
        this.storedPrefix = storedPrefix;
    }

    /**
     * Gets the prefix that is stored in front of the hex hash in the database.
     *
     * @return the stored prefix, for example {@code "SHA-256: "}
     */
    public String storedPrefix() {
        return storedPrefix;
    }

    /**
     * Turns a bare lowercase hex hash into the form stored in the database.
     *
     * @param hexHash the lowercase hex hash without any prefix
     * @return the stored value, for example {@code SHA-256: f1426db2...}
     */
    public String toStoredValue(String hexHash) {
        return storedPrefix + hexHash;
    }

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

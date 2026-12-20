package org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.util;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.HashAlgorithm;

/**
 * Turns a checksum typed by a user into a bare lowercase hex hash.
 *
 * A user may send {@code sha256:F1426DB2...}, {@code SHA-256: f1426db2...} or
 * just {@code F1426DB2...}; all of them normalize to {@code f1426db2...}.
 *
 * Note that the database does not store the bare hash: the hash library
 * writes a print prefix in front of it (for example
 * {@code SHA-256: f1426db2...}). Use
 * {@link HashAlgorithm#toStoredValue(String)} to build the stored form before
 * comparing against the checksum table.
 */
public final class ChecksumNormalizer {

    /** Hex digits only. */
    private static final Pattern HEX = Pattern.compile("[0-9a-f]+");

    /** The shortest checksum accepted (128 bits). */
    static final int MIN_HEX_LENGTH = 32;

    /** The longest checksum accepted (1024 bits). */
    static final int MAX_HEX_LENGTH = 256;

    private ChecksumNormalizer() {
    }

    /**
     * A checksum split into its hash value and its optional algorithm prefix.
     *
     * @param hash            the lowercase hex value, without prefix
     * @param prefixAlgorithm the algorithm named by the prefix, or empty if there
     *                        was no prefix
     */
    public record NormalizedChecksum(String hash, Optional<HashAlgorithm> prefixAlgorithm) {
    }

    /**
     * Strips the optional algorithm prefix, trims and lowercases the checksum,
     * and checks that what is left is hex of a sensible length.
     *
     * @param rawChecksum the checksum as the user sent it
     * @return the normalized checksum
     * @throws IllegalArgumentException if the checksum is blank, has an unknown
     *                                  prefix, contains characters that are not
     *                                  hex, or has a length outside
     *                                  {@value #MIN_HEX_LENGTH}-{@value #MAX_HEX_LENGTH}
     */
    public static NormalizedChecksum normalize(String rawChecksum) throws IllegalArgumentException {

        if (rawChecksum == null || rawChecksum.isBlank())
            throw new IllegalArgumentException("Checksum cannot be blank");

        String value = rawChecksum.strip();
        Optional<HashAlgorithm> prefixAlgorithm = Optional.empty();

        final int separator = value.lastIndexOf(':');
        if (separator >= 0) {
            final String prefix = value.substring(0, separator);
            prefixAlgorithm = HashAlgorithm.fromPrefix(prefix);

            if (prefixAlgorithm.isEmpty())
                throw new IllegalArgumentException("Unknown checksum algorithm prefix");

            value = value.substring(separator + 1).strip();
        }

        value = value.toLowerCase(Locale.ROOT);

        if (value.length() < MIN_HEX_LENGTH || value.length() > MAX_HEX_LENGTH)
            throw new IllegalArgumentException(
                    "Checksum must be between " + MIN_HEX_LENGTH + " and " + MAX_HEX_LENGTH + " hex characters");

        if (!HEX.matcher(value).matches())
            throw new IllegalArgumentException("Checksum must only contain hex characters");

        return new NormalizedChecksum(value, prefixAlgorithm);
    }
}

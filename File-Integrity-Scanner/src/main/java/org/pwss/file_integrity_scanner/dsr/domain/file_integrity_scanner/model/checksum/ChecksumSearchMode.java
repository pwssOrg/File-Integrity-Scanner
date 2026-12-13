package org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum;

/**
 * How a checksum search matches against the stored hashes.
 */
public enum ChecksumSearchMode {

    /**
     * Match against one hash column only (faster). The column is chosen by the
     * algorithm prefix of the checksum, or by the request's {@code algorithm}
     * field, which defaults to {@link HashAlgorithm#SHA256}.
     */
    SINGLE_HASH,

    /**
     * Match against all hash columns: SHA-256, SHA-3 and BLAKE2b (slower).
     * Any algorithm prefix is stripped and ignored.
     */
    ALL_HASHES;
}

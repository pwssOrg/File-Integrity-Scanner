package org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.request.history_controller;

import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.ChecksumSearchMode;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.HashAlgorithm;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;

/**
 * A request to find the files whose scan summaries match a checksum.
 *
 * The checksum can be given with or without an algorithm prefix, for example
 * {@code sha256:F1426DB2796FA6E5...} or {@code F1426DB2796FA6E5...}. Letter
 * case is ignored.
 *
 * Missing optional values get defaults in the constructor:
 * {@code searchMode} becomes {@link ChecksumSearchMode#SINGLE_HASH} and
 * {@code limit} becomes {@link #DEFAULT_LIMIT}. {@code algorithm} stays null
 * when left out; see {@link #algorithm()}.
 */
@Schema(description = "Represents a request to search for files by checksum.")
public record SearchForFilesByChecksumRequest(

        /**
         * The checksum to search for, with or without an algorithm prefix.
         */
        @Schema(description = "The checksum to search for. An algorithm prefix (sha256:, sha3:, blake2b:) is optional and letter case is ignored.", example = "sha256:F1426DB2796FA6E56071B2D7E0A6A1C3C2E3A4B5C6D7E8F9A0B1C2D3E4F5A6B7", requiredMode = Schema.RequiredMode.REQUIRED) String checksum,

        /**
         * Whether to match one hash column (fast) or all hash columns (slow).
         */
        @Nullable @Schema(description = "SINGLE_HASH matches one hash column (faster). ALL_HASHES matches SHA-256, SHA-3 and BLAKE2b (slower).", defaultValue = "SINGLE_HASH") ChecksumSearchMode searchMode,

        /**
         * The hash column to match in SINGLE_HASH mode. If null, the algorithm
         * prefix of the checksum is used, else SHA256. If both are given they must
         * agree. Ignored in ALL_HASHES mode.
         */
        @Nullable @Schema(description = "The algorithm to match in SINGLE_HASH mode. If left out, the checksum's prefix is used, else SHA256. Must agree with the prefix if both are given. Ignored in ALL_HASHES mode.", example = "SHA256") HashAlgorithm algorithm,

        /**
         * The maximum number of files to return.
         */
        @Nullable @Schema(description = "The maximum number of files to return (1-" + SearchForFilesByChecksumRequest.MAX_LIMIT + ")", defaultValue = "" + SearchForFilesByChecksumRequest.DEFAULT_LIMIT, example = "100") Integer limit) {

    /** The number of files returned when no limit is given. */
    public static final int DEFAULT_LIMIT = 100;

    /** The highest limit a request may ask for. */
    public static final int MAX_LIMIT = 1000;

    /**
     * Constructs a new {@code SearchForFilesByChecksumRequest} and fills in
     * defaults for missing optional values.
     *
     * The checksum itself is checked and normalized by the service, so that an
     * invalid checksum gives a 400 response instead of a deserialization error.
     *
     * @param checksum   the checksum to search for, with or without an algorithm
     *                   prefix
     * @param searchMode SINGLE_HASH or ALL_HASHES; null means SINGLE_HASH
     * @param algorithm  the column to match in SINGLE_HASH mode; may be null
     * @param limit      the maximum number of files to return; null means
     *                   {@link #DEFAULT_LIMIT}
     */
    public SearchForFilesByChecksumRequest {
        searchMode = (searchMode == null) ? ChecksumSearchMode.SINGLE_HASH : searchMode;
        limit = (limit == null) ? DEFAULT_LIMIT : limit;
    }
}

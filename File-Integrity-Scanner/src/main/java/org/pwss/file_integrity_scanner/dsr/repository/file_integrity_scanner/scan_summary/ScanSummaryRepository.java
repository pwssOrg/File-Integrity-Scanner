package org.pwss.file_integrity_scanner.dsr.repository.file_integrity_scanner.scan_summary;

import java.util.List;

import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.entities.file.File;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.entities.scan.Scan;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.entities.scan_summary.ScanSummary;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repository interface for managing {@link ScanSummary} entities.
 *
 * This interface extends {@link JpaRepository}, providing standard CRUD
 * operations
 * to interact with the database table that stores scan summary information.
 */
public interface ScanSummaryRepository extends JpaRepository<ScanSummary, Long> {

    /**
     * Finds all scan summaries associated with a specific file.
     *
     * @param file the {@link File} entity for which to retrieve scan summaries
     * @return a list of {@link ScanSummary} entities associated with the given
     *         file,
     *         or an empty list if no scan summaries are found for the specified
     *         file
     */
    List<ScanSummary> findByFile(File file);

    /**
     * Finds all scan summaries associated with a specific scan.
     *
     * @param scan the {@link Scan} entity for which to retrieve scan summaries
     * @return a list of {@link ScanSummary} entities associated with the given
     *         scan,
     *         or an empty list if no scan summaries are found for the specified
     *         scan
     */
    List<ScanSummary> findByScan(Scan scan);

    /**
     * Finds all scan summaries associated with a specific file and where the scan
     * is marked as baseline.
     *
     * @param file the {@link File} entity for which to retrieve scan summaries
     * @return a list of {@link ScanSummary} entities that match both the specified
     *         file
     *         and have their scan's `isBaselineScan` property set to true,
     *         or an empty list if no such scan summaries are found.
     */
    List<ScanSummary> findByFileAndScan_isBaselineScanTrue(File file);

    /*
     * The checksum searches below run as one query each. The scan summaries
     * that match are found in a subquery, and only the files are returned. This
     * avoids loading every matching ScanSummary (with its Scan and Checksum) and
     * de-duplicating in Java: a file that was scanned many times with the same
     * hash appears once.
     */

    /**
     * Finds the files that have at least one scan summary whose SHA-256 checksum
     * equals the given hash.
     *
     * @param hash     the SHA-256 hash in its stored form, that is the hash
     *                 library's print prefix followed by the lowercase hex hash
     *                 ({@code SHA-256: f1426db2...}); see
     *                 {@link org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.HashAlgorithm#toStoredValue(String)}
     * @param pageable the result limit; files are ordered by path
     * @return the matching files, each listed once
     */
    @Query("""
            SELECT f FROM File f
            WHERE f.id IN (
                SELECT s.file.id FROM ScanSummary s
                WHERE s.checksum.checksumSha256 = :hash)
            ORDER BY f.path
            """)
    List<File> findFilesByChecksumSha256(@Param("hash") String hash, Pageable pageable);

    /**
     * Finds the files that have at least one scan summary whose SHA-3 checksum
     * equals the given hash.
     *
     * @param hash     the SHA-3 hash in its stored form
     *                 ({@code SHA-3 (256): f1426db2...})
     * @param pageable the result limit; files are ordered by path
     * @return the matching files, each listed once
     */
    @Query("""
            SELECT f FROM File f
            WHERE f.id IN (
                SELECT s.file.id FROM ScanSummary s
                WHERE s.checksum.checksumSha3 = :hash)
            ORDER BY f.path
            """)
    List<File> findFilesByChecksumSha3(@Param("hash") String hash, Pageable pageable);

    /**
     * Finds the files that have at least one scan summary whose BLAKE2b checksum
     * equals the given hash.
     *
     * @param hash     the BLAKE2b hash in its stored form
     *                 ({@code BLAKE2b: f1426db2...})
     * @param pageable the result limit; files are ordered by path
     * @return the matching files, each listed once
     */
    @Query("""
            SELECT f FROM File f
            WHERE f.id IN (
                SELECT s.file.id FROM ScanSummary s
                WHERE s.checksum.checksumBlake2b = :hash)
            ORDER BY f.path
            """)
    List<File> findFilesByChecksumBlake2b(@Param("hash") String hash, Pageable pageable);

    /**
     * Finds the files that have at least one scan summary where any of the
     * SHA-256, SHA-3 or BLAKE2b checksums equals the given hash.
     *
     * Each column stores its hash with a different prefix, so the same hex hash
     * is passed once per column, each in that column's stored form.
     *
     * This is one database round trip, not one per algorithm. It is still slower
     * than the single-hash queries because three columns are compared.
     *
     * @param sha256Hash  the hash in the stored SHA-256 form
     *                    ({@code SHA-256: f1426db2...})
     * @param sha3Hash    the hash in the stored SHA-3 form
     *                    ({@code SHA-3 (256): f1426db2...})
     * @param blake2bHash the hash in the stored BLAKE2b form
     *                    ({@code BLAKE2b: f1426db2...})
     * @param pageable    the result limit; files are ordered by path
     * @return the matching files, each listed once
     */
    @Query("""
            SELECT f FROM File f
            WHERE f.id IN (
                SELECT s.file.id FROM ScanSummary s
                WHERE s.checksum.checksumSha256 = :sha256Hash
                   OR s.checksum.checksumSha3 = :sha3Hash
                   OR s.checksum.checksumBlake2b = :blake2bHash)
            ORDER BY f.path
            """)
    List<File> findFilesByAnyChecksum(@Param("sha256Hash") String sha256Hash, @Param("sha3Hash") String sha3Hash,
            @Param("blake2bHash") String blake2bHash, Pageable pageable);
}

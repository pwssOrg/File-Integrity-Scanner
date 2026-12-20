package org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.scan_summary;

import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.entities.file.File;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.entities.scan.Scan;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.entities.scan_summary.ScanSummary;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.request.history_controller.GetSummaryForFileRequest;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.request.history_controller.GetSummaryForScanRequest;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.ChecksumSearchMode;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.HashAlgorithm;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.request.history_controller.SearchForFileRequest;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.request.history_controller.SearchForFilesByChecksumRequest;
import org.pwss.file_integrity_scanner.dsr.repository.file_integrity_scanner.scan_summary.ScanSummaryRepository;
import org.pwss.file_integrity_scanner.dsr.service.PWSSbaseService;
import org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.file.FileServiceImpl;
import org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.scan.ScanServiceImpl;
import org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.util.ChecksumNormalizer;
import org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.util.ChecksumNormalizer.NormalizedChecksum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class ScanSummaryServiceImpl extends PWSSbaseService<ScanSummaryRepository, ScanSummary, Long>
        implements ScanSummaryService {

    @Autowired
    private @Lazy ScanServiceImpl scanService;

    @Autowired
    private final FileServiceImpl fileService;

    private final org.slf4j.Logger log;

    @Autowired
    public ScanSummaryServiceImpl(ScanSummaryRepository repository, FileServiceImpl fileService) {
        super(repository);
        this.fileService = fileService;

        this.log = org.slf4j.LoggerFactory.getLogger(ScanSummaryServiceImpl.class);
    }

    @Override
    public void save(ScanSummary scanSummary) {
        repository.save(scanSummary);
    }

    @Override
    public List<ScanSummary> getScanSummaryForFile(GetSummaryForFileRequest request) throws SecurityException {

        if (validateRequest(request)) {

            final Optional<File> oPwssFile = fileService.findById(request.fileId());

            if (oPwssFile.isPresent()) {

                Optional<List<ScanSummary>> oScanSummaries = Optional.of(this.repository.findByFile(oPwssFile.get()));

                if (oScanSummaries.isPresent())
                    return oScanSummaries.get();
                else
                    return new LinkedList<>();

            } else {
                return new LinkedList<>();
            }

        }

        else {
            throw new SecurityException("Validation failed");
        }
    }

    @Override
    public List<ScanSummary> getScanSummaryForScan(GetSummaryForScanRequest request) throws SecurityException {

        if (validateRequest(request)) {

            Optional<Scan> oScan = scanService.findById(request.scanId());

            if (oScan.isPresent()) {

                Optional<List<ScanSummary>> oScanSummaries = Optional.of(this.repository.findByScan(oScan.get()));

                if (oScanSummaries.isPresent())
                    return oScanSummaries.get();
                else
                    return new LinkedList<>();
            }

            else {
                return new LinkedList<>();
            }
        } else
            throw new SecurityException();
    }

    @Override
    public List<ScanSummary> getMostRecentScanSummary() {

        Optional<Scan> oMostRecentScan = scanService.getMostRecentScan();

        if (oMostRecentScan.isPresent()) {
            Optional<List<ScanSummary>> oScanSummaries = Optional
                    .of(this.repository.findByScan(oMostRecentScan.get()));

            if (oScanSummaries.isPresent()) {
                return oScanSummaries.get();
            } else {
                return new LinkedList<>();
            }
        }
        return new LinkedList<>();
    }

    @Override
    public List<File> findFilesByBasenameLikeIgnoreCase(SearchForFileRequest request) throws SecurityException {

        if (validateRequest(request)) {

            List<File> listOfFiles = fileService.findFilesByBasenameLikeIgnoreCase(
                    request.searchQuery(),
                    request.limit(),
                    request.sortField(),
                    request.ascending());

            return listOfFiles;
        }

        else {
            throw new SecurityException("Validation failed");
        }

    }

    @Override
    public List<File> findFilesByChecksum(SearchForFilesByChecksumRequest request)
            throws SecurityException, IllegalArgumentException {

        // Only the checksum string is user text; the enums and the limit are typed.
        // The optional algorithm may be null, which validateRequest(request) would
        // reject, so the string is validated on its own.
        if (request == null || request.checksum() == null || !validateRequest(request.checksum()))
            throw new SecurityException("Validation failed");

        if (request.limit() < 1 || request.limit() > SearchForFilesByChecksumRequest.MAX_LIMIT)
            throw new IllegalArgumentException(
                    "Limit must be between 1 and " + SearchForFilesByChecksumRequest.MAX_LIMIT);

        final NormalizedChecksum checksum = ChecksumNormalizer.normalize(request.checksum());
        final Pageable pageable = PageRequest.of(0, request.limit());

        // The checksum table stores each hash with the print prefix of the hash
        // library in front of it (for example "SHA-256: f1426db2..."), so the bare
        // hex hash is turned into that stored form before it is compared.
        if (request.searchMode() == ChecksumSearchMode.ALL_HASHES) {
            log.debug("Searching all hash columns for a checksum");
            return repository.findFilesByAnyChecksum(
                    HashAlgorithm.SHA256.toStoredValue(checksum.hash()),
                    HashAlgorithm.SHA3.toStoredValue(checksum.hash()),
                    HashAlgorithm.BLAKE2B.toStoredValue(checksum.hash()),
                    pageable);
        }

        final HashAlgorithm algorithm = resolveAlgorithm(request.algorithm(), checksum);
        final String storedValue = algorithm.toStoredValue(checksum.hash());
        log.debug("Searching the {} hash column for a checksum", algorithm);

        return switch (algorithm) {
            case SHA256 -> repository.findFilesByChecksumSha256(storedValue, pageable);
            case SHA3 -> repository.findFilesByChecksumSha3(storedValue, pageable);
            case BLAKE2B -> repository.findFilesByChecksumBlake2b(storedValue, pageable);
        };
    }

    /**
     * Chooses the hash column for a single-hash search.
     *
     * @param requested the algorithm from the request, may be null
     * @param checksum  the normalized checksum, which may carry a prefix algorithm
     * @return the requested algorithm, else the prefix algorithm, else SHA256
     * @throws IllegalArgumentException if the request and the prefix name
     *                                  different algorithms
     */
    private HashAlgorithm resolveAlgorithm(HashAlgorithm requested, NormalizedChecksum checksum)
            throws IllegalArgumentException {

        final Optional<HashAlgorithm> fromPrefix = checksum.prefixAlgorithm();

        if (requested != null && fromPrefix.isPresent() && requested != fromPrefix.get())
            throw new IllegalArgumentException("Algorithm does not match the checksum prefix");

        if (requested != null)
            return requested;

        return fromPrefix.orElse(HashAlgorithm.SHA256);
    }

    @Override
    public Optional<ScanSummary> findScanSummaryWithHighestIdWhereScanBaselineIsSetToTrue(File file) {

        final List<ScanSummary> baseLineScanSummaries = repository.findByFileAndScan_isBaselineScanTrue(file);

        if (!baseLineScanSummaries.isEmpty()) {
            log.debug("There exists - {} baseline scan summaries", baseLineScanSummaries.size());

            return Optional.of(baseLineScanSummaries.stream().max(Comparator.comparing(ScanSummary::getId)).get());
        }

        else
            return Optional.empty();
    }

}
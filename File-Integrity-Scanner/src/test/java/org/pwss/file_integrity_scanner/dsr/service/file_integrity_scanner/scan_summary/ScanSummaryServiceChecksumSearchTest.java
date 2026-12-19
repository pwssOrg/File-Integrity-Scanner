package org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.scan_summary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.entities.file.File;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.ChecksumSearchMode;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.HashAlgorithm;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.request.history_controller.SearchForFilesByChecksumRequest;
import org.pwss.file_integrity_scanner.dsr.repository.file_integrity_scanner.scan_summary.ScanSummaryRepository;
import org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.file.FileServiceImpl;
import org.springframework.data.domain.Pageable;

/**
 * Unit tests for {@link ScanSummaryServiceImpl#findFilesByChecksum}. The
 * repository is mocked, so no database is needed.
 */
class ScanSummaryServiceChecksumSearchTest {

    private static final String UPPER = "F1426DB2796FA6E56071B2D7E0A6A1C3C2E3A4B5C6D7E8F9A0B1C2D3E4F5A6B7";
    private static final String LOWER = UPPER.toLowerCase();

    private ScanSummaryRepository repository;
    private ScanSummaryServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(ScanSummaryRepository.class);
        service = new ScanSummaryServiceImpl(repository, mock(FileServiceImpl.class));
    }

    private static SearchForFilesByChecksumRequest request(String checksum, ChecksumSearchMode mode,
            HashAlgorithm algorithm, Integer limit) {
        return new SearchForFilesByChecksumRequest(checksum, mode, algorithm, limit);
    }

    @Test
    void defaultsToSingleHashSha256AndLimit100() {
        SearchForFilesByChecksumRequest request = request(UPPER, null, null, null);
        assertEquals(ChecksumSearchMode.SINGLE_HASH, request.searchMode());
        assertEquals(SearchForFilesByChecksumRequest.DEFAULT_LIMIT, request.limit());

        service.findFilesByChecksum(request);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findFilesByChecksumSha256(eq(LOWER), pageable.capture());
        assertEquals(SearchForFilesByChecksumRequest.DEFAULT_LIMIT, pageable.getValue().getPageSize());
    }

    @Test
    void prefixedAndPlainHashRunTheSameQuery() {
        service.findFilesByChecksum(request("sha256:" + UPPER, null, null, null));
        service.findFilesByChecksum(request(UPPER, null, null, null));

        verify(repository, org.mockito.Mockito.times(2)).findFilesByChecksumSha256(eq(LOWER), any());
    }

    @Test
    void prefixChoosesTheHashColumn() {
        service.findFilesByChecksum(request("sha3:" + UPPER, ChecksumSearchMode.SINGLE_HASH, null, null));
        verify(repository).findFilesByChecksumSha3(eq(LOWER), any());

        service.findFilesByChecksum(request("blake2b:" + UPPER, ChecksumSearchMode.SINGLE_HASH, null, null));
        verify(repository).findFilesByChecksumBlake2b(eq(LOWER), any());
    }

    @Test
    void algorithmFieldChoosesTheHashColumnWithoutPrefix() {
        service.findFilesByChecksum(request(UPPER, ChecksumSearchMode.SINGLE_HASH, HashAlgorithm.BLAKE2B, null));

        verify(repository).findFilesByChecksumBlake2b(eq(LOWER), any());
    }

    @Test
    void algorithmFieldThatDisagreesWithPrefixIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.findFilesByChecksum(
                request("sha256:" + UPPER, ChecksumSearchMode.SINGLE_HASH, HashAlgorithm.SHA3, null)));

        verifyNoInteractions(repository);
    }

    @Test
    void allHashesSearchesEveryColumnInOneQuery() {
        service.findFilesByChecksum(request("sha256:" + UPPER, ChecksumSearchMode.ALL_HASHES, null, null));

        verify(repository).findFilesByAnyChecksum(eq(LOWER), any());
        verify(repository, never()).findFilesByChecksumSha256(anyString(), any());
        verify(repository, never()).findFilesByChecksumSha3(anyString(), any());
        verify(repository, never()).findFilesByChecksumBlake2b(anyString(), any());
    }

    @Test
    void returnsEveryFileThatSharesTheHash() {
        List<File> sharedHash = List.of(new File(), new File(), new File());
        when(repository.findFilesByAnyChecksum(eq(LOWER), any())).thenReturn(sharedHash);

        List<File> result = service.findFilesByChecksum(request(UPPER, ChecksumSearchMode.ALL_HASHES, null, 10));

        assertEquals(3, result.size());
    }

    @Test
    void limitIsPassedToTheQuery() {
        service.findFilesByChecksum(request(UPPER, ChecksumSearchMode.ALL_HASHES, null, 7));

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findFilesByAnyChecksum(eq(LOWER), pageable.capture());
        assertEquals(7, pageable.getValue().getPageSize());
    }

    @Test
    void limitOutOfRangeIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.findFilesByChecksum(request(UPPER, null, null, 0)));
        assertThrows(IllegalArgumentException.class, () -> service.findFilesByChecksum(
                request(UPPER, null, null, SearchForFilesByChecksumRequest.MAX_LIMIT + 1)));

        verifyNoInteractions(repository);
    }

    @Test
    void invalidChecksumIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.findFilesByChecksum(request("md5:" + UPPER, null, null, null)));
        assertThrows(IllegalArgumentException.class,
                () -> service.findFilesByChecksum(request("not a hash", null, null, null)));

        verifyNoInteractions(repository);
    }

    @Test
    void injectionPatternsFailValidation() {
        assertThrows(SecurityException.class,
                () -> service.findFilesByChecksum(request(UPPER + "; DROP TABLE file", null, null, null)));
        assertThrows(SecurityException.class,
                () -> service.findFilesByChecksum(request(null, null, null, null)));
        assertThrows(SecurityException.class, () -> service.findFilesByChecksum(null));

        verifyNoInteractions(repository);
    }
}

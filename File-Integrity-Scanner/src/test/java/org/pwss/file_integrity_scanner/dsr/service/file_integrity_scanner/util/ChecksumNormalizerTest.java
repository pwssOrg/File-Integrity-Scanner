package org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.pwss.file_integrity_scanner.dsr.domain.file_integrity_scanner.model.checksum.HashAlgorithm;
import org.pwss.file_integrity_scanner.dsr.service.file_integrity_scanner.util.ChecksumNormalizer.NormalizedChecksum;

class ChecksumNormalizerTest {

    private static final String UPPER = "F1426DB2796FA6E56071B2D7E0A6A1C3C2E3A4B5C6D7E8F9A0B1C2D3E4F5A6B7";
    private static final String LOWER = UPPER.toLowerCase();

    @Test
    void hashWithoutPrefixIsLowercasedAndHasNoAlgorithm() {
        NormalizedChecksum result = ChecksumNormalizer.normalize(UPPER);

        assertEquals(LOWER, result.hash());
        assertTrue(result.prefixAlgorithm().isEmpty());
    }

    @Test
    void sha256PrefixIsStripped() {
        NormalizedChecksum result = ChecksumNormalizer.normalize("sha256:" + UPPER);

        assertEquals(LOWER, result.hash());
        assertEquals(Optional.of(HashAlgorithm.SHA256), result.prefixAlgorithm());
    }

    @Test
    void prefixedAndPlainHashNormalizeToTheSameValue() {
        assertEquals(ChecksumNormalizer.normalize(UPPER).hash(),
                ChecksumNormalizer.normalize("sha256:" + UPPER).hash());
    }

    @Test
    void surroundingWhitespaceIsIgnored() {
        assertEquals(LOWER, ChecksumNormalizer.normalize("  SHA-256: " + UPPER + "  ").hash());
    }

    @ParameterizedTest
    @ValueSource(strings = { "sha256", "SHA256", "SHA-256", "sha_256" })
    void sha256PrefixVariants(String prefix) {
        assertEquals(Optional.of(HashAlgorithm.SHA256),
                ChecksumNormalizer.normalize(prefix + ":" + UPPER).prefixAlgorithm());
    }

    @ParameterizedTest
    @ValueSource(strings = { "sha3", "SHA3", "sha3-256", "SHA-3 (256)" })
    void sha3PrefixVariants(String prefix) {
        assertEquals(Optional.of(HashAlgorithm.SHA3),
                ChecksumNormalizer.normalize(prefix + ":" + UPPER).prefixAlgorithm());
    }

    @ParameterizedTest
    @ValueSource(strings = { "blake2b", "BLAKE2b", "blake2b-512" })
    void blake2bPrefixVariants(String prefix) {
        assertEquals(Optional.of(HashAlgorithm.BLAKE2B),
                ChecksumNormalizer.normalize(prefix + ":" + UPPER).prefixAlgorithm());
    }

    @ParameterizedTest
    @ValueSource(strings = { "md5", "sha1", "sha512", "" })
    void unknownPrefixIsRejected(String prefix) {
        assertThrows(IllegalArgumentException.class, () -> ChecksumNormalizer.normalize(prefix + ":" + UPPER));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "   ", "abc123", "sha256:", "not-hex-not-hex-not-hex-not-hex-not-hex" })
    void invalidChecksumIsRejected(String checksum) {
        assertThrows(IllegalArgumentException.class, () -> ChecksumNormalizer.normalize(checksum));
    }

    @Test
    void nullChecksumIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChecksumNormalizer.normalize(null));
    }

    @Test
    void nonHexCharacterIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ChecksumNormalizer.normalize(UPPER.substring(1) + "G"));
    }

    @Test
    void tooLongChecksumIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ChecksumNormalizer.normalize("a".repeat(ChecksumNormalizer.MAX_HEX_LENGTH + 1)));
    }
}

package com.jobportal.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    FileStorageService storage;

    @BeforeEach
    void setUp() {
        storage = new FileStorageService(tempDir.toString());
    }

    private MockMultipartFile file(String type, byte[] bytes) {
        return new MockMultipartFile("resume", "cv.pdf", type, bytes);
    }

    private int statusOf(MockMultipartFile f) {
        return assertThrows(ResponseStatusException.class, () -> storage.storePdf(f)).getStatusCode().value();
    }

    @Test
    void validPdfIsStoredUnderRandomName() {
        String name = storage.storePdf(file("application/pdf", "%PDF-1.4 hello".getBytes()));

        assertTrue(name.endsWith(".pdf"));
        assertNotEquals("cv.pdf", name);
        assertTrue(Files.exists(tempDir.resolve(name)));
    }

    @Test
    void emptyFileIsRejected() {
        assertEquals(400, statusOf(file("application/pdf", new byte[0])));
    }

    @Test
    void wrongContentTypeIsRejected() {
        assertEquals(415, statusOf(file("image/png", "%PDF-1.4".getBytes())));
    }

    @Test
    void fakePdfWithCorrectHeaderTypeButWrongBytesIsRejected() {
        assertEquals(415, statusOf(file("application/pdf", "this is not a pdf".getBytes())));
    }

    @Test
    void fileOverFiveMbIsRejected() {
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy("%PDF-".getBytes(), 0, big, 0, 5);
        assertEquals(413, statusOf(file("application/pdf", big)));
    }

    @Test
    void deleteRemovesTheFile() {
        String name = storage.storePdf(file("application/pdf", "%PDF-1.4 hello".getBytes()));
        storage.delete(name);
        assertFalse(Files.exists(tempDir.resolve(name)));
    }
}

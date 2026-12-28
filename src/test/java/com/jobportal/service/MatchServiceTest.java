package com.jobportal.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class MatchServiceTest {

    @TempDir
    Path dir;

    private final MatchService service = new MatchService("fake-key", "test-model");

    @Test
    void blankApiKeyGivesFallback() {
        MatchService noKey = new MatchService("", "test-model");

        assertNull(noKey.score(dir.resolve("cv.pdf"), "Java").score());
    }

    @Test
    void missingFileGivesFallback() {
        var result = service.score(dir.resolve("missing.pdf"), "Java");

        assertNull(result.score());
        assertEquals("Score not available", result.reason());
    }

    @Test
    void pdfWithoutTextGivesFallback() throws Exception {
        Path pdf = dir.resolve("blank.pdf");
        try (PDDocument doc = new PDDocument()) {
            doc.addPage(new PDPage());
            doc.save(pdf.toFile());
        }

        assertNull(service.score(pdf, "Java").score());
    }
}

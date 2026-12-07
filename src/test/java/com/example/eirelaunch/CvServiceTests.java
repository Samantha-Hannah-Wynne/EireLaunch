package com.example.eirelaunch;

import com.example.eirelaunch.service.CvService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CvServiceTests {

    private final CvService cvs = new CvService();

    @Test
    void realPdfIsAccepted() {
        byte[] content = TestCv.pdf("My CV");
        assertThat(cvs.validateAndRead(file("cv.pdf", "application/pdf", content))).isEqualTo(content);
    }

    @Test
    void renamedTextIsRejected() {
        assertThatThrownBy(() -> cvs.validateAndRead(file("cv.pdf", "application/pdf", "not a PDF".getBytes())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("could not be read");
    }

    @Test
    void missingAndEmptyFilesAreRejected() {
        assertThatThrownBy(() -> cvs.validateAndRead(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cvs.validateAndRead(file("cv.pdf", "application/pdf", new byte[0])))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void wrongExtensionAndContentTypeAreRejected() {
        byte[] content = TestCv.pdf("My CV");
        assertThatThrownBy(() -> cvs.validateAndRead(file("cv.html", "application/pdf", content)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cvs.validateAndRead(file("cv.pdf", "text/html", content)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void oversizedPdfIsRejected() {
        assertThatThrownBy(() -> cvs.validateAndRead(file("cv.pdf", "application/pdf",
                new byte[CvService.MAX_BYTES + 1])))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("2 MB");
    }

    @Test
    void passwordProtectedPdfIsRejected() throws Exception {
        byte[] content;
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.protect(new StandardProtectionPolicy("owner-password", "reader-password", new AccessPermission()));
            document.save(output);
            content = output.toByteArray();
        }
        assertThatThrownBy(() -> cvs.validateAndRead(file("cv.pdf", "application/pdf", content)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private MockMultipartFile file(String name, String type, byte[] content) {
        return new MockMultipartFile("cv", name, type, content);
    }
}

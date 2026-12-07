package com.example.eirelaunch;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

class TestCv {

    static byte[] pdf(String title) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.addPage(new PDPage());
            document.getDocumentInformation().setTitle(title);
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new AssertionError("Could not create the test PDF.", exception);
        }
    }

    static MockMultipartFile file(String title) {
        return new MockMultipartFile("cv", "cv.pdf", "application/pdf", pdf(title));
    }
}

package com.example.eirelaunch.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class CvService {

    public static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final Logger log = LoggerFactory.getLogger(CvService.class);

    public byte[] validateAndRead(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Upload your CV as a PDF.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("Your CV must be 2 MB or smaller.");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")
                || !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new IllegalArgumentException("Choose a PDF file for your CV.");
        }

        try {
            byte[] content = file.getBytes();
            if (content.length > MAX_BYTES) {
                throw new IllegalArgumentException("Your CV must be 2 MB or smaller.");
            }
            // Open the file with PDFBox to make sure it is a real, readable PDF.
            try (PDDocument document = Loader.loadPDF(content)) {
                if (document.isEncrypted() || document.getNumberOfPages() == 0) {
                    throw new IllegalArgumentException("Choose a PDF with at least one page and no password protection.");
                }
            }
            return content;
        } catch (IOException exception) {
            log.info("CV rejected: PDF could not be read");
            throw new IllegalArgumentException("The PDF could not be read. Export your CV as a PDF and try again.");
        }
    }
}

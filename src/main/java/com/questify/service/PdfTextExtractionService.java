package com.questify.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class PdfTextExtractionService {

    /**
     * Caps the amount of text sent to the AI so a large PDF doesn't blow the
     * model's context window or run up token cost. This is plenty of material
     * to generate a solid MCQ set from.
     */
    private static final int MAX_CHARS = 12_000;

    public String extractText(MultipartFile pdfFile) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdfFile.getBytes())) {
            if (document.isEncrypted()) {
                throw new IOException("The uploaded PDF is password-protected and can't be read.");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);

            if (text == null || text.isBlank()) {
                throw new IOException("No extractable text was found in this PDF (it may be a scanned image).");
            }

            text = text.trim();
            return text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) : text;
        }
    }
}

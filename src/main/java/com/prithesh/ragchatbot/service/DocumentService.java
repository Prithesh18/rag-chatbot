package com.prithesh.ragchatbot.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class DocumentService {

    private String documentText = "";

    // Extract text and store it in memory
    public void processDocument(MultipartFile file) throws IOException {
        this.documentText = extractText(file);

        System.out.println("===== DOCUMENT TEXT =====");
        System.out.println(documentText.substring(0, Math.min(500, documentText.length())));
        System.out.println("=========================");
    }

    // This method is required by ChatController and RagService
    public String getDocumentText() {
        return documentText;
    }

    // Extract text from PDF or DOCX
    private String extractText(MultipartFile file) throws IOException {

        String fileName = file.getOriginalFilename();

        if (fileName == null) {
            throw new IOException("Invalid file");
        }

        fileName = fileName.toLowerCase();

        if (fileName.endsWith(".pdf")) {

            try (PDDocument document = Loader.loadPDF(file.getBytes())) {

                PDFTextStripper stripper = new PDFTextStripper();

                return stripper.getText(document);
            }
        }

        if (fileName.endsWith(".docx")) {

            try (XWPFDocument document = new XWPFDocument(file.getInputStream());
                 XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {

                return extractor.getText();
            }
        }

        throw new IOException("Only PDF and DOCX files are supported");
    }
}
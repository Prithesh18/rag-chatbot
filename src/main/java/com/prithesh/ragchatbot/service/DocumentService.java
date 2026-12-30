package com.prithesh.ragchatbot.service;

import com.prithesh.ragchatbot.exception.ApiException;
import com.prithesh.ragchatbot.model.UploadResponse;
import com.prithesh.ragchatbot.rag.Chunk;
import com.prithesh.ragchatbot.rag.ChunkingService;
import com.prithesh.ragchatbot.rag.PageText;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

/**
 * Reads uploaded files, splits them into chunks and keeps them in memory, keyed by document id.
 * Each upload gets its own id, so users no longer overwrite each other's document.
 * Only the newest {@value #MAX_DOCUMENTS} documents are kept so memory cannot grow forever.
 */
@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);
    private static final int MAX_DOCUMENTS = 100;

    public record StoredDocument(String id, String fileName, List<Chunk> chunks) {
    }

    private final ChunkingService chunkingService;

    private final Map<String, StoredDocument> store = Collections.synchronizedMap(
            new LinkedHashMap<String, StoredDocument>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, StoredDocument> eldest) {
                    return size() > MAX_DOCUMENTS;
                }
            });

    public DocumentService(ChunkingService chunkingService) {
        this.chunkingService = chunkingService;
    }

    public UploadResponse processDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The uploaded file is empty");
        }
        String name = Optional.ofNullable(file.getOriginalFilename()).orElse("").trim();
        String lower = name.toLowerCase(Locale.ROOT);

        List<PageText> pages;
        try {
            byte[] bytes = file.getBytes();
            if (lower.endsWith(".pdf") && startsWith(bytes, '%', 'P', 'D', 'F')) {
                pages = extractPdf(bytes);
            } else if (lower.endsWith(".docx") && startsWith(bytes, 'P', 'K')) {
                pages = extractDocx(bytes);
            } else {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Only valid PDF and DOCX files are supported");
            }
        } catch (IOException e) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Could not read this file. It may be corrupted or password protected.", e);
        }

        int characters = pages.stream().mapToInt(p -> p.text().length()).sum();
        List<Chunk> chunks = chunkingService.chunk(pages);
        if (chunks.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "No text could be extracted. Scanned/image-only documents are not supported yet.");
        }

        String id = UUID.randomUUID().toString();
        store.put(id, new StoredDocument(id, name, chunks));
        log.info("Indexed document {} ({} chars, {} chunks)", id, characters, chunks.size());
        return new UploadResponse(id, name, characters, chunks.size());
    }

    public StoredDocument get(String id) {
        StoredDocument doc = store.get(id);
        if (doc == null) {
            throw new ApiException(HttpStatus.NOT_FOUND,
                    "Document not found. Please upload it again (documents are kept in memory).");
        }
        return doc;
    }

    private List<PageText> extractPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<PageText> pages = new ArrayList<>();
            for (int p = 1; p <= document.getNumberOfPages(); p++) {
                stripper.setStartPage(p);
                stripper.setEndPage(p);
                pages.add(new PageText(p, stripper.getText(document)));
            }
            return pages;
        }
    }

    private List<PageText> extractDocx(byte[] bytes) throws IOException {
        try (XWPFDocument document = new XWPFDocument(new java.io.ByteArrayInputStream(bytes));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return List.of(new PageText(null, extractor.getText()));
        }
    }

    private static boolean startsWith(byte[] bytes, char... prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (bytes[i] != (byte) prefix[i]) {
                return false;
            }
        }
        return true;
    }
}

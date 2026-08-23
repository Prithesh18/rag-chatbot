package com.prithesh.ragchatbot.controller;

import com.prithesh.ragchatbot.model.QuestionRequest;
import com.prithesh.ragchatbot.service.DocumentService;
import com.prithesh.ragchatbot.service.RagService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174"})
@RestController
@RequestMapping("/api")
public class ChatController {

    private final DocumentService documentService;
    private final RagService ragService;

    public ChatController(DocumentService documentService, RagService ragService) {
        this.documentService = documentService;
        this.ragService = ragService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> upload(@RequestParam("file") MultipartFile file) throws Exception {
        documentService.processDocument(file);
        return ResponseEntity.ok("Document uploaded and indexed successfully!");
    }

    @PostMapping("/ask")
    public ResponseEntity<String> ask(@RequestBody QuestionRequest request) {
        String answer = ragService.askQuestion(
                documentService.getDocumentText(),
                request.getQuestion()
        );
        return ResponseEntity.ok(answer);
    }
}
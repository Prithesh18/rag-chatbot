package com.prithesh.ragchatbot.controller;

import com.prithesh.ragchatbot.model.AskResponse;
import com.prithesh.ragchatbot.model.QuestionRequest;
import com.prithesh.ragchatbot.model.UploadResponse;
import com.prithesh.ragchatbot.service.DocumentService;
import com.prithesh.ragchatbot.service.RagService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
    public UploadResponse upload(@RequestParam("file") MultipartFile file) {
        return documentService.processDocument(file);
    }

    @PostMapping("/ask")
    public AskResponse ask(@Valid @RequestBody QuestionRequest request) {
        return ragService.ask(request.documentId(), request.question());
    }
}

package com.prithesh.ragchatbot.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionRequest(
        @NotBlank(message = "documentId is required") String documentId,
        @NotBlank(message = "question must not be empty")
        @Size(max = 1000, message = "question must be at most 1000 characters") String question) {
}

package com.prithesh.ragchatbot.model;

public record UploadResponse(String documentId, String fileName, int characters, int chunks) {
}

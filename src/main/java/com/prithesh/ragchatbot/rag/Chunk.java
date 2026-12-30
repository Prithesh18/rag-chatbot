package com.prithesh.ragchatbot.rag;

/** A slice of the document. {@code page} is null when the format has no page concept (DOCX). */
public record Chunk(int index, Integer page, String text) {
}

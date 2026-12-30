package com.prithesh.ragchatbot.rag;

/** Raw text of one page (page is null for formats without pages). */
public record PageText(Integer page, String text) {
}

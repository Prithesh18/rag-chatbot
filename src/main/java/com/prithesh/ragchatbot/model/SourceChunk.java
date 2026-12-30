package com.prithesh.ragchatbot.model;

/** A piece of the document that was used to answer a question. */
public record SourceChunk(int chunkIndex, Integer page, double score, String snippet) {
}

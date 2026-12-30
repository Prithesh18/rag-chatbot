package com.prithesh.ragchatbot.rag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits page text into overlapping chunks, preferring to cut at paragraph or sentence ends
 * so a chunk reads naturally. Chunks never cross page boundaries, which keeps citations accurate.
 */
@Service
public class ChunkingService {

    private final int chunkSize;
    private final int overlap;

    public ChunkingService(@Value("${rag.chunk-size:1000}") int chunkSize,
                           @Value("${rag.chunk-overlap:150}") int overlap) {
        if (chunkSize < 100 || overlap < 0 || overlap >= chunkSize / 2) {
            throw new IllegalArgumentException("Need chunk-size >= 100 and 0 <= chunk-overlap < chunk-size/2");
        }
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    public List<Chunk> chunk(List<PageText> pages) {
        List<Chunk> chunks = new ArrayList<>();
        for (PageText page : pages) {
            for (String piece : split(page.text())) {
                chunks.add(new Chunk(chunks.size(), page.page(), piece));
            }
        }
        return chunks;
    }

    List<String> split(String raw) {
        String text = raw == null ? "" : raw
                .replace("\r", "")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();

        List<String> out = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            if (end < text.length()) {
                int cut = lastBoundary(text, start + chunkSize * 7 / 10, end);
                if (cut > start) {
                    end = cut;
                }
            }
            String piece = text.substring(start, end).trim();
            if (!piece.isEmpty()) {
                out.add(piece);
            }
            if (end >= text.length()) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
        }
        return out;
    }

    /** Index just after the last paragraph/sentence/word boundary in [from, to), or -1. */
    private int lastBoundary(String text, int from, int to) {
        for (int i = to - 1; i >= from; i--) {
            char c = text.charAt(i);
            if (c == '\n') {
                return i + 1;
            }
            if ((c == '.' || c == '!' || c == '?') && i + 1 < text.length() && text.charAt(i + 1) == ' ') {
                return i + 1;
            }
        }
        for (int i = to - 1; i >= from; i--) {
            if (text.charAt(i) == ' ') {
                return i + 1;
            }
        }
        return -1;
    }
}

package com.prithesh.ragchatbot.rag;

import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keyword retrieval using the BM25 ranking function (the same family of scoring used by
 * Elasticsearch/Lucene). Returns only the chunks that actually share terms with the question.
 *
 * It is lexical, not semantic: "automobile" will not match "car". It is deliberately behind a
 * small interface-like method so an embedding/pgvector retriever can replace it later.
 */
@Component
public class Bm25Retriever {

    private static final double K1 = 1.5;
    private static final double B = 0.75;
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "the", "and", "or", "of", "to", "in", "on", "at", "for", "with", "by", "from",
            "is", "are", "was", "were", "be", "been", "it", "this", "that", "these", "those", "as",
            "what", "which", "who", "whom", "how", "when", "where", "why", "do", "does", "did",
            "me", "my", "i", "you", "your", "about", "tell", "give", "please", "can", "could");

    public List<ScoredChunk> retrieve(List<Chunk> chunks, String query, int topK) {
        List<String> queryTerms = tokenize(query).stream().distinct().toList();
        if (chunks.isEmpty() || queryTerms.isEmpty()) {
            return List.of();
        }

        List<List<String>> docs = chunks.stream().map(c -> tokenize(c.text())).toList();
        double avgLen = docs.stream().mapToInt(List::size).average().orElse(1);
        int n = chunks.size();

        Map<String, Integer> docFreq = new HashMap<>();
        for (String term : queryTerms) {
            int df = 0;
            for (List<String> d : docs) {
                if (d.contains(term)) {
                    df++;
                }
            }
            docFreq.put(term, df);
        }

        List<ScoredChunk> scored = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<String> doc = docs.get(i);
            Map<String, Integer> tf = new HashMap<>();
            for (String t : doc) {
                tf.merge(t, 1, Integer::sum);
            }
            double score = 0;
            for (String term : queryTerms) {
                int f = tf.getOrDefault(term, 0);
                if (f == 0) {
                    continue;
                }
                int df = docFreq.get(term);
                double idf = Math.log(1 + (n - df + 0.5) / (df + 0.5));
                score += idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * doc.size() / avgLen));
            }
            if (score > 0) {
                scored.add(new ScoredChunk(chunks.get(i), score));
            }
        }
        scored.sort(Comparator.comparingDouble(ScoredChunk::score).reversed());
        return scored.size() > topK ? scored.subList(0, topK) : scored;
    }

    /** Words that describe the request itself, not anything inside the document. */
    private static final Set<String> OVERVIEW_WORDS = Set.of(
            "summary", "summarize", "summarise", "overview", "gist", "document", "doc", "file", "pdf",
            "docx", "whole", "entire", "main", "key", "points", "brief", "short", "contain", "contains");
    private static final Pattern OVERVIEW_INTENT = Pattern.compile(
            "\\b(summary|summari[sz]e|overview|gist|main points|key points)\\b"
                    + "|\\bwhat(\\s+is|'s|\\s+does)\\s+(this|the)\\s+(document|doc|file|pdf)\\b",
            Pattern.CASE_INSENSITIVE);

    /** True for questions about the document as a whole, such as "Summarize this". */
    public boolean isOverviewQuestion(String question) {
        if (!OVERVIEW_INTENT.matcher(question).find()) {
            return false;
        }
        Matcher m = TOKEN.matcher(question.toLowerCase(Locale.ROOT));
        while (m.find()) {
            String word = m.group();
            // "s" comes from "what's"
            if (!word.equals("s") && !STOP_WORDS.contains(word) && !OVERVIEW_WORDS.contains(word)) {
                return false; // names a topic, e.g. "summarize the refund policy"
            }
        }
        return true;
    }

    /** Up to {@code count} chunks spread evenly from the start of the document to the end. */
    public List<ScoredChunk> spread(List<Chunk> chunks, int count) {
        int size = Math.min(count, chunks.size());
        List<ScoredChunk> picked = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            int index = size == 1 ? 0 : (int) Math.round(i * (chunks.size() - 1.0) / (size - 1));
            picked.add(new ScoredChunk(chunks.get(index), 0));
        }
        return picked;
    }

    /**
     * Light English stemmer so "skills" matches "skill" and "managed" matches "manage".
     * The result is only used for matching, so it need not be a real word.
     */
    static String stem(String word) {
        String w = word;
        if (w.length() > 4 && w.endsWith("ies")) {
            w = w.substring(0, w.length() - 3) + "y";
        } else if (w.length() > 3 && w.endsWith("s")
                && !w.endsWith("ss") && !w.endsWith("us") && !w.endsWith("is")) {
            w = w.substring(0, w.length() - 1);
        }
        int suffix = w.length() > 5 && w.endsWith("ing") ? 3 : w.length() > 4 && w.endsWith("ed") ? 2 : 0;
        if (suffix > 0) {
            w = w.substring(0, w.length() - suffix);
            int n = w.length();
            // running -> run, but keep skill, pass, buzz
            if (n > 3 && w.charAt(n - 1) == w.charAt(n - 2) && "lsz".indexOf(w.charAt(n - 1)) < 0) {
                w = w.substring(0, n - 1);
            }
        }
        if (w.length() > 3 && w.endsWith("e")) {
            w = w.substring(0, w.length() - 1);
        }
        return w;
    }

    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        Matcher m = TOKEN.matcher(text.toLowerCase(Locale.ROOT));
        while (m.find()) {
            String t = m.group();
            if (!STOP_WORDS.contains(t)) {
                tokens.add(stem(t));
            }
        }
        return tokens;
    }
}

package com.prithesh.ragchatbot.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class Bm25RetrieverTest {

    private final Bm25Retriever retriever = new Bm25Retriever();

    private final List<Chunk> doc = List.of(
            new Chunk(0, 1, "The refund policy allows returns within 30 days of purchase with a receipt."),
            new Chunk(1, 2, "Our offices are located in Bengaluru and Mumbai."),
            new Chunk(2, 3, "Shipping takes five to seven business days for domestic orders."),
            new Chunk(3, 3, "Refund requests are processed by the finance team within 7 days."));

    @Test
    void ranksTheMostRelevantChunkFirstAndDropsUnrelatedOnes() {
        List<ScoredChunk> hits = retriever.retrieve(doc, "What is the refund policy?", 3);

        assertThat(hits.get(0).chunk().index()).isEqualTo(0);
        assertThat(hits).hasSize(2);
    }

    @Test
    void unrelatedOrStopWordOnlyQuestionsFindNothing() {
        assertThat(retriever.retrieve(doc, "quantum physics", 3)).isEmpty();
        assertThat(retriever.retrieve(doc, "the and of", 3)).isEmpty();
        assertThat(retriever.retrieve(List.of(), "refund", 3)).isEmpty();
    }

    @Test
    void matchesDifferentFormsOfAWord() {
        assertThat(retriever.retrieve(doc, "refunds", 3)).hasSize(2);
        assertThat(retriever.retrieve(doc, "shipped order", 3).get(0).chunk().index()).isEqualTo(2);
        assertThat(Bm25Retriever.stem("skills")).isEqualTo(Bm25Retriever.stem("skill"));
        assertThat(Bm25Retriever.stem("managed")).isEqualTo(Bm25Retriever.stem("manage"));
        assertThat(Bm25Retriever.stem("running")).isEqualTo(Bm25Retriever.stem("run"));
    }

    @Test
    void recognisesOnlyWholeDocumentQuestionsAsOverviews() {
        assertThat(retriever.isOverviewQuestion("Summarize this document")).isTrue();
        assertThat(retriever.isOverviewQuestion("What's this file about?")).isTrue();
        assertThat(retriever.isOverviewQuestion("Give me the main points")).isTrue();
        assertThat(retriever.isOverviewQuestion("Summarize the refund policy")).isFalse();
        assertThat(retriever.isOverviewQuestion("Where are the offices?")).isFalse();
    }

    @Test
    void spreadCoversStartAndEndOfTheDocument() {
        assertThat(retriever.spread(doc, 2)).extracting(h -> h.chunk().index()).containsExactly(0, 3);
        assertThat(retriever.spread(doc, 10)).hasSize(4);
    }

    @Test
    void respectsTopK() {
        assertThat(retriever.retrieve(doc, "refund", 1)).hasSize(1);
    }
}

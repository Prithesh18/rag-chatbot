package com.prithesh.ragchatbot.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChunkingServiceTest {

    private final ChunkingService service = new ChunkingService(1000, 150);

    @Test
    void longTextIsSplitIntoBoundedChunksCutAtSentenceEnds() {
        String text = "Sentence number talks about a topic. ".repeat(200);
        List<String> parts = service.split(text);

        assertThat(parts.size()).isGreaterThan(5);
        assertThat(parts).allSatisfy(p -> assertThat(p.length()).isLessThanOrEqualTo(1000));
        assertThat(parts.subList(0, parts.size() - 1)).allSatisfy(p -> assertThat(p).endsWith("."));
    }

    @Test
    void blankOrNullTextGivesNoChunks() {
        assertThat(service.split("   ")).isEmpty();
        assertThat(service.split(null)).isEmpty();
    }

    @Test
    void textWithoutSpacesStillTerminates() {
        assertThat(service.split("x".repeat(2500))).hasSizeGreaterThanOrEqualTo(3);
    }

    @Test
    void chunksKeepTheirPageAndNeverCrossPages() {
        List<Chunk> chunks = service.chunk(List.of(
                new PageText(1, "Page one text. ".repeat(100)),
                new PageText(2, "Page two text.")));

        assertThat(chunks.stream().map(Chunk::page).distinct()).containsExactly(1, 2);
        assertThat(chunks.get(chunks.size() - 1).index()).isEqualTo(chunks.size() - 1);
    }
}

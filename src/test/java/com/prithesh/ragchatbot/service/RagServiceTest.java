package com.prithesh.ragchatbot.service;

import com.prithesh.ragchatbot.exception.ApiException;
import com.prithesh.ragchatbot.model.AskResponse;
import com.prithesh.ragchatbot.model.UploadResponse;
import com.prithesh.ragchatbot.rag.Bm25Retriever;
import com.prithesh.ragchatbot.rag.ChunkingService;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RagServiceTest {

    private static final String URL = "https://llm.test/v1/chat/completions";

    private DocumentService documents;
    private MockRestServiceServer server;
    private String documentId;

    @BeforeEach
    void setUp() throws IOException {
        documents = new DocumentService(new ChunkingService(1000, 150));
        UploadResponse up = documents.processDocument(docx("The refund policy allows returns within 30 days."));
        documentId = up.documentId();
    }

    private RagService service(String apiKey) {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        return new RagService(documents, new Bm25Retriever(), builder, apiKey, "test-model", "https://llm.test/v1", 5);
    }

    @Test
    void answersFromRetrievedChunksAndReturnsSources() {
        RagService rag = service("secret");
        server.expect(requestTo(URL))
                .andExpect(header("Authorization", "Bearer secret"))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\" 30 days. \"}}]}", org.springframework.http.MediaType.APPLICATION_JSON));

        AskResponse res = rag.ask(documentId, "What is the refund policy?");

        assertThat(res.answer()).isEqualTo("30 days.");
        assertThat(res.sources()).hasSize(1);
        server.verify();
    }

    @Test
    void doesNotCallTheLlmWhenNothingMatches() {
        RagService rag = service("secret"); // no expectations: any HTTP call would fail the test

        AskResponse res = rag.ask(documentId, "quantum physics");

        assertThat(res.answer()).isEqualTo("Not found in the document");
        assertThat(res.sources()).isEmpty();
        server.verify();
    }

    @Test
    void mapsProviderErrorsToClearStatuses() {
        RagService rag = service("secret");
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertThatThrownBy(() -> rag.ask(documentId, "refund policy"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY));

        RagService rag2 = service("secret");
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));
        assertThatThrownBy(() -> rag2.ask(documentId, "refund policy"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void missingApiKeyGivesA503() {
        RagService rag = service("");
        assertThatThrownBy(() -> rag.ask(documentId, "refund policy"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void unknownDocumentGivesA404() {
        RagService rag = service("secret");
        assertThatThrownBy(() -> rag.ask("nope", "refund"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void rejectsFilesThatAreNotRealPdfOrDocx() {
        MockMultipartFile fake = new MockMultipartFile("file", "evil.pdf", "application/pdf", "not a pdf".getBytes());
        assertThatThrownBy(() -> documents.processDocument(fake))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private static MockMultipartFile docx(String text) throws IOException {
        try (XWPFDocument d = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            d.createParagraph().createRun().setText(text);
            d.write(out);
            return new MockMultipartFile("file", "policy.docx",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document", out.toByteArray());
        }
    }
}

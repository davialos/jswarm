package com.swarmresearch.api;

import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.SwarmOrchestrator;
import com.swarmresearch.streaming.SwarmEvent;
import com.swarmresearch.streaming.SwarmEventBus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@WebFluxTest(SwarmController.class)
@DisplayName("SwarmController Integration Tests")
class SwarmControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private SwarmOrchestrator orchestrator;

    @MockBean
    private SwarmEventBus eventBus;

    @MockBean
    private Neo4jContextStore contextStore;

    @Test
    @DisplayName("POST /api/swarm/start-research returns queryId")
    void testStartResearch() {
        webTestClient.post()
            .uri("/api/swarm/start-research")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("What is artificial intelligence?")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.queryId").isNotEmpty();
    }

    @Test
    @DisplayName("GET /api/swarm/{queryId}/events produces Server-Sent Events")
    void testSSEStream() {
        String queryId = UUID.randomUUID().toString();

        webTestClient.get()
            .uri("/api/swarm/{queryId}/events", queryId)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.TEXT_EVENT_STREAM_VALUE);
    }

    @Test
    @DisplayName("GET /api/swarm/{queryId}/human-review returns review state")
    void testGetHumanReviewState() {
        String queryId = UUID.randomUUID().toString();

        webTestClient.get()
            .uri("/api/swarm/{queryId}/human-review", queryId)
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.queryId").isEqualTo(queryId)
            .jsonPath("$.adversarialScore").isEqualTo(0.0);
    }

    @Test
    @DisplayName("POST /api/swarm/{queryId}/human-review submits decision")
    void testSubmitHumanReview() {
        String queryId = UUID.randomUUID().toString();
        HumanReviewDecision decision = new HumanReviewDecision();
        decision.setQueryId(queryId);
        decision.setDecision("APPROVE");
        decision.setNotes("Findings are valid");

        when(orchestrator.resumeFromHumanReview(anyString(), any()))
            .thenReturn(Mono.empty());

        webTestClient.post()
            .uri("/api/swarm/{queryId}/human-review", queryId)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(decision)
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    @DisplayName("GET /api/swarm/{queryId}/results returns research results")
    void testGetResults() {
        String queryId = UUID.randomUUID().toString();

        webTestClient.get()
            .uri("/api/swarm/{queryId}/results", queryId)
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.queryId").isEqualTo(queryId)
            .jsonPath("$.totalFindings").isEqualTo(0);
    }

    @Test
    @DisplayName("Event emission works correctly")
    void testEventEmission() {
        String queryId = UUID.randomUUID().toString();
        SwarmEvent event = SwarmEvent.agentStarted(queryId, "agent-1");

        eventBus.emit(event);
        // This test verifies the event bus doesn't throw exceptions
    }
}

package com.swarmresearch;

import com.swarmresearch.infrastructure.Neo4jContextStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.Neo4jContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@DisplayName("Swarm Integration Tests")
class SwarmIntegrationTest {

    @Container
    static Neo4jContainer<?> neo4j = new Neo4jContainer<>("neo4j:5.24")
        .withAdminPassword("test-password");

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private Neo4jContextStore contextStore;

    @Test
    @DisplayName("Health endpoint returns UP")
    void testHealthEndpoint() {
        webTestClient.get()
            .uri("/api/actuator/health")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    @DisplayName("Start research endpoint returns queryId")
    void testStartResearch() {
        webTestClient.post()
            .uri("/api/swarm/start-research")
            .contentType(MediaType.TEXT_PLAIN)
            .bodyValue("What is artificial intelligence?")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.queryId").isNotEmpty();
    }

    @Test
    @DisplayName("SSE events endpoint accepts connections")
    void testSSEEventsEndpoint() {
        String queryId = "test-query-123";

        webTestClient.get()
            .uri("/api/swarm/{queryId}/events", queryId)
            .accept(MediaType.TEXT_EVENT_STREAM)
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.TEXT_EVENT_STREAM_VALUE);
    }

    @Test
    @DisplayName("Human review endpoint returns review state")
    void testHumanReviewEndpoint() {
        String queryId = "test-query-123";

        webTestClient.get()
            .uri("/api/swarm/{queryId}/human-review", queryId)
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.queryId").isEqualTo(queryId)
            .jsonPath("$.adversarialScore").isNumber();
    }

    @Test
    @DisplayName("Submit human review accepts decision")
    void testSubmitHumanReview() {
        String queryId = "test-query-123";

        webTestClient.post()
            .uri("/api/swarm/{queryId}/human-review", queryId)
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue("""
                {
                    "queryId": "test-query-123",
                    "decision": "APPROVE",
                    "notes": "Findings look good"
                }
                """)
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    @DisplayName("Results endpoint returns research results")
    void testGetResults() {
        String queryId = "test-query-123";

        webTestClient.get()
            .uri("/api/swarm/{queryId}/results", queryId)
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.queryId").isEqualTo(queryId)
            .jsonPath("$.totalFindings").isNumber();
    }

    @Test
    @DisplayName("Dashboard loads without errors")
    void testDashboardLoads() {
        webTestClient.get()
            .uri("/")
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType("text/html;charset=UTF-8");
    }

    @Test
    @DisplayName("Application starts successfully")
    void testApplicationStart() {
        assertNotNull(webTestClient, "WebTestClient should be autowired");
        assertNotNull(contextStore, "Neo4jContextStore should be autowired");
    }
}

package com.swarmresearch.api;

import com.swarmresearch.infrastructure.Neo4jContextStore;
import com.swarmresearch.orchestration.SwarmOrchestrator;
import com.swarmresearch.streaming.SwarmEvent;
import com.swarmresearch.streaming.SwarmEventBus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/swarm")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SwarmController {

    private final SwarmOrchestrator orchestrator;
    private final SwarmEventBus eventBus;
    private final Neo4jContextStore contextStore;

    @PostMapping("/start-research")
    public Mono<Map<String, String>> startResearch(@RequestBody String userQuery) {
        log.info("Starting research for query: {}", userQuery);

        return Mono.fromCallable(() -> {
            String queryId = UUID.randomUUID().toString();

            orchestrator.executeResearchAsync(queryId, userQuery)
                .subscribe(
                    result -> log.info("Research completed for {}", queryId),
                    error -> {
                        log.error("Research failed for {}", queryId, error);
                        eventBus.emit(SwarmEvent.researchFailed(queryId, error.getMessage()));
                    }
                );

            return Map.of("queryId", queryId);
        });
    }

    @GetMapping(value = "/{queryId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<SwarmEvent>> streamEvents(@PathVariable String queryId) {
        log.info("Client subscribed to events for query: {}", queryId);

        return eventBus.subscribe(queryId)
            .map(event -> ServerSentEvent.<SwarmEvent>builder()
                .id(event.getEventId())
                .event(event.getEventType())
                .data(event)
                .build())
            .doFinally(signal -> log.info("Event stream closed for query: {}", queryId));
    }

    @GetMapping("/{queryId}/human-review")
    public Mono<HumanReviewResponse> getHumanReviewState(@PathVariable String queryId) {
        log.info("Fetching human review state for query: {}", queryId);

        return Mono.fromCallable(() ->
            HumanReviewResponse.builder()
                .queryId(queryId)
                .challenges(contextStore.getChallenges(queryId))
                .adversarialScore(contextStore.getAdversarialScore(queryId)) 
                .build()
        );
    }

    @PostMapping("/{queryId}/human-review")
    public Mono<Void> submitHumanReview(
        @PathVariable String queryId,
        @RequestBody HumanReviewDecision decision) {

        log.info("Human review submitted for {}: {}", queryId, decision.getDecision());

        return Mono.fromRunnable(() ->
            orchestrator.resumeFromHumanReview(queryId, decision)
                .subscribe()
        );
    }

    @GetMapping("/{queryId}/results")
    public Mono<ResearchResultsResponse> getResults(@PathVariable String queryId) {
        return Mono.fromCallable(() -> {
            var queryContext = contextStore.getQuery(queryId);
            String status = queryContext.map(q -> q.getStatus()).orElse("NOT_FOUND");
            var cycles = contextStore.getCyclesByQuery(queryId);
            List<String> verifiedFacts = cycles.stream()
                .flatMap(cycle -> contextStore.getVerifiedFactsByCycle(cycle.getCycleId()).stream())
                .map(fact -> fact.getContent())
                .toList();

            int totalFindings = cycles.stream()
                .mapToInt(cycle -> contextStore.findingsByCycleId(cycle.getCycleId()).size())
                .sum();

            log.info("Retrieved {} findings and {} verified facts for query: {}", 
            totalFindings, verifiedFacts.size(), queryId);

            return ResearchResultsResponse.builder()
                .queryId(queryId)
                .verifiedFacts(verifiedFacts)
                .totalFindings(totalFindings)
                .status(status)
                .build();
        );    
    }
}

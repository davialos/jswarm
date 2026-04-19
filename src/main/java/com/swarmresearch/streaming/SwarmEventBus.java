package com.swarmresearch.streaming;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;
import reactor.core.publisher.Sinks.Multicast;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class SwarmEventBus {

    private final Map<String, Multicast<SwarmEvent>> sinks = new HashMap<>();

    public void emit(SwarmEvent event) {
        String queryId = event.getQueryId();

        if (!sinks.containsKey(queryId)) {
            Multicast<SwarmEvent> sink = Sinks.multicast()
                .onBackpressureBuffer();
            sinks.put(queryId, sink);
            log.info("Created event sink for query: {}", queryId);
        }

        Multicast<SwarmEvent> sink = sinks.get(queryId);
        Sinks.EmitResult result = sink.tryEmitNext(event);

        if (result.isFailure()) {
            log.error("Failed to emit event for query {}: {}", queryId, result);
        } else {
            log.debug("Emitted event: {} for query {}", event.getEventType(), queryId);
        }
    }

    public Flux<SwarmEvent> subscribe(String queryId) {
        return sinks.computeIfAbsent(queryId, k ->
            Sinks.multicast().onBackpressureBuffer()
        ).asFlux();
    }

    public void complete(String queryId) {
        if (sinks.containsKey(queryId)) {
            sinks.get(queryId).tryEmitComplete();
            log.info("Completed event stream for query: {}", queryId);
        }
    }
}

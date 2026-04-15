package com.swarmresearch.concurrency;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class VirtualThreadExecutorFactory {

    public ExecutorService createVirtualThreadExecutor() {
        log.info("Creating virtual thread executor (Project Loom - Java 21)");
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    public ExecutorService createBoundedVirtualThreadExecutor(int maxQueueSize) {
        log.info("Creating bounded virtual thread executor with queue size: {}", maxQueueSize);
        return new ThreadPoolExecutor(
            0,  // core threads
            Integer.MAX_VALUE,  // max threads (virtual threads are cheap)
            60, TimeUnit.SECONDS,  // idle timeout
            new LinkedBlockingQueue<>(maxQueueSize),  // backpressure queue
            Thread.ofVirtual().factory(),  // virtual thread factory
            new ThreadPoolExecutor.AbortPolicy()  // reject if queue full
        );
    }

    public ExecutorService createCachedVirtualThreadExecutor() {
        log.info("Creating cached virtual thread executor");
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}

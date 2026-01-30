package com.thesis.flashsale.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configuration for asynchronous processing and scheduled tasks.
 * Enables @Async and @Scheduled annotations.
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {

    /**
     * Configure thread pool for async operations
     * Used by @Async annotated methods
     */
    @Bean(name = "asyncExecutor")
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // Core pool size: minimum threads kept alive
        executor.setCorePoolSize(10);

        // Max pool size: maximum threads allowed
        executor.setMaxPoolSize(50);

        // Queue capacity: tasks queued when all threads are busy
        executor.setQueueCapacity(500);

        // Thread naming pattern for easier debugging
        executor.setThreadNamePrefix("async-");

        // Wait for tasks to complete on shutdown
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);

        executor.initialize();
        return executor;
    }
}
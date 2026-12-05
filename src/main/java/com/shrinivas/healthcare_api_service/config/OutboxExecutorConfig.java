package com.shrinivas.healthcare_api_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;


@Configuration
public class OutboxExecutorConfig {

    @Bean(name = "outboxCompletionExecutor")
    public ThreadPoolTaskExecutor outboxCompletionExecutor(

            @Value("${app.outbox.publisher.executor.core-pool-size:2}")
            int corePoolSize,

            @Value("${app.outbox.publisher.executor.max-pool-size:5}")
            int maxPoolSize,

            @Value("${app.outbox.publisher.executor.queue-capacity:10}")
            int queueCapacity) {

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);

        executor.setThreadNamePrefix("outbox-completion-");

        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);

        return executor;
    }
}

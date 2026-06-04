package com.divami.familyleague.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Enables the @Scheduled jobs (email dispatcher, prediction-reminder scanner) and @Async
 * execution. The {@code leaderboardExecutor} runs the post-publish leaderboard recompute off
 * the request thread (vision 26: leaderboard calculation is async, then admins are emailed).
 */
@Configuration
@EnableScheduling
@EnableAsync
public class SchedulingConfig {

    @Bean
    public Executor leaderboardExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("leaderboard-");
        executor.initialize();
        return executor;
    }
}

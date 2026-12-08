package com.portfolio.backend.service;

import com.portfolio.backend.config.RateLimiterConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterServiceTest {

    private RateLimiterService rateLimiterService;

    @BeforeEach
    void setUp() {
        RateLimiterConfig config = new RateLimiterConfig();
        config.setMaxRequests(3);
        config.setWindowSeconds(60);
        rateLimiterService = new RateLimiterService(config);
    }

    @Test
    void allowsRequestsUpToMax() {
        assertThat(rateLimiterService.checkRateLimit("ip-1").isAllowed()).isTrue();
        assertThat(rateLimiterService.checkRateLimit("ip-1").isAllowed()).isTrue();
        assertThat(rateLimiterService.checkRateLimit("ip-1").isAllowed()).isTrue();
    }

    @Test
    void rejectsRequestsBeyondMax() {
        rateLimiterService.checkRateLimit("ip-1");
        rateLimiterService.checkRateLimit("ip-1");
        rateLimiterService.checkRateLimit("ip-1");

        RateLimiterService.RateLimitResult result = rateLimiterService.checkRateLimit("ip-1");
        assertThat(result.isAllowed()).isFalse();
        assertThat(result.getMessage()).isEqualTo("Too many requests. Please try again later.");
    }

    @Test
    void tracksDifferentIpsIndependently() {
        rateLimiterService.checkRateLimit("ip-1");
        rateLimiterService.checkRateLimit("ip-1");
        rateLimiterService.checkRateLimit("ip-1");

        assertThat(rateLimiterService.checkRateLimit("ip-2").isAllowed()).isTrue();
    }

    @Test
    void resetsWindowAfterDuration() throws InterruptedException {
        RateLimiterConfig config = new RateLimiterConfig();
        config.setMaxRequests(1);
        config.setWindowSeconds(1);
        RateLimiterService shortLimiter = new RateLimiterService(config);

        assertThat(shortLimiter.checkRateLimit("ip-1").isAllowed()).isTrue();
        assertThat(shortLimiter.checkRateLimit("ip-1").isAllowed()).isFalse();

        Thread.sleep(Duration.ofSeconds(1).toMillis() + 100);
        assertThat(shortLimiter.checkRateLimit("ip-1").isAllowed()).isTrue();
    }
}

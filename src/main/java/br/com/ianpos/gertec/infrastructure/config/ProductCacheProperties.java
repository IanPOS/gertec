package br.com.ianpos.gertec.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sankhya.cache")
public record ProductCacheProperties(
        int productTtlMinutes,
        int notFoundTtlMinutes,
        int fallbackTtlHours,
        int maxSize,
        boolean preloadEnabled,
        int preloadIntervalMinutes,
        int preloadPageSize
) {
    public ProductCacheProperties {
        if (productTtlMinutes <= 0) productTtlMinutes = 240;
        if (notFoundTtlMinutes <= 0) notFoundTtlMinutes = 30;
        if (fallbackTtlHours <= 0) fallbackTtlHours = 24;
        if (maxSize <= 0) maxSize = 10_000;
        if (preloadIntervalMinutes <= 0) preloadIntervalMinutes = 120;
        if (preloadPageSize <= 0) preloadPageSize = 5_000;
    }
}

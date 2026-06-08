package br.com.ianpos.gertec.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gertec")
public record GertecProperties(
        int pollingIntervalMs,
        int displayTimeSeconds
) {
    public GertecProperties {
        if (pollingIntervalMs <= 0) pollingIntervalMs = 50;
        if (displayTimeSeconds <= 0) displayTimeSeconds = 15;
    }
}

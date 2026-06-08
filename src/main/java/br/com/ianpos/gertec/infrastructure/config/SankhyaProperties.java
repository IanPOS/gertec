package br.com.ianpos.gertec.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sankhya")
public record SankhyaProperties(
        String baseUrl,
        String clientId,
        String clientSecret,
        String token,
        int timeoutSeconds
) {
    public SankhyaProperties {
        if (timeoutSeconds <= 0) timeoutSeconds = 5;
    }
}

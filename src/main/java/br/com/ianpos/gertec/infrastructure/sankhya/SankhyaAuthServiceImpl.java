package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.infrastructure.config.SankhyaProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;

/**
 * Implementacao OAuth 2.0 (client_credentials) para autenticacao na API Sankhya OM.
 *
 * <p>Usa double-checked locking para evitar requisicoes de token concorrentes:
 * se multiplas threads pedem token simultaneamente, apenas uma autentica —
 * as demais aguardam o mesmo Mono cacheado.
 *
 * <p>O token e renovado automaticamente com margem de seguranca de 120 segundos
 * antes da expiracao real, evitando rejeicoes por clock skew.
 */
@Component
@Profile("sankhya")
public class SankhyaAuthServiceImpl implements SankhyaAuthService {

    private static final Logger log = LoggerFactory.getLogger(SankhyaAuthServiceImpl.class);

    private static final long TOKEN_SAFETY_MARGIN_SECONDS = 120;
    private static final long DEFAULT_TTL_SECONDS         = 3600;

    private final WebClient         authClient;
    private final SankhyaProperties props;
    private final String            authenticateUrl;

    private final Object authLock = new Object();
    private volatile Mono<String> pendingAuth;
    private volatile String  cachedToken;
    private volatile Instant expiresAt = Instant.EPOCH;

    public SankhyaAuthServiceImpl(WebClient.Builder webClientBuilder, SankhyaProperties props) {
        this.props           = props;
        this.authenticateUrl = resolveAuthUrl(props.baseUrl());
        this.authClient      = webClientBuilder.build();
    }

    @Override
    public Mono<String> getToken() {
        return Mono.defer(() -> {
            if (cachedToken != null
                    && Instant.now().isBefore(expiresAt.minusSeconds(TOKEN_SAFETY_MARGIN_SECONDS))) {
                return Mono.just(cachedToken);
            }
            return authenticate();
        });
    }

    @Override
    public Mono<String> refreshToken() {
        log.info("Forçando renovação do token Sankhya (OAuth 2.0)");
        synchronized (authLock) {
            cachedToken = null;
            expiresAt   = Instant.EPOCH;
            pendingAuth = null;
        }
        return authenticate();
    }

    private Mono<String> authenticate() {
        synchronized (authLock) {
            if (pendingAuth != null) return pendingAuth;

            pendingAuth = doAuthenticate()
                    .doFinally(signal -> {
                        synchronized (authLock) { pendingAuth = null; }
                    })
                    .cache();

            return pendingAuth;
        }
    }

    private Mono<String> doAuthenticate() {
        log.info("Autenticando no Sankhya via OAuth 2.0 (client_credentials)");

        return authClient.post()
                .uri(authenticateUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .header("X-Token", props.token())
                .body(BodyInserters.fromFormData("client_id", props.clientId())
                        .with("client_secret", props.clientSecret())
                        .with("grant_type", "client_credentials"))
                .retrieve()
                .bodyToMono(OAuthTokenResponse.class)
                .timeout(Duration.ofSeconds(props.timeoutSeconds()))
                .map(this::extractAndCache)
                .doOnError(e -> log.error("Falha na autenticação OAuth Sankhya: {}", e.getMessage()));
    }

    private String extractAndCache(OAuthTokenResponse response) {
        if (response.accessToken() == null || response.accessToken().isBlank()) {
            throw new SankhyaAuthException("Resposta OAuth sem access_token");
        }

        long ttl = response.expiresIn() > 0 ? response.expiresIn() : DEFAULT_TTL_SECONDS;
        this.cachedToken = response.accessToken();
        this.expiresAt   = Instant.now().plusSeconds(ttl);
        log.info("Token JWT Sankhya obtido com sucesso (expira em {}s)", ttl);

        return response.accessToken();
    }

    static String resolveAuthUrl(String baseUrl) {
        URI base = URI.create(baseUrl);
        String port = base.getPort() > 0 ? ":" + base.getPort() : "";
        return base.getScheme() + "://" + base.getHost() + port + "/authenticate";
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OAuthTokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("token_type")   String tokenType,
            @JsonProperty("expires_in")   long expiresIn
    ) {}

    static class SankhyaAuthException extends RuntimeException {
        SankhyaAuthException(String message) { super(message); }
    }
}

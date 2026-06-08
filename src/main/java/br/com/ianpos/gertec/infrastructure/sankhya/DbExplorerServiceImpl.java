package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.infrastructure.config.SankhyaProperties;
import br.com.ianpos.gertec.infrastructure.sankhya.dto.DbExplorerResult;
import br.com.ianpos.gertec.infrastructure.sankhya.dto.FieldMetadata;
import br.com.ianpos.gertec.infrastructure.sankhya.dto.SankhyaServiceResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementacao real do DbExplorerService — envia queries ao endpoint
 * {@code /mge/service.sbr?serviceName=DbExplorerSP.executeQuery} do Sankhya OM.
 *
 * <p>Re-autentica automaticamente em caso de HTTP 401 (token expirado).
 */
@Component
@Profile("sankhya")
public class DbExplorerServiceImpl implements DbExplorerService {

    private static final Logger log = LoggerFactory.getLogger(DbExplorerServiceImpl.class);

    private final WebClient          webClient;
    private final SankhyaAuthService authService;
    private final SankhyaProperties  props;

    public DbExplorerServiceImpl(WebClient sankhyaWebClient,
                                 SankhyaAuthService authService,
                                 SankhyaProperties props) {
        this.webClient   = sankhyaWebClient;
        this.authService = authService;
        this.props       = props;
    }

    @Override
    public Mono<DbExplorerResult> executeQuery(String sql) {
        return executeQuery(sql, Duration.ofSeconds(props.timeoutSeconds()));
    }

    @Override
    public Mono<DbExplorerResult> executeQuery(String sql, Duration timeout) {
        String validated = SqlValidator.validate(sql);
        log.debug("DbExplorer → executando query: {}", validated);

        return authService.getToken()
                .flatMap(token -> doExecute(validated, token, timeout))
                .onErrorResume(SankhyaAuthException.class, e -> {
                    log.warn("Token expirado — tentando re-autenticar");
                    return authService.refreshToken()
                            .flatMap(token -> doExecute(validated, token, timeout));
                });
    }

    private Mono<DbExplorerResult> doExecute(String sql, String token, Duration timeout) {
        Map<String, Object> body = Map.of(
                "serviceName", "DbExplorerSP.executeQuery",
                "requestBody", Map.of("sql", sql)
        );

        return webClient.post()
                .uri("/mge/service.sbr?serviceName=DbExplorerSP.executeQuery&outputType=json")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token)
                .bodyValue(body)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, resp ->
                        Mono.error(new SankhyaAuthException()))
                .bodyToMono(SankhyaServiceResponse.class)
                .timeout(timeout)
                .map(this::parseResponse);
    }

    @SuppressWarnings("unchecked")
    private DbExplorerResult parseResponse(SankhyaServiceResponse response) {
        if (!response.isSuccess()) {
            throw new DbExplorerException(
                    "Sankhya retornou erro: " + response.statusMessage());
        }

        var body = (Map<String, Object>) response.responseBody();

        List<FieldMetadata> metadata = parseFieldsMetadata(
                (List<Map<String, Object>>) body.get("fieldsMetadata"));

        List<List<Object>> rows = parseRows(body.get("rows"));

        List<Map<String, Object>> rowsAsObjects = rows.stream()
                .map(row -> toObject(metadata, row))
                .toList();

        return new DbExplorerResult(metadata, rows, rowsAsObjects);
    }

    private List<FieldMetadata> parseFieldsMetadata(List<Map<String, Object>> raw) {
        if (raw == null) return List.of();

        return raw.stream().map(m -> new FieldMetadata(
                stringOrNull(m, "name"),
                stringOrNull(m, "description"),
                intOrNull(m, "order"),
                stringOrNull(m, "userType"),
                intOrNull(m, "precision")
        )).toList();
    }

    @SuppressWarnings("unchecked")
    private List<List<Object>> parseRows(Object raw) {
        if (raw == null) return List.of();
        return (List<List<Object>>) raw;
    }

    private Map<String, Object> toObject(List<FieldMetadata> metadata, List<Object> row) {
        Map<String, Object> obj = new LinkedHashMap<>();
        for (int i = 0; i < metadata.size() && i < row.size(); i++) {
            String name = metadata.get(i).name();
            if (name != null) {
                obj.put(name, row.get(i));
            }
        }
        return obj;
    }

    private String stringOrNull(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val == null ? null : String.valueOf(val);
    }

    private Integer intOrNull(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) return null;
        if (val instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(val)); } catch (NumberFormatException e) { return null; }
    }

    static class SankhyaAuthException extends RuntimeException {
        SankhyaAuthException() { super("Sessão Sankhya expirada"); }
    }

    static class DbExplorerException extends RuntimeException {
        DbExplorerException(String message) { super(message); }
    }
}

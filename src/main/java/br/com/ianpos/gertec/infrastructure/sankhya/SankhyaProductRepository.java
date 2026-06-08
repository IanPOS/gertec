package br.com.ianpos.gertec.infrastructure.sankhya;

import br.com.ianpos.gertec.domain.product.Product;
import br.com.ianpos.gertec.domain.product.ProductRepository;
import br.com.ianpos.gertec.infrastructure.sankhya.dto.DbExplorerResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Adaptador ProductRepository que consulta o ERP Sankhya OM via DbExplorerSP.
 *
 * <p>Fluxo de lookup:
 * <ol>
 *   <li>Cache Caffeine (consultas individuais recentes)</li>
 *   <li>Mapa pre-carregado ({@link ProductPreloader} — base completa em memoria)</li>
 *   <li>Query individual ao Sankhya (fallback para produtos novos nao pre-carregados)</li>
 * </ol>
 *
 * <p>Ativo somente no profile "sankhya".
 */
@Component
@Profile("sankhya")
public class SankhyaProductRepository implements ProductRepository {

    private static final Logger log = LoggerFactory.getLogger(SankhyaProductRepository.class);

    private final DbExplorerService dbExplorer;
    private final ProductCache      cache;

    public SankhyaProductRepository(DbExplorerService dbExplorer, ProductCache cache) {
        this.dbExplorer = dbExplorer;
        this.cache      = cache;
    }

    @Override
    public Mono<Product> findProductByBarcode(String barcode) {
        log.debug("Consultando produto → barcode={}", barcode);

        var cached = cache.get(barcode);
        if (cached.isPresent()) {
            log.debug("Cache hit → barcode={}", barcode);
            return Mono.just(cached.get());
        }

        if (cache.isKnownNotFound(barcode)) {
            log.debug("Cache hit (not found) → barcode={}", barcode);
            return Mono.empty();
        }

        return queryFromSankhya(barcode)
                .doOnNext(product -> cache.putProduct(barcode, product))
                .switchIfEmpty(Mono.defer(() -> {
                    cache.putNotFound(barcode);
                    return Mono.empty();
                }))
                .onErrorResume(e -> {
                    var fallback = cache.getFallback(barcode);
                    if (fallback.isPresent()) {
                        log.warn("Sankhya indisponível — servindo cache stale → barcode={}", barcode);
                        return Mono.just(fallback.get());
                    }
                    return Mono.error(e);
                });
    }

    private Mono<Product> queryFromSankhya(String barcode) {
        String safe = barcode.replaceAll("[^a-zA-Z0-9]", "");
        String sql = """
                SELECT BAR.CODBARRA, BAR.CODPROD, PRO.DESCRPROD, EXC.VLRVENDA, EXC.NUTAB \
                FROM TGFBAR BAR \
                INNER JOIN TGFPRO PRO ON PRO.CODPROD = BAR.CODPROD \
                INNER JOIN ( \
                    SELECT EXC.CODPROD, EXC.VLRVENDA, EXC.NUTAB, \
                           ROW_NUMBER() OVER (PARTITION BY EXC.CODPROD ORDER BY EXC.NUTAB DESC) AS RN \
                    FROM TGFEXC EXC \
                ) EXC ON EXC.CODPROD = BAR.CODPROD AND EXC.RN = 1 \
                WHERE BAR.CODBARRA = '%s' \
                FETCH FIRST 1 ROW ONLY\
                """.formatted(safe);

        return dbExplorer.executeQuery(sql)
                .flatMap(result -> {
                    if (result.rowsAsObjects().isEmpty()) {
                        log.debug("Nenhum produto encontrado para barcode={}", barcode);
                        return Mono.empty();
                    }
                    return Mono.just(mapToProduct(result.rowsAsObjects().get(0)));
                })
                .doOnError(e -> log.error("Erro ao consultar produto [barcode={}]: {}",
                        barcode, e.getMessage()));
    }

    private Product mapToProduct(Map<String, Object> row) {
        String     code        = stringValue(row, "CODPROD");
        String     description = stringValue(row, "DESCRPROD");
        BigDecimal price       = decimalValue(row, "VLRVENDA");

        return new Product(code, description,
                price != null ? price : BigDecimal.ZERO);
    }

    private String stringValue(Map<String, Object> row, String key) {
        Object val = row.get(key);
        return val == null ? "" : String.valueOf(val).trim();
    }

    private BigDecimal decimalValue(Map<String, Object> row, String key) {
        Object val = row.get(key);
        if (val == null) return null;
        String str = String.valueOf(val).trim();
        if (str.isEmpty()) return null;
        try {
            return new BigDecimal(str.replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
